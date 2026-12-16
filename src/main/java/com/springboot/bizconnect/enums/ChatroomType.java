package com.springboot.bizconnect.enums;

// chatroom.type: 1:1 대화방과 단체방 구분
public enum ChatroomType {
    DIRECT, // 1:1 (친구 "메시지 보내기"로 생성, 초대·이름 변경 불가)
    GROUP   // 단체방
}
