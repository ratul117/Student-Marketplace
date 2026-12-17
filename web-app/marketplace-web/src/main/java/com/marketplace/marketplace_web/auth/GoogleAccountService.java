package com.marketplace.marketplace_web.auth;

import com.marketplace.marketplace_web.user.User;
import com.marketplace.marketplace_web.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Optional;

@Service
public class GoogleAccountService {
    public record GoogleIdentity(String subject, String email, String name) {}

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String adminEmail;
    private final SecureRandom random = new SecureRandom();

    public GoogleAccountService(JdbcTemplate jdbc, UserRepository users, PasswordEncoder passwords,
                                @Value("${marketplace.admin-email:admin01@email.com}") String adminEmail) {
        this.jdbc = jdbc;
        this.users = users;
        this.passwords = passwords;
        this.adminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByGoogleSubject(String subject) {
        return jdbc.query("select user_email from oauth_accounts where provider='google' and provider_subject=?",
                rs -> rs.next() ? users.findByEmailIgnoreCase(rs.getString(1)) : Optional.empty(), subject);
    }

    @Transactional
    public User signInOrLink(GoogleIdentity identity) {
        Optional<User> linked = findByGoogleSubject(identity.subject());
        if (linked.isPresent()) return linked.get();

        Optional<User> existing = users.findByEmailIgnoreCase(identity.email());
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.isDisabled()) throw new IllegalArgumentException("This account is disabled. Contact the marketplace admin.");
            jdbc.update("insert into oauth_accounts(provider,provider_subject,user_email) values ('google',?,?)",
                    identity.subject(), user.getEmail());
            return user;
        }
        return null;
    }

    @Transactional
    public User completeRegistration(GoogleIdentity identity, String studentId) {
        String cleanStudentId = studentId == null ? "" : studentId.trim();
        if (cleanStudentId.isBlank() || cleanStudentId.length() > 50)
            throw new IllegalArgumentException("Enter a Student ID between 1 and 50 characters.");
        if (identity.email().equalsIgnoreCase(adminEmail))
            throw new IllegalArgumentException("This email is reserved for the admin account.");
        if (users.existsByStudentIdIgnoreCase(cleanStudentId))
            throw new IllegalArgumentException("An account with this Student ID already exists.");

        Optional<User> existing = users.findByEmailIgnoreCase(identity.email());
        if (existing.isPresent()) {
            User user = existing.get();
            if (user.isDisabled()) throw new IllegalArgumentException("This account is disabled. Contact the marketplace admin.");
            jdbc.update("insert into oauth_accounts(provider,provider_subject,user_email) values ('google',?,?)",
                    identity.subject(), user.getEmail());
            return user;
        }

        User user = new User();
        String name = identity.name() == null || identity.name().isBlank() ? identity.email().split("@")[0] : identity.name().trim();
        user.setName(name.substring(0, Math.min(name.length(), 80)));
        user.setStudentId(cleanStudentId);
        user.setEmail(identity.email());
        byte[] randomPassword = new byte[48];
        random.nextBytes(randomPassword);
        user.setPassword(passwords.encode(java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(randomPassword)));
        user.setRole("STUDENT");
        user.setDisabled(false);
        user.setStudentVerified(false);
        user = users.save(user);
        jdbc.update("insert into oauth_accounts(provider,provider_subject,user_email) values ('google',?,?)",
                identity.subject(), user.getEmail());
        jdbc.update("insert into account_activity(email,event) values (?,?)", user.getEmail(), "Account created with Google");
        if (users.findByEmailIgnoreCase(adminEmail).isPresent()) {
            jdbc.update("insert into notifications(recipient_email,type,message) values (?,?,?)",
                    adminEmail, "NEW_USER", "New student joined: " + user.getName());
        }
        return user;
    }
}
