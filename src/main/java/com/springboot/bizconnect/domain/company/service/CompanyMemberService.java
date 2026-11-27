package com.springboot.bizconnect.domain.company.service;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.company.dto.join.CompanyJoinRequestResponseDto;
import com.springboot.bizconnect.domain.company.dto.member.CompanyMemberResponseDto;

import java.util.List;

public interface CompanyMemberService {
    // 회사 가입 요청
    CompanyJoinRequestResponseDto requestJoin(CustomUserDetails userDetails, Long companyNo);

    List<CompanyJoinRequestResponseDto> getPendingJoinRequests(CustomUserDetails userDetails);

    List<CompanyJoinRequestResponseDto> getMyJoinRequests(CustomUserDetails userDetails);

    CompanyJoinRequestResponseDto approveJoin(CustomUserDetails userDetails, Long requestNo);

    CompanyJoinRequestResponseDto rejectJoin(CustomUserDetails userDetails, Long requestNo);

    void cancelJoin(CustomUserDetails userDetails, Long requestNo);

    // 구성원
    List<CompanyMemberResponseDto> getMembers(CustomUserDetails userDetails, Long companyNo);

    // 관리자 비밀번호 초기화 → 임시 비밀번호 반환
    String resetPassword(CustomUserDetails userDetails, Long targetUserNo);
}
