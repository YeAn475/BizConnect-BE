package com.springboot.bizconnect.domain.chatroom.repository;

import com.springboot.bizconnect.entity.ChatJoin;
import com.springboot.bizconnect.entity.Chatroom;
import com.springboot.bizconnect.entity.User;
import com.springboot.bizconnect.enums.chatroomStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatJoinRepository extends JpaRepository<ChatJoin, ChatJoin.chatJoinNo> {

    boolean existsByUserAndChatroom(User user, Chatroom chatroom);

    Optional<ChatJoin> findByUserAndChatroom(User user, Chatroom chatroom);

    Page<ChatJoin> findByUser(User user, Pageable pageable);

    // 삭제된 채팅방은 "참여중인 채팅방" 목록에서 제외
    Page<ChatJoin> findByUserAndChatroom_StatusNot(User user, chatroomStatus status, Pageable pageable);

    List<ChatJoin> findByChatroom(Chatroom chatroom);

    // 두 사용자가 모두 참여 중인 활성 1:1(DIRECT) 채팅방
    @Query("""
            select cj.chatroom from ChatJoin cj
            where cj.user.userNo = :userNo
              and cj.chatroom.status <> :deleted
              and cj.chatroom.type = com.springboot.bizconnect.enums.ChatroomType.DIRECT
              and exists (select 1 from ChatJoin other
                          where other.chatroom = cj.chatroom and other.user.userNo = :targetUserNo)
            order by cj.chatroom.chatroomNo asc
            """)
    List<Chatroom> findDirectChatrooms(@Param("userNo") Long userNo,
                                       @Param("targetUserNo") Long targetUserNo,
                                       @Param("deleted") chatroomStatus deleted);

    List<ChatJoin> findByChatroom_ChatroomNo(Long chatroomNo);
}
