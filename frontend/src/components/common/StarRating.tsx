interface StarRatingProps {
  rating?: number
  count?: number
}

export function StarRating({ rating, count }: StarRatingProps) {
  if (!rating || rating <= 0) {
    return <span className="text-secondary small">Nessuna recensione</span>
  }

  return (
    <span className="d-inline-flex align-items-center gap-1 fw-semibold small">
      <i className="bi bi-star-fill text-primary" />
      <span>{rating.toFixed(1)}</span>
      {typeof count === 'number' && <span className="text-secondary fw-normal">({count})</span>}
    </span>
  )
}