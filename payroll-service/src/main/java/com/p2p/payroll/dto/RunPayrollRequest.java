package com.p2p.payroll.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class RunPayrollRequest {

    @NotNull(message = "Employee ID is required")
    private Long employeeId;

    /**
     * Month in YYYY-MM format. Example: "2025-01"
     */
    @NotBlank(message = "Month is required")
    @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$",
             message = "Month must be in YYYY-MM format (e.g. 2025-01)")
    private String month;

    public RunPayrollRequest() {}

    public RunPayrollRequest(Long employeeId, String month) {
        this.employeeId = employeeId;
        this.month = month;
    }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }
}
