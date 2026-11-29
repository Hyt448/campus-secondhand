package com.campus.secondhand.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.secondhand.entity.ChatMessage;
import com.campus.secondhand.mapper.ChatMessageMapper;
import com.campus.secondhand.service.ChatMessageService;
import org.springframework.stereotype.Service;

@Service
public class ChatMessageServiceImpl extends ServiceImpl<ChatMessageMapper, ChatMessage> implements ChatMessageService {
}
