interface EmptyStateProps {
  icon?: string;
  title: string;
  description: string;
  action?: React.ReactNode;
}

export function EmptyState({ icon = '📋', title, description, action }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center py-16 px-6 text-center">
      <div
        style={{ fontSize: '2.5rem', marginBottom: '1rem', opacity: 0.6 }}
        aria-hidden="true"
      >
        {icon}
      </div>
      <h3
        className="font-display font-semibold mb-2"
        style={{ fontSize: '1.1rem', color: 'var(--ink)' }}
      >
        {title}
      </h3>
      <p
        style={{
          color: 'var(--ink-muted)',
          fontSize: '0.9rem',
          maxWidth: '340px',
          lineHeight: 1.6,
          marginBottom: action ? '1.25rem' : 0,
        }}
      >
        {description}
      </p>
      {action}
    </div>
  );
}
