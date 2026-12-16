package com.springboot.bizconnect.domain.chat.service.impl;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.chat.dto.history.MessageHistoryRequestDto;
import com.springboot.bizconnect.domain.chat.dto.history.MessageHistoryResponseDto;
import com.springboot.bizconnect.domain.chat.dto.send.SendMessageRequestDto;
import com.springboot.bizconnect.domain.chat.dto.send.SendMessageResponseDto;
import com.springboot.bizconnect.domain.chat.repository.MessageRepository;
import com.springboot.bizconnect.domain.chat.service.ChatService;
import com.springboot.bizconnect.domain.chatroom.repository.ChatJoinRepository;
import com.springboot.bizconnect.domain.chatroom.repository.ChatroomRepository;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.ChatJoin;
import com.springboot.bizconnect.entity.Chatroom;
import com.springboot.bizconnect.entity.Message;
import com.springboot.bizconnect.entity.User;
import com.springboot.bizconnect.enums.chatroomStatus;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final MessageRepository messageRepository;
    private final ChatroomRepository chatroomRepository;
    private final ChatJoinRepository chatJoinRepository;
    private final UserRepository userRepository;

    // ==================== 메시지 전송 ====================

    @Override
    public SendMessageResponseDto sendMessage(CustomUserDetails userDetails, SendMessageRequestDto requestDto) {
        if (requestDto.getChatroomNo() == null) {
            throw new RuntimeException("채팅방 번호가 필요합니다.");
        }
        if (requestDto.getContent() == null || requestDto.getContent().isBlank()) {
            throw new RuntimeException("메시지 내용을 입력해주세요.");
        }

        User user = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        Chatroom chatroom = chatroomRepository.findById(requestDto.getChatroomNo())
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        if (chatroom.getStatus() == chatroomStatus.DELETED) {
            throw new RuntimeException("삭제된 채팅방입니다.");
        }

        if (!chatJoinRepository.existsByUserAndChatroom(user, chatroom)) {
            throw new RuntimeException("채팅방에 참여 후 메시지를 보낼 수 있습니다.");
        }

        Message message = Message.builder()
                .user(user)
                .chatroom(chatroom)
                .content(requestDto.getContent())
                .build();

        messageRepository.save(message);

        // 마지막 읽은 메시지 갱신
        chatJoinRepository.findByUserAndChatroom(user, chatroom).ifPresent(join -> {
            join.setLastReadMessageNo(message.getMessageNo());
            chatJoinRepository.save(join);
        });

        return SendMessageResponseDto.builder()
                .messageNo(message.getMessageNo())
                .chatroomNo(chatroom.getChatroomNo())
                .userNo(user.getUserNo())
                .userName(user.getName())
                .content(message.getContent())
                .createdAt(message.getCreatedAt())
                .build();
    }

    @Override
    public List<String> getMemberEmails(Long chatroomNo, String exceptEmail) {
        return chatJoinRepository.findByChatroom_ChatroomNo(chatroomNo).stream()
                .map(join -> join.getUser().getEmail())
                .filter(email -> !email.equals(exceptEmail))
                .toList();
    }

    // ==================== 읽음 처리 / 안 읽은 메시지 수 ====================

    @Override
    public void markAsRead(CustomUserDetails userDetails, Long chatroomNo) {
        User user = userDetails.getUser();
        Chatroom chatroom = chatroomRepository.findById(chatroomNo)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        ChatJoin join = chatJoinRepository.findByUserAndChatroom(user, chatroom)
                .orElseThrow(() -> new RuntimeException("참여 중인 채팅방이 아닙니다."));

        messageRepository.findTopByChatroomOrderByMessageNoDesc(chatroom).ifPresent(last -> {
            if (join.getLastReadMessageNo() == null || join.getLastReadMessageNo() < last.getMessageNo()) {
                join.setLastReadMessageNo(last.getMessageNo());
                chatJoinRepository.save(join);
            }
        });
    }

    @Override
    public long getTotalUnreadCount(CustomUserDetails userDetails) {
        return messageRepository.countTotalUnread(userDetails.getUser().getUserNo(), chatroomStatus.DELETED);
    }

    // ==================== 메시지 이력 조회 ====================

    @Override
    public List<MessageHistoryResponseDto> getMessageHistory(CustomUserDetails userDetails, Long chatroomNo, MessageHistoryRequestDto requestDto) {
        User user = userDetails.getUser();

        Chatroom chatroom = chatroomRepository.findById(chatroomNo)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        if (!chatJoinRepository.existsByUserAndChatroom(user, chatroom)) {
            throw new RuntimeException("참여 중인 채팅방이 아닙니다.");
        }

        PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());

        // 기존: createdAt ASC + page 0 → 항상 "가장 오래된" 50개만 내려가서
        //       메시지가 50개를 넘으면 새로고침 시 최근 대화가 보이지 않았음.
        // 수정: 최신순으로 가져온 뒤 화면 표시 순서(오래된 → 최신)로 뒤집어서 반환.
        List<MessageHistoryResponseDto> result = new ArrayList<>(
                messageRepository.findByChatroomOrderByMessageNoDesc(chatroom, pageRequest)
                        .map(message -> MessageHistoryResponseDto.builder()
                                .messageNo(message.getMessageNo())
                                .userNo(message.getUser().getUserNo())
                                .userName(message.getUser().getName())
                                .content(message.getContent())
                                .createdAt(message.getCreatedAt())
                                .build())
                        .getContent());
        Collections.reverse(result);
        return result;
    }
}
