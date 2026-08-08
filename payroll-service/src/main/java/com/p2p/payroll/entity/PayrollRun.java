package com.p2p.payroll.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a single payroll run for one employee in one month.
 * month field format: "YYYY-MM" (e.g. "2025-01")
 */
@Entity
@Table(name = "payroll_runs",
       uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "pay_month"}))
public class PayrollRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "pay_month", nullable = false)
    private String month;   // "YYYY-MM" — column named 'pay_month' to avoid H2 reserved word

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal grossPay;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal deductions;  // taxDeduction + pfDeduction

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal netPay;

    @Column(nullable = false, updatable = false)
    private LocalDateTime processedAt;

    @PrePersist
    protected void onCreate() {
        this.processedAt = LocalDateTime.now();
    }

    // Constructors
    public PayrollRun() {}

    public PayrollRun(Long employeeId, String month,
                      BigDecimal grossPay, BigDecimal deductions, BigDecimal netPay) {
        this.employeeId = employeeId;
        this.month = month;
        this.grossPay = grossPay;
        this.deductions = deductions;
        this.netPay = netPay;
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
