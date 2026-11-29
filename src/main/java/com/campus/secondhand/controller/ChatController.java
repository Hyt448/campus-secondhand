package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.dto.Result;
import com.campus.secondhand.entity.ChatMessage;
import com.campus.secondhand.entity.ComplaintReport;
import com.campus.secondhand.entity.Users;
import com.campus.secondhand.mapper.ComplaintReportMapper;
import com.campus.secondhand.service.ChatMessageService;
import com.campus.secondhand.service.UsersService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatMessageService chatMessageService;
    private final UsersService usersService;
    private final ComplaintReportMapper reportMapper;

    public ChatController(ChatMessageService chatMessageService, UsersService usersService,
                          ComplaintReportMapper reportMapper) {
        this.chatMessageService = chatMessageService;
        this.usersService = usersService;
        this.reportMapper = reportMapper;
    }

    // 发送消息
    @PostMapping("/send")
    public Result send(@RequestBody ChatMessage msg) {
        if (msg.getSenderId() == null || msg.getReceiverId() == null) {
            return Result.fail("缺少收发人id");
        }
        if (msg.getContent() == null || msg.getContent().isBlank()) {
            return Result.fail("消息内容不能为空");
        }
        Users receiver = usersService.getById(msg.getReceiverId());
        if (receiver == null) {
            return Result.fail("对方不存在");
        }
        if (receiver.getRole() != null && receiver.getRole() == 2) {
            return Result.fail("系统消息不支持回复，请通过投诉功能向平台反馈");
        }
        msg.setId(null);
        msg.setIsRead(0);
        msg.setCreateTime(LocalDateTime.now());
        chatMessageService.save(msg);
        return Result.ok("发送成功");
    }

    // 两人聊天记录（按时间正序），并把对方发来的消息标记已读；
    // 商家↔管理员的会话中同时合并投诉处理结果报告（type=report）
    @GetMapping("/messages")
    public List<Map<String, Object>> messages(@RequestParam Long userId, @RequestParam Long otherId) {
        ChatMessage update = new ChatMessage();
        update.setIsRead(1);
        LambdaQueryWrapper<ChatMessage> uw = new LambdaQueryWrapper<>();
        uw.eq(ChatMessage::getSenderId, otherId)
          .eq(ChatMessage::getReceiverId, userId)
          .eq(ChatMessage::getIsRead, 0);
        chatMessageService.update(update, uw);

        LambdaQueryWrapper<ChatMessage> w = new LambdaQueryWrapper<>();
        w.and(q -> q.eq(ChatMessage::getSenderId, userId).eq(ChatMessage::getReceiverId, otherId))
         .or(q -> q.eq(ChatMessage::getSenderId, otherId).eq(ChatMessage::getReceiverId, userId));
        w.orderByAsc(ChatMessage::getCreateTime).orderByAsc(ChatMessage::getId);
        List<ChatMessage> msgs = chatMessageService.list(w);

        List<Map<String, Object>> merged = new ArrayList<>();
        for (ChatMessage m : msgs) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "msg");
            item.put("id", m.getId());
            item.put("senderId", m.getSenderId());
            item.put("receiverId", m.getReceiverId());
            item.put("content", m.getContent());
            item.put("createTime", m.getCreateTime());
            merged.add(item);
        }

        Users u = usersService.getById(userId);
        Users o = usersService.getById(otherId);
        if (u != null && o != null
                && ((u.getRole() != null && u.getRole() == 3 && o.getRole() != null && o.getRole() == 2)
                || (u.getRole() != null && u.getRole() == 2 && o.getRole() != null && o.getRole() == 3))) {
            Long merchantId = u.getRole() == 3 ? userId : otherId;
            List<ComplaintReport> reports = reportMapper.selectList(new LambdaQueryWrapper<ComplaintReport>()
                    .eq(ComplaintReport::getMerchantId, merchantId)
                    .orderByAsc(ComplaintReport::getCreateTime).orderByAsc(ComplaintReport::getId));
            for (ComplaintReport r : reports) {
                Map<String, Object> item = new HashMap<>();
                item.put("type", "report");
                item.put("id", "r" + r.getId());
                item.put("senderId", r.getMerchantId());
                item.put("receiverId", 1L);
                item.put("content", r.getContent());
                item.put("img", r.getImg());
                item.put("createTime", r.getCreateTime());
                item.put("reportId", r.getId());
                item.put("reportStatus", r.getStatus());
                item.put("rejectReason", r.getRejectReason());
                item.put("complaintId", r.getComplaintId());
                merged.add(item);
            }
        }

        merged.sort(Comparator.comparing(m -> String.valueOf(m.get("createTime"))));
        return merged;
    }

    // 待审核的处理结果报告数（管理员消息角标用）
    @GetMapping("/unreadReports")
    public long unreadReports(@RequestParam Long userId) {
        Users user = usersService.getById(userId);
        if (user == null || user.getRole() == null || user.getRole() != 2) {
            return 0;
        }
        return reportMapper.selectCount(new LambdaQueryWrapper<ComplaintReport>()
                .eq(ComplaintReport::getStatus, 0));
    }

    // 未读消息总数（顶部导航红点提醒用）
    @GetMapping("/unread")
    public long unread(@RequestParam Long userId) {
        LambdaQueryWrapper<ChatMessage> w = new LambdaQueryWrapper<>();
        w.eq(ChatMessage::getReceiverId, userId).eq(ChatMessage::getIsRead, 0);
        return chatMessageService.count(w);
    }

    // 对方用户信息（聊天详情页头部：头像、昵称、账号等）
    @GetMapping("/other/{id}")
    public Users other(@PathVariable Long id) {
        return usersService.getById(id);
    }

    // 联系人列表：每个联系人附最近一条消息、未读数、用户信息
    @GetMapping("/contacts")
    public List<Map<String, Object>> contacts(@RequestParam Long userId) {
        LambdaQueryWrapper<ChatMessage> w = new LambdaQueryWrapper<>();
        w.and(q -> q.eq(ChatMessage::getSenderId, userId).or().eq(ChatMessage::getReceiverId, userId));
        w.orderByDesc(ChatMessage::getCreateTime).orderByDesc(ChatMessage::getId);
        List<ChatMessage> all = chatMessageService.list(w);

        Map<Long, Map<String, Object>> map = new LinkedHashMap<>();
        for (ChatMessage m : all) {
            long other = m.getSenderId().equals(userId) ? m.getReceiverId() : m.getSenderId();
            Map<String, Object> c = map.computeIfAbsent(other, k -> {
                Map<String, Object> cc = new HashMap<>();
                cc.put("user", usersService.getById(other));
                cc.put("lastMsg", m.getContent());
                cc.put("lastTime", m.getCreateTime());
                cc.put("unread", 0);
                return cc;
            });
            if (m.getReceiverId().equals(userId) && (m.getIsRead() == null || m.getIsRead() == 0)) {
                c.put("unread", (Integer) c.get("unread") + 1);
            }
        }
        return new ArrayList<>(map.values());
    }
}
