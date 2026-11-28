package com.springboot.bizconnect.domain.company.service.impl;

import com.springboot.bizconnect.common.CompanyUtils;
import com.springboot.bizconnect.common.RoleUtils;
import com.springboot.bizconnect.domain.alarm.service.AlarmService;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.auth.RefreshTokenService;
import com.springboot.bizconnect.domain.company.dto.join.CompanyJoinRequestResponseDto;
import com.springboot.bizconnect.domain.company.dto.member.CompanyMemberResponseDto;
import com.springboot.bizconnect.domain.company.repository.CompanyJoinRequestRepository;
import com.springboot.bizconnect.domain.company.repository.CompanyRepository;
import com.springboot.bizconnect.domain.company.service.CompanyMemberService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.Company;
import com.springboot.bizconnect.entity.CompanyJoinRequest;
import com.springboot.bizconnect.entity.User;
import com.springboot.bizconnect.enums.AlarmType;
import com.springboot.bizconnect.enums.ApprovalStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

/*
 * 회사 구성원 관리
 * - 회사 가입 요청: 사용자 → 회사 관리 권한자(2·3·4) 승인 시 소속 회사 변경
 * - 구성원 목록: 같은 회사 사람 누구나 조회 (운영·개발관리자는 다른 회사도 조회 가능)
 * - 비밀번호 초기화: 회사관리자(같은 회사) 또는 운영·개발관리자가 임시 비밀번호 발급
 *   (회원가입에 이메일 인증이 없어 메일 기반 재설정 대신 관리자 초기화 방식)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CompanyMemberServiceImpl implements CompanyMemberService {

    private static final String TEMP_PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int TEMP_PASSWORD_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CompanyJoinRequestRepository joinRequestRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final AlarmService alarmService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    // ==================== 회사 가입 요청 ====================

    @Override
    @Transactional
    public CompanyJoinRequestResponseDto requestJoin(CustomUserDetails userDetails, Long companyNo) {
        User me = findUser(userDetails);
        Company company = companyRepository.findById(companyNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 회사입니다."));

        if (Boolean.TRUE.equals(company.getIsDeleted())) {
            throw new RuntimeException("가입할 수 없는 회사입니다.");
        }
        if (companyNo.equals(CompanyUtils.companyNoOf(me))) {
            throw new RuntimeException("이미 소속된 회사입니다.");
        }
        if (joinRequestRepository.existsByUser_UserNoAndCompany_CompanyNoAndStatus(me.getUserNo(), companyNo, ApprovalStatus.PENDING)) {
            throw new RuntimeException("이미 가입 요청을 보냈습니다. 승인을 기다려주세요.");
        }

        CompanyJoinRequest request = joinRequestRepository.save(CompanyJoinRequest.builder()
                .user(me)
                .company(company)
                .status(ApprovalStatus.PENDING)
                .build());

        alarmService.sendToCompanyAdmins(
                me,
                companyNo,
                "회사 가입 요청",
                me.getName() + "(" + me.getEmail() + ")님이 " + company.getName() + " 가입을 요청했습니다.",
                AlarmType.COMPANY_JOIN_REQUEST,
                request.getCompanyJoinRequestNo()
        );
        return CompanyJoinRequestResponseDto.from(request);
    }

    @Override
    public List<CompanyJoinRequestResponseDto> getPendingJoinRequests(CustomUserDetails userDetails) {
        User me = findUser(userDetails);
        requireCompanyManager(me);
        return joinRequestRepository
                .findByCompany_CompanyNoAndStatusOrderByCompanyJoinRequestNoDesc(me.getCompany().getCompanyNo(), ApprovalStatus.PENDING)
                .stream().map(CompanyJoinRequestResponseDto::from).toList();
    }

    @Override
    public List<CompanyJoinRequestResponseDto> getMyJoinRequests(CustomUserDetails userDetails) {
        return joinRequestRepository.findByUser_UserNoOrderByCompanyJoinRequestNoDesc(userDetails.getUser().getUserNo())
                .stream().map(CompanyJoinRequestResponseDto::from).toList();
    }

    @Override
    @Transactional
    public CompanyJoinRequestResponseDto approveJoin(CustomUserDetails userDetails, Long requestNo) {
        User me = findUser(userDetails);
        CompanyJoinRequest request = findPendingRequestForManager(me, requestNo);

        User requester = request.getUser();
        requester.setCompany(request.getCompany());
        request.setStatus(ApprovalStatus.APPROVED);

        // 같은 사용자의 다른 회사 대기 요청은 자동 거절 (한 회사에만 소속)
        joinRequestRepository.findByUser_UserNoAndStatus(requester.getUserNo(), ApprovalStatus.PENDING).stream()
                .filter(r -> !r.getCompanyJoinRequestNo().equals(requestNo))
                .forEach(r -> r.setStatus(ApprovalStatus.REJECTED));

        alarmService.sendToUser(
                me,
                requester.getUserNo(),
                "회사 가입 승인",
                request.getCompany().getName() + " 가입이 승인되었습니다.",
                AlarmType.GENERAL,
                null
        );
        return CompanyJoinRequestResponseDto.from(request);
    }

    @Override
    @Transactional
    public CompanyJoinRequestResponseDto rejectJoin(CustomUserDetails userDetails, Long requestNo) {
        User me = findUser(userDetails);
        CompanyJoinRequest request = findPendingRequestForManager(me, requestNo);
        request.setStatus(ApprovalStatus.REJECTED);

        alarmService.sendToUser(
                me,
                request.getUser().getUserNo(),
                "회사 가입 거절",
                request.getCompany().getName() + " 가입 요청이 거절되었습니다.",
                AlarmType.GENERAL,
                null
        );
        return CompanyJoinRequestResponseDto.from(request);
    }

    @Override
    @Transactional
    public void cancelJoin(CustomUserDetails userDetails, Long requestNo) {
        CompanyJoinRequest request = joinRequestRepository.findById(requestNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 가입 요청입니다."));
        if (!request.getUser().getUserNo().equals(userDetails.getUser().getUserNo())) {
            throw new RuntimeException("본인 요청만 취소할 수 있습니다.");
        }
        if (request.getStatus() != ApprovalStatus.PENDING) {
            throw new RuntimeException("이미 처리된 요청입니다.");
        }
        joinRequestRepository.delete(request);
    }

    // ==================== 구성원 / 비밀번호 초기화 ====================

    @Override
    public List<CompanyMemberResponseDto> getMembers(CustomUserDetails userDetails, Long companyNo) {
        User me = findUser(userDetails);
        Long targetCompanyNo = me.getCompany().getCompanyNo();
        if (companyNo != null && !companyNo.equals(targetCompanyNo)) {
            if (!RoleUtils.isPlatformAdmin(me)) throw new RuntimeException("다른 회사 구성원은 조회할 수 없습니다.");
            targetCompanyNo = companyNo;
        }
        return userRepository.findByCompany_CompanyNoAndIsDeletedFalseOrderByNameAsc(targetCompanyNo).stream()
                .map(CompanyMemberResponseDto::from)
                .toList();
    }

    @Override
    @Transactional
    public String resetPassword(CustomUserDetails userDetails, Long targetUserNo) {
        User me = findUser(userDetails);
        User target = userRepository.findById(targetUserNo)
                .orElseThrow(() -> new RuntimeException("사용자를 찾을 수 없습니다."));

        if (me.getUserNo().equals(target.getUserNo())) {
            throw new RuntimeException("본인 비밀번호는 프로필에서 변경해주세요.");
        }
        if (Boolean.TRUE.equals(target.getIsDeleted())) {
            throw new RuntimeException("탈퇴한 사용자입니다.");
        }
        boolean sameCompanyAdmin = RoleUtils.hasRole(me, RoleUtils.COMPANY_ADMIN)
                && CompanyUtils.companyNoOf(me) != null
                && CompanyUtils.companyNoOf(me).equals(CompanyUtils.companyNoOf(target));
        if (!sameCompanyAdmin && !RoleUtils.isPlatformAdmin(me)) {
            throw new RuntimeException("비밀번호 초기화 권한이 없습니다. (회사관리자: 같은 회사 구성원만)");
        }
        // 회사관리자는 플랫폼 관리자(3·4)의 비밀번호를 초기화할 수 없음
        if (!RoleUtils.isPlatformAdmin(me) && RoleUtils.isPlatformAdmin(target)) {
            throw new RuntimeException("운영·개발관리자의 비밀번호는 초기화할 수 없습니다.");
        }

        String tempPassword = generateTempPassword();
        target.setPassword(passwordEncoder.encode(tempPassword));
        // 기존 로그인 세션 무효화 (refresh 토큰 삭제 → access 만료 후 재로그인 필요)
        refreshTokenService.deleteRefreshToken(target.getEmail());

        alarmService.sendToUser(
                me,
                target.getUserNo(),
                "비밀번호 초기화",
                me.getName() + "님이 비밀번호를 초기화했습니다. 임시 비밀번호로 로그인한 뒤 비밀번호를 변경해주세요.",
                AlarmType.GENERAL,
                null
        );
        return tempPassword;
    }

    // ==================== 공통 ====================

    // 회사 관리 권한: 회사관리자·운영관리자·개발관리자 (자기 회사 기준)
    private void requireCompanyManager(User me) {
        RoleUtils.requireRole(me, "회사 관리 권한이 없습니다.",
                RoleUtils.COMPANY_ADMIN, RoleUtils.OPERATION_ADMIN, RoleUtils.DEV_ADMIN);
    }

    private CompanyJoinRequest findPendingRequestForManager(User me, Long requestNo) {
        requireCompanyManager(me);
        CompanyJoinRequest request = joinRequestRepository.findById(requestNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 가입 요청입니다."));
        if (!request.getCompany().getCompanyNo().equals(CompanyUtils.companyNoOf(me))) {
            throw new RuntimeException("우리 회사로 온 가입 요청만 처리할 수 있습니다.");
        }
        if (request.getStatus() != ApprovalStatus.PENDING) {
            throw new RuntimeException("이미 처리된 요청입니다.");
        }
        return request;
    }

    // 임시 비밀번호도 비밀번호 정책('중간' 이상)을 통과할 때까지 다시 만든다
    private String generateTempPassword() {
        while (true) {
            StringBuilder sb = new StringBuilder(TEMP_PASSWORD_LENGTH);
            for (int i = 0; i < TEMP_PASSWORD_LENGTH; i++) {
                sb.append(TEMP_PASSWORD_CHARS.charAt(RANDOM.nextInt(TEMP_PASSWORD_CHARS.length())));
            }
            String candidate = sb.toString();
            if (com.springboot.bizconnect.common.PasswordPolicy.evaluate(candidate, null).acceptable()) return candidate;
        }
    }

    private User findUser(CustomUserDetails userDetails) {
        return userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));
    }
}
