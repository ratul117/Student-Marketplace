CREATE TABLE oauth_accounts (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    provider VARCHAR(30) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,
    user_email VARCHAR(254) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_oauth_provider_subject UNIQUE(provider, provider_subject),
    CONSTRAINT fk_oauth_user_email FOREIGN KEY(user_email) REFERENCES users(email) ON DELETE CASCADE
);
