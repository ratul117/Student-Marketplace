CREATE TABLE saved_products (
    user_email VARCHAR(254) NOT NULL,
    product_id BIGINT NOT NULL,
    saved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(user_email, product_id),
    CONSTRAINT fk_saved_user FOREIGN KEY(user_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_saved_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE CASCADE
);
CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    recipient_email VARCHAR(254) NOT NULL,
    type VARCHAR(40) NOT NULL,
    product_id BIGINT,
    product_name VARCHAR(120),
    message VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_notification_recipient FOREIGN KEY(recipient_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_notification_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE SET NULL
);
CREATE INDEX ix_notifications_inbox ON notifications(recipient_email, is_read, created_at);
CREATE TABLE user_blocks (
    blocker_email VARCHAR(254) NOT NULL,
    blocked_email VARCHAR(254) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(blocker_email, blocked_email),
    CONSTRAINT fk_block_actor FOREIGN KEY(blocker_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_block_target FOREIGN KEY(blocked_email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE TABLE user_reports (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    reporter_email VARCHAR(254) NOT NULL,
    reported_email VARCHAR(254) NOT NULL,
    product_id BIGINT,
    reason VARCHAR(120) NOT NULL,
    details VARCHAR(3000),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_report_reporter FOREIGN KEY(reporter_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_report_target FOREIGN KEY(reported_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_report_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE SET NULL
);
CREATE TABLE seller_reviews (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    reviewer_email VARCHAR(254) NOT NULL,
    rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5),
    comment VARCHAR(600),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_review_buyer_product UNIQUE(product_id, reviewer_email),
    CONSTRAINT fk_review_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_user FOREIGN KEY(reviewer_email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE TABLE chat_messages (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    sender_email VARCHAR(254) NOT NULL,
    recipient_email VARCHAR(254) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    message_type VARCHAR(20) NOT NULL DEFAULT 'TEXT',
    attachment_path VARCHAR(1000),
    offer_amount NUMERIC(12,2),
    CONSTRAINT fk_chat_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_sender FOREIGN KEY(sender_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_chat_recipient FOREIGN KEY(recipient_email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE INDEX ix_chat_thread ON chat_messages(product_id, created_at);
CREATE INDEX ix_chat_inbox ON chat_messages(recipient_email, is_read);
CREATE TABLE chat_presence (
    email VARCHAR(254) PRIMARY KEY,
    last_seen_epoch BIGINT NOT NULL DEFAULT 0,
    typing_until_epoch BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_presence_user FOREIGN KEY(email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE TABLE support_messages (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sender_email VARCHAR(254) NOT NULL,
    recipient_email VARCHAR(254) NOT NULL,
    message VARCHAR(3000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_support_sender FOREIGN KEY(sender_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_support_recipient FOREIGN KEY(recipient_email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE TABLE admin_audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor_email VARCHAR(254) NOT NULL,
    action VARCHAR(200) NOT NULL,
    target_type VARCHAR(60),
    target_ref VARCHAR(254),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_actor FOREIGN KEY(actor_email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE TABLE account_activity (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    event VARCHAR(200) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activity_user FOREIGN KEY(email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE TABLE marketplace_orders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    buyer_email VARCHAR(254) NOT NULL,
    seller_email VARCHAR(254) NOT NULL,
    amount NUMERIC(12,2) NOT NULL CHECK(amount > 0),
    payment_method VARCHAR(80) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    provider_transaction_id VARCHAR(120) UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at TIMESTAMP,
    CONSTRAINT fk_order_product FOREIGN KEY(product_id) REFERENCES products(id),
    CONSTRAINT fk_order_buyer FOREIGN KEY(buyer_email) REFERENCES users(email),
    CONSTRAINT fk_order_seller FOREIGN KEY(seller_email) REFERENCES users(email)
);
CREATE INDEX ix_orders_buyer ON marketplace_orders(buyer_email, created_at);
CREATE INDEX ix_orders_seller ON marketplace_orders(seller_email, created_at);
CREATE TABLE legacy_import_log (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    source_fingerprint VARCHAR(128) NOT NULL UNIQUE,
    imported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    imported_by VARCHAR(254) NOT NULL,
    row_count BIGINT NOT NULL DEFAULT 0
);
