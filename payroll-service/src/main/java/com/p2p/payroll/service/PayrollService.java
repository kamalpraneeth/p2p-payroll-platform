package com.p2p.payroll.service;

import com.p2p.payroll.dto.PayrollRunResponse;
import com.p2p.payroll.dto.RunPayrollRequest;
import com.p2p.payroll.entity.Employee;
import com.p2p.payroll.entity.PayrollRun;
import com.p2p.payroll.exception.BusinessRuleException;
import com.p2p.payroll.exception.ResourceNotFoundException;
import com.p2p.payroll.repository.EmployeeRepository;
import com.p2p.payroll.repository.PayrollRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PayrollService {

    /**
     * Tax rate: 10% of gross pay.
     * Provident Fund: fixed $1,500 per payroll run.
     *
     * Formula: netPay = grossPay - (grossPay * TAX_RATE) - PF_DEDUCTION
     *
     * Interview note: in a production system these constants would be externalised
     * to configuration (application.yml) and potentially vary per employee/band.
     */
    private static final BigDecimal TAX_RATE = new BigDecimal("0.10");
    private static final BigDecimal PF_DEDUCTION = new BigDecimal("1500.00");

    private final PayrollRunRepository payrollRunRepository;
    private final EmployeeRepository employeeRepository;

    public PayrollService(PayrollRunRepository payrollRunRepository,
                          EmployeeRepository employeeRepository) {
        this.payrollRunRepository = payrollRunRepository;
        this.employeeRepository = employeeRepository;
    }

    /**
     * Runs payroll for a single employee in a given month.
     *
     * Guards:
     *  - Employee must exist.
     *  - Payroll for that month must not have already been run (idempotency guard).
     */
    public PayrollRunResponse runPayroll(RunPayrollRequest request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.getEmployeeId()));

        // Idempotency guard — prevents double-paying for the same month
        if (payrollRunRepository.existsByEmployeeIdAndMonth(
                request.getEmployeeId(), request.getMonth())) {
            throw new BusinessRuleException(
                    "Payroll for employee " + request.getEmployeeId()
                    + " has already been run for month '" + request.getMonth() + "'. "
                    + "Cannot run payroll twice for the same period."
            );
        }

        BigDecimal grossPay = employee.getBaseSalary();
        BigDecimal taxDeduction = grossPay.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDeductions = taxDeduction.add(PF_DEDUCTION);
        BigDecimal netPay = grossPay.subtract(totalDeductions).setScale(2, RoundingMode.HALF_UP);

        PayrollRun run = new PayrollRun(
                employee.getId(),
                request.getMonth(),
                grossPay,
                totalDeductions,
                netPay
        );
        return PayrollRunResponse.from(payrollRunRepository.save(run));
    }

    /**
     * Returns all payroll runs (payslips) for an employee, newest month first.
     */
    @Transactional(readOnly = true)
    public List<PayrollRunResponse> getPayslipHistory(Long employeeId) {
        // Verify employee exists before returning empty list to the caller
        if (!employeeRepository.existsById(employeeId)) {
            throw new ResourceNotFoundException("Employee", employeeId);
        }
        return payrollRunRepository.findByEmployeeIdOrderByMonthDesc(employeeId).stream()
                .map(PayrollRunResponse::from)
                .collect(Collectors.toList());
    }
}
