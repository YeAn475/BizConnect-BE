package com.springboot.bizconnect.domain.schedule.service.impl;

import com.springboot.bizconnect.common.RoleUtils;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.schedule.dto.ScheduleRequestDto;
import com.springboot.bizconnect.domain.schedule.dto.ScheduleResponseDto;
import com.springboot.bizconnect.domain.schedule.repository.ScheduleRepository;
import com.springboot.bizconnect.domain.schedule.service.ScheduleService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.Schedule;
import com.springboot.bizconnect.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/*
 * 일정: 하이웍스형 회사 공유 캘린더
 * - 각자 본인 일정을 등록하고, 같은 회사 사람들의 일정을 함께 조회
 * - 수정은 작성자만, 삭제는 작성자 또는 같은 회사 회사관리자(2)
 * - 근무 상태(근태)는 일정이 아니라 user.user_status 로 관리 (UserController 참고)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleServiceImpl implements ScheduleService {

    // 한 번에 너무 넓은 기간을 조회하지 않도록 (캘린더 한 화면 = 최대 6주)
    private static final Duration MAX_RANGE = Duration.ofDays(62);

    private final ScheduleRepository scheduleRepository;
    private final UserRepository userRepository;

    @Override
    public List<ScheduleResponseDto> getList(CustomUserDetails userDetails, LocalDateTime from, LocalDateTime to, Long userNo) {
        if (!from.isBefore(to)) throw new RuntimeException("조회 시작일이 종료일보다 빨라야 합니다.");
        if (Duration.between(from, to).compareTo(MAX_RANGE) > 0) throw new RuntimeException("한 번에 최대 62일까지 조회할 수 있습니다.");

        User me = findUser(userDetails);
        Long companyNo = me.getCompany().getCompanyNo();
        return scheduleRepository.findInRange(companyNo, from, to, userNo).stream()
                .map(s -> ScheduleResponseDto.of(s, me.getUserNo()))
                .toList();
    }

    @Override
    public ScheduleResponseDto getDetail(CustomUserDetails userDetails, Long scheduleNo) {
        User me = findUser(userDetails);
        Schedule schedule = findSameCompanySchedule(me, scheduleNo);
        return ScheduleResponseDto.of(schedule, me.getUserNo());
    }

    @Override
    @Transactional
    public ScheduleResponseDto create(CustomUserDetails userDetails, ScheduleRequestDto requestDto) {
        validatePeriod(requestDto);
        User me = findUser(userDetails);

        Schedule schedule = scheduleRepository.save(Schedule.builder()
                .company(me.getCompany())
                .user(me)
                .title(requestDto.getTitle().trim())
                .content(requestDto.getContent() == null ? "" : requestDto.getContent())
                .startedAt(requestDto.getStartedAt())
                .endedAt(requestDto.getEndedAt())
                .build());
        return ScheduleResponseDto.of(schedule, me.getUserNo());
    }

    @Override
    @Transactional
    public ScheduleResponseDto update(CustomUserDetails userDetails, Long scheduleNo, ScheduleRequestDto requestDto) {
        validatePeriod(requestDto);
        User me = findUser(userDetails);
        Schedule schedule = findSameCompanySchedule(me, scheduleNo);

        if (!schedule.getUser().getUserNo().equals(me.getUserNo())) {
            throw new RuntimeException("본인이 등록한 일정만 수정할 수 있습니다.");
        }

        schedule.setTitle(requestDto.getTitle().trim());
        schedule.setContent(requestDto.getContent() == null ? "" : requestDto.getContent());
        schedule.setStartedAt(requestDto.getStartedAt());
        schedule.setEndedAt(requestDto.getEndedAt());
        scheduleRepository.flush();
        return ScheduleResponseDto.of(schedule, me.getUserNo());
    }

    @Override
    @Transactional
    public void delete(CustomUserDetails userDetails, Long scheduleNo) {
        User me = findUser(userDetails);
        Schedule schedule = findSameCompanySchedule(me, scheduleNo);

        boolean isAuthor = schedule.getUser().getUserNo().equals(me.getUserNo());
        if (!isAuthor && !RoleUtils.hasRole(me, RoleUtils.COMPANY_ADMIN)) {
            throw new RuntimeException("본인 일정 또는 회사관리자만 삭제할 수 있습니다.");
        }
        schedule.setIsDeleted(true);
    }

    private void validatePeriod(ScheduleRequestDto requestDto) {
        if (!requestDto.getStartedAt().isBefore(requestDto.getEndedAt())) {
            throw new RuntimeException("종료 일시는 시작 일시보다 늦어야 합니다.");
        }
    }

    private Schedule findSameCompanySchedule(User me, Long scheduleNo) {
        Schedule schedule = scheduleRepository.findByScheduleNoAndIsDeletedFalse(scheduleNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 일정입니다."));
        if (!schedule.getCompany().getCompanyNo().equals(me.getCompany().getCompanyNo())) {
            throw new RuntimeException("다른 회사의 일정은 볼 수 없습니다.");
        }
        return schedule;
    }

    private User findUser(CustomUserDetails userDetails) {
        return userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));
    }
}
