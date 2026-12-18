package com.marketplace.marketplace_web.auth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class LoginDeviceTracker {
    private static final String DEVICE_COOKIE = "student-marketplace-device-key";
    private final JdbcTemplate jdbc;

    public LoginDeviceTracker(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void recordSuccessfulSignIn(HttpServletRequest request, String email, String submittedKey) {
        String key = submittedKey;
        if (key == null || key.isBlank()) {
            Cookie[] cookies = request.getCookies();
            if (cookies != null) {
                for (Cookie cookie : cookies) {
                    if (DEVICE_COOKIE.equals(cookie.getName())) {
                        key = cookie.getValue();
                        break;
                    }
                }
            }
        }
        if (key == null || key.length() < 20 || key.length() > 100) return;

        String hash = sha256(key);
        Integer known = jdbc.queryForObject(
                "select count(*) from user_login_devices where lower(email)=lower(?) and device_key_hash=?",
                Integer.class, email, hash);
        String agent = request.getHeader("User-Agent");
        if (agent == null || agent.isBlank()) agent = "Browser";
        agent = agent.substring(0, Math.min(agent.length(), 170));

        if (known == null || known == 0) {
            jdbc.update("insert into user_login_devices(email,device_key_hash,device_label) values (?,?,?)", email, hash, agent);
            Integer alerts = jdbc.queryForObject(
                    "select case when security_alerts_enabled then 1 else 0 end from users where lower(email)=lower(?)",
                    Integer.class, email);
            if (alerts != null && alerts == 1) {
                jdbc.update("insert into notifications(recipient_email,type,message) values (?,?,?)",
                        email, "SECURITY_ALERT", "A sign-in was made from a new device. If this was not you, change your password.");
            }
        } else {
            jdbc.update("update user_login_devices set device_label=?,last_seen=current_timestamp where lower(email)=lower(?) and device_key_hash=?",
                    agent, email, hash);
        }
    }

    private String sha256(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte value : digest) result.append(String.format("%02x", value));
            return result.toString();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}