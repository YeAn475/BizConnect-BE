package com.springboot.bizconnect.domain.connection.service.impl;

import com.springboot.bizconnect.common.RoleUtils;
import com.springboot.bizconnect.domain.alarm.service.AlarmService;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.company.repository.CompanyRepository;
import com.springboot.bizconnect.domain.connection.dto.ConnectionResponseDto;
import com.springboot.bizconnect.domain.connection.repository.CompanyConnectionRepository;
import com.springboot.bizconnect.domain.connection.service.ConnectionService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.Company;
import com.springboot.bizconnect.entity.CompanyConnection;
import com.springboot.bizconnect.entity.User;
import com.springboot.bizconnect.enums.AlarmType;
import com.springboot.bizconnect.enums.ApprovalStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/*
 * 거래처 연결: 구매사가 공급사에 거래 요청 → 공급사가 수락하면 거래처 관계 성립
 * - 요청·수락·거절 모두 회사 관리 권한자(회사관리자·운영관리자·개발관리자)
 * - 공급사는 APPROVED 관계인 구매사에만 상품을 배정할 수 있음 (AdminCartServiceImpl)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConnectionServiceImpl implements ConnectionService {

    private final CompanyConnectionRepository connectionRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final AlarmService alarmService;

    @Override
    @Transactional
    public ConnectionResponseDto request(CustomUserDetails userDetails, Long supplierCompanyNo) {
        User me = findManager(userDetails);
        Company buyer = me.getCompany();
        if (buyer.getCompanyNo().equals(supplierCompanyNo)) {
            throw new RuntimeException("우리 회사에는 거래를 요청할 수 없습니다.");
        }
        Company supplier = companyRepository.findById(supplierCompanyNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 회사입니다."));
        if (Boolean.TRUE.equals(supplier.getIsDeleted())) {
            throw new RuntimeException("거래를 요청할 수 없는 회사입니다.");
        }

        CompanyConnection connection = connectionRepository
                .findByBuyerCompany_CompanyNoAndSupplierCompany_CompanyNo(buyer.getCompanyNo(), supplierCompanyNo)
                .orElse(null);

        if (connection != null) {
            if (connection.getStatus() == ApprovalStatus.APPROVED) throw new RuntimeException("이미 거래 중인 공급사입니다.");
            if (connection.getStatus() == ApprovalStatus.PENDING) throw new RuntimeException("이미 거래를 요청했습니다. 공급사의 수락을 기다려주세요.");
            // 거절된 요청은 다시 요청 가능 (같은 행 재사용)
            connection.setStatus(ApprovalStatus.PENDING);
            connection.setRequestedBy(me);
        } else {
            connection = connectionRepository.save(CompanyConnection.builder()
                    .buyerCompany(buyer)
                    .supplierCompany(supplier)
                    .requestedBy(me)
                    .status(ApprovalStatus.PENDING)
                    .build());
        }

        alarmService.sendToCompanyAdmins(
                me,
                supplierCompanyNo,
                "거래처 연결 요청",
                buyer.getName() + "에서 거래를 요청했습니다. 거래처 관리에서 수락하면 상품을 배정할 수 있습니다.",
                AlarmType.COMPANY_CONNECT_REQUEST,
                connection.getCompanyConnectionNo()
        );
        return ConnectionResponseDto.from(connection);
    }

    @Override
    public List<ConnectionResponseDto> getReceived(CustomUserDetails userDetails) {
        User me = findUser(userDetails);
        return connectionRepository.findBySupplierCompany_CompanyNoOrderByCompanyConnectionNoDesc(me.getCompany().getCompanyNo())
                .stream().map(ConnectionResponseDto::from).toList();
    }

    @Override
    public List<ConnectionResponseDto> getSent(CustomUserDetails userDetails) {
        User me = findUser(userDetails);
        return connectionRepository.findByBuyerCompany_CompanyNoOrderByCompanyConnectionNoDesc(me.getCompany().getCompanyNo())
                .stream().map(ConnectionResponseDto::from).toList();
    }

    @Override
    @Transactional
    public ConnectionResponseDto approve(CustomUserDetails userDetails, Long connectionNo) {
        return respond(userDetails, connectionNo, ApprovalStatus.APPROVED);
    }

    @Override
    @Transactional
    public ConnectionResponseDto reject(CustomUserDetails userDetails, Long connectionNo) {
        return respond(userDetails, connectionNo, ApprovalStatus.REJECTED);
    }

    private ConnectionResponseDto respond(CustomUserDetails userDetails, Long connectionNo, ApprovalStatus result) {
        User me = findManager(userDetails);
        CompanyConnection connection = findConnection(connectionNo);

        if (!connection.getSupplierCompany().getCompanyNo().equals(me.getCompany().getCompanyNo())) {
            throw new RuntimeException("우리 회사로 온 거래 요청만 처리할 수 있습니다.");
        }
        if (connection.getStatus() != ApprovalStatus.PENDING) {
            throw new RuntimeException("이미 처리된 요청입니다.");
        }
        connection.setStatus(result);

        boolean approved = result == ApprovalStatus.APPROVED;
        alarmService.sendToCompanyAdmins(
                me,
                connection.getBuyerCompany().getCompanyNo(),
                approved ? "거래처 연결 수락" : "거래처 연결 거절",
                connection.getSupplierCompany().getName() + "에서 거래 요청을 " + (approved ? "수락했습니다." : "거절했습니다."),
                AlarmType.GENERAL,
                connection.getCompanyConnectionNo()
        );
        return ConnectionResponseDto.from(connection);
    }

    @Override
    @Transactional
    public void cancel(CustomUserDetails userDetails, Long connectionNo) {
        User me = findManager(userDetails);
        CompanyConnection connection = findConnection(connectionNo);
        if (!connection.getBuyerCompany().getCompanyNo().equals(me.getCompany().getCompanyNo())) {
            throw new RuntimeException("우리 회사가 보낸 요청만 취소할 수 있습니다.");
        }
        if (connection.getStatus() != ApprovalStatus.PENDING) {
            throw new RuntimeException("대기 중인 요청만 취소할 수 있습니다.");
        }
        connectionRepository.delete(connection);
    }

    @Override
    public void requireApproved(Long buyerCompanyNo, Long supplierCompanyNo) {
        if (!connectionRepository.existsByBuyerCompany_CompanyNoAndSupplierCompany_CompanyNoAndStatus(
                buyerCompanyNo, supplierCompanyNo, ApprovalStatus.APPROVED)) {
            throw new RuntimeException("거래처로 연결된 구매사에만 상품을 배정할 수 있습니다. (구매사의 거래 요청을 먼저 수락하세요)");
        }
    }

    private CompanyConnection findConnection(Long connectionNo) {
        return connectionRepository.findById(connectionNo)
                .orElseThrow(() -> new RuntimeException("존재하지 않는 거래 요청입니다."));
    }

    // 회사 관리 권한자만 거래 요청·수락·거절·취소 가능
    private User findManager(CustomUserDetails userDetails) {
        User me = findUser(userDetails);
        RoleUtils.requireRole(me, "거래처 관리 권한이 없습니다. (회사관리자 이상)",
                RoleUtils.COMPANY_ADMIN, RoleUtils.OPERATION_ADMIN, RoleUtils.DEV_ADMIN);
        return me;
    }

    private User findUser(CustomUserDetails userDetails) {
        return userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));
    }
}
