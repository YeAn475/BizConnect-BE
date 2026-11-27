package com.springboot.bizconnect.domain.connection.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ConnectionRequestDto {
    @NotNull(message = "거래를 요청할 공급사를 선택해주세요.")
    private Long supplierCompanyNo;
}
