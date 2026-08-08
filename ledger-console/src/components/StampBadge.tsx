import { motion } from 'framer-motion';
import type { POStatus, PaymentStatus } from '../types';

type BadgeStatus = POStatus | PaymentStatus;

interface StampBadgeProps {
  status: BadgeStatus;
  size?: 'sm' | 'md';
}

const CONFIG: Record<BadgeStatus, {
  label: string;
  bg: string;
  border: string;
  text: string;
  rotate: string;
}> = {
  APPROVED: {
    label: 'APPROVED',
    bg: 'var(--ledger-green-light, #EAF3EF)',
    border: 'var(--ledger-green)',
    text: 'var(--ledger-green)',
    rotate: '-1.5deg',
  },
  PAID: {
    label: 'PAID',
    bg: 'var(--ledger-green-light, #EAF3EF)',
    border: 'var(--ledger-green)',
    text: 'var(--ledger-green)',
    rotate: '1.2deg',
  },
  PENDING_APPROVAL: {
    label: 'PENDING',
    bg: 'var(--gold-ink-light, #F8F2E8)',
    border: 'var(--gold-ink)',
    text: 'var(--gold-ink)',
    rotate: '-0.8deg',
  },
  UNPAID: {
    label: 'UNPAID',
    bg: 'var(--gold-ink-light, #F8F2E8)',
    border: 'var(--gold-ink)',
    text: 'var(--gold-ink)',
    rotate: '1deg',
  },
  OVERDUE: {
    label: 'OVERDUE',
    bg: 'var(--stamp-red-light, #F9EAE6)',
    border: 'var(--stamp-red)',
    text: 'var(--stamp-red)',
    rotate: '-1.8deg',
  },
  REJECTED: {
    label: 'REJECTED',
    bg: 'var(--stamp-red-light, #F9EAE6)',
    border: 'var(--stamp-red)',
    text: 'var(--stamp-red)',
    rotate: '1.5deg',
  },
  DRAFT: {
    label: 'DRAFT',
    bg: 'rgba(212,207,198,0.4)',
    border: 'var(--line)',
    text: 'var(--ink-muted, #5A6270)',
    rotate: '0deg',
  },
};

/**
 * StampBadge — the signature visual element of Ledger Console.
 *
 * Renders status values with a slight rotation, border, and Framer Motion
 * scale+rotate entrance. Respects prefers-reduced-motion via Framer Motion's
 * built-in support (returns immediate state when motion is reduced).
 */
export function StampBadge({ status, size = 'sm' }: StampBadgeProps) {
  const cfg = CONFIG[status] ?? CONFIG['DRAFT'];
  const isSmall = size === 'sm';

  return (
    <motion.span
      initial={{ scale: 0.7, rotate: 0, opacity: 0 }}
      animate={{
        scale: 1,
        rotate: cfg.rotate.replace('deg', ''),
        opacity: 1,
      }}
      transition={{ type: 'spring', stiffness: 400, damping: 22, mass: 0.6 }}
      style={{
        display: 'inline-block',
        backgroundColor: cfg.bg,
        border: `1.5px solid ${cfg.border}`,
        color: cfg.text,
        transform: `rotate(${cfg.rotate})`,
        fontFamily: '"IBM Plex Mono", monospace',
        fontWeight: 600,
        letterSpacing: '0.06em',
        fontSize: isSmall ? '0.625rem' : '0.7rem',
        padding: isSmall ? '1px 6px' : '2px 8px',
        borderRadius: '2px',
        userSelect: 'none',
        whiteSpace: 'nowrap',
      }}
    >
      {cfg.label}
    </motion.span>
  );
}
