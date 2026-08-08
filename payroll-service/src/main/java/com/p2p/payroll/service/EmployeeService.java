package com.p2p.payroll.service;

import com.p2p.payroll.dto.CreateEmployeeRequest;
import com.p2p.payroll.dto.EmployeeResponse;
import com.p2p.payroll.entity.Employee;
import com.p2p.payroll.exception.ResourceNotFoundException;
import com.p2p.payroll.repository.EmployeeRepository;
import com.p2p.payroll.repository.PayrollRunRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final PayrollRunRepository payrollRunRepository;

    public EmployeeService(EmployeeRepository employeeRepository, PayrollRunRepository payrollRunRepository) {
        this.employeeRepository = employeeRepository;
        this.payrollRunRepository = payrollRunRepository;
    }

    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        Employee employee = new Employee(request.getName(), request.getDepartment(), request.getBaseSalary());
        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findAll().stream()
                .map(EmployeeResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
        return EmployeeResponse.from(emp);
    }

    public void clearAll() {
        payrollRunRepository.deleteAll();
        employeeRepository.deleteAll();
    }
}
