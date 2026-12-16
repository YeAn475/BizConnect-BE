package com.springboot.bizconnect.domain.company.repository;

import com.springboot.bizconnect.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AccountRepository extends JpaRepository<Account, Account.AccountNo> {

    @Query("select a from Account a join fetch a.corporateAccount ca "
            + "where a.company.companyNo = :companyNo order by ca.corporateAccountNo asc")
    List<Account> findAllByCompanyNo(@Param("companyNo") Long companyNo);
}
