package com.springboot.bizconnect.domain.chatroom.dto.invite;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
public class InviteChatroomRequestDto {
    @NotEmpty(message = "초대할 사용자를 선택해주세요.")
    private List<Long> userNos;
}
