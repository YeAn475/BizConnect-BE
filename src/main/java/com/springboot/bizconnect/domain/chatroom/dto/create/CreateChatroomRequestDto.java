package com.springboot.bizconnect.domain.chatroom.dto.create;

import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
public class CreateChatroomRequestDto {
    private String name;
    // 생성과 동시에 초대할 친구 목록 (본인은 자동 입장되므로 제외하고 넣으면 됨)
    private List<Long> inviteeUserNos;
}
