package com.p2p.payroll.repository;

import com.p2p.payroll.entity.PayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PayrollRunRepository extends JpaRepository<PayrollRun, Long> {
    List<PayrollRun> findByEmployeeIdOrderByMonthDesc(Long employeeId);
    Optional<PayrollRun> findByEmployeeIdAndMonth(Long employeeId, String month);
    boolean existsByEmployeeIdAndMonth(Long employeeId, String month);
}
