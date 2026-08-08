import { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { motion, AnimatePresence } from 'framer-motion';
import {
  fetchPurchaseOrders, createPurchaseOrder,
  approvePurchaseOrder, rejectPurchaseOrder,
} from '../api';
import type { PurchaseOrder, CreatePORequest } from '../types';
import { StampBadge } from '../components/StampBadge';
import { EmptyState } from '../components/EmptyState';
import { InlineError } from '../components/InlineError';

export function ProcurementPage() {
  const qc = useQueryClient();
  const [showForm, setShowForm] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const { data: pos = [], isLoading } = useQuery<PurchaseOrder[]>({
    queryKey: ['purchase-orders'],
    queryFn: fetchPurchaseOrders,
  });

  const createMutation = useMutation({
    mutationFn: createPurchaseOrder,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['purchase-orders'] });
      setShowForm(false);
      setFormError(null);
    },
    onError: (err: any) => {
      setFormError(err.apiError?.message ?? err.message);
    },
  });

  const approveMutation = useMutation({
    mutationFn: approvePurchaseOrder,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['purchase-orders'] });
      setActionError(null);
    },
    onError: (err: any) => {
      setActionError(err.apiError?.message ?? err.message);
    },
  });

  const rejectMutation = useMutation({
    mutationFn: rejectPurchaseOrder,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['purchase-orders'] });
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
    const req: CreatePORequest = {
      vendorName: fd.get('vendorName') as string,
      amount: parseFloat(fd.get('amount') as string),
    };
    createMutation.mutate(req);
  };

  const fmt = (n: number) =>
    new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(n);

  return (
    <div style={{ padding: '2rem', maxWidth: '1100px', margin: '0 auto' }}>
      {/* Page header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1.5rem' }}>
        <div>
          <h1 className="font-display" style={{ fontSize: '1.75rem', fontWeight: 700, color: 'var(--ink)' }}>
            Procurement Book
          </h1>
          <p style={{ color: 'var(--ink-muted)', fontSize: '0.875rem', marginTop: '0.25rem' }}>
            Purchase Orders — raise, review, and approve
          </p>
        </div>
        <button
          id="btn-new-po"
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
          {showForm ? '✕ Cancel' : '+ New PO'}
        </button>
      </div>

      {/* Action error */}
      {actionError && <InlineError message={actionError} />}

      {/* Create Form */}
      <AnimatePresence>
        {showForm && (
          <motion.div
            key="po-form"
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            style={{ overflow: 'hidden', marginBottom: '1.5rem' }}
          >
            <div
              style={{
                border: '1px solid var(--line)',
                borderTop: '3px solid var(--ledger-green)',
                borderRadius: '4px',
                padding: '1.5rem',
                background: '#fff',
              }}
            >
              <h2 style={{ fontSize: '0.9rem', fontWeight: 600, marginBottom: '1rem', color: 'var(--ink)' }}>
                Raise Purchase Order
              </h2>
              {formError && <InlineError message={formError} />}
              <form onSubmit={handleCreate}>
                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginBottom: '1rem' }}>
                  <div>
                    <label style={labelStyle} htmlFor="po-vendor">Vendor Name</label>
                    <input
                      id="po-vendor"
                      name="vendorName"
                      required
                      placeholder="e.g. Acme Corp"
                      style={inputStyle}
                    />
                  </div>
                  <div>
                    <label style={labelStyle} htmlFor="po-amount">Amount (USD)</label>
                    <input
                      id="po-amount"
                      name="amount"
                      type="number"
                      min="0.01"
                      step="0.01"
                      required
                      placeholder="e.g. 12500.00"
                      style={{ ...inputStyle, fontFamily: '"IBM Plex Mono", monospace' }}
                    />
                    <p style={{ fontSize: '0.7rem', color: 'var(--ink-muted)', marginTop: '0.25rem' }}>
                      ≤ $10,000 auto-approves · &gt; $10,000 requires approval
                    </p>
                  </div>
                </div>
                <button
                  id="btn-submit-po"
                  type="submit"
                  disabled={createMutation.isPending}
                  style={submitBtnStyle}
                >
                  {createMutation.isPending ? 'Submitting…' : 'Submit Purchase Order'}
                </button>
              </form>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Table */}
      {isLoading ? (
        <LoadingRows />
      ) : pos.length === 0 ? (
        <EmptyState
          icon="📋"
          title="No purchase orders yet"
          description="Raise your first Purchase Order using the button above. Orders under $10,000 are auto-approved; larger orders will need a second-level sign-off."
        />
      ) : (
        <div style={{ border: '1px solid var(--line)', borderRadius: '4px', overflow: 'hidden', background: '#fff' }}>
          <table className="ledger-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Vendor</th>
                <th className="text-right">Amount</th>
                <th>Status</th>
                <th>Created</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {pos.map((po: PurchaseOrder) => (
                <tr key={po.id}>
                  <td style={{ fontFamily: '"IBM Plex Mono"', fontSize: '0.75rem', color: 'var(--ink-muted)' }}>
                    #{po.id.toString().padStart(4, '0')}
                  </td>
                  <td style={{ fontWeight: 500 }}>{po.vendorName}</td>
                  <td className="amount-col">{fmt(po.amount)}</td>
                  <td><StampBadge status={po.status} /></td>
                  <td style={{ fontSize: '0.8rem', color: 'var(--ink-muted)' }}>
                    {new Date(po.createdDate).toLocaleDateString('en-US', { day: '2-digit', month: 'short', year: 'numeric' })}
                  </td>
                  <td>
                    {po.status === 'PENDING_APPROVAL' && (
                      <div style={{ display: 'flex', gap: '0.5rem' }}>
                        <ActionBtn
                          id={`btn-approve-${po.id}`}
                          label="Approve"
                          color="var(--ledger-green)"
                          onClick={() => approveMutation.mutate(po.id)}
                          loading={approveMutation.isPending}
                        />
                        <ActionBtn
                          id={`btn-reject-${po.id}`}
                          label="Reject"
                          color="var(--stamp-red)"
                          onClick={() => rejectMutation.mutate(po.id)}
                          loading={rejectMutation.isPending}
                        />
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function ActionBtn({ id, label, color, onClick, loading }: {
  id: string; label: string; color: string; onClick: () => void; loading: boolean;
}) {
  return (
    <button
      id={id}
      onClick={onClick}
      disabled={loading}
      style={{
        background: 'transparent',
        border: `1px solid ${color}`,
        color,
        borderRadius: '2px',
        padding: '2px 8px',
        fontSize: '0.7rem',
        fontFamily: '"IBM Plex Mono", monospace',
        fontWeight: 600,
        cursor: 'pointer',
        letterSpacing: '0.05em',
      }}
    >
      {label}
    </button>
  );
}

function LoadingRows() {
  return (
    <div style={{ border: '1px solid var(--line)', borderRadius: '4px', background: '#fff', padding: '2rem' }}>
      {[1,2,3].map(i => (
        <div key={i} style={{ height: '40px', background: 'var(--line)', borderRadius: '3px', marginBottom: '8px', opacity: 0.5 - i * 0.1 }} />
      ))}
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
};

const submitBtnStyle: React.CSSProperties = {
  background: 'var(--ledger-green)',
  color: '#fff',
  border: 'none',
  borderRadius: '3px',
  padding: '0.7rem 1.5rem',
  fontFamily: '"IBM Plex Mono", monospace',
  fontSize: '0.75rem',
  fontWeight: 600,
  cursor: 'pointer',
  letterSpacing: '0.04em',
};
