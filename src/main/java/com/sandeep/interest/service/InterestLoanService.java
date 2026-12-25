package com.sandeep.interest.service;

import com.sandeep.interest.constant.InterestConstants;
import com.sandeep.interest.dto.LoanRequestDto;
import com.sandeep.interest.dto.LoanResponseDto;
import com.sandeep.interest.dto.PersonRequestDto;
import com.sandeep.interest.dto.PersonResponseDto;
import com.sandeep.interest.entity.Loan;
import com.sandeep.interest.entity.Person;
import com.sandeep.interest.exception.DuplicateResourceException;
import com.sandeep.interest.exception.ResourceNotFoundException;
import com.sandeep.interest.repository.LoanRepository;
import com.sandeep.interest.repository.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class InterestLoanService {

    private final PersonRepository personRepository;
    private final LoanRepository loanRepository;

    public InterestLoanService(PersonRepository personRepository, LoanRepository loanRepository) {
        this.personRepository = personRepository;
        this.loanRepository = loanRepository;
    }

    @Transactional
    public PersonResponseDto createPerson(PersonRequestDto request) {
        String email = request.getEmail().trim().toLowerCase();
        String phone = request.getPhoneNumber().trim();

        if (personRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(InterestConstants.ERR_EMAIL_EXISTS + email);
        }
        if (personRepository.existsByPhoneNumber(phone)) {
            throw new DuplicateResourceException(InterestConstants.ERR_PHONE_EXISTS + phone);
        }

        Person person = new Person();
        person.setName(request.getName().trim());
        person.setEmail(email);
        person.setPhoneNumber(phone);

        Person saved = personRepository.save(person);
        return toPersonSummaryDto(saved, LocalDate.now());
    }

    @Transactional
    public LoanResponseDto addLoan(Long personId, LoanRequestDto request) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new ResourceNotFoundException(InterestConstants.ERR_PERSON_NOT_FOUND + personId));

        LocalDate today = LocalDate.now();
        if (request.getStartDate().isAfter(today)) {
            throw new IllegalArgumentException(InterestConstants.ERR_FUTURE_START_DATE);
        }

        Loan loan = new Loan();
        loan.setPerson(person);
        loan.setPrincipalAmount(request.getPrincipalAmount().setScale(InterestConstants.MONEY_SCALE, RoundingMode.HALF_UP));
        loan.setStartDate(request.getStartDate());
        loan.setMonthlyRatePercent(InterestConstants.DEFAULT_MONTHLY_RATE_PERCENT);
        loan.setNotes(request.getNotes());

        Loan saved = loanRepository.save(loan);
        return calculateLoan(saved, today);
    }

    public List<PersonResponseDto> getAllPersons(LocalDate asOfDate) {
        LocalDate effectiveDate = asOfDate != null ? asOfDate : LocalDate.now();
        return personRepository.findAll().stream()
                .map(person -> toPersonSummaryDto(person, effectiveDate))
                .toList();
    }

    public PersonResponseDto getPersonById(Long personId, LocalDate asOfDate) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new ResourceNotFoundException(InterestConstants.ERR_PERSON_NOT_FOUND + personId));

        LocalDate effectiveDate = asOfDate != null ? asOfDate : LocalDate.now();
        List<LoanResponseDto> loanDtos = loanRepository.findByPersonId(personId).stream()
                .map(loan -> calculateLoan(loan, effectiveDate))
                .toList();

        PersonResponseDto dto = basePersonDto(person, effectiveDate, loanDtos);
        dto.setLoans(loanDtos);
        return dto;
    }

    private PersonResponseDto toPersonSummaryDto(Person person, LocalDate asOfDate) {
        List<LoanResponseDto> loanDtos = loanRepository.findByPersonId(person.getId()).stream()
                .map(loan -> calculateLoan(loan, asOfDate))
                .toList();

        PersonResponseDto dto = basePersonDto(person, asOfDate, loanDtos);
        dto.setLoans(List.of());
        return dto;
    }

    private PersonResponseDto basePersonDto(Person person, LocalDate asOfDate, List<LoanResponseDto> loanDtos) {
        LocalDate earliestStart = loanDtos.stream()
                .map(LoanResponseDto::getStartDate)
                .min(Comparator.naturalOrder())
                .orElse(null);

        BigDecimal totalInitial = loanDtos.stream()
                .map(LoanResponseDto::getInitialPrincipal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalInterest = loanDtos.stream()
                .map(LoanResponseDto::getAccruedInterest)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal grandTotal = loanDtos.stream()
                .map(LoanResponseDto::getTotalPayable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        PersonResponseDto dto = new PersonResponseDto();
        dto.setId(person.getId());
        dto.setName(person.getName());
        dto.setEmail(person.getEmail());
        dto.setPhoneNumber(person.getPhoneNumber());
        dto.setCreatedAt(person.getCreatedAt());
        dto.setAsOfDate(asOfDate);
        dto.setEarliestLoanStartDate(earliestStart);
        dto.setLoanCount(loanDtos.size());
        dto.setTotalInitialPrincipal(totalInitial);
        dto.setTotalInterest(totalInterest);
        dto.setGrandTotalPayable(grandTotal);
        return dto;
    }

    public LoanResponseDto calculateLoan(Loan loan, LocalDate asOfDate) {
        LocalDate start = loan.getStartDate();
        if (asOfDate.isBefore(start)) {
            throw new IllegalArgumentException(InterestConstants.ERR_AS_OF_BEFORE_START);
        }

        BigDecimal initialPrincipal = loan.getPrincipalAmount().setScale(InterestConstants.MONEY_SCALE, RoundingMode.HALF_UP);
        BigDecimal currentPrincipal = initialPrincipal;
        LocalDate cursor = start;
        int cycles = 0;

        while (!cursor.plusYears(InterestConstants.ROLLOVER_YEARS).isAfter(asOfDate)) {
            LocalDate nextBoundary = cursor.plusYears(InterestConstants.ROLLOVER_YEARS);
            long days = ChronoUnit.DAYS.between(cursor, nextBoundary);
            BigDecimal cycleInterest = currentPrincipal
                    .multiply(InterestConstants.MONTHLY_RATE_DECIMAL)
                    .multiply(BigDecimal.valueOf(days))
                    .divide(InterestConstants.DAYS_PER_MONTH, InterestConstants.MONEY_SCALE, RoundingMode.HALF_UP);

            currentPrincipal = currentPrincipal.add(cycleInterest);
            cursor = nextBoundary;
            cycles++;
        }

        long remainingDays = ChronoUnit.DAYS.between(cursor, asOfDate);
        BigDecimal accruedInterest = currentPrincipal
                .multiply(InterestConstants.MONTHLY_RATE_DECIMAL)
                .multiply(BigDecimal.valueOf(remainingDays))
                .divide(InterestConstants.DAYS_PER_MONTH, InterestConstants.MONEY_SCALE, RoundingMode.HALF_UP);

        BigDecimal totalPayable = currentPrincipal.add(accruedInterest);
        long totalDays = ChronoUnit.DAYS.between(start, asOfDate);

        LoanResponseDto dto = new LoanResponseDto();
        dto.setLoanId(loan.getId());
        dto.setStartDate(start);
        dto.setAsOfDate(asOfDate);
        dto.setNextRolloverDate(cursor.plusYears(InterestConstants.ROLLOVER_YEARS));
        dto.setCreatedAt(loan.getCreatedAt());
        dto.setTotalDays(totalDays);
        dto.setRemainingDaysAfterLastRollover(remainingDays);
        dto.setCompletedThreeYearCycles(cycles);
        dto.setMonthlyRatePercent(loan.getMonthlyRatePercent());
        dto.setInitialPrincipal(initialPrincipal);
        dto.setCompoundedPrincipal(currentPrincipal);
        dto.setAccruedInterest(accruedInterest);
        dto.setTotalPayable(totalPayable);
        dto.setNotes(loan.getNotes());
        return dto;
    }
}