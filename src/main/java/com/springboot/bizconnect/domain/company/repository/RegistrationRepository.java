package com.springboot.bizconnect.domain.company.repository;

import com.springboot.bizconnect.entity.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RegistrationRepository extends JpaRepository<Registration, Registration.registrationNo> {

    @Query("select r from Registration r join fetch r.businessRegistration br "
            + "where r.company.companyNo = :companyNo order by br.businessRegistrationNo asc")
    List<Registration> findAllByCompanyNo(@Param("companyNo") Long companyNo);
}
