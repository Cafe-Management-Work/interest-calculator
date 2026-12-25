package com.sandeep.interest.controller;

import com.sandeep.interest.dto.LoanRequestDto;
import com.sandeep.interest.dto.LoanResponseDto;
import com.sandeep.interest.dto.PersonRequestDto;
import com.sandeep.interest.dto.PersonResponseDto;
import com.sandeep.interest.service.InterestLoanService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/persons")
public class InterestLoanController {

    private final InterestLoanService interestLoanService;

    public InterestLoanController(InterestLoanService interestLoanService) {
        this.interestLoanService = interestLoanService;
    }

    @PostMapping
    public ResponseEntity<PersonResponseDto> createPerson(@Valid @RequestBody PersonRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interestLoanService.createPerson(request));
    }

    @GetMapping
    public ResponseEntity<List<PersonResponseDto>> getAllPersons(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate
    ) {
        return ResponseEntity.ok(interestLoanService.getAllPersons(asOfDate));
    }

    @GetMapping("/{personId}")
    public ResponseEntity<PersonResponseDto> getPersonById(
            @PathVariable Long personId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate
    ) {
        return ResponseEntity.ok(interestLoanService.getPersonById(personId, asOfDate));
    }


    @PostMapping("/{personId}/loans")
    public ResponseEntity<LoanResponseDto> addLoan(
            @PathVariable Long personId,
            @Valid @RequestBody LoanRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interestLoanService.addLoan(personId, request));
    }
}