package com.springboot.bizconnect.domain.user.repository;

import com.springboot.bizconnect.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);
    // 여러 역할 이름으로 찾기
    List<User> findByRole_NameIn(List<String> roleNames);

    // 특정 회사의 특정 역할 찾기
    List<User> findByCompany_CompanyNoAndRole_Name(Long companyNo, String roleName);

    // 특정 회사의 모든 직원 찾기
    List<User> findByCompany_CompanyNo(Long companyNo);

    // 회사 관리 권한자 조회 (role_no IN)
    List<User> findByCompany_CompanyNoAndRole_RoleNoInAndIsDeletedFalse(Long companyNo, List<Long> roleNos);

    // 회사 구성원 목록 (탈퇴자 제외, 이름순)
    List<User> findByCompany_CompanyNoAndIsDeletedFalseOrderByNameAsc(Long companyNo);

    // 특정 회사의 특정 지점 직원 찾기
    List<User> findByCompany_CompanyNoAndCompany_Branch_BranchNo(Long companyNo, Long branchNo);

    // 이름 또는 이메일로 검색 (UserRepository에 추가)
    Page<User> findByNameContainingOrEmailContaining(String name, String email, Pageable pageable);

    // 퇴사자·탈퇴자를 제외한 전원의 근무 상태를 초기화 (updated_at은 유지: 프로필 수정일이 매일 바뀌지 않도록)
    @Modifying
    @Query(value = "update user set user_status_no = :resetTo, updated_at = updated_at "
            + "where user_status_no <> :resigned and is_deleted = 0", nativeQuery = true)
    int resetWorkStatus(@Param("resetTo") Long resetTo, @Param("resigned") Long resigned);
}
