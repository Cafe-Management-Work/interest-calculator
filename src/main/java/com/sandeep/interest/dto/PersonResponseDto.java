package com.sandeep.interest.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
public class PersonResponseDto {

    private Long id;
    private String name;
    private String email;
    private String phoneNumber;
    private Instant createdAt;
    private LocalDate asOfDate;
    private LocalDate earliestLoanStartDate;
    private int loanCount;
    private BigDecimal totalInitialPrincipal;
    private BigDecimal totalInterest;
    private BigDecimal grandTotalPayable;
    private List<LoanResponseDto> loans = new ArrayList<>();
}