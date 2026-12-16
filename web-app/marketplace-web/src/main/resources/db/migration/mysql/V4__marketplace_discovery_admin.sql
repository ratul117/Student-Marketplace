ALTER TABLE users ADD COLUMN student_verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE products ADD COLUMN view_count BIGINT NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN featured BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE products ADD COLUMN scheduled_publish_at TIMESTAMP NULL;

CREATE TABLE recently_viewed (
    user_email VARCHAR(254) NOT NULL,
    product_id BIGINT NOT NULL,
    viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY(user_email, product_id),
    CONSTRAINT fk_recent_user FOREIGN KEY(user_email) REFERENCES users(email) ON DELETE CASCADE,
    CONSTRAINT fk_recent_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE CASCADE
);
CREATE INDEX ix_recent_viewed_user ON recently_viewed(user_email, viewed_at);

CREATE TABLE wishlist_alerts (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_email VARCHAR(254) NOT NULL,
    category VARCHAR(80) NOT NULL,
    max_price NUMERIC(12,2),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_wishlist_alert UNIQUE(user_email, category),
    CONSTRAINT fk_wishlist_alert_user FOREIGN KEY(user_email) REFERENCES users(email) ON DELETE CASCADE
);
