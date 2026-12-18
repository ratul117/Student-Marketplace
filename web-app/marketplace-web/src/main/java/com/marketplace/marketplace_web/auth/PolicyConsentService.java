package com.marketplace.marketplace_web.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PolicyConsentService {
    public static final String TERMS_VERSION = "2026-12-v1";
    public static final String PRIVACY_VERSION = "2026-12-v1";
    public static final String SESSION_ACCEPTED = "MARKETPLACE_POLICIES_ACCEPTED";
    private final JdbcTemplate jdbc;

    public PolicyConsentService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void record(String email, String source) {
        jdbc.update("insert into policy_consents(email,terms_version,privacy_version,consent_source) values (?,?,?,?)",
                email, TERMS_VERSION, PRIVACY_VERSION, source);
    }
}