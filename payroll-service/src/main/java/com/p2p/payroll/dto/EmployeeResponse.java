package com.p2p.payroll.dto;

import com.p2p.payroll.entity.Employee;
import java.math.BigDecimal;

public class EmployeeResponse {

    private Long id;
    private String name;
    private String department;
    private BigDecimal baseSalary;

    public EmployeeResponse() {}

    public EmployeeResponse(Long id, String name, String department, BigDecimal baseSalary) {
        this.id = id;
        this.name = name;
        this.department = department;
        this.baseSalary = baseSalary;
    }

    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(e.getId(), e.getName(), e.getDepartment(), e.getBaseSalary());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public BigDecimal getBaseSalary() { return baseSalary; }
    public void setBaseSalary(BigDecimal baseSalary) { this.baseSalary = baseSalary; }
}
