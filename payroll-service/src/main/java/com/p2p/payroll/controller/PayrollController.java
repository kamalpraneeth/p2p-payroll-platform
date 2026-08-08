package com.p2p.payroll.controller;

import com.p2p.payroll.dto.PayrollRunResponse;
import com.p2p.payroll.dto.RunPayrollRequest;
import com.p2p.payroll.service.PayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@Tag(name = "Payroll", description = "Payroll run processing and payslip history")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @PostMapping("/run")
    @Operation(summary = "Run payroll for an employee in a given month",
               description = "Formula: netPay = grossPay - (10% tax) - $1,500 PF. Idempotent per employee per month.")
    public ResponseEntity<PayrollRunResponse> runPayroll(
            @Valid @RequestBody RunPayrollRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.runPayroll(request));
    }

    @GetMapping("/{employeeId}/payslips")
    @Operation(summary = "Get payslip history for an employee",
               description = "Returns all payroll runs in descending month order.")
    public ResponseEntity<List<PayrollRunResponse>> getPayslipHistory(
            @PathVariable Long employeeId) {
        return ResponseEntity.ok(payrollService.getPayslipHistory(employeeId));
    }
}
