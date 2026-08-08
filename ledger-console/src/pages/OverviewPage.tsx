import { useQuery } from '@tanstack/react-query';
import {
  AreaChart, Area, XAxis, YAxis, CartesianGrid,
  Tooltip, Legend, ResponsiveContainer,
} from 'recharts';
import { fetchPurchaseOrders, fetchPayslips, fetchEmployees } from '../api';
import type { PurchaseOrder, Employee, PayrollRun } from '../types';

/**
 * Overview page — LedgerStrip summary (in LedgerStrip component) +
 * an area chart of monthly procurement spend vs payroll cost.
 * Data is sourced from real API calls.
 */
export function OverviewPage() {
  const { data: pos = [], isLoading: posLoading } = useQuery<PurchaseOrder[]>({
    queryKey: ['purchase-orders'],
    queryFn: () => import('../api').then(m => m.fetchPurchaseOrders()),
  });

  const { data: employees = [] } = useQuery<Employee[]>({
    queryKey: ['employees'],
    queryFn: () => import('../api').then(m => m.fetchEmployees()),
  });

  // Build chart data by grouping POs by month
  const chartData = buildChartData(pos, employees);

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(n);

  const totalProcurement = pos.reduce((s: number, p: PurchaseOrder) => s + p.amount, 0);
  const monthlyPayroll = employees.reduce((s: number, e: Employee) => s + e.baseSalary, 0);
  const approvedPOs = pos.filter((p: PurchaseOrder) => p.status === 'APPROVED').length;
  const pendingPOs = pos.filter((p: PurchaseOrder) => p.status === 'PENDING_APPROVAL').length;

  return (
    <div style={{ padding: '2rem', maxWidth: '1100px', margin: '0 auto' }}>
      {/* Page header */}
      <div style={{ marginBottom: '2rem' }}>
        <h1
          className="font-display"
          style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--ink)', marginBottom: '0.25rem' }}
        >
          Financial Overview
        </h1>
        <p style={{ color: 'var(--ink-muted)', fontSize: '0.875rem' }}>
          Consolidated view of procurement spend and payroll cost
        </p>
      </div>

      {/* Summary cards */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '1rem', marginBottom: '2.5rem' }}>
        <SummaryCard label="Total PO Value" value={fmt(totalProcurement)} sub={`${approvedPOs} approved · ${pendingPOs} pending`} color="var(--ledger-green)" />
        <SummaryCard label="Monthly Payroll" value={fmt(monthlyPayroll)} sub={`${employees.length} employees`} color="var(--gold-ink)" />
        <SummaryCard label="Active Purchase Orders" value={pos.length.toString()} sub="All-time" color="var(--ink)" />
      </div>

      {/* Chart */}
      <div
        style={{
          background: '#fff',
          border: '1px solid var(--line)',
          borderRadius: '4px',
          padding: '1.5rem',
        }}
      >
        <h2
          className="font-display"
          style={{ fontSize: '1rem', fontWeight: 600, marginBottom: '1.25rem', color: 'var(--ink)' }}
        >
          Procurement Spend vs Payroll Cost
        </h2>

        {chartData.length === 0 ? (
          <div
            style={{
              height: '300px',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: 'var(--ink-muted)',
              fontSize: '0.875rem',
              flexDirection: 'column',
              gap: '0.5rem',
            }}
          >
            <span style={{ fontSize: '2rem', opacity: 0.4 }}>📊</span>
            <span>Create some purchase orders to see chart data appear here.</span>
          </div>
        ) : (
          <ResponsiveContainer width="100%" height={300}>
            <AreaChart data={chartData} margin={{ top: 5, right: 20, left: 10, bottom: 5 }}>
              <defs>
                <linearGradient id="colorProcurement" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#1F5E4C" stopOpacity={0.3} />
                  <stop offset="95%" stopColor="#1F5E4C" stopOpacity={0.02} />
                </linearGradient>
                <linearGradient id="colorPayroll" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#A67C3D" stopOpacity={0.3} />
                  <stop offset="95%" stopColor="#A67C3D" stopOpacity={0.02} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="var(--line)" />
              <XAxis dataKey="month" tick={{ fontSize: 11, fill: 'var(--ink-muted)' }} />
              <YAxis tickFormatter={(v: number) => `$${(v/1000).toFixed(0)}k`} tick={{ fontSize: 11, fill: 'var(--ink-muted)' }} />
              <Tooltip
                formatter={(value: any, name: any) => [fmt(Number(value)), name]}
                contentStyle={{ fontSize: '0.8rem', border: '1px solid var(--line)', borderRadius: '2px' }}
              />
              <Legend wrapperStyle={{ fontSize: '0.8rem' }} />
              <Area
                type="monotone"
                dataKey="procurement"
                name="Procurement Spend"
                stroke="#1F5E4C"
                strokeWidth={2}
                fill="url(#colorProcurement)"
              />
              <Area
                type="monotone"
                dataKey="payroll"
                name="Payroll Cost"
                stroke="#A67C3D"
                strokeWidth={2}
                fill="url(#colorPayroll)"
              />
            </AreaChart>
          </ResponsiveContainer>
        )}
      </div>
    </div>
  );
}

function SummaryCard({ label, value, sub, color }: {
  label: string; value: string; sub: string; color: string;
}) {
  return (
    <div
      style={{
        border: '1px solid var(--line)',
        borderRadius: '4px',
        padding: '1.25rem',
        background: '#fff',
        borderTop: `3px solid ${color}`,
      }}
    >
      <div style={{ fontSize: '0.65rem', fontFamily: '"IBM Plex Mono"', letterSpacing: '0.1em', textTransform: 'uppercase', color: 'var(--ink-muted)', marginBottom: '0.5rem' }}>
        {label}
      </div>
      <div style={{ fontSize: '1.5rem', fontFamily: '"IBM Plex Mono"', fontWeight: 600, fontVariantNumeric: 'tabular-nums', color: 'var(--ink)', lineHeight: 1 }}>
        {value}
      </div>
      <div style={{ fontSize: '0.7rem', color: 'var(--ink-muted)', marginTop: '0.4rem' }}>{sub}</div>
    </div>
  );
}

// Build month-buckets from PO createdDate
function buildChartData(pos: PurchaseOrder[], employees: Employee[]) {
  const monthlyPayroll = employees.reduce((s: number, e: Employee) => s + e.baseSalary, 0);
  const buckets: Record<string, number> = {};

  for (const po of pos) {
    const d = new Date(po.createdDate);
    const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
    buckets[key] = (buckets[key] ?? 0) + po.amount;
  }

  return Object.keys(buckets)
    .sort()
    .map(month => ({
      month,
      procurement: Math.round(buckets[month]),
      payroll: monthlyPayroll,
    }));
}
