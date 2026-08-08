// ─── Backend API base URLs ────────────────────────────────────────────────
// Override these via .env.local for Docker / staging environments
export const PROCUREMENT_BASE_URL =
  import.meta.env.VITE_PROCUREMENT_URL ?? 'http://localhost:8081';

export const INVOICE_BASE_URL =
  import.meta.env.VITE_INVOICE_URL ?? 'http://localhost:8082';

export const PAYROLL_BASE_URL =
  import.meta.env.VITE_PAYROLL_URL ?? 'http://localhost:8083';
