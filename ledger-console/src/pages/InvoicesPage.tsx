import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { motion, AnimatePresence } from 'framer-motion';
import { fetchInvoices, createInvoice, markInvoiceAsPaid, fetchPurchaseOrders } from '../api';
import type { Invoice, PurchaseOrder, CreateInvoiceRequest } from '../types';
import { StampBadge } from '../components/StampBadge';
import { EmptyState } from '../components/EmptyState';
import { InlineError } from '../components/InlineError';

export function InvoicesPage() {
  const qc = useQueryClient();
  const [showForm, setShowForm] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const { data: invoices = [], isLoading } = useQuery<Invoice[]>({
    queryKey: ['invoices'],
    queryFn: fetchInvoices,
  });

  const { data: pos = [] } = useQuery<PurchaseOrder[]>({
    queryKey: ['purchase-orders'],
    queryFn: fetchPurchaseOrders,
  });

  const approvedPos = pos.filter((p: PurchaseOrder) => p.status === 'APPROVED');

  const createMutation = useMutation({
    mutationFn: createInvoice,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['invoices'] });
      setShowForm(false);
      setFormError(null);
    },
    onError: (err: any) => {
      setFormError(err.apiError?.message ?? err.message);
    },
  });

  const payMutation = useMutation({
    mutationFn: markInvoiceAsPaid,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['invoices'] });
      setActionError(null);
    },
    onError: (err: any) => {
      setActionError(err.apiError?.message ?? err.message);
    },
  });

  const handleCreate = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    setFormError(null);
    const fd = new FormData(e.currentTarget);
    const req: CreateInvoiceRequest = {
      purchaseOrderId: parseInt(fd.get('purchaseOrderId') as string, 10),
      amount: parseFloat(fd.get('amount') as string),
      dueDate: fd.get('dueDate') as string,
    };
    createMutation.mutate(req);
  };

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);

  return (
    <div style={{ padding: '2rem', maxWidth: '1100px', margin: '0 auto' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1.5rem' }}>
        <div>
          <h1 className="font-display" style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--ink)' }}>
            Invoices Book
          </h1>
          <p style={{ color: 'var(--ink-muted)', fontSize: '0.875rem', marginTop: '0.25rem' }}>
            Invoice lifecycle — raise against approved POs, mark paid
          </p>
        </div>
        <button
          id="btn-new-invoice"
          onClick={() => { setShowForm(!showForm); setFormError(null); }}
          style={{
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
          }}
        >
          {showForm ? '✕ Cancel' : '+ New Invoice'}
        </button>
      </div>

      {actionError && <InlineError message={actionError} />}

      <AnimatePresence>
        {showForm && (
          <motion.div
            key="invoice-form"
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            style={{ overflow: 'hidden', marginBottom: '1.5rem' }}
          >
            <div
              style={{
                border: '1px solid var(--line)',
                borderTop: '3px solid var(--gold-ink, #A67C3D)',
                borderRadius: '4px',
                padding: '1.5rem',
                background: '#fff',
              }}
            >
              <h2 style={{ fontSize: '0.9rem', fontWeight: 600, marginBottom: '0.5rem', color: 'var(--ink)' }}>
                Raise Invoice
              </h2>
              <p style={{ fontSize: '0.8rem', color: 'var(--ink-muted)', marginBottom: '1rem' }}>
                Invoices can only be raised against <strong>APPROVED</strong> Purchase Orders.
                {approvedPos.length === 0 && ' No approved POs found — approve a PO first.'}
              </p>
              {formError && <InlineError message={formError} />}
              <form onSubmit={handleCreate}>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '1rem', marginBottom: '1rem' }}>
                  <div>
                    <label style={labelStyle} htmlFor="inv-po">Purchase Order</label>
                    <select id="inv-po" name="purchaseOrderId" required style={inputStyle}>
                      <option value="">Select approved PO…</option>
                      {approvedPos.map((po: PurchaseOrder) => (
                        <option key={po.id} value={po.id}>
                          #{po.id} — {po.vendorName} (${po.amount.toLocaleString()})
                        </option>
                      ))}
                    </select>
                  </div>
                  <div>
                    <label style={labelStyle} htmlFor="inv-amount">Amount (USD)</label>
                    <input
                      id="inv-amount"
                      name="amount"
                      type="number"
                      min="0.01"
                      step="0.01"
                      required
                      placeholder="Invoice amount"
                      style={{ ...inputStyle, fontFamily: '"IBM Plex Mono", monospace' }}
                    />
                  </div>
                  <div>
                    <label style={labelStyle} htmlFor="inv-due">Due Date</label>
                    <input
                      id="inv-due"
                      name="dueDate"
                      type="date"
                      required
                      min={new Date(Date.now() + 86400000).toISOString().split('T')[0]}
                      style={inputStyle}
                    />
                  </div>
                </div>
                <button
                  id="btn-submit-invoice"
                  type="submit"
                  disabled={createMutation.isPending || approvedPos.length === 0}
                  style={{
                    background: approvedPos.length === 0 ? 'var(--line)' : 'var(--ledger-green)',
                    color: '#fff',
                    border: 'none',
                    borderRadius: '3px',
                    padding: '0.7rem 1.5rem',
                    fontFamily: '"IBM Plex Mono", monospace',
                    fontSize: '0.75rem',
                    fontWeight: 600,
                    cursor: approvedPos.length === 0 ? 'not-allowed' : 'pointer',
                    letterSpacing: '0.04em',
                  }}
                >
                  {createMutation.isPending ? 'Submitting…' : 'Submit Invoice'}
                </button>
              </form>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {isLoading ? (
        <div style={{ border: '1px solid var(--line)', borderRadius: '4px', background: '#fff', padding: '2rem' }}>
          <div style={{ height: '200px', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--ink-muted)' }}>Loading…</div>
        </div>
      ) : invoices.length === 0 ? (
        <EmptyState
          icon="🧾"
          title="No invoices yet"
          description="Raise your first invoice against an approved Purchase Order. If no POs are approved yet, head to the Procurement book first."
        />
      ) : (
        <div style={{ border: '1px solid var(--line)', borderRadius: '4px', overflow: 'hidden', background: '#fff' }}>
          <table className="ledger-table">
            <thead>
              <tr>
                <th>Invoice #</th>
                <th>PO Reference</th>
                <th className="text-right">Amount</th>
                <th>Due Date</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {invoices.map((inv: Invoice) => {
                const isOverdue = inv.paymentStatus === 'UNPAID' && new Date(inv.dueDate) < new Date();
                const displayStatus = isOverdue ? 'OVERDUE' : inv.paymentStatus;
                return (
                  <tr key={inv.id}>
                    <td style={{ fontFamily: '"IBM Plex Mono"', fontSize: '0.75rem', color: 'var(--ink-muted)' }}>
                      INV-{inv.id.toString().padStart(4, '0')}
                    </td>
                    <td style={{ fontFamily: '"IBM Plex Mono"', fontSize: '0.8rem' }}>
                      PO-{inv.purchaseOrderId.toString().padStart(4, '0')}
                    </td>
                    <td className="amount-col">{fmt(inv.amount)}</td>
                    <td style={{ fontSize: '0.8rem' }}>
                      {new Date(inv.dueDate).toLocaleDateString('en-US', { day: '2-digit', month: 'short', year: 'numeric' })}
                    </td>
                    <td><StampBadge status={displayStatus} /></td>
                    <td>
                      {inv.paymentStatus === 'UNPAID' && (
                        <button
                          id={`btn-pay-${inv.id}`}
                          onClick={() => payMutation.mutate(inv.id)}
                          disabled={payMutation.isPending}
                          style={{
                            background: 'transparent',
                            border: '1px solid var(--ledger-green)',
                            color: 'var(--ledger-green)',
                            borderRadius: '2px',
                            padding: '2px 8px',
                            fontSize: '0.7rem',
                            fontFamily: '"IBM Plex Mono", monospace',
                            fontWeight: 600,
                            cursor: 'pointer',
                          }}
                        >
                          Mark Paid
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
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
