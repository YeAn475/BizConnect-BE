package com.springboot.bizconnect.domain.product.dto.update;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 상품 수정 (등록과 같이 단위/카테고리/제조사/상태는 이름으로 받음)
@Getter
@NoArgsConstructor
public class UpdateProductRequestDto {
    @NotBlank(message = "상품명을 입력해주세요.")
    @Size(max = 50, message = "상품명은 50자 이하로 입력해주세요.")
    private String name;

    @NotBlank(message = "단위를 입력해주세요.")
    private String unit;

    @NotBlank(message = "카테고리를 입력해주세요.")
    private String category;

    @NotBlank(message = "제조사를 입력해주세요.")
    private String manufacturer;

    @NotBlank(message = "상품 상태를 입력해주세요.")
    private String productStatus;

    private String content;

    @NotNull(message = "가격을 입력해주세요.")
    @PositiveOrZero(message = "가격은 0 이상이어야 합니다.")
    private Double price;
}
