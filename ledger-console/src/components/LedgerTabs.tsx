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
        background: 'rgba(15, 22, 40, 0.75)',
        backdropFilter: 'blur(20px)',
        WebkitBackdropFilter: 'blur(20px)',
        borderBottom: '1px solid rgba(255,255,255,0.08)',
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
            padding: '1rem 1.25rem 0.9rem',
            textDecoration: 'none',
            fontFamily: '"Plus Jakarta Sans", sans-serif',
            fontWeight: isActive ? 600 : 500,
            fontSize: '0.85rem',
            color: isActive ? 'var(--ledger-green)' : 'var(--ink-muted)',
            borderBottom: isActive ? '2px solid var(--ledger-green)' : '2px solid transparent',
            textShadow: isActive ? '0 0 10px rgba(16, 185, 129, 0.3)' : 'none',
            transition: 'all 0.15s ease-in-out',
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
