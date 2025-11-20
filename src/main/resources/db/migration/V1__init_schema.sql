CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255),
    full_name VARCHAR(255),
    avatar_url TEXT,
    phone_number VARCHAR(50),
    is_active BOOLEAN DEFAULT TRUE,
    email_verified BOOLEAN DEFAULT FALSE,
    oauth2_provider VARCHAR(50),
    oauth2_id VARCHAR(255),
    created_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP,
        last_login_at TIMESTAMP
    WITH
        TIME ZONE
);

CREATE TABLE groups (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    avatar_url TEXT,
    created_by UUID REFERENCES users (id),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE group_members (
    id UUID PRIMARY KEY,
    group_id UUID REFERENCES groups (id) ON DELETE CASCADE,
    user_id UUID REFERENCES users (id) ON DELETE CASCADE,
    role VARCHAR(50) DEFAULT 'MEMBER',
    joined_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP,
        invited_by UUID REFERENCES users (id),
        invitation_status VARCHAR(50) DEFAULT 'PENDING',
        invite_email VARCHAR(255),
        invite_token VARCHAR(255),
        invite_expires_at TIMESTAMP
    WITH
        TIME ZONE
);

CREATE TABLE expenses (
    id UUID PRIMARY KEY,
    group_id UUID REFERENCES groups (id) ON DELETE CASCADE,
    paid_by UUID REFERENCES users (id),
    amount NUMERIC(15, 2) NOT NULL,
    description VARCHAR(255),
    category VARCHAR(50),
    expense_date TIMESTAMP
    WITH
        TIME ZONE,
        receipt_image_url TEXT, -- we can store JSON array as text or JSONB in postgres
        notes TEXT,
        created_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE expense_splits (
    id UUID PRIMARY KEY,
    expense_id UUID REFERENCES expenses (id) ON DELETE CASCADE,
    user_id UUID REFERENCES users (id) ON DELETE CASCADE,
    share_amount NUMERIC(15, 2) NOT NULL,
    percentage NUMERIC(5, 2),
    is_settled BOOLEAN DEFAULT FALSE,
    settled_at TIMESTAMP
    WITH
        TIME ZONE
);

CREATE TABLE settlements (
    id UUID PRIMARY KEY,
    group_id UUID REFERENCES groups (id) ON DELETE CASCADE,
    from_user UUID REFERENCES users (id),
    to_user UUID REFERENCES users (id),
    amount NUMERIC(15, 2) NOT NULL,
    settlement_date TIMESTAMP
    WITH
        TIME ZONE,
        payment_method VARCHAR(50),
        notes TEXT,
        status VARCHAR(50) DEFAULT 'PENDING',
        created_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE messages (
    id UUID PRIMARY KEY,
    group_id UUID REFERENCES groups (id) ON DELETE CASCADE,
    sender_id UUID REFERENCES users (id),
    content TEXT,
    message_type VARCHAR(50) DEFAULT 'TEXT',
    attachment_url TEXT,
    is_deleted BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID REFERENCES users (id) ON DELETE CASCADE,
    type VARCHAR(50),
    content JSONB,
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP
    WITH
        TIME ZONE DEFAULT CURRENT_TIMESTAMP
);