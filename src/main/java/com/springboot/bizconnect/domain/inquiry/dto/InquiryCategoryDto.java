package com.springboot.bizconnect.domain.inquiry.dto;

import com.springboot.bizconnect.entity.inquiry_category;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class InquiryCategoryDto {
    private Long categoryNo;
    private String name;

    public static InquiryCategoryDto from(inquiry_category category) {
        return InquiryCategoryDto.builder()
                .categoryNo(category.getInquiryCategoryNo())
                .name(category.getName())
                .build();
    }
}
