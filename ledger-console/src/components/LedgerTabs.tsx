import { NavLink } from 'react-router-dom';

const TABS = [
  { to: '/',             label: 'Overview',     icon: '◈' },
  { to: '/procurement',  label: 'Procurement',  icon: '◉' },
  { to: '/invoices',     label: 'Invoices',     icon: '◎' },
  { to: '/payroll',      label: 'Payroll',      icon: '◍' },
];

/**
 * LedgerTabs — tab navigation styled as physical ledger tabs.
 * Framer Motion handles the active-tab transition underline.
 */
export function LedgerTabs() {
  return (
    <nav
      role="navigation"
      aria-label="Main navigation"
      style={{
        background: 'var(--paper)',
        borderBottom: '1px solid var(--line)',
        display: 'flex',
        padding: '0 2rem',
        overflowX: 'auto',
      }}
    >
      {TABS.map(tab => (
        <NavLink
          key={tab.to}
          to={tab.to}
          end={tab.to === '/'}
          style={({ isActive }: { isActive: boolean }) => ({
            display: 'flex',
            alignItems: 'center',
            gap: '0.4rem',
            padding: '0.875rem 1.25rem 0.8rem',
            textDecoration: 'none',
            fontFamily: '"Inter", sans-serif',
            fontWeight: isActive ? 600 : 400,
            fontSize: '0.85rem',
            color: isActive ? 'var(--ledger-green)' : 'var(--ink-muted, #5A6270)',
            borderBottom: isActive ? '2px solid var(--ledger-green)' : '2px solid transparent',
            transition: 'color 0.15s, border-color 0.15s',
            whiteSpace: 'nowrap',
            position: 'relative',
          })}
        >
          <span aria-hidden="true" style={{ fontSize: '0.75rem', opacity: 0.7 }}>
            {tab.icon}
          </span>
          {tab.label}
        </NavLink>
      ))}
    </nav>
  );
}
