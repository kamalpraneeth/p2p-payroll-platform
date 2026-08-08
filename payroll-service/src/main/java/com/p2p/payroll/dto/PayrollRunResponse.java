package com.p2p.payroll.dto;

import com.p2p.payroll.entity.PayrollRun;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PayrollRunResponse {

    private Long id;
    private Long employeeId;
    private String month;
    private BigDecimal grossPay;
    private BigDecimal deductions;
    private BigDecimal netPay;
    private LocalDateTime processedAt;

    public PayrollRunResponse() {}

    public PayrollRunResponse(Long id, Long employeeId, String month,
                               BigDecimal grossPay, BigDecimal deductions, BigDecimal netPay,
                               LocalDateTime processedAt) {
        this.id = id;
        this.employeeId = employeeId;
        this.month = month;
        this.grossPay = grossPay;
        this.deductions = deductions;
        this.netPay = netPay;
        this.processedAt = processedAt;
    }

    public static PayrollRunResponse from(PayrollRun run) {
        return new PayrollRunResponse(
                run.getId(),
                run.getEmployeeId(),
                run.getMonth(),
                run.getGrossPay(),
                run.getDeductions(),
                run.getNetPay(),
                run.getProcessedAt()
        );
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public BigDecimal getGrossPay() { return grossPay; }
    public void setGrossPay(BigDecimal grossPay) { this.grossPay = grossPay; }

    public BigDecimal getDeductions() { return deductions; }
    public void setDeductions(BigDecimal deductions) { this.deductions = deductions; }

    public BigDecimal getNetPay() { return netPay; }
    public void setNetPay(BigDecimal netPay) { this.netPay = netPay; }

    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
}
