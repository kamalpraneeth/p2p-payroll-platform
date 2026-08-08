import type { ApiError } from './types';
import { PROCUREMENT_BASE_URL, INVOICE_BASE_URL, PAYROLL_BASE_URL } from './config';

// ─── Generic fetch helper ─────────────────────────────────────────────────

async function apiFetch<T>(url: string, options?: RequestInit): Promise<T> {
  const res = await fetch(url, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options?.headers ?? {}),
    },
  });

  if (!res.ok) {
    // Try to parse structured backend error
    let errBody: ApiError | undefined;
    try {
      errBody = await res.json();
    } catch {
      // ignore parse failures
    }
    const err = new Error(errBody?.message ?? `HTTP ${res.status}`);
    (err as any).apiError = errBody;
    (err as any).status = res.status;
    throw err;
  }

  // 204 No Content or empty body
  const text = await res.text();
  return text ? JSON.parse(text) : (undefined as unknown as T);
}

// ─── Procurement Service ──────────────────────────────────────────────────
import type {
  PurchaseOrder, Vendor,
  CreatePORequest, CreateInvoiceRequest,
  Invoice, Employee, PayrollRun,
  CreateEmployeeRequest, RunPayrollRequest,
} from './types';

// Purchase Orders
export const fetchPurchaseOrders = (): Promise<PurchaseOrder[]> =>
  apiFetch(`${PROCUREMENT_BASE_URL}/api/purchase-orders`);

export const fetchPurchaseOrdersByStatus = (status: string): Promise<PurchaseOrder[]> =>
  apiFetch(`${PROCUREMENT_BASE_URL}/api/purchase-orders?status=${status}`);

export const fetchPurchaseOrderById = (id: number): Promise<PurchaseOrder> =>
  apiFetch(`${PROCUREMENT_BASE_URL}/api/purchase-orders/${id}`);

export const createPurchaseOrder = (data: CreatePORequest): Promise<PurchaseOrder> =>
  apiFetch(`${PROCUREMENT_BASE_URL}/api/purchase-orders`, {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const approvePurchaseOrder = (id: number): Promise<PurchaseOrder> =>
  apiFetch(`${PROCUREMENT_BASE_URL}/api/purchase-orders/${id}/approve`, {
    method: 'POST',
  });

export const rejectPurchaseOrder = (id: number): Promise<PurchaseOrder> =>
  apiFetch(`${PROCUREMENT_BASE_URL}/api/purchase-orders/${id}/reject`, {
    method: 'POST',
  });

// Vendors
export const fetchVendors = (): Promise<Vendor[]> =>
  apiFetch(`${PROCUREMENT_BASE_URL}/api/vendors`);

// ─── Invoice Finance Service ──────────────────────────────────────────────

export const fetchInvoices = (): Promise<Invoice[]> =>
  apiFetch(`${INVOICE_BASE_URL}/api/invoices`);

export const fetchInvoiceById = (id: number): Promise<Invoice> =>
  apiFetch(`${INVOICE_BASE_URL}/api/invoices/${id}`);

export const createInvoice = (data: CreateInvoiceRequest): Promise<Invoice> =>
  apiFetch(`${INVOICE_BASE_URL}/api/invoices`, {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const markInvoiceAsPaid = (id: number): Promise<Invoice> =>
  apiFetch(`${INVOICE_BASE_URL}/api/invoices/${id}/pay`, {
    method: 'POST',
  });

// ─── Payroll Service ──────────────────────────────────────────────────────

export const fetchEmployees = (): Promise<Employee[]> =>
  apiFetch(`${PAYROLL_BASE_URL}/api/employees`);

export const fetchEmployeeById = (id: number): Promise<Employee> =>
  apiFetch(`${PAYROLL_BASE_URL}/api/employees/${id}`);

export const createEmployee = (data: CreateEmployeeRequest): Promise<Employee> =>
  apiFetch(`${PAYROLL_BASE_URL}/api/employees`, {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const runPayroll = (data: RunPayrollRequest): Promise<PayrollRun> =>
  apiFetch(`${PAYROLL_BASE_URL}/api/payroll/run`, {
    method: 'POST',
    body: JSON.stringify(data),
  });

export const fetchPayslips = (employeeId: number): Promise<PayrollRun[]> =>
  apiFetch(`${PAYROLL_BASE_URL}/api/payroll/${employeeId}/payslips`);

// Clear/Reset all microservices databases
export const clearAllData = async (): Promise<void> => {
  await Promise.allSettled([
    fetch(`${PROCUREMENT_BASE_URL}/api/purchase-orders/clear`, { method: 'DELETE' }),
    fetch(`${INVOICE_BASE_URL}/api/invoices/clear`, { method: 'DELETE' }),
    fetch(`${PAYROLL_BASE_URL}/api/employees/clear`, { method: 'DELETE' }),
  ]);
};
