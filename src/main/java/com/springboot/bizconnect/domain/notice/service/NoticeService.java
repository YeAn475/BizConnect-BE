package com.springboot.bizconnect.domain.notice.service;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.notice.dto.NoticeRequestDto;
import com.springboot.bizconnect.domain.notice.dto.NoticeResponseDto;

import java.util.List;

public interface NoticeService {
    List<NoticeResponseDto> getList(int page, int size);

    NoticeResponseDto getDetail(Long noticeNo);

    NoticeResponseDto create(CustomUserDetails userDetails, NoticeRequestDto requestDto);

    NoticeResponseDto update(CustomUserDetails userDetails, Long noticeNo, NoticeRequestDto requestDto);

    void delete(CustomUserDetails userDetails, Long noticeNo);
}
