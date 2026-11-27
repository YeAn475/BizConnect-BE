package com.springboot.bizconnect.domain.chat.service;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.chat.dto.history.MessageHistoryRequestDto;
import com.springboot.bizconnect.domain.chat.dto.history.MessageHistoryResponseDto;
import com.springboot.bizconnect.domain.chat.dto.send.SendMessageRequestDto;
import com.springboot.bizconnect.domain.chat.dto.send.SendMessageResponseDto;

import java.util.List;

public interface ChatService {

    SendMessageResponseDto sendMessage(CustomUserDetails userDetails, SendMessageRequestDto requestDto);

    // 실시간 푸시용: 채팅방 참여자 이메일 (except 제외)
    List<String> getMemberEmails(Long chatroomNo, String exceptEmail);

    // 채팅방의 마지막 메시지까지 읽음 처리
    void markAsRead(CustomUserDetails userDetails, Long chatroomNo);

    // 참여 중인 모든 채팅방의 안 읽은 메시지 합계
    long getTotalUnreadCount(CustomUserDetails userDetails);

    List<MessageHistoryResponseDto> getMessageHistory(CustomUserDetails userDetails, Long chatroomNo, MessageHistoryRequestDto requestDto);
}
