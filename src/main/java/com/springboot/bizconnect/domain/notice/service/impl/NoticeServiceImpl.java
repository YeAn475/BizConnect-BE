package com.springboot.bizconnect.domain.notice.service.impl;

import com.springboot.bizconnect.common.RoleUtils;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.notice.dto.NoticeRequestDto;
import com.springboot.bizconnect.domain.notice.dto.NoticeResponseDto;
import com.springboot.bizconnect.domain.notice.repository.NoticeRepository;
import com.springboot.bizconnect.domain.notice.service.NoticeService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.Notice;
import com.springboot.bizconnect.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/*
 * 공지사항: 플랫폼 전체 공지 (notice 테이블에 company_no 없음)
 * 작성·수정·삭제는 운영관리자(3)·개발관리자(4)만, 조회는 로그인 사용자 누구나
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeServiceImpl implements NoticeService {

    private static final String NO_PERMISSION = "공지사항은 운영관리자만 작성·수정·삭제할 수 있습니다.";

    private final NoticeRepository noticeRepository;
    private final UserRepository userRepository;

    @Override
    public List<NoticeResponseDto> getList(int page, int size) {
        return noticeRepository.findByIsDeletedFalseOrderByNoticeNoDesc(PageRequest.of(page, size))
                .map(NoticeResponseDto::from)
                .getContent();
    }

    @Override
    @Transactional
    public NoticeResponseDto getDetail(Long noticeNo) {
        findNotice(noticeNo);
        noticeRepository.increaseViewCount(noticeNo);
        // 조회수 반영된 값으로 다시 조회 (increaseViewCount가 영속성 컨텍스트를 비움)
        return NoticeResponseDto.from(findNotice(noticeNo));
    }

    @Override
    @Transactional
    public NoticeResponseDto create(CustomUserDetails userDetails, NoticeRequestDto requestDto) {
        User user = findUser(userDetails);
        RoleUtils.requireRole(user, NO_PERMISSION, RoleUtils.OPERATION_ADMIN, RoleUtils.DEV_ADMIN);

        Notice notice = noticeRepository.save(Notice.builder()
                .user(user)
                .title(requestDto.getTitle().trim())
                .content(requestDto.getContent())
                .build());
        return NoticeResponseDto.from(notice);
    }

    @Override
    @Transactional
    public NoticeResponseDto update(CustomUserDetails userDetails, Long noticeNo, NoticeRequestDto requestDto) {
        User user = findUser(userDetails);
        RoleUtils.requireRole(user, NO_PERMISSION, RoleUtils.OPERATION_ADMIN, RoleUtils.DEV_ADMIN);

        Notice notice = findNotice(noticeNo);
        notice.setTitle(requestDto.getTitle().trim());
        notice.setContent(requestDto.getContent());
        noticeRepository.flush(); // updatedAt 반영 후 응답
        return NoticeResponseDto.from(notice);
    }

    @Override
    @Transactional
    public void delete(CustomUserDetails userDetails, Long noticeNo) {
        User user = findUser(userDetails);
        RoleUtils.requireRole(user, NO_PERMISSION, RoleUtils.OPERATION_ADMIN, RoleUtils.DEV_ADMIN);

        findNotice(noticeNo).setIsDeleted(true);
    }

    private Notice findNotice(Long noticeNo) {
        return noticeRepository.findByNoticeNoAndIsDeletedFalse(noticeNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 공지사항입니다."));
    }

    private User findUser(CustomUserDetails userDetails) {
        return userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));
    }
}
