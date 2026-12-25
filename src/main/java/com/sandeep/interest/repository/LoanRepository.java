package com.sandeep.interest.repository;

import com.sandeep.interest.entity.Loan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    List<Loan> findByPersonId(Long personId);
}