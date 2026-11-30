interface LogoProps {
  variant?: 'dark' | 'light'
  size?: number
  showText?: boolean
}

export function LogoTrentoViva({ variant = 'dark', size = 40, showText = true }: LogoProps) {
  const stroke = variant === 'light' ? '#FFFFFF' : '#3B6666'

  return (
    <span className="d-inline-flex align-items-center gap-2 text-decoration-none">
      <svg
        width={size}
        height={size}
        viewBox="0 0 64 64"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
      >
        <polygon
          points="32,4 58,19 58,45 32,60 6,45 6,19"
          stroke={stroke}
          strokeWidth="4"
          fill="none"
        />
        <polyline
          points="10,33 22,22 34,37 52,18"
          stroke={stroke}
          strokeWidth="3.5"
          strokeLinecap="round"
          strokeLinejoin="round"
          fill="none"
        />
      </svg>
      {showText && (
        <span
          className="fw-bold tracking-tight"
          style={{ color: stroke, letterSpacing: '0.04em', fontSize: '1.1rem' }}
        >
          TRENTO VIVA
        </span>
      )}
    </span>
  )
}