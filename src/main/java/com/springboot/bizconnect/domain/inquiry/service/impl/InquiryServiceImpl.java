package com.springboot.bizconnect.domain.inquiry.service.impl;

import com.springboot.bizconnect.common.CompanyUtils;
import com.springboot.bizconnect.common.RoleUtils;
import com.springboot.bizconnect.domain.alarm.service.AlarmService;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryCategoryDto;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryCreateRequestDto;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryResponseDto;
import com.springboot.bizconnect.domain.inquiry.repository.InquiryAttachmentRepository;
import com.springboot.bizconnect.domain.inquiry.repository.InquiryCategoryRepository;
import com.springboot.bizconnect.domain.inquiry.repository.InquiryRepository;
import com.springboot.bizconnect.domain.inquiry.service.InquiryService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.Inquiry;
import com.springboot.bizconnect.entity.User;
import com.springboot.bizconnect.entity.inquiry_category;
import com.springboot.bizconnect.enums.AlarmType;
import com.springboot.bizconnect.enums.inquiryStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/*
 * 문의 (사용자 → 플랫폼 운영자)
 * - 일반 사용자: 우리 회사 문의 조회, 본인 문의 등록/종료/삭제(답변 전)
 * - 운영·개발관리자(3·4): 전체 문의 조회, 답변
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InquiryServiceImpl implements InquiryService {

    private final InquiryRepository inquiryRepository;
    private final InquiryCategoryRepository categoryRepository;
    private final InquiryAttachmentRepository attachmentRepository;
    private final UserRepository userRepository;
    private final AlarmService alarmService;

    @Override
    public List<InquiryCategoryDto> getCategories() {
        return categoryRepository.findAll().stream().map(InquiryCategoryDto::from).toList();
    }

    @Override
    public List<InquiryResponseDto> getList(CustomUserDetails userDetails, String status, int page, int size) {
        User me = findUser(userDetails);
        // 관리자: 전체 / 회사 소속: 우리 회사 문의 / 회사 소속 아님: 내가 쓴 문의만 (소속 없는 사람끼리 섞이지 않게)
        boolean admin = RoleUtils.isPlatformAdmin(me);
        boolean unaffiliated = CompanyUtils.isUnaffiliated(me);
        Long companyNo = admin || unaffiliated ? null : CompanyUtils.companyNoOf(me);
        Long userNo = !admin && unaffiliated ? me.getUserNo() : null;
        inquiryStatus statusFilter = parseStatus(status);

        return inquiryRepository.search(companyNo, userNo, statusFilter, PageRequest.of(page, size))
                .map(i -> InquiryResponseDto.of(i, me.getUserNo()))
                .getContent();
    }

    @Override
    public InquiryResponseDto getDetail(CustomUserDetails userDetails, Long inquiryNo) {
        User me = findUser(userDetails);
        return InquiryResponseDto.of(findVisibleInquiry(me, inquiryNo), me.getUserNo());
    }

    @Override
    @Transactional
    public InquiryResponseDto create(CustomUserDetails userDetails, InquiryCreateRequestDto requestDto) {
        User me = findUser(userDetails);
        inquiry_category category = categoryRepository.findById(requestDto.getCategoryNo())
                .orElseThrow(() -> new RuntimeException("존재하지 않는 문의 유형입니다."));

        Inquiry inquiry = inquiryRepository.save(Inquiry.builder()
                .company(me.getCompany())
                .user(me)
                .inquiryCategory(category)
                .title(requestDto.getTitle().trim())
                .content(requestDto.getContent())
                .status(inquiryStatus.PENDING)
                .build());

        alarmService.sendToOperationAdmins(
                me,
                "새 문의 등록",
                "[" + category.getName() + "] " + me.getName() + "님이 문의를 등록했습니다: " + inquiry.getTitle(),
                AlarmType.INQUIRY_CREATED,
                inquiry.getInquiryNo()
        );
        return InquiryResponseDto.of(inquiry, me.getUserNo());
    }

    @Override
    @Transactional
    public InquiryResponseDto answer(CustomUserDetails userDetails, Long inquiryNo, String answer) {
        User me = findUser(userDetails);
        RoleUtils.requireRole(me, "문의 답변은 운영관리자만 할 수 있습니다.", RoleUtils.OPERATION_ADMIN, RoleUtils.DEV_ADMIN);

        Inquiry inquiry = findInquiry(inquiryNo);
        if (inquiry.getStatus() == inquiryStatus.CLOSED) {
            throw new RuntimeException("종료된 문의에는 답변할 수 없습니다.");
        }

        // 이미 답변이 있으면 수정으로 처리
        inquiry.setAnswer(answer);
        inquiry.setAnsweredBy(me);
        inquiry.setAnsweredAt(LocalDateTime.now());
        inquiry.setStatus(inquiryStatus.ANSWERED);
        inquiryRepository.flush();

        alarmService.sendToUser(
                me,
                inquiry.getUser().getUserNo(),
                "문의 답변 등록",
                "'" + inquiry.getTitle() + "' 문의에 답변이 등록되었습니다.",
                AlarmType.INQUIRY_ANSWERED,
                inquiry.getInquiryNo()
        );
        return InquiryResponseDto.of(inquiry, me.getUserNo());
    }

    @Override
    @Transactional
    public InquiryResponseDto close(CustomUserDetails userDetails, Long inquiryNo) {
        User me = findUser(userDetails);
        Inquiry inquiry = findVisibleInquiry(me, inquiryNo);

        boolean isAuthor = inquiry.getUser().getUserNo().equals(me.getUserNo());
        if (!isAuthor && !RoleUtils.isPlatformAdmin(me)) {
            throw new RuntimeException("작성자 또는 운영관리자만 문의를 종료할 수 있습니다.");
        }
        if (inquiry.getStatus() == inquiryStatus.CLOSED) {
            throw new RuntimeException("이미 종료된 문의입니다.");
        }
        inquiry.setStatus(inquiryStatus.CLOSED);
        inquiryRepository.flush();
        return InquiryResponseDto.of(inquiry, me.getUserNo());
    }

    @Override
    @Transactional
    public void delete(CustomUserDetails userDetails, Long inquiryNo) {
        User me = findUser(userDetails);
        Inquiry inquiry = findInquiry(inquiryNo);

        if (!inquiry.getUser().getUserNo().equals(me.getUserNo())) {
            throw new RuntimeException("본인 문의만 삭제할 수 있습니다.");
        }
        // 답변이 달린 문의는 기록 보존을 위해 삭제 대신 종료만 허용
        if (inquiry.getStatus() != inquiryStatus.PENDING) {
            throw new RuntimeException("답변 대기 중인 문의만 삭제할 수 있습니다. (답변 후에는 종료만 가능)");
        }
        attachmentRepository.deleteByInquiry(inquiry);
        inquiryRepository.delete(inquiry);
    }

    private inquiryStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return inquiryStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("유효하지 않은 상태값입니다. (PENDING, ANSWERED, CLOSED)");
        }
    }

    private Inquiry findInquiry(Long inquiryNo) {
        return inquiryRepository.findById(inquiryNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 문의입니다."));
    }

    // 운영관리자는 전체, 작성자 본인, 그 외에는 같은 회사 문의만
    private Inquiry findVisibleInquiry(User me, Long inquiryNo) {
        Inquiry inquiry = findInquiry(inquiryNo);
        boolean author = inquiry.getUser().getUserNo().equals(me.getUserNo());
        Long myCompanyNo = CompanyUtils.companyNoOf(me);
        boolean sameCompany = myCompanyNo != null && inquiry.getCompany() != null
                && myCompanyNo.equals(inquiry.getCompany().getCompanyNo());
        if (!RoleUtils.isPlatformAdmin(me) && !author && !sameCompany) {
            throw new RuntimeException("조회 권한이 없는 문의입니다.");
        }
        return inquiry;
    }

    private User findUser(CustomUserDetails userDetails) {
        return userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));
    }
}
