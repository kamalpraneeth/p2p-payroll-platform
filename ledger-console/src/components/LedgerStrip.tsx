import { useQuery } from '@tanstack/react-query';
import { fetchPurchaseOrders, fetchInvoices, fetchEmployees } from '../api';
import type { PurchaseOrder, Invoice, Employee } from '../types';

/**
 * LedgerStrip — the top summary bar showing running totals across all domains.
 * Styled like a bank statement header.
 */
export function LedgerStrip() {
  const { data: pos = [] } = useQuery<PurchaseOrder[]>({
    queryKey: ['purchase-orders'],
    queryFn: fetchPurchaseOrders,
  });

  const { data: invoices = [] } = useQuery<Invoice[]>({
    queryKey: ['invoices'],
    queryFn: fetchInvoices,
  });

  const { data: employees = [] } = useQuery<Employee[]>({
    queryKey: ['employees'],
    queryFn: fetchEmployees,
  });

  const totalPOs = pos.length;
  const pendingApproval = pos.filter((p: PurchaseOrder) => p.status === 'PENDING_APPROVAL').length;
  const pendingInvoices = invoices.filter((i: Invoice) => i.paymentStatus === 'UNPAID').length;
  const totalInvoiceValue = invoices
    .filter((i: Invoice) => i.paymentStatus === 'UNPAID')
    .reduce((sum: number, i: Invoice) => sum + i.amount, 0);
  const totalEmployees = employees.length;
  const totalPayroll = employees.reduce((sum: number, e: Employee) => sum + e.baseSalary, 0);

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(n);

  const metrics = [
    { label: 'Purchase Orders', value: totalPOs.toString(), sub: `${pendingApproval} awaiting approval` },
    { label: 'Unpaid Invoices', value: pendingInvoices.toString(), sub: fmt(totalInvoiceValue) + ' outstanding' },
    { label: 'Employees on Payroll', value: totalEmployees.toString(), sub: fmt(totalPayroll) + ' /mo gross' },
  ];

  return (
    <div
      style={{
        background: 'rgba(15, 22, 40, 0.75)',
        backdropFilter: 'blur(20px)',
        WebkitBackdropFilter: 'blur(20px)',
        color: 'var(--ink)',
        borderBottom: '1px solid rgba(255,255,255,0.08)',
        padding: '0 2rem',
        display: 'flex',
        alignItems: 'stretch',
      }}
    >
      {/* Logo/Brand */}
      <div
        style={{
          padding: '1rem 1.5rem 1rem 0',
          borderRight: '1px solid rgba(255,255,255,0.1)',
          marginRight: '1.5rem',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'center',
          minWidth: '160px',
        }}
      >
        <div
          className="font-display"
          style={{
            fontSize: '1.25rem',
            fontWeight: 700,
            letterSpacing: '-0.01em',
            color: '#F7F5F0',
          }}
        >
          P2P-Payroll
        </div>
        <div
          style={{
            fontSize: '0.65rem',
            fontFamily: '"IBM Plex Mono", monospace',
            letterSpacing: '0.12em',
            color: 'rgba(247,245,240,0.5)',
            textTransform: 'uppercase',
            marginTop: '2px',
          }}
        >
          Console
        </div>
      </div>

      {/* Metrics */}
      <div style={{ display: 'flex', flex: 1, overflow: 'auto' }}>
        {metrics.map((m, i) => (
          <div
            key={m.label}
            style={{
              padding: '1rem 1.5rem',
              borderRight: i < metrics.length - 1 ? '1px solid rgba(255,255,255,0.08)' : 'none',
              display: 'flex',
              flexDirection: 'column',
              justifyContent: 'center',
              minWidth: '160px',
            }}
          >
            <div
              style={{
                fontSize: '0.6rem',
                fontFamily: '"IBM Plex Mono", monospace',
                letterSpacing: '0.1em',
                textTransform: 'uppercase',
                color: 'rgba(247,245,240,0.45)',
                marginBottom: '4px',
              }}
            >
              {m.label}
            </div>
            <div
              style={{
                fontSize: '1.5rem',
                fontFamily: '"IBM Plex Mono", monospace',
                fontWeight: 600,
                fontVariantNumeric: 'tabular-nums',
                color: '#F7F5F0',
                lineHeight: 1,
              }}
            >
              {m.value}
            </div>
            <div
              style={{
                fontSize: '0.7rem',
                color: 'rgba(247,245,240,0.4)',
                marginTop: '3px',
              }}
            >
              {m.sub}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
