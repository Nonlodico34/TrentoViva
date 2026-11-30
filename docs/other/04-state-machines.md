# Entity State Machines

State transition specifications for core domain entities in **Trento Viva** (excluding Gamification).

---

## 1. Commercial Space (`SpaceStatus`)

Defines the lifecycle of a commercial space from Landlord submission to public availability and moderation.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING_VALIDATION : POST /api/spaces (Landlord)
    PENDING_VALIDATION --> FREE : PATCH /api/admin/spaces/{id}/validate (approved=true)
    PENDING_VALIDATION --> REJECTED : PATCH /api/admin/spaces/{id}/validate (approved=false)
    REJECTED --> PENDING_VALIDATION : PUT /api/spaces/{id} (Landlord fixes data)
    FREE --> SUSPENDED : PUT /api/spaces/{id} (Landlord suspends listing)
    SUSPENDED --> FREE : PUT /api/spaces/{id} (Landlord reactivates listing)
    FREE --> [*] : DELETE /api/spaces/{id}
    SUSPENDED --> [*] : DELETE /api/spaces/{id}
    REJECTED --> [*] : DELETE /api/spaces/{id}
```

### Transition Guards & Rules
- **`[*] → PENDING_VALIDATION`**: New listings are hidden from the public map (`GET /api/spaces`) until approved by an `ADMIN`.
- **`PENDING_VALIDATION → REJECTED`**: Requires a non-empty `rejectionReason`.
- **`REJECTED → PENDING_VALIDATION`**: Editing a rejected listing resets its status and clears `rejectionReason` so it re-enters the admin queue.
- **`FREE ↔ SUSPENDED`**: Only the owning `LANDLORD` can toggle visibility; active/paid bookings are unaffected by suspension.
- **`DELETE`**: Blocked (`409 Conflict`) if the space has future `PAID` or `CONTRACT_ACCEPTED` bookings.

---

## 2. Flash Booking (`BookingStatus`)

Defines the transactional lifecycle of a 1–30 day flash lease, enforcing contract acceptance prior to payment and preventing double-booking.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING_PAYMENT : POST /api/bookings (Creator)
    PENDING_PAYMENT --> CONTRACT_ACCEPTED : POST /api/bookings/{id}/contract/accept
    PENDING_PAYMENT --> CANCELLED : Timeout / POST /api/bookings/{id}/cancel
    CONTRACT_ACCEPTED --> PAID : Stripe Webhook (payment_intent.succeeded)
    CONTRACT_ACCEPTED --> CANCELLED : Payment failed / POST /api/bookings/{id}/cancel
    PAID --> COMPLETED : End date passed (derived on read)
    PAID --> REFUNDED : POST /api/bookings/{id}/cancel (eligible refund)
    COMPLETED --> [*]
    CANCELLED --> [*]
    REFUNDED --> [*]
```

### Transition Guards & Rules
- **Flash Lease Duration (1–30 days)**: Bookings must span between 1 and 30 inclusive days (400 Bad Request if exceeded).
- **Self-Booking Guard**: A user holding both `LANDLORD` and `CREATOR` roles cannot book their own space (`400 SELF_BOOKING_NOT_ALLOWED`).
- **Anti-Overbooking Lock & 30-Min Expiration**: Dates are blocked against overlapping requests (`409 Conflict`) while a booking is in `PENDING_PAYMENT`, `CONTRACT_ACCEPTED`, `PAID`, or `COMPLETED`. Unpaid bookings in `PENDING_PAYMENT` or `CONTRACT_ACCEPTED` automatically expire after 30 minutes (`expires_at`), transitioning to `CANCELLED` and releasing the calendar dates.
- **`PENDING_PAYMENT → CONTRACT_ACCEPTED`**: Supports 6-digit OTP verification (`POST /api/bookings/{id}/contract/otp` stores a BCrypt hash in `contracts.otp_code_hash`) followed by `POST /api/bookings/{id}/contract/accept` with `accepted = true` and `otpCode`; records `accepted_at` and `accepted_ip`.
- **`CONTRACT_ACCEPTED → PAID`**: Triggered asynchronously by Stripe webhook (`payment_intent.succeeded`), which consolidates the final contract PDF and unlocks `POST /api/events`.
- **`PAID → COMPLETED`**: Unlocks bidirectional reviews (`POST /api/bookings/{id}/reviews`) for both `CREATOR` and `LANDLORD`.
- **`PAID → REFUNDED`**: Cancelling a paid booking (permitted at least 48h prior to `start_date`) triggers a Stripe refund, frees the calendar dates, and automatically hides any linked public event (`events.is_active = 0`).