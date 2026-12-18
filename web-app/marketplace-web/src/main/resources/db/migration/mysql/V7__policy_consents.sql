CREATE TABLE policy_consents (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    terms_version VARCHAR(40) NOT NULL,
    privacy_version VARCHAR(40) NOT NULL,
    consent_source VARCHAR(24) NOT NULL,
    accepted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_policy_consent_user FOREIGN KEY(email) REFERENCES users(email) ON DELETE CASCADE
);
CREATE INDEX ix_policy_consent_user ON policy_consents(email, accepted_at);