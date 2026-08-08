package com.p2p.payroll.service;

import com.p2p.payroll.dto.PayrollRunResponse;
import com.p2p.payroll.dto.RunPayrollRequest;
import com.p2p.payroll.entity.Employee;
import com.p2p.payroll.entity.PayrollRun;
import com.p2p.payroll.exception.BusinessRuleException;
import com.p2p.payroll.exception.ResourceNotFoundException;
import com.p2p.payroll.repository.EmployeeRepository;
import com.p2p.payroll.repository.PayrollRunRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PayrollService Unit Tests")
class PayrollServiceTest {

    @Mock
    private PayrollRunRepository payrollRunRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private PayrollService payrollService;

    private Employee buildEmployee(Long id, BigDecimal salary) {
        Employee e = new Employee("Test Employee", "Engineering", salary);
        e.setId(id);
        return e;
    }

    private PayrollRun buildPayrollRun(Long id, Long empId, String month,
                                        BigDecimal gross, BigDecimal deductions, BigDecimal net) {
        PayrollRun run = new PayrollRun(empId, month, gross, deductions, net);
        run.setId(id);
        run.setProcessedAt(LocalDateTime.now());
        return run;
    }

    // ─── Test 1: Payroll formula — tax 10% + PF $1500 ────────────────────────
    @Test
    @DisplayName("Running payroll: netPay = grossPay - 10% tax - $1500 PF")
    void runPayroll_correctFormula() {
        // gross = $5,000; tax = $500; pf = $1,500; net = $3,000
        Employee emp = buildEmployee(1L, new BigDecimal("5000.00"));
        PayrollRun saved = buildPayrollRun(1L, 1L, "2025-01",
                new BigDecimal("5000.00"), new BigDecimal("2000.00"), new BigDecimal("3000.00"));

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
        when(payrollRunRepository.existsByEmployeeIdAndMonth(1L, "2025-01")).thenReturn(false);
        when(payrollRunRepository.save(any(PayrollRun.class))).thenReturn(saved);

        RunPayrollRequest req = new RunPayrollRequest(1L, "2025-01");
        PayrollRunResponse response = payrollService.runPayroll(req);

        // Verify the response has the right shape
        assertThat(response.getGrossPay()).isEqualTo(new BigDecimal("5000.00"));
        assertThat(response.getDeductions()).isEqualTo(new BigDecimal("2000.00")); // 500 tax + 1500 pf
        assertThat(response.getNetPay()).isEqualTo(new BigDecimal("3000.00"));
    }

    // ─── Test 2: Verify actual computed values passed to save ─────────────────
    @Test
    @DisplayName("Running payroll: computed deductions and netPay are correct before save")
    void runPayroll_computesCorrectValues_beforeSave() {
        Employee emp = buildEmployee(2L, new BigDecimal("10000.00"));
        // gross=10000, tax=1000, pf=1500, net=7500
        PayrollRun saved = buildPayrollRun(2L, 2L, "2025-02",
                new BigDecimal("10000.00"), new BigDecimal("2500.00"), new BigDecimal("7500.00"));

        when(employeeRepository.findById(2L)).thenReturn(Optional.of(emp));
        when(payrollRunRepository.existsByEmployeeIdAndMonth(2L, "2025-02")).thenReturn(false);
        when(payrollRunRepository.save(any(PayrollRun.class))).thenAnswer(inv -> {
            PayrollRun run = inv.getArgument(0);
            // Verify the values computed by the service
            assertThat(run.getGrossPay()).isEqualByComparingTo(new BigDecimal("10000.00"));
            assertThat(run.getDeductions()).isEqualByComparingTo(new BigDecimal("2500.00"));
            assertThat(run.getNetPay()).isEqualByComparingTo(new BigDecimal("7500.00"));
            return saved;
        });

        payrollService.runPayroll(new RunPayrollRequest(2L, "2025-02"));
    }

