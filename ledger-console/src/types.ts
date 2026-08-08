// ─── Shared types matching backend DTOs ──────────────────────────────────

export type POStatus = 'DRAFT' | 'PENDING_APPROVAL' | 'APPROVED' | 'REJECTED';
export type PaymentStatus = 'UNPAID' | 'PAID' | 'OVERDUE';

export interface PurchaseOrder {
  id: number;
  vendorName: string;
  amount: number;
  status: POStatus;
  createdDate: string;
}

export interface Vendor {
  id: number;
  name: string;
  taxId: string;
  bankDetails?: string;
}

export interface Invoice {
  id: number;
  purchaseOrderId: number;
  amount: number;
  dueDate: string;
  paymentStatus: PaymentStatus;
  createdDate: string;
}

export interface Employee {
  id: number;
  name: string;
  department: string;
  baseSalary: number;
}

export interface PayrollRun {
  id: number;
  employeeId: number;
  month: string;
  grossPay: number;
  deductions: number;
  netPay: number;
  processedAt: string;
}

export interface ApiError {
  status: number;
  error: string;
  message: string;
  timestamp: string;
  path: string;
}

// ─── Request types ────────────────────────────────────────────────────────
export interface CreatePORequest {
  vendorName: string;
  amount: number;
}

export interface CreateInvoiceRequest {
  purchaseOrderId: number;
  amount: number;
  dueDate: string;
}

export interface CreateEmployeeRequest {
  name: string;
  department: string;
  baseSalary: number;
}

export interface RunPayrollRequest {
  employeeId: number;
  month: string; // YYYY-MM
}
