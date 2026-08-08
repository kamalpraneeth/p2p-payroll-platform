interface InlineErrorProps {
  message: string;
  title?: string;
}

/**
 * InlineError — shows precise API error explanations inline.
 * Never uses a generic "Something went wrong" message.
 */
export function InlineError({ message, title = 'Could not complete this action' }: InlineErrorProps) {
  return (
    <div
      role="alert"
      style={{
        display: 'flex',
        gap: '0.75rem',
        alignItems: 'flex-start',
        padding: '0.875rem 1rem',
        background: 'var(--stamp-red-light, #F9EAE6)',
        border: '1px solid var(--stamp-red)',
        borderRadius: '4px',
        marginBottom: '1rem',
      }}
    >
      <span style={{ fontSize: '1rem', marginTop: '1px' }} aria-hidden="true">⚠</span>
      <div>
        <div
          style={{
            fontWeight: 600,
            fontSize: '0.8rem',
            color: 'var(--stamp-red)',
            marginBottom: '0.2rem',
            fontFamily: '"IBM Plex Mono", monospace',
            letterSpacing: '0.04em',
          }}
        >
          {title}
        </div>
        <div style={{ fontSize: '0.875rem', color: 'var(--ink)', lineHeight: 1.5 }}>
          {message}
        </div>
      </div>
    </div>
  );
}
