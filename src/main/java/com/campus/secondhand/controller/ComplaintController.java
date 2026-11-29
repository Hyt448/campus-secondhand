package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.ChatMessage;
import com.campus.secondhand.entity.Complaint;
import com.campus.secondhand.entity.ComplaintReport;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.mapper.ComplaintMapper;
import com.campus.secondhand.mapper.ComplaintReportMapper;
import com.campus.secondhand.mapper.OrdersMapper;
import com.campus.secondhand.service.ChatMessageService;
import com.campus.secondhand.service.UsersService;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/complaint")
public class ComplaintController {

    private final ComplaintMapper complaintMapper;
    private final ComplaintReportMapper reportMapper;
    private final UsersService usersService;
    private final OrdersMapper ordersMapper;
    private final ChatMessageService chatMessageService;

    public ComplaintController(ComplaintMapper complaintMapper, ComplaintReportMapper reportMapper, UsersService usersService,
                               OrdersMapper ordersMapper, ChatMessageService chatMessageService) {
        this.complaintMapper = complaintMapper;
        this.reportMapper = reportMapper;
        this.usersService = usersService;
        this.ordersMapper = ordersMapper;
        this.chatMessageService = chatMessageService;
    }

    // 买家对店铺提交投诉（须提供订单记录、聊天记录截图和商品照片等证据；投诉次数上限 = 该买家在这家店的订单数，驳回也占用次数；审核通过后计入商家投诉次数）
    @PostMapping
    public Result submit(@RequestBody Map<String, Object> body) {
        Long orderId = toLong(body.get("orderId"));
        Long buyerId = toLong(body.get("buyerId"));
        Long merchantId = toLong(body.get("merchantId"));
        String content = body.get("content") == null ? null : body.get("content").toString().trim();
        String evidenceImg = body.get("evidenceImg") == null ? null : body.get("evidenceImg").toString().trim();

        if (buyerId == null || merchantId == null) {
            return Result.fail("缺少买家或商家id");
        }
        Users merchant = usersService.getById(merchantId);
        if (merchant == null || merchant.getRole() == null || merchant.getRole() != 3) {
            return Result.fail("商家不存在");
        }
        if (content == null || content.isEmpty()) {
            return Result.fail("投诉内容不能为空");
        }
        if (orderId == null) {
            return Result.fail("请选择投诉相关的订单记录");
        }
        Orders order = ordersMapper.selectById(orderId);
        if (order == null || !buyerId.equals(order.getBuyerId()) || !merchantId.equals(order.getMerchantId())) {
            return Result.fail("订单不属于您在该店铺的购买记录");
        }
        if (evidenceImg == null || evidenceImg.isEmpty()) {
            return Result.fail("请至少上传一张证据图片");
        }
        long orderCount = ordersMapper.selectCount(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getBuyerId, buyerId)
                .eq(Orders::getMerchantId, merchantId));
        if (orderCount == 0) {
            return Result.fail("您未在该店铺购买过商品，无法投诉");
        }
        // 全部投诉（含驳回）都占用次数
        LambdaQueryWrapper<Complaint> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Complaint::getBuyerId, buyerId)
                .eq(Complaint::getMerchantId, merchantId);
        if (complaintMapper.selectCount(wrapper) >= orderCount) {
            return Result.fail("投诉次数已达上限（该店铺订单数 " + orderCount + " 次）");
        }
        Complaint complaint = new Complaint();
        complaint.setOrderId(orderId);
        complaint.setBuyerId(buyerId);
        complaint.setMerchantId(merchantId);
        complaint.setContent(content);
        complaint.setEvidenceImg(evidenceImg);
        complaint.setStatus(0);
        complaint.setCreateTime(LocalDateTime.now());
        complaintMapper.insert(complaint);
        return Result.ok("投诉已提交，待管理员审核，审核通过后计入商家投诉次数");
    }

    // 管理员审核投诉：pass=1 通过 / 0 驳回（驳回须填原因）
    @PostMapping("/audit/{id}")
    public Result audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Complaint complaint = complaintMapper.selectById(id);
        if (complaint == null) {
            return Result.fail("投诉不存在");
        }
        if (complaint.getStatus() != null && complaint.getStatus() != 0) {
            return Result.fail("该投诉已审核过");
        }
        Integer pass = body.get("pass") == null ? null : Integer.parseInt(body.get("pass").toString());
        String reason = body.get("reason") == null ? null : body.get("reason").toString().trim();
        if (pass == null || (pass != 1 && pass != 0)) {
            return Result.fail("审核参数错误");
        }
        if (pass == 0 && (reason == null || reason.isEmpty())) {
            return Result.fail("驳回恶意投诉请填写驳回原因");
        }
        complaint.setStatus(pass == 1 ? 1 : 2);
        complaint.setAuditTime(LocalDateTime.now());
        complaint.setRejectReason(pass == 0 ? reason : null);
        // 通过后开启7天处理期：商家需在期限内处理并提交报告
        if (pass == 1) {
            complaint.setExpireTime(LocalDateTime.now().plusDays(7));
        }
        complaintMapper.updateById(complaint);

        Long adminId = toLong(body.get("adminId"));
        if (adminId == null) {
            adminId = 1L;
        }

        // 审核结果以管理员身份发消息通知买家（买家不能回复管理员）
        Users merchant = usersService.getById(complaint.getMerchantId());
        String shop = merchant == null || merchant.getShopName() == null || merchant.getShopName().isEmpty()
                ? "该店铺" : merchant.getShopName();
        String buyerMsg = pass == 1
                ? "您关于「" + shop + "」的投诉已审核通过。平台将在7天内处理好，且对商家进行相应的警告或处罚"
                : "您关于「" + shop + "」的投诉已驳回，驳回原因：" + reason;
        ChatMessage msg = new ChatMessage();
        msg.setSenderId(adminId);
        msg.setReceiverId(complaint.getBuyerId());
        msg.setContent(buyerMsg);
        msg.setIsRead(0);
        msg.setCreateTime(LocalDateTime.now());
        chatMessageService.save(msg);

        // 投诉通过后同时通知商家：谁投诉、哪笔订单、什么原因，要求尽快与买家沟通处理
        if (pass == 1) {
            Users buyer = usersService.getById(complaint.getBuyerId());
            Orders order = complaint.getOrderId() == null ? null : ordersMapper.selectById(complaint.getOrderId());
            String buyerName = buyer == null || buyer.getName() == null || buyer.getName().isEmpty()
                    ? "买家" + complaint.getBuyerId() : buyer.getName();
            String orderNo = order == null || order.getOrderNo() == null ? "-" : order.getOrderNo();
            String reasonText = complaint.getContent() == null ? "" : complaint.getContent();
            if (reasonText.length() > 150) {
                reasonText = reasonText.substring(0, 150) + "…";
            }
            ChatMessage merchantMsg = new ChatMessage();
            merchantMsg.setSenderId(adminId);
            merchantMsg.setReceiverId(complaint.getMerchantId());
            merchantMsg.setContent("买家「" + buyerName + "」（ID：" + complaint.getBuyerId() + "）投诉了您店铺的订单 "
                    + orderNo + "，投诉原因：" + reasonText
                    + "。请在7天内给买家进行处理并提交处理结果报告，逾期未处理平台将酌情处罚。");
            merchantMsg.setIsRead(0);
            merchantMsg.setCreateTime(LocalDateTime.now());
            chatMessageService.save(merchantMsg);
        }
        return Result.ok(pass == 1 ? "投诉审核通过，已计入商家投诉次数" : "已驳回该投诉");
    }

    // 全部投诉列表（管理员）
    @GetMapping("/list")
    public List<Map<String, Object>> list() {
        return complaintMapper.listAll();
    }

    // 管理员对已通过的投诉做最终确认/取消：confirm=1 确认投诉（投诉次数不变）/ 0 取消投诉（投诉次数-1）
    @PostMapping("/confirm")
    public Result confirm(@RequestBody Map<String, Object> body) {
        Long id = toLong(body.get("id"));
        Integer confirm = body.get("confirm") == null ? null : Integer.parseInt(body.get("confirm").toString());
        if (id == null || confirm == null || (confirm != 1 && confirm != 0)) {
            return Result.fail("参数错误");
        }
        Complaint complaint = complaintMapper.selectById(id);
        if (complaint == null) {
            return Result.fail("投诉不存在");
        }
        if (complaint.getStatus() == null || complaint.getStatus() != 1) {
            return Result.fail("仅已通过的投诉可确认/取消");
        }
        if (complaint.getConfirmStatus() != null) {
            return Result.fail("该投诉已处理过");
        }
        complaint.setConfirmStatus(confirm);
        complaint.setConfirmTime(LocalDateTime.now());
        complaintMapper.updateById(complaint);
        return Result.ok(confirm == 1 ? "已确认投诉" : "已取消投诉，商家投诉次数-1");
    }

    /**
     * 商家提交投诉处理结果报告（7天处理期内）
     * body: {"complaintId":1,"content":"陈述","img":"url1,url2"}
     */
    @PostMapping("/report")
    public Result submitReport(@RequestBody Map<String, Object> body) {
        Long complaintId = toLong(body.get("complaintId"));
        String content = body.get("content") == null ? null : body.get("content").toString().trim();
        String img = body.get("img") == null ? null : body.get("img").toString().trim();

        Complaint complaint = complaintId == null ? null : complaintMapper.selectById(complaintId);
        if (complaint == null) {
            return Result.fail("投诉不存在");
        }
        if (complaint.getStatus() == null || complaint.getStatus() != 1) {
            return Result.fail("仅已通过的投诉可提交处理报告");
        }
        if (complaint.getConfirmStatus() != null) {
            return Result.fail("该投诉已被管理员确认处理，无需提交报告");
        }
        if (complaint.getExpireTime() == null || complaint.getExpireTime().isBefore(LocalDateTime.now())) {
            return Result.fail("已超过7天处理时间，无法提交报告");
        }
        if (content == null || content.isEmpty()) {
            return Result.fail("请填写处理陈述");
        }
        ComplaintReport report = new ComplaintReport();
        report.setComplaintId(complaintId);
        report.setMerchantId(complaint.getMerchantId());
        report.setContent(content);
        report.setImg(img == null || img.isEmpty() ? null : img);
        report.setStatus(0);
        report.setCreateTime(LocalDateTime.now());
        reportMapper.insert(report);

        complaint.setReportStatus(0);
        complaintMapper.updateById(complaint);

        // 商家→管理员的聊天提示（管理员聊天界面收到报告，可审核）
        ChatMessage notice = new ChatMessage();
        notice.setSenderId(complaint.getMerchantId());
        notice.setReceiverId(1L);
        notice.setContent("已提交投诉处理结果报告，请审核。");
        notice.setIsRead(0);
        notice.setCreateTime(LocalDateTime.now());
        chatMessageService.save(notice);
        return Result.ok("处理结果报告已提交，等待管理员审核");
    }

    /**
     * 管理员审核处理结果报告：pass=1 通过（不计入投诉次数、倒计时取消）/ 0 驳回（须填原因，倒计时继续）
     * body: {"id":1,"pass":1,"reason":"驳回原因"}
     */
    @PostMapping("/report/audit")
    public Result auditReport(@RequestBody Map<String, Object> body) {
        Long id = toLong(body.get("id"));
        Integer pass = body.get("pass") == null ? null : Integer.parseInt(body.get("pass").toString());
        String reason = body.get("reason") == null ? null : body.get("reason").toString().trim();

        ComplaintReport report = id == null ? null : reportMapper.selectById(id);
        if (report == null) {
            return Result.fail("报告不存在");
        }
        if (report.getStatus() == null || report.getStatus() != 0) {
            return Result.fail("该报告已审核过");
        }
        if (pass == null || (pass != 1 && pass != 0)) {
            return Result.fail("审核参数错误");
        }
        if (pass == 0 && (reason == null || reason.isEmpty())) {
            return Result.fail("驳回请填写驳回原因");
        }
        report.setStatus(pass == 1 ? 1 : 2);
        report.setRejectReason(pass == 0 ? reason : null);
        report.setAuditTime(LocalDateTime.now());
        reportMapper.updateById(report);

        Complaint complaint = complaintMapper.selectById(report.getComplaintId());
        if (complaint != null) {
            complaint.setReportStatus(pass == 1 ? 1 : 2);
            complaintMapper.updateById(complaint);
        }

        // 以管理员身份通知商家审核结果
        ChatMessage msg = new ChatMessage();
        msg.setSenderId(1L);
        msg.setReceiverId(report.getMerchantId());
        msg.setIsRead(0);
        msg.setCreateTime(LocalDateTime.now());
        if (pass == 1) {
            msg.setContent("您的投诉处理结果报告已通过，此次投诉不计入投诉次数。");
        } else {
            msg.setContent("您的投诉处理结果报告被驳回，驳回原因：" + reason + "。请在剩余时间内重新处理并提交报告。");
        }
        chatMessageService.save(msg);
        return Result.ok(pass == 1 ? "报告已通过，投诉不计入投诉次数" : "已驳回该报告");
    }

    // 某商家7天处理期内的进行中投诉（聊天页倒计时 + 提交报告弹窗选择用）
    @GetMapping("/active")
    public List<Map<String, Object>> active(@RequestParam Long merchantId) {
        List<Complaint> complaints = complaintMapper.selectList(new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getMerchantId, merchantId)
                .eq(Complaint::getStatus, 1)
                .isNull(Complaint::getConfirmStatus)
                .isNotNull(Complaint::getExpireTime)
                .eq(Complaint::getExpired, 0)
                .and(w -> w.isNull(Complaint::getReportStatus).or().ne(Complaint::getReportStatus, 1))
                .orderByAsc(Complaint::getExpireTime));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Complaint c : complaints) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("content", c.getContent());
            item.put("expireTime", c.getExpireTime());
            item.put("reportStatus", c.getReportStatus());
            Orders order = c.getOrderId() == null ? null : ordersMapper.selectById(c.getOrderId());
            item.put("orderNo", order == null ? "-" : order.getOrderNo());
            result.add(item);
        }
        return result;
    }

    // 已过处理时间且管理员未确认的投诉（管理员概览提示框用）
    @GetMapping("/expiredAlerts")
    public List<Map<String, Object>> expiredAlerts() {
        List<Complaint> complaints = complaintMapper.selectList(new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getStatus, 1)
                .eq(Complaint::getExpired, 1)
                .eq(Complaint::getAcknowledged, 0)
                .orderByAsc(Complaint::getExpireTime));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Complaint c : complaints) {
            Users merchant = usersService.getById(c.getMerchantId());
            Orders order = c.getOrderId() == null ? null : ordersMapper.selectById(c.getOrderId());
            Map<String, Object> item = new HashMap<>();
            item.put("id", c.getId());
            item.put("merchantId", c.getMerchantId());
            item.put("merchantName", merchant == null ? "-" : merchant.getName());
            item.put("shopName", merchant == null ? "-" : merchant.getShopName());
            item.put("orderNo", order == null ? "-" : order.getOrderNo());
            item.put("content", c.getContent());
            item.put("expireTime", c.getExpireTime());
            result.add(item);
        }
        return result;
    }

    // 管理员确认超时提示（点确认后提示框消失）
    @PostMapping("/ack")
    public Result ack(@RequestBody Map<String, Object> body) {
        Long id = toLong(body.get("id"));
        Complaint complaint = id == null ? null : complaintMapper.selectById(id);
        if (complaint == null) {
            return Result.fail("投诉不存在");
        }
        complaint.setAcknowledged(1);
        complaintMapper.updateById(complaint);
        return Result.ok("已确认");
    }

    private Long toLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        try {
            return Long.parseLong(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
