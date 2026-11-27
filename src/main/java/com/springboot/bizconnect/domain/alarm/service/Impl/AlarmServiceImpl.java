package com.springboot.bizconnect.domain.alarm.service.Impl;

import com.springboot.bizconnect.domain.alarm.dto.create.CreateAlarmRequestDto;
import com.springboot.bizconnect.domain.alarm.dto.create.CreateAlarmResponseDto;
import com.springboot.bizconnect.domain.alarm.dto.list.AlarmListRequestDto;
import com.springboot.bizconnect.domain.alarm.dto.list.AlarmListResponseDto;
import com.springboot.bizconnect.domain.alarm.dto.read.ReadAlarmResponseDto;
import com.springboot.bizconnect.domain.alarm.repository.AlarmRepository;
import com.springboot.bizconnect.domain.alarm.repository.UserAlarmRepository;
import com.springboot.bizconnect.domain.alarm.service.AlarmService;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.Alarm;
import com.springboot.bizconnect.entity.User;
import com.springboot.bizconnect.entity.UserAlarm;
import com.springboot.bizconnect.enums.AlarmType;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import com.springboot.bizconnect.domain.realtime.RealtimeEvent;
import java.util.ArrayList;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AlarmServiceImpl implements AlarmService {

    private final UserRepository userRepository;
    private final AlarmRepository alarmRepository;
    private final UserAlarmRepository userAlarmRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public CreateAlarmResponseDto createAlarm(CustomUserDetails userDetails, CreateAlarmRequestDto requestDto) {
        User user = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("회원정보를 찾을 수 없습니다."));

        Alarm alarm = Alarm.builder()
                .senderUserNo(userDetails.getUser())
                .title(requestDto.getTitle())
                .content(requestDto.getContent())
                .createdAt(LocalDateTime.now())
                .build();

        alarmRepository.save(alarm);


        UserAlarm userAlarm = UserAlarm.builder()
                .no(new UserAlarm.userAlarmNo(user.getUserNo(), alarm.getAlarmNo()))
                .user(user)
                .alarm(alarm)
                .isRead(false)
                .isDeleted(false)
                .build();

        userAlarmRepository.save(userAlarm);


        return CreateAlarmResponseDto.builder()
                .message("전송되었습니다.")
                .build();
    }

    @Override
    @Transactional
    public void sendToUser(User sender, Long receiverNo, String title, String content,
                           AlarmType alarmType, Long referenceNo) {
        if(sender.getUserNo().equals(receiverNo)) return;

        Alarm alarm = alarmRepository.save(Alarm.builder()
                .senderUserNo(sender)
                .title(title)
                .content(content)
                .alarmType(alarmType)
                .referenceNo(referenceNo)
                .build());

        User receiver = userRepository.findById(receiverNo)
                .orElseThrow(() -> new RuntimeException("수신자를 찾을 수 없습니다."));

        userAlarmRepository.save(UserAlarm.builder()
                .no(new UserAlarm.userAlarmNo(receiver.getUserNo(), alarm.getAlarmNo()))
                .user(receiver)
                .alarm(alarm)
                .isRead(false)
                .isDeleted(false)
                .build());
        pushAlarm(List.of(receiver.getEmail()), alarm);
    }

    @Override
    @Transactional
    public void sendToOperationAdmins(User sender, String title, String content, AlarmType alarmType, Long referenceNo){
        Alarm alarm = alarmRepository.save(Alarm.builder()
                .senderUserNo(sender)
                .title(title)
                .alarmType(alarmType)
                .referenceNo(referenceNo)
                .content(content)
                .build());

        List<User> admins = userRepository.findByRole_NameIn(
                Arrays.asList("운영관리자", "개발관리자")
        );

        List<String> pushEmails = new ArrayList<>();
        for (User admin : admins) {
            if(admin.getUserNo().equals(sender.getUserNo())) continue;

            userAlarmRepository.save(UserAlarm.builder()
                    .no(new UserAlarm.userAlarmNo(admin.getUserNo(), alarm.getAlarmNo())) // 복합키 때문에 존재 필수
                    .user(admin)
                    .alarm(alarm)
                    .isRead(false)
                    .isDeleted(false)
                    .build());
            pushEmails.add(admin.getEmail());
        }
        pushAlarm(pushEmails, alarm);
    }

    @Override
    @Transactional
    public void sendToCompanyAdmins(User sender, Long companyNo, String title, String content,
                                    AlarmType alarmType, Long referenceNo) {
        Alarm alarm = alarmRepository.save(Alarm.builder()
                .senderUserNo(sender)
                .title(title)
                .content(content)
                .alarmType(alarmType)
                .referenceNo(referenceNo)
                .build());

        // 특정 회사의 관리 권한자들 (회사관리자·운영관리자·개발관리자, 탈퇴자 제외)
        List<User> admins = userRepository.findByCompany_CompanyNoAndRole_RoleNoInAndIsDeletedFalse(
                companyNo, List.of(2L, 3L, 4L)
        );

        List<String> pushEmails = new ArrayList<>();
        for (User admin : admins) {
            if(admin.getUserNo().equals(sender.getUserNo())) continue;
            userAlarmRepository.save(UserAlarm.builder()
                    .no(new UserAlarm.userAlarmNo(admin.getUserNo(), alarm.getAlarmNo()))
                    .user(admin)
                    .alarm(alarm)
                    .isRead(false)
                    .isDeleted(false)
                    .build());
            pushEmails.add(admin.getEmail());
        }
        pushAlarm(pushEmails, alarm);
    }

    @Override
    @Transactional
    public void sendToCompanyMembers(User sender, Long companyNo, String title, String content, AlarmType alarmType) {
        Alarm alarm = alarmRepository.save(Alarm.builder()
                .senderUserNo(sender)
                .title(title)
                .alarmType(alarmType)
                .content(content)
                .build());

        // 특정 회사의 모든 직원 찾기
        List<User> members = userRepository.findByCompany_CompanyNo(companyNo);

        List<String> pushEmails = new ArrayList<>();
        for (User member : members) {
            if(member.getUserNo().equals(sender.getUserNo())) continue;
            userAlarmRepository.save(UserAlarm.builder()
            		.no(new UserAlarm.userAlarmNo(member.getUserNo(), alarm.getAlarmNo()))
                    .user(member)
                    .alarm(alarm)
                    .isRead(false)
                    .isDeleted(false)
                    .build());
            pushEmails.add(member.getEmail());
        }
        pushAlarm(pushEmails, alarm);
    }

    @Override
    @Transactional
    public void sendToBranchMembers(User sender, Long companyNo, Long branchNo, String title, String content) {
        Alarm alarm = alarmRepository.save(Alarm.builder()
                .senderUserNo(sender)
                .title(title)
                .content(content)
                .build());

        // 특정 회사의 특정 지점 직원들 찾기
        List<User> members = userRepository.findByCompany_CompanyNoAndCompany_Branch_BranchNo(
                companyNo, branchNo
        );

        List<String> pushEmails = new ArrayList<>();
        for (User member : members) {
            if(member.getUserNo().equals(sender.getUserNo())) continue;
            userAlarmRepository.save(UserAlarm.builder()
                    .no(new UserAlarm.userAlarmNo(member.getUserNo(), alarm.getAlarmNo()))
                    .user(member)
                    .alarm(alarm)
                    .isRead(false)
                    .isDeleted(false)
                    .build());
            pushEmails.add(member.getEmail());
        }
        pushAlarm(pushEmails, alarm);
    }

    @Override
    @Transactional
    public void sendToUsers(User sender, List<Long> receiverNos, String title, String content) {
        Alarm alarm = alarmRepository.save(Alarm.builder()
                .senderUserNo(sender)
                .title(title)
                .content(content)
                .build());

        List<String> pushEmails = new ArrayList<>();
        for (Long receiverNo : receiverNos) {
            if(receiverNo.equals(sender.getUserNo())) continue;
            User receiver = userRepository.findById(receiverNo)
                    .orElseThrow(() -> new RuntimeException("수신자를 찾을 수 없습니다."));

            userAlarmRepository.save(UserAlarm.builder()
                    .no(new UserAlarm.userAlarmNo(receiver.getUserNo(), alarm.getAlarmNo()))
                    .user(receiver)
                    .alarm(alarm)
                    .isRead(false)
                    .isDeleted(false)
                    .build());
            pushEmails.add(receiver.getEmail());
        }
        pushAlarm(pushEmails, alarm);
    }

    @Override
    public List<AlarmListResponseDto> getAlarmList(CustomUserDetails userDetails, @ParameterObject AlarmListRequestDto requestDto) {
        PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());

        return userAlarmRepository.findByUser_UserNoAndIsDeletedFalseOrderByAlarm_AlarmNoDesc(
                        userDetails.getUser().getUserNo(),
                        pageRequest
                )
                .map(userAlarm -> {
                    Alarm alarm = userAlarm.getAlarm();
                    // 기존에는 내용을 10자로 잘라서 내려줬는데, 상세 조회 화면이 없어서
                    // "홍길동님이 친구 요..."처럼 알림 내용을 알 수 없었음 → 전체 내용 반환
                    return AlarmListResponseDto.builder()
                            .alarmNo(alarm.getAlarmNo())
                            .title(alarm.getTitle())
                            .content(alarm.getContent())
                            .alarmType(alarm.getAlarmType())
                            .referenceNo(alarm.getReferenceNo())
                            .isRead(userAlarm.getIsRead())
                            .createdAt(alarm.getCreatedAt())
                            .build();
                })
                .getContent();
    }

    @Override
    public long getUnreadCount(CustomUserDetails userDetails) {
        return userAlarmRepository.countByUser_UserNoAndIsDeletedFalseAndIsReadFalse(userDetails.getUser().getUserNo());
    }

    @Override
    public ReadAlarmResponseDto readAlarm(CustomUserDetails userDetails, Long alarmNo) {
        Long userNo = userDetails.getUser().getUserNo();

        // 1. UserAlarm 조회 (본인 것인지 자동 확인)
        UserAlarm userAlarm = userAlarmRepository
                .findByUser_UserNoAndAlarm_AlarmNo(userNo, alarmNo)
                .orElseThrow(() -> new RuntimeException("없는 알람입니다."));

        // 2. 읽음 처리
        userAlarm.setIsRead(true);
        userAlarmRepository.save(userAlarm);

        // 3. Alarm 정보 리턴
        Alarm alarm = userAlarm.getAlarm();

        return ReadAlarmResponseDto.builder()
                .alarmNo(alarm.getAlarmNo())
                .title(alarm.getTitle())
                .content(alarm.getContent())
                .build();
    }

    @Override
    public void deleteAlarm(CustomUserDetails userDetails, Long alarmNo) {
        Long userNo = userDetails.getUser().getUserNo();

        UserAlarm userAlarm = userAlarmRepository
                .findByUser_UserNoAndAlarm_AlarmNo(userNo, alarmNo)
                .orElseThrow(() -> new RuntimeException("없는 알람입니다."));

        userAlarm.setIsDeleted(true);
        userAlarmRepository.save(userAlarm);
    }

    // 알림을 받은 사용자들에게 실시간 푸시 (커밋 후 전송). 프론트는 /user/queue/alarms 구독
    private void pushAlarm(List<String> receiverEmails, Alarm alarm) {
        if (receiverEmails.isEmpty()) return;
        eventPublisher.publishEvent(new RealtimeEvent(receiverEmails, RealtimeEvent.ALARMS, Map.of(
                "alarmNo", alarm.getAlarmNo(),
                "title", alarm.getTitle(),
                "alarmType", alarm.getAlarmType() == null ? "GENERAL" : alarm.getAlarmType().name()
        )));
    }
}
