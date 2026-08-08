package com.p2p.payroll.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.p2p.payroll.dto.CreateEmployeeRequest;
import com.p2p.payroll.dto.RunPayrollRequest;
import com.p2p.payroll.repository.EmployeeRepository;
import com.p2p.payroll.repository.PayrollRunRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Payroll API Integration Tests")
class PayrollControllerIntegrationTest {

    @Autowired
    private PayrollRunRepository payrollRunRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @BeforeEach
    void cleanUp() {
        payrollRunRepository.deleteAll();
        employeeRepository.deleteAll();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Long createEmployee(String name, String dept, BigDecimal salary) throws Exception {
        CreateEmployeeRequest req = new CreateEmployeeRequest(name, dept, salary);
        MvcResult result = mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    // ─── Integration Test 1: Run payroll and verify formula ───────────────────
    @Test
    @DisplayName("POST /api/payroll/run computes correct net pay")
    void runPayroll_correctNetPay() throws Exception {
        Long empId = createEmployee("Alice Smith", "Engineering", new BigDecimal("5000.00"));
        // Expected: gross=5000, tax=500, pf=1500, deductions=2000, net=3000

        RunPayrollRequest req = new RunPayrollRequest(empId, "2025-01");

        mockMvc.perform(post("/api/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.grossPay", is(5000.00)))
                .andExpect(jsonPath("$.deductions", is(2000.00)))
                .andExpect(jsonPath("$.netPay", is(3000.00)))
                .andExpect(jsonPath("$.month", is("2025-01")));
    }

    // ─── Integration Test 2: Duplicate payroll run blocked ────────────────────
    @Test
    @DisplayName("POST /api/payroll/run twice for same month returns 422")
    void runPayroll_duplicate_returns422() throws Exception {
        Long empId = createEmployee("Bob Jones", "Finance", new BigDecimal("4000.00"));
        RunPayrollRequest req = new RunPayrollRequest(empId, "2025-02");

        // First run — should succeed
        mockMvc.perform(post("/api/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        // Second run — same month, should be blocked
        mockMvc.perform(post("/api/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error", is("Business Rule Violation")))
                .andExpect(jsonPath("$.message", containsString("already been run")));
    }

    // ─── Integration Test 3: Payslip history after multiple runs ──────────────
    @Test
    @DisplayName("GET /api/payroll/{id}/payslips returns history in descending order")
    void getPayslipHistory_returnsDescending() throws Exception {
        Long empId = createEmployee("Carol White", "HR", new BigDecimal("3000.00"));

        // Run payroll for two months
        mockMvc.perform(post("/api/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RunPayrollRequest(empId, "2025-01"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RunPayrollRequest(empId, "2025-02"))))
                .andExpect(status().isCreated());

        // Fetch history — expect 2 runs, newest first
        mockMvc.perform(get("/api/payroll/{id}/payslips", empId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].month", is("2025-02")))
                .andExpect(jsonPath("$[1].month", is("2025-01")));
    }

    // ─── Integration Test 4: Validation — invalid month format ───────────────
    @Test
    @DisplayName("POST /api/payroll/run with invalid month format returns 400")
    void runPayroll_invalidMonthFormat_returns400() throws Exception {
        String badBody = """
                {"employeeId": 1, "month": "01-2025"}
                """;

        mockMvc.perform(post("/api/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")));
    }

    // ─── Integration Test 5: Payroll for non-existent employee ───────────────
    @Test
    @DisplayName("POST /api/payroll/run for non-existent employee returns 404")
    void runPayroll_employeeNotFound_returns404() throws Exception {
        RunPayrollRequest req = new RunPayrollRequest(9999L, "2025-01");

        mockMvc.perform(post("/api/payroll/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    // ─── Integration Test 6: Employee list returns created employees ──────────
    @Test
    @DisplayName("GET /api/employees returns all registered employees")
    void listEmployees_returnsCreatedEmployees() throws Exception {
        createEmployee("Dave Green", "Ops", new BigDecimal("4500.00"));
        createEmployee("Eve Black", "Legal", new BigDecimal("5500.00"));

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }
}
