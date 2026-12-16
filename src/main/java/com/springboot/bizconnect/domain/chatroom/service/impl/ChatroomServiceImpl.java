package com.springboot.bizconnect.domain.chatroom.service.impl;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.chatroom.dto.create.CreateChatroomRequestDto;
import com.springboot.bizconnect.domain.chatroom.dto.create.CreateChatroomResponseDto;
import com.springboot.bizconnect.domain.chatroom.dto.delete.DeleteChatroomResponseDto;
import com.springboot.bizconnect.domain.chatroom.dto.join.JoinChatroomResponseDto;
import com.springboot.bizconnect.domain.chatroom.dto.leave.LeaveChatroomResponseDto;
import com.springboot.bizconnect.domain.chatroom.dto.list.ChatroomListRequestDto;
import com.springboot.bizconnect.domain.chatroom.dto.list.ChatroomListResponseDto;
import com.springboot.bizconnect.domain.chatroom.dto.update.UpdateChatroomRequestDto;
import com.springboot.bizconnect.domain.chatroom.dto.update.UpdateChatroomResponseDto;
import com.springboot.bizconnect.domain.alarm.service.AlarmService;
import com.springboot.bizconnect.domain.chat.repository.MessageRepository;
import com.springboot.bizconnect.enums.AlarmType;
import com.springboot.bizconnect.domain.realtime.RealtimeEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.springboot.bizconnect.enums.ChatroomType;
import com.springboot.bizconnect.domain.chatroom.repository.ChatJoinRepository;
import com.springboot.bizconnect.domain.chatroom.repository.ChatroomRepository;
import com.springboot.bizconnect.domain.chatroom.service.ChatroomService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.ChatJoin;
import com.springboot.bizconnect.entity.Chatroom;
import com.springboot.bizconnect.entity.User;
import com.springboot.bizconnect.enums.chatroomStatus;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class ChatroomServiceImpl implements ChatroomService {

    private final ChatroomRepository chatroomRepository;
    private final ChatJoinRepository chatJoinRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final AlarmService alarmService;
    private final ApplicationEventPublisher eventPublisher;

    // ==================== 채팅방 생성 ====================

    @Override
    public CreateChatroomResponseDto createChatroom(CustomUserDetails userDetails, CreateChatroomRequestDto requestDto) {
        User user = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        Chatroom chatroom = Chatroom.builder()
                .name(requestDto.getName())
                .userNo(user)
                .status(chatroomStatus.ACTIVE)
                .build();

        chatroomRepository.save(chatroom);

        // 생성자는 자동으로 채팅방에 입장
        ChatJoin chatJoin = ChatJoin.builder()
                .no(new ChatJoin.chatJoinNo(user.getUserNo(), chatroom.getChatroomNo()))
                .user(user)
                .chatroom(chatroom)
                .lastReadMessageNo(0L)
                .build();

        chatJoinRepository.save(chatJoin);

        java.util.List<String> createdForEmails = new java.util.ArrayList<>();
        // 생성과 동시에 초대된 친구들도 함께 입장시킴
        if (requestDto.getInviteeUserNos() != null) {
            for (Long inviteeUserNo : requestDto.getInviteeUserNos()) {
                if (inviteeUserNo.equals(user.getUserNo())) continue;

                User invitee = userRepository.findById(inviteeUserNo)
                        .orElseThrow(() -> new RuntimeException("초대할 유저를 찾을 수 없습니다."));

                ChatJoin inviteeJoin = ChatJoin.builder()
                        .no(new ChatJoin.chatJoinNo(invitee.getUserNo(), chatroom.getChatroomNo()))
                        .user(invitee)
                        .chatroom(chatroom)
                        .lastReadMessageNo(0L)
                        .build();

                chatJoinRepository.save(inviteeJoin);
                createdForEmails.add(invitee.getEmail());
            }
        }
        pushRoomsChanged(createdForEmails);

        return CreateChatroomResponseDto.builder()
                .chatroomNo(chatroom.getChatroomNo())
                .name(chatroom.getName())
                .createdByName(user.getName())
                .createdAt(chatroom.getCreatedAt())
                .message("채팅방이 생성되었습니다.")
                .build();
    }

    // ==================== 1:1 대화방 열기 ====================

    @Override
    public CreateChatroomResponseDto openDirectChatroom(CustomUserDetails userDetails, Long targetUserNo) {
        User user = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        if (user.getUserNo().equals(targetUserNo)) {
            throw new RuntimeException("자기 자신과는 대화방을 만들 수 없습니다.");
        }

        User target = userRepository.findById(targetUserNo)
                .orElseThrow(() -> new RuntimeException("상대방 유저를 찾을 수 없습니다."));

        // 이미 둘만 참여 중인 대화방이 있으면 그 방을 그대로 사용
        List<Chatroom> existing = chatJoinRepository.findDirectChatrooms(
                user.getUserNo(), target.getUserNo(), chatroomStatus.DELETED);
        if (!existing.isEmpty()) {
            Chatroom chatroom = existing.get(0);
            return CreateChatroomResponseDto.builder()
                    .chatroomNo(chatroom.getChatroomNo())
                    .name(chatroom.getName())
                    .createdByName(chatroom.getUserNo().getName())
                    .createdAt(chatroom.getCreatedAt())
                    .message("기존 대화방으로 이동합니다.")
                    .build();
        }

        Chatroom chatroom = Chatroom.builder()
                .name(target.getName())
                .userNo(user)
                .status(chatroomStatus.ACTIVE)
                .type(ChatroomType.DIRECT)
                .build();
        chatroomRepository.save(chatroom);

        pushRoomsChanged(List.of(target.getEmail()));
        for (User member : List.of(user, target)) {
            chatJoinRepository.save(ChatJoin.builder()
                    .no(new ChatJoin.chatJoinNo(member.getUserNo(), chatroom.getChatroomNo()))
                    .user(member)
                    .chatroom(chatroom)
                    .lastReadMessageNo(0L)
                    .build());
        }

        return CreateChatroomResponseDto.builder()
                .chatroomNo(chatroom.getChatroomNo())
                .name(chatroom.getName())
                .createdByName(user.getName())
                .createdAt(chatroom.getCreatedAt())
                .message("대화방이 생성되었습니다.")
                .build();
    }

    // ==================== 채팅방 수정 ====================

    @Override
    public UpdateChatroomResponseDto updateChatroom(CustomUserDetails userDetails, Long chatroomNo, UpdateChatroomRequestDto requestDto) {
        Long userNo = userDetails.getUser().getUserNo();

        Chatroom chatroom = chatroomRepository.findById(chatroomNo)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        if (!chatroom.getUserNo().getUserNo().equals(userNo)) {
            throw new RuntimeException("채팅방 수정 권한이 없습니다.");
        }

        if (chatroom.getType() == ChatroomType.DIRECT) {
            throw new RuntimeException("1:1 대화방은 이름을 변경할 수 없습니다.");
        }

        if (chatroom.getStatus() == chatroomStatus.DELETED) {
            throw new RuntimeException("삭제된 채팅방입니다.");
        }

        chatroom.setName(requestDto.getName());
        chatroomRepository.save(chatroom);

        return UpdateChatroomResponseDto.builder()
                .chatroomNo(chatroom.getChatroomNo())
                .name(chatroom.getName())
                .message("채팅방이 수정되었습니다.")
                .build();
    }

    // ==================== 채팅방 삭제 ====================

    @Override
    public DeleteChatroomResponseDto deleteChatroom(CustomUserDetails userDetails, Long chatroomNo) {
        Long userNo = userDetails.getUser().getUserNo();

        Chatroom chatroom = chatroomRepository.findById(chatroomNo)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        if (!chatroom.getUserNo().getUserNo().equals(userNo)) {
            throw new RuntimeException("채팅방 삭제 권한이 없습니다.");
        }

        chatroom.setStatus(chatroomStatus.DELETED);
        chatroomRepository.save(chatroom);

        return DeleteChatroomResponseDto.builder()
                .message("채팅방이 삭제되었습니다.")
                .build();
    }

    // ==================== 채팅방 입장 ====================

    @Override
    public JoinChatroomResponseDto joinChatroom(CustomUserDetails userDetails, Long chatroomNo) {
        User user = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        Chatroom chatroom = chatroomRepository.findById(chatroomNo)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        if (chatroom.getStatus() == chatroomStatus.DELETED) {
            throw new RuntimeException("삭제된 채팅방입니다.");
        }

        if (chatJoinRepository.existsByUserAndChatroom(user, chatroom)) {
            throw new RuntimeException("이미 참여 중인 채팅방입니다.");
        }

        ChatJoin chatJoin = ChatJoin.builder()
                .no(new ChatJoin.chatJoinNo(user.getUserNo(), chatroom.getChatroomNo()))
                .user(user)
                .chatroom(chatroom)
                .lastReadMessageNo(0L)
                .build();

        chatJoinRepository.save(chatJoin);

        return JoinChatroomResponseDto.builder()
                .message("채팅방에 입장했습니다.")
                .build();
    }

    // ==================== 채팅방 초대 ====================

    @Override
    public int inviteToChatroom(CustomUserDetails userDetails, Long chatroomNo, List<Long> userNos) {
        User me = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));
        Chatroom chatroom = chatroomRepository.findById(chatroomNo)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        if (chatroom.getStatus() == chatroomStatus.DELETED) {
            throw new RuntimeException("삭제된 채팅방입니다.");
        }
        if (!chatJoinRepository.existsByUserAndChatroom(me, chatroom)) {
            throw new RuntimeException("참여 중인 채팅방에만 초대할 수 있습니다.");
        }
        if (chatroom.getType() == ChatroomType.DIRECT) {
            throw new RuntimeException("1:1 대화방에는 초대할 수 없습니다. 단체 채팅방을 새로 만들어주세요.");
        }

        // 초대된 사람은 초대 시점 이후 메시지부터 "안 읽음"으로 계산
        Long lastMessageNo = messageRepository.findTopByChatroomOrderByMessageNoDesc(chatroom)
                .map(m -> m.getMessageNo())
                .orElse(0L);

        int invited = 0;
        java.util.List<String> invitedEmails = new java.util.ArrayList<>();
        for (Long userNo : new java.util.LinkedHashSet<>(userNos)) {
            if (userNo.equals(me.getUserNo())) continue;
            User invitee = userRepository.findById(userNo)
                    .orElseThrow(() -> new RuntimeException("초대할 유저를 찾을 수 없습니다."));
            if (chatJoinRepository.existsByUserAndChatroom(invitee, chatroom)) continue; // 이미 참여 중

            chatJoinRepository.save(ChatJoin.builder()
                    .no(new ChatJoin.chatJoinNo(invitee.getUserNo(), chatroom.getChatroomNo()))
                    .user(invitee)
                    .chatroom(chatroom)
                    .lastReadMessageNo(lastMessageNo)
                    .build());

            alarmService.sendToUser(
                    me,
                    invitee.getUserNo(),
                    "채팅방 초대",
                    me.getName() + "님이 '" + chatroom.getName() + "' 채팅방에 초대했습니다.",
                    AlarmType.GENERAL,
                    chatroom.getChatroomNo()
            );
            invitedEmails.add(invitee.getEmail());
            invited++;
        }
        pushRoomsChanged(invitedEmails);
        return invited;
    }

    // ==================== 채팅방 나가기 ====================

    @Override
    public LeaveChatroomResponseDto leaveChatroom(CustomUserDetails userDetails, Long chatroomNo) {
        User user = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        Chatroom chatroom = chatroomRepository.findById(chatroomNo)
                .orElseThrow(() -> new RuntimeException("채팅방을 찾을 수 없습니다."));

        ChatJoin chatJoin = chatJoinRepository.findByUserAndChatroom(user, chatroom)
                .orElseThrow(() -> new RuntimeException("참여 중인 채팅방이 아닙니다."));

        chatJoinRepository.delete(chatJoin);

        return LeaveChatroomResponseDto.builder()
                .message("채팅방에서 나갔습니다.")
                .build();
    }

    // ==================== 채팅방 목록 ====================

    @Override
    public List<ChatroomListResponseDto> getAllChatrooms(CustomUserDetails userDetails, ChatroomListRequestDto requestDto) {
        User user = userDetails.getUser();
        PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());

        return chatroomRepository.findByStatusNot(chatroomStatus.DELETED, pageRequest)
                .map(chatroom -> ChatroomListResponseDto.builder()
                        .chatroomNo(chatroom.getChatroomNo())
                        .name(chatroom.getName())
                        .createdByName(chatroom.getUserNo().getName())
                        .createdByUserNo(chatroom.getUserNo().getUserNo())
                        .status(chatroom.getStatus().name())
                        .type(chatroom.getType().name())
                        .createdAt(chatroom.getCreatedAt())
                        .members(getMembers(chatroom))
                        .isJoined(chatJoinRepository.existsByUserAndChatroom(user, chatroom))
                        .build())
                .getContent();
    }

    @Override
    public List<ChatroomListResponseDto> getJoinedChatrooms(CustomUserDetails userDetails, ChatroomListRequestDto requestDto) {
        User user = userDetails.getUser();
        PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());

        return chatJoinRepository.findByUserAndChatroom_StatusNot(user, chatroomStatus.DELETED, pageRequest)
                .map(chatJoin -> {
                    Chatroom chatroom = chatJoin.getChatroom();
                    return ChatroomListResponseDto.builder()
                            .chatroomNo(chatroom.getChatroomNo())
                            .name(chatroom.getName())
                            .createdByName(chatroom.getUserNo().getName())
                            .createdByUserNo(chatroom.getUserNo().getUserNo())
                            .status(chatroom.getStatus().name())
                        .type(chatroom.getType().name())
                            .createdAt(chatroom.getCreatedAt())
                            .members(getMembers(chatroom))
                            .unreadCount(messageRepository.countByChatroomAndMessageNoGreaterThanAndUser_UserNoNot(
                                    chatroom,
                                    chatJoin.getLastReadMessageNo() == null ? 0L : chatJoin.getLastReadMessageNo(),
                                    user.getUserNo()))
                            .isJoined(true)
                            .build();
                })
                .getContent();
    }

    @Override
    public List<ChatroomListResponseDto> getMyCreatedChatrooms(CustomUserDetails userDetails, ChatroomListRequestDto requestDto) {
        User user = userDetails.getUser();
        PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());

        return chatroomRepository.findByUserNoAndStatusNot(user, chatroomStatus.DELETED, pageRequest)
                .map(chatroom -> ChatroomListResponseDto.builder()
                        .chatroomNo(chatroom.getChatroomNo())
                        .name(chatroom.getName())
                        .createdByName(chatroom.getUserNo().getName())
                        .createdByUserNo(chatroom.getUserNo().getUserNo())
                        .status(chatroom.getStatus().name())
                        .type(chatroom.getType().name())
                        .createdAt(chatroom.getCreatedAt())
                        .members(getMembers(chatroom))
                        .isJoined(true)
                        .build())
                .getContent();
    }

    private List<ChatroomListResponseDto.MemberDto> getMembers(Chatroom chatroom) {
        return chatJoinRepository.findByChatroom(chatroom).stream()
                .map(join -> ChatroomListResponseDto.MemberDto.builder()
                        .userNo(join.getUser().getUserNo())
                        .name(join.getUser().getName())
                        .imageUrl(join.getUser().getImageUrl())
                        .userStatus(join.getUser().getUserStatus() != null ? join.getUser().getUserStatus().getName() : null)
                        .build())
                .toList();
    }

    // 채팅방 목록이 바뀐 사용자들에게 실시간 신호 (커밋 후 전송) → 프론트가 목록 다시 조회
    private void pushRoomsChanged(java.util.Collection<String> emails) {
        if (emails.isEmpty()) return;
        eventPublisher.publishEvent(new RealtimeEvent(emails, RealtimeEvent.CHAT, java.util.Map.of("type", "ROOMS_CHANGED")));
    }
}