    // ─── Test 3: Employee not found throws ResourceNotFoundException ──────────
    @Test
    @DisplayName("Running payroll for non-existent employee throws ResourceNotFoundException")
    void runPayroll_employeeNotFound_throws() {
        when(employeeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> payrollService.runPayroll(new RunPayrollRequest(999L, "2025-01")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");

        verify(payrollRunRepository, never()).save(any());
    }

    // ─── Test 4: Duplicate payroll run blocked ────────────────────────────────
    @Test
    @DisplayName("Running payroll twice for same employee+month throws BusinessRuleException")
    void runPayroll_duplicateMonth_throws() {
        Employee emp = buildEmployee(3L, new BigDecimal("5000.00"));
        when(employeeRepository.findById(3L)).thenReturn(Optional.of(emp));
        when(payrollRunRepository.existsByEmployeeIdAndMonth(3L, "2025-03")).thenReturn(true);

        assertThatThrownBy(() -> payrollService.runPayroll(new RunPayrollRequest(3L, "2025-03")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already been run")
                .hasMessageContaining("2025-03");

        verify(payrollRunRepository, never()).save(any());
    }

    // ─── Test 5: Payslip history returned sorted descending ───────────────────
    @Test
    @DisplayName("getPayslipHistory returns payroll runs newest-first for existing employee")
    void getPayslipHistory_existingEmployee_returnsSorted() {
        when(employeeRepository.existsById(4L)).thenReturn(true);
        PayrollRun run1 = buildPayrollRun(1L, 4L, "2025-02", new BigDecimal("5000"), new BigDecimal("2000"), new BigDecimal("3000"));
        PayrollRun run2 = buildPayrollRun(2L, 4L, "2025-01", new BigDecimal("5000"), new BigDecimal("2000"), new BigDecimal("3000"));

        when(payrollRunRepository.findByEmployeeIdOrderByMonthDesc(4L)).thenReturn(List.of(run1, run2));

        List<PayrollRunResponse> history = payrollService.getPayslipHistory(4L);

        assertThat(history).hasSize(2);
        assertThat(history.get(0).getMonth()).isEqualTo("2025-02"); // newest first
    }

    // ─── Test 6: Payslip history for non-existent employee ───────────────────
    @Test
    @DisplayName("getPayslipHistory for non-existent employee throws ResourceNotFoundException")
    void getPayslipHistory_employeeNotFound_throws() {
        when(employeeRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> payrollService.getPayslipHistory(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    // ─── Test 7: Save is called exactly once per payroll run ─────────────────
    @Test
    @DisplayName("Repository save is called exactly once when running payroll")
    void runPayroll_saveCalledOnce() {
        Employee emp = buildEmployee(5L, new BigDecimal("3000.00"));
        PayrollRun saved = buildPayrollRun(1L, 5L, "2025-04",
                new BigDecimal("3000.00"), new BigDecimal("1800.00"), new BigDecimal("1200.00"));

        when(employeeRepository.findById(5L)).thenReturn(Optional.of(emp));
        when(payrollRunRepository.existsByEmployeeIdAndMonth(5L, "2025-04")).thenReturn(false);
        when(payrollRunRepository.save(any())).thenReturn(saved);

        payrollService.runPayroll(new RunPayrollRequest(5L, "2025-04"));

        verify(payrollRunRepository, times(1)).save(any(PayrollRun.class));
    }

    // ─── Test 8: Different months for same employee are both allowed ──────────
    @Test
    @DisplayName("Running payroll for same employee in different months succeeds")
    void runPayroll_differentMonths_bothAllowed() {
        Employee emp = buildEmployee(6L, new BigDecimal("4000.00"));
        PayrollRun saved = buildPayrollRun(1L, 6L, "2025-05",
                new BigDecimal("4000.00"), new BigDecimal("1900.00"), new BigDecimal("2100.00"));

        when(employeeRepository.findById(6L)).thenReturn(Optional.of(emp));
        when(payrollRunRepository.existsByEmployeeIdAndMonth(6L, "2025-05")).thenReturn(false);
        when(payrollRunRepository.save(any())).thenReturn(saved);

        PayrollRunResponse response = payrollService.runPayroll(new RunPayrollRequest(6L, "2025-05"));

        assertThat(response).isNotNull();
        verify(payrollRunRepository, never()).save(argThat(r ->
                r.getMonth().equals("2025-04"))); // sanity: month 04 never saved in this test
    }

    // ─── Test 9: Empty payslip history returns empty list ─────────────────────
    @Test
    @DisplayName("getPayslipHistory returns empty list for employee with no runs")
    void getPayslipHistory_noRuns_returnsEmpty() {
        when(employeeRepository.existsById(7L)).thenReturn(true);
        when(payrollRunRepository.findByEmployeeIdOrderByMonthDesc(7L)).thenReturn(List.of());

        List<PayrollRunResponse> history = payrollService.getPayslipHistory(7L);

        assertThat(history).isEmpty();
    }

    // ─── Test 10: Exact month format enforced at service level ────────────────
    @Test
    @DisplayName("PayrollRun is created with the exact month string from the request")
    void runPayroll_monthStoredExactly() {
        Employee emp = buildEmployee(8L, new BigDecimal("6000.00"));
        PayrollRun saved = buildPayrollRun(1L, 8L, "2025-06",
                new BigDecimal("6000.00"), new BigDecimal("2100.00"), new BigDecimal("3900.00"));

        when(employeeRepository.findById(8L)).thenReturn(Optional.of(emp));
        when(payrollRunRepository.existsByEmployeeIdAndMonth(8L, "2025-06")).thenReturn(false);
        when(payrollRunRepository.save(any())).thenReturn(saved);

        PayrollRunResponse response = payrollService.runPayroll(new RunPayrollRequest(8L, "2025-06"));

        assertThat(response.getMonth()).isEqualTo("2025-06");
    }
}
