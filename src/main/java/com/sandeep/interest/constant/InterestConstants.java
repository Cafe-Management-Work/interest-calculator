package com.sandeep.interest.constant;

import java.math.BigDecimal;

public final class InterestConstants {

    private InterestConstants() {}

    public static final BigDecimal DEFAULT_MONTHLY_RATE_PERCENT = new BigDecimal("2.00");
    public static final BigDecimal MONTHLY_RATE_DECIMAL = new BigDecimal("0.02");
    public static final BigDecimal DAYS_PER_MONTH = new BigDecimal("30");
    public static final int ROLLOVER_YEARS = 3;
    public static final int MONEY_SCALE = 2;

    public static final String ERR_PERSON_NOT_FOUND = "Person not found with id: ";
    public static final String ERR_LOAN_NOT_FOUND = "Loan not found with id: ";
    public static final String ERR_EMAIL_EXISTS = "Email already registered: ";
    public static final String ERR_PHONE_EXISTS = "Phone number already registered: ";
    public static final String ERR_FUTURE_START_DATE = "Loan start date cannot be in the future";
    public static final String ERR_AS_OF_BEFORE_START = "asOfDate cannot be before loan startDate";
    public static final String ERR_VALIDATION_FAILED = "Validation failed";
    public static final String ERR_INTERNAL_SERVER = "Unexpected error occurred";
}