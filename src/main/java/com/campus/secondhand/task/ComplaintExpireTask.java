package com.campus.secondhand.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.entity.ChatMessage;
import com.campus.secondhand.entity.Complaint;
import com.campus.secondhand.entity.Orders;
import com.campus.secondhand.mapper.ComplaintMapper;
import com.campus.secondhand.mapper.OrdersMapper;
import com.campus.secondhand.service.ChatMessageService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class ComplaintExpireTask {

    private final ComplaintMapper complaintMapper;
    private final OrdersMapper ordersMapper;
    private final ChatMessageService chatMessageService;

    public ComplaintExpireTask(ComplaintMapper complaintMapper, OrdersMapper ordersMapper,
                               ChatMessageService chatMessageService) {
        this.complaintMapper = complaintMapper;
        this.ordersMapper = ordersMapper;
        this.chatMessageService = chatMessageService;
    }

    // 每分钟检查：7天处理期结束（未提交报告或报告一直被驳回）的投诉 → 标记超时并通知商家
    @Scheduled(fixedDelay = 60000)
    public void expireComplaints() {
        LocalDateTime now = LocalDateTime.now();
        List<Complaint> complaints = complaintMapper.selectList(new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getStatus, 1)
                .isNull(Complaint::getConfirmStatus)
                .eq(Complaint::getExpired, 0)
                .and(w -> w.isNull(Complaint::getReportStatus).or().eq(Complaint::getReportStatus, 2))
                .le(Complaint::getExpireTime, now));
        int count = 0;
        for (Complaint c : complaints) {
            c.setExpired(1);
            complaintMapper.updateById(c);

            Orders order = c.getOrderId() == null ? null : ordersMapper.selectById(c.getOrderId());
            String orderNo = order == null || order.getOrderNo() == null ? "-" : order.getOrderNo();
            ChatMessage msg = new ChatMessage();
            msg.setSenderId(1L);
            msg.setReceiverId(c.getMerchantId());
            msg.setContent("您店铺订单「" + orderNo + "」的投诉已超过7天处理时间，被投诉次数+1，平台将酌情进行处罚。");
            msg.setIsRead(0);
            msg.setCreateTime(LocalDateTime.now());
            chatMessageService.save(msg);
            count++;
        }
        if (count > 0) {
            System.out.println("已标记 " + count + " 条超时投诉并通知商家");
        }
    }
}
