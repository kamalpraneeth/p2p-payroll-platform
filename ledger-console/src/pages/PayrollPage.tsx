import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { motion, AnimatePresence } from 'framer-motion';
import { fetchEmployees, createEmployee, runPayroll, fetchPayslips } from '../api';
import type { Employee, PayrollRun, CreateEmployeeRequest, RunPayrollRequest } from '../types';
import { EmptyState } from '../components/EmptyState';
import { InlineError } from '../components/InlineError';

export function PayrollPage() {
  const qc = useQueryClient();
  const [showAddEmployee, setShowAddEmployee] = useState(false);
  const [showRunPayroll, setShowRunPayroll] = useState(false);
  const [selectedEmployee, setSelectedEmployee] = useState<Employee | null>(null);
  const [empError, setEmpError] = useState<string | null>(null);
  const [payrollError, setPayrollError] = useState<string | null>(null);

  const { data: employees = [], isLoading } = useQuery<Employee[]>({
    queryKey: ['employees'],
    queryFn: fetchEmployees,
  });

  const { data: payslips = [], isLoading: payslipsLoading } = useQuery<PayrollRun[]>({
    queryKey: ['payslips', selectedEmployee?.id],
    queryFn: () => fetchPayslips(selectedEmployee!.id),
    enabled: !!selectedEmployee,
  });

  const createEmpMutation = useMutation({
    mutationFn: createEmployee,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['employees'] });
      setShowAddEmployee(false);
      setEmpError(null);
    },
    onError: (err: any) => setEmpError(err.apiError?.message ?? err.message),
  });

  const runPayrollMutation = useMutation({
    mutationFn: runPayroll,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['payslips', selectedEmployee?.id] });
      setPayrollError(null);
    },
    onError: (err: any) => setPayrollError(err.apiError?.message ?? err.message),
  });

  const handleAddEmployee = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setEmpError(null);
    const fd = new FormData(e.currentTarget);
    const req: CreateEmployeeRequest = {
      name: fd.get('name') as string,
      department: fd.get('department') as string,
      baseSalary: parseFloat(fd.get('baseSalary') as string),
    };
    createEmpMutation.mutate(req);
  };

  const handleRunPayroll = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setPayrollError(null);
    if (!selectedEmployee) return;
    const fd = new FormData(e.currentTarget);
    const req: RunPayrollRequest = {
      employeeId: selectedEmployee.id,
      month: fd.get('month') as string,
    };
    runPayrollMutation.mutate(req);
  };

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);

  const currentMonth = new Date().toISOString().slice(0, 7); // YYYY-MM

  return (
    <div style={{ padding: '2rem', maxWidth: '1100px', margin: '0 auto' }}>
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1.5rem' }}>
        <div>
          <h1 className="font-display" style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--ink)' }}>
            Payroll Book
          </h1>
          <p style={{ color: 'var(--ink-muted)', fontSize: '0.875rem', marginTop: '0.25rem' }}>
            Employee payroll — run monthly, view payslip history
          </p>
        </div>
        <div style={{ display: 'flex', gap: '0.75rem' }}>
          <button
            id="btn-add-employee"
            onClick={() => { setShowAddEmployee(!showAddEmployee); setEmpError(null); }}
            style={{ ...btnSecondaryStyle }}
          >
            {showAddEmployee ? '✕ Cancel' : '+ Add Employee'}
          </button>
          {selectedEmployee && (
            <button
              id="btn-run-payroll"
              onClick={() => { setShowRunPayroll(!showRunPayroll); setPayrollError(null); }}
              style={{ ...btnPrimaryStyle }}
            >
              {showRunPayroll ? '✕ Cancel' : '▶ Run Payroll'}
            </button>
          )}
        </div>
      </div>

      {/* Add Employee Form */}
      <AnimatePresence>
        {showAddEmployee && (
          <motion.div
            key="emp-form"
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            style={{ overflow: 'hidden', marginBottom: '1.5rem' }}
          >
            <div style={{ border: '1px solid var(--line)', borderTop: '3px solid var(--ink)', borderRadius: '4px', padding: '1.5rem', background: '#fff' }}>
              <h2 style={{ fontSize: '0.9rem', fontWeight: 600, marginBottom: '1rem', color: 'var(--ink)' }}>Register Employee</h2>
              {empError && <InlineError message={empError} />}
              <form onSubmit={handleAddEmployee}>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '1rem', marginBottom: '1rem' }}>
                  <div>
                    <label style={labelStyle} htmlFor="emp-name">Full Name</label>
                    <input id="emp-name" name="name" required placeholder="e.g. Jane Smith" style={inputStyle} />
                  </div>
                  <div>
                    <label style={labelStyle} htmlFor="emp-dept">Department</label>
                    <input id="emp-dept" name="department" required placeholder="e.g. Engineering" style={inputStyle} />
                  </div>
                  <div>
                    <label style={labelStyle} htmlFor="emp-salary">Base Salary (USD/mo)</label>
                    <input id="emp-salary" name="baseSalary" type="number" min="0.01" step="0.01" required placeholder="e.g. 5000.00" style={{ ...inputStyle, fontFamily: '"IBM Plex Mono", monospace' }} />
                  </div>
                </div>
                <button id="btn-submit-emp" type="submit" disabled={createEmpMutation.isPending} style={btnPrimaryStyle}>
                  {createEmpMutation.isPending ? 'Saving…' : 'Register Employee'}
                </button>
              </form>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      <div style={{ display: 'grid', gridTemplateColumns: selectedEmployee ? '1fr 1fr' : '1fr', gap: '1.5rem' }}>
        {/* Employee Table */}
        <div>
          <h2 style={{ fontSize: '0.8rem', fontFamily: '"IBM Plex Mono"', letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--ink-muted)', marginBottom: '0.75rem' }}>
            Employees ({employees.length})
          </h2>
          {isLoading ? (
            <div style={{ border: '1px solid var(--line)', borderRadius: '4px', background: '#fff', padding: '2rem', textAlign: 'center', color: 'var(--ink-muted)' }}>Loading…</div>
          ) : employees.length === 0 ? (
            <EmptyState
              icon="👤"
              title="No employees registered"
              description="Add your first employee using the button above. Once registered, you can run their monthly payroll."
            />
          ) : (
            <div style={{ border: '1px solid var(--line)', borderRadius: '4px', overflow: 'hidden', background: '#fff' }}>
              <table className="ledger-table">
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Department</th>
                    <th className="text-right">Base Salary</th>
                    <th>Payslips</th>
                  </tr>
                </thead>
                <tbody>
                  {employees.map((emp: Employee) => (
                    <tr
                      key={emp.id}
                      style={{
                        cursor: 'pointer',
                        background: selectedEmployee?.id === emp.id ? 'var(--ledger-green-light, #EAF3EF)' : undefined,
                      }}
                      onClick={() => setSelectedEmployee(emp === selectedEmployee ? null : emp)}
                    >
                      <td style={{ fontWeight: 500 }}>{emp.name}</td>
                      <td style={{ fontSize: '0.8rem', color: 'var(--ink-muted)' }}>{emp.department}</td>
                      <td className="amount-col">{fmt(emp.baseSalary)}</td>
                      <td>
                        <button
                          id={`btn-payslips-${emp.id}`}
                          onClick={e => { e.stopPropagation(); setSelectedEmployee(emp); }}
                          style={{
                            background: 'transparent',
                            border: '1px solid var(--line)',
                            color: 'var(--ink-muted)',
                            borderRadius: '2px',
                            padding: '2px 8px',
                            fontSize: '0.7rem',
                            fontFamily: '"IBM Plex Mono", monospace',
                            cursor: 'pointer',
                          }}
                        >
                          History
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {/* Payslip Panel */}
        {selectedEmployee && (
          <div>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.75rem' }}>
              <h2 style={{ fontSize: '0.8rem', fontFamily: '"IBM Plex Mono"', letterSpacing: '0.08em', textTransform: 'uppercase', color: 'var(--ink-muted)' }}>
                Payslips — {selectedEmployee.name}
              </h2>
              <button
                id={`btn-dismiss-payslips`}
                onClick={() => setSelectedEmployee(null)}
                style={{ background: 'none', border: 'none', cursor: 'pointer', fontSize: '0.9rem', color: 'var(--ink-muted)' }}
              >
                ✕
              </button>
            </div>

            {/* Run Payroll form inline */}
            <AnimatePresence>
              {showRunPayroll && (
                <motion.div
                  key="payroll-form"
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  exit={{ opacity: 0, height: 0 }}
                  style={{ overflow: 'hidden', marginBottom: '1rem' }}
                >
                  <div style={{ border: '1px solid var(--line)', borderTop: '3px solid var(--ledger-green)', borderRadius: '4px', padding: '1rem', background: '#fff' }}>
                    <p style={{ fontSize: '0.78rem', color: 'var(--ink-muted)', marginBottom: '0.75rem' }}>
                      Running payroll for <strong>{selectedEmployee.name}</strong>.
                      Formula: Net = Gross − 10% tax − $1,500 PF
                    </p>
                    {payrollError && <InlineError message={payrollError} />}
                    <form onSubmit={handleRunPayroll} style={{ display: 'flex', gap: '0.75rem', alignItems: 'flex-end' }}>
                      <div style={{ flex: 1 }}>
                        <label style={labelStyle} htmlFor="payroll-month">Month (YYYY-MM)</label>
                        <input
                          id="payroll-month"
                          name="month"
                          type="month"
                          required
                          defaultValue={currentMonth}
                          max={currentMonth}
                          style={{ ...inputStyle, fontFamily: '"IBM Plex Mono", monospace' }}
                        />
                      </div>
                      <button
                        id="btn-submit-payroll"
                        type="submit"
                        disabled={runPayrollMutation.isPending}
                        style={{ ...btnPrimaryStyle, whiteSpace: 'nowrap', height: '38px' }}
                      >
                        {runPayrollMutation.isPending ? 'Running…' : 'Run Payroll'}
                      </button>
                    </form>
                  </div>
                </motion.div>
              )}
            </AnimatePresence>

            {/* Payslip history */}
            {payslipsLoading ? (
              <div style={{ border: '1px solid var(--line)', borderRadius: '4px', background: '#fff', padding: '2rem', textAlign: 'center', color: 'var(--ink-muted)' }}>Loading payslips…</div>
            ) : payslips.length === 0 ? (
              <EmptyState
                icon="💰"
                title="No payslips yet"
                description={`Click "Run Payroll" to process ${selectedEmployee.name}'s first month. Each month can only be run once.`}
                action={
                  !showRunPayroll ? (
                    <button
                      onClick={() => setShowRunPayroll(true)}
                      style={{ ...btnPrimaryStyle, marginTop: '0.5rem' }}
                    >
                      ▶ Run Payroll
                    </button>
                  ) : undefined
                }
              />
            ) : (
              <div style={{ border: '1px solid var(--line)', borderRadius: '4px', overflow: 'hidden', background: '#fff' }}>
                <table className="ledger-table">
                  <thead>
                    <tr>
                      <th>Month</th>
                      <th className="text-right">Gross</th>
                      <th className="text-right">Deductions</th>
                      <th className="text-right">Net Pay</th>
                    </tr>
                  </thead>
                  <tbody>
                    {payslips.map((ps: PayrollRun) => (
                      <tr key={ps.id}>
                        <td style={{ fontFamily: '"IBM Plex Mono"', fontWeight: 500 }}>{ps.month}</td>
                        <td className="amount-col">{fmt(ps.grossPay)}</td>
                        <td className="amount-col" style={{ color: 'var(--stamp-red)' }}>−{fmt(ps.deductions)}</td>
                        <td className="amount-col" style={{ fontWeight: 600, color: 'var(--ledger-green)' }}>
                          {fmt(ps.netPay)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}

const labelStyle: React.CSSProperties = {
  display: 'block',
  fontSize: '0.7rem',
  fontFamily: '"IBM Plex Mono", monospace',
  letterSpacing: '0.06em',
  textTransform: 'uppercase',
  color: 'var(--ink-muted)',
  marginBottom: '0.4rem',
};

const inputStyle: React.CSSProperties = {
  width: '100%',
  padding: '0.6rem 0.75rem',
  border: '1px solid var(--line)',
  borderRadius: '3px',
  fontSize: '0.875rem',
  color: 'var(--ink)',
  outline: 'none',
  fontFamily: '"Inter", sans-serif',
  background: '#fff',
};

const btnPrimaryStyle: React.CSSProperties = {
  background: 'var(--ledger-green)',
  color: '#fff',
  border: 'none',
  borderRadius: '3px',
  padding: '0.6rem 1.2rem',
  fontFamily: '"IBM Plex Mono", monospace',
  fontSize: '0.75rem',
  fontWeight: 600,
  cursor: 'pointer',
  letterSpacing: '0.04em',
};

const btnSecondaryStyle: React.CSSProperties = {
  ...btnPrimaryStyle,
  background: 'transparent',
  border: '1px solid var(--line)',
  color: 'var(--ink)',
};
