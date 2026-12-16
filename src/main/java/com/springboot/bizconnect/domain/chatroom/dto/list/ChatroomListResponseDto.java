package com.springboot.bizconnect.domain.chatroom.dto.list;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class ChatroomListResponseDto {
    private Long chatroomNo;
    private String name;
    private String createdByName;
    // 방장 userNo (이름 대신 번호로 방장 여부 판단 — 동명이인 대비)
    private Long createdByUserNo;
    private String status;
    // DIRECT(1:1) / GROUP(단체방)
    private String type;
    private LocalDateTime createdAt;
    private boolean isJoined;
    // 현재 채팅방 참여자 목록 (1:1 대화방에서 상대방 이름을 표시하기 위해 사용)
    private List<MemberDto> members;
    // 안 읽은 메시지 수 (내가 보낸 메시지 제외)
    private long unreadCount;

    @Getter
    @Builder
    public static class MemberDto {
        private Long userNo;
        private String name;
        private String imageUrl;
        private String userStatus;
    }
}
