CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(3000) NOT NULL,
    price NUMERIC(12,2) NOT NULL CHECK (price > 0),
    category VARCHAR(80) NOT NULL,
    seller_email VARCHAR(254) NOT NULL,
    is_sold BOOLEAN NOT NULL DEFAULT FALSE,
    buyer_email VARCHAR(254),
    image_path VARCHAR(1000),
    payment_method VARCHAR(80),
    sold_at TIMESTAMP,
    product_condition VARCHAR(40) NOT NULL DEFAULT 'Good',
    negotiable BOOLEAN NOT NULL DEFAULT FALSE,
    custom_attributes VARCHAR(2000),
    video_path VARCHAR(1000),
    listing_state VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    listing_status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    expires_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_seller FOREIGN KEY (seller_email) REFERENCES users(email),
    CONSTRAINT fk_products_buyer FOREIGN KEY (buyer_email) REFERENCES users(email)
);
CREATE INDEX ix_products_browse ON products(listing_state, is_sold, category, created_at);
CREATE INDEX ix_products_seller ON products(seller_email, created_at);

CREATE TABLE product_images (
    product_id BIGINT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    image_path VARCHAR(1000) NOT NULL,
    PRIMARY KEY(product_id, sort_order),
    CONSTRAINT fk_product_images_product FOREIGN KEY(product_id) REFERENCES products(id) ON DELETE CASCADE
);
