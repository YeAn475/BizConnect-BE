package com.springboot.bizconnect.domain.product.dto.create;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CreateProductResponseDto {
    private String message;
    private Long productNo;
    private String imageUrl;
}
