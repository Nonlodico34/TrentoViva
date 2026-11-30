import type { BookingStatus, SpaceStatus } from '../../api/types'

const SPACE_LABELS: Record<SpaceStatus, { label: string; cls: string }> = {
  PENDING_VALIDATION: { label: 'In attesa di validazione', cls: 'bg-warning-subtle text-warning-emphasis' },
  FREE: { label: 'Validato', cls: 'bg-success-subtle text-success' },
  REJECTED: { label: 'Rifiutato', cls: 'bg-danger-subtle text-danger' },
  SUSPENDED: { label: 'Sospeso', cls: 'bg-secondary-subtle text-secondary' },
}

const BOOKING_LABELS: Record<BookingStatus, { label: string; cls: string }> = {
  PENDING_PAYMENT: { label: 'In attesa contratto/pagamento', cls: 'bg-warning-subtle text-warning-emphasis' },
  CONTRACT_ACCEPTED: { label: 'Contratto firmato', cls: 'bg-info-subtle text-info-emphasis' },
  PAID: { label: 'Confermata e Pagata', cls: 'bg-success-subtle text-success' },
  COMPLETED: { label: 'Completata', cls: 'bg-primary-subtle text-primary' },
  CANCELLED: { label: 'Annullata', cls: 'bg-secondary-subtle text-secondary' },
  REFUNDED: { label: 'Rimborsata', cls: 'bg-danger-subtle text-danger' },
}

export function SpaceStatusBadge({ status }: { status: SpaceStatus }) {
  const cfg = SPACE_LABELS[status]
  return <span className={`badge rounded-pill px-3 py-1 fw-medium ${cfg.cls}`}>{cfg.label}</span>
}

export function BookingStatusBadge({ status }: { status: BookingStatus }) {
  const cfg = BOOKING_LABELS[status]
  return <span className={`badge rounded-pill px-3 py-1 fw-medium ${cfg.cls}`}>{cfg.label}</span>
}