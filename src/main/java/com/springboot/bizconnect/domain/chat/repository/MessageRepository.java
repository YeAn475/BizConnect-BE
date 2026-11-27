package com.springboot.bizconnect.domain.chat.repository;

import com.springboot.bizconnect.entity.Chatroom;
import com.springboot.bizconnect.entity.Message;
import com.springboot.bizconnect.enums.chatroomStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    // 최신 메시지부터 페이징 (page 0 = 가장 최근 메시지 묶음). 화면 표시용 정렬은 서비스에서 뒤집는다.
    Page<Message> findByChatroomOrderByMessageNoDesc(Chatroom chatroom, Pageable pageable);

    Optional<Message> findTopByChatroomOrderByMessageNoDesc(Chatroom chatroom);

    // 채팅방별 안 읽은 메시지 수: 마지막으로 읽은 메시지 이후 + 내가 보낸 메시지는 제외
    long countByChatroomAndMessageNoGreaterThanAndUser_UserNoNot(Chatroom chatroom, Long messageNo, Long userNo);

    // 참여 중인 모든 채팅방의 안 읽은 메시지 합계 (사이드바 배지용)
    @Query("""
            select count(m) from Message m
            join ChatJoin cj on cj.chatroom = m.chatroom
            where cj.user.userNo = :userNo
              and cj.chatroom.status <> :deleted
              and m.messageNo > cj.lastReadMessageNo
              and m.user.userNo <> :userNo
            """)
    long countTotalUnread(@Param("userNo") Long userNo, @Param("deleted") chatroomStatus deleted);
}
