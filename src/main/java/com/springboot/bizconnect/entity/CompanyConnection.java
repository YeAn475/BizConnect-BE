package com.springboot.bizconnect.entity;

import com.springboot.bizconnect.enums.ApprovalStatus;
import jakarta.persistence.*;
import lombok.*;

/**
 * 거래처 연결 (구매사 → 공급사 거래 요청, 공급사가 수락하면 APPROVED)
 * APPROVED 관계가 있어야 공급사가 구매사에 상품을 배정할 수 있음.
 * (buyer_company_no, supplier_company_no) 쌍은 유일 → 거절 후 재요청 시 같은 행을 PENDING으로 되돌림
 */
@Entity
@Table(name = "company_connection")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyConnection extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "company_connection_no", nullable = false)
    private Long companyConnectionNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buyer_company_no", nullable = false)
    private Company buyerCompany;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_company_no", nullable = false)
    private Company supplierCompany;

    // 요청한 사용자 (기존 배정 데이터로 생성된 연결은 null)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by")
    private User requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ApprovalStatus status;
}
