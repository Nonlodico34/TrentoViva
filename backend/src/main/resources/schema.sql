PRAGMA foreign_keys = ON;

-- Users
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT,
    oauth_provider TEXT NOT NULL DEFAULT 'LOCAL'
        CHECK (oauth_provider IN ('LOCAL', 'GOOGLE')),
    oauth_id TEXT,
    role TEXT NOT NULL
        CHECK (role IN ('CITIZEN', 'CREATOR', 'LANDLORD', 'ADMIN', 'PUBLIC_ENTITY')),
    full_name TEXT NOT NULL,
    phone TEXT,
    bio TEXT,
    avatar_url TEXT,
    tax_code_or_vat TEXT,
    is_deleted INTEGER NOT NULL DEFAULT 0 CHECK (is_deleted IN (0, 1)),
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

-- Commercial spaces
CREATE TABLE IF NOT EXISTS spaces (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    landlord_id INTEGER NOT NULL,
    title TEXT NOT NULL,
    description TEXT NOT NULL,
    address TEXT NOT NULL,
    neighborhood TEXT,
    latitude REAL NOT NULL,
    longitude REAL NOT NULL,
    area_sqm REAL NOT NULL CHECK (area_sqm > 0),
    daily_price REAL NOT NULL CHECK (daily_price > 0),
    category TEXT NOT NULL
        CHECK (category IN ('RETAIL', 'ART_GALLERY', 'FOOD_BEVERAGE', 'WORKSHOP', 'OFFICE_SHOWROOM', 'OTHER')),
    status TEXT NOT NULL DEFAULT 'PENDING_VALIDATION'
        CHECK (status IN ('PENDING_VALIDATION', 'FREE', 'REJECTED', 'SUSPENDED')),
    rejection_reason TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (landlord_id) REFERENCES users(id)
);

-- Space media and technical documents
CREATE TABLE IF NOT EXISTS space_media (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    space_id INTEGER NOT NULL,
    media_type TEXT NOT NULL
        CHECK (media_type IN ('PHOTO', 'FLOORPLAN_DOC')),
    file_url TEXT NOT NULL,
    file_size_bytes INTEGER NOT NULL CHECK (file_size_bytes > 0),
    uploaded_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (space_id) REFERENCES spaces(id) ON DELETE CASCADE
);

-- Flash bookings
CREATE TABLE IF NOT EXISTS bookings (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    space_id INTEGER NOT NULL,
    creator_id INTEGER NOT NULL,
    start_date TEXT NOT NULL,
    end_date TEXT NOT NULL,
    total_days INTEGER NOT NULL CHECK (total_days BETWEEN 1 AND 30),
    base_amount REAL NOT NULL,
    creator_fee REAL NOT NULL,
    landlord_fee REAL NOT NULL,
    total_charged_amount REAL NOT NULL,
    landlord_net_payout REAL NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING_PAYMENT'
        CHECK (status IN ('PENDING_PAYMENT', 'CONTRACT_ACCEPTED', 'PAID', 'COMPLETED', 'CANCELLED', 'REFUNDED')),
    expires_at TEXT,
    cancelled_at TEXT,
    cancellation_reason TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (space_id) REFERENCES spaces(id),
    FOREIGN KEY (creator_id) REFERENCES users(id)
);

-- Lease contracts
CREATE TABLE IF NOT EXISTS contracts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    booking_id INTEGER NOT NULL UNIQUE,
    contract_text TEXT NOT NULL,
    pdf_url TEXT,
    is_accepted INTEGER NOT NULL DEFAULT 0 CHECK (is_accepted IN (0, 1)),
    accepted_at TEXT,
    accepted_by_user_id INTEGER,
    accepted_ip TEXT,
    otp_code_hash TEXT,
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    FOREIGN KEY (accepted_by_user_id) REFERENCES users(id)
);

-- Stripe payments
CREATE TABLE IF NOT EXISTS payments (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    booking_id INTEGER NOT NULL UNIQUE,
    stripe_payment_intent_id TEXT NOT NULL UNIQUE,
    amount REAL NOT NULL,
    currency TEXT NOT NULL DEFAULT 'EUR'
        CHECK (currency IN ('EUR')),
    status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED', 'REFUNDED')),
    receipt_url TEXT,
    paid_at TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
);

-- Pop-up stores and events
CREATE TABLE IF NOT EXISTS events (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    booking_id INTEGER NOT NULL UNIQUE,
    creator_id INTEGER NOT NULL,
    space_id INTEGER NOT NULL,
    title TEXT NOT NULL,
    description TEXT NOT NULL,
    category TEXT NOT NULL
        CHECK (category IN ('POPUP_SHOP', 'EXHIBITION', 'WORKSHOP', 'TASTING', 'SOCIAL_EVENT', 'OTHER')),
    opening_hours TEXT NOT NULL,
    cover_image_url TEXT,
    is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    FOREIGN KEY (creator_id) REFERENCES users(id),
    FOREIGN KEY (space_id) REFERENCES spaces(id)
);

-- User event favorites
CREATE TABLE IF NOT EXISTS favorites (
    user_id INTEGER NOT NULL,
    event_id INTEGER NOT NULL,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    PRIMARY KEY (user_id, event_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE
);

-- Bidirectional reviews
CREATE TABLE IF NOT EXISTS reviews (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    booking_id INTEGER NOT NULL,
    author_id INTEGER NOT NULL,
    target_user_id INTEGER NOT NULL,
    space_id INTEGER NOT NULL,
    author_role TEXT NOT NULL
        CHECK (author_role IN ('CREATOR', 'LANDLORD')),
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    is_public INTEGER NOT NULL DEFAULT 1 CHECK (is_public IN (0, 1)),
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE (booking_id, author_id),
    FOREIGN KEY (booking_id) REFERENCES bookings(id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    FOREIGN KEY (target_user_id) REFERENCES users(id),
    FOREIGN KEY (space_id) REFERENCES spaces(id)
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_spaces_status ON spaces(status);
CREATE INDEX IF NOT EXISTS idx_bookings_space_dates ON bookings(space_id, start_date, end_date);
CREATE INDEX IF NOT EXISTS idx_bookings_status ON bookings(status);
CREATE INDEX IF NOT EXISTS idx_events_active ON events(is_active);
CREATE INDEX IF NOT EXISTS idx_reviews_space ON reviews(space_id);
CREATE INDEX IF NOT EXISTS idx_reviews_target ON reviews(target_user_id);