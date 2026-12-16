package com.springboot.bizconnect.domain.schedule.service;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.schedule.dto.ScheduleRequestDto;
import com.springboot.bizconnect.domain.schedule.dto.ScheduleResponseDto;

import java.time.LocalDateTime;
import java.util.List;

public interface ScheduleService {
    List<ScheduleResponseDto> getList(CustomUserDetails userDetails, LocalDateTime from, LocalDateTime to, Long userNo);

    ScheduleResponseDto getDetail(CustomUserDetails userDetails, Long scheduleNo);

    ScheduleResponseDto create(CustomUserDetails userDetails, ScheduleRequestDto requestDto);

    ScheduleResponseDto update(CustomUserDetails userDetails, Long scheduleNo, ScheduleRequestDto requestDto);

    void delete(CustomUserDetails userDetails, Long scheduleNo);
}
