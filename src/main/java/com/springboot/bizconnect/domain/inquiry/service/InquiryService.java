package com.springboot.bizconnect.domain.inquiry.service;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryCategoryDto;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryCreateRequestDto;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryResponseDto;

import java.util.List;

public interface InquiryService {
    List<InquiryCategoryDto> getCategories();

    List<InquiryResponseDto> getList(CustomUserDetails userDetails, String status, int page, int size);

    InquiryResponseDto getDetail(CustomUserDetails userDetails, Long inquiryNo);

    InquiryResponseDto create(CustomUserDetails userDetails, InquiryCreateRequestDto requestDto);

    InquiryResponseDto answer(CustomUserDetails userDetails, Long inquiryNo, String answer);

    InquiryResponseDto close(CustomUserDetails userDetails, Long inquiryNo);

    void delete(CustomUserDetails userDetails, Long inquiryNo);
}
