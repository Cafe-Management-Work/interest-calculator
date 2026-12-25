package com.sandeep.interest.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Data
public class LoanResponseDto {

    private Long loanId;
    private LocalDate startDate;
    private LocalDate asOfDate;
    private LocalDate nextRolloverDate;
    private Instant createdAt;
    private long totalDays;
    private long remainingDaysAfterLastRollover;
    private int completedThreeYearCycles;
    private BigDecimal monthlyRatePercent;
    private BigDecimal initialPrincipal;
    private BigDecimal compoundedPrincipal;
    private BigDecimal accruedInterest;
    private BigDecimal totalPayable;
    private String notes;
}