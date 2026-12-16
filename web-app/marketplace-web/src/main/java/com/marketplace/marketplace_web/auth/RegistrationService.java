package com.marketplace.marketplace_web.auth;

import com.marketplace.marketplace_web.user.User;
import com.marketplace.marketplace_web.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class RegistrationService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String adminEmail;
    private final JdbcTemplate jdbc;
    private final SecureRandom random = new SecureRandom();

    public RegistrationService(UserRepository users, PasswordEncoder passwords,
                               JdbcTemplate jdbc,
                               @Value("${marketplace.admin-email:admin01@email.com}") String adminEmail) {
        this.users = users;
        this.passwords = passwords;
        this.jdbc = jdbc;
        this.adminEmail = adminEmail.toLowerCase(Locale.ROOT);
    }

    @Transactional
    public String register(String name, String studentId, String email, String password, String confirmPassword) {
        String cleanName = name == null ? "" : name.trim();
        String cleanStudentId = studentId == null ? "" : studentId.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (cleanName.isBlank() || cleanName.length() > 80) throw new IllegalArgumentException("Name must be between 1 and 80 characters.");
        if (cleanStudentId.isBlank() || cleanStudentId.length() > 50) throw new IllegalArgumentException("Student ID must be between 1 and 50 characters.");
        if (!cleanEmail.matches("(?i)^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$") || cleanEmail.contains("..")) throw new IllegalArgumentException("Enter a valid email address.");
        if (cleanEmail.equals(adminEmail)) throw new IllegalArgumentException("This email is reserved for the admin account.");
        if (password == null || password.length() < 6 || password.length() > 128 || password.matches(".*\\s.*")
                || !password.matches(".*[A-Z].*") || !password.matches(".*[a-z].*")
                || !password.matches(".*[0-9].*") || !password.matches(".*[^A-Za-z0-9].*")) {
            throw new IllegalArgumentException("Password must be at least 6 characters and include uppercase, lowercase, a number, and a symbol. Spaces are not allowed.");
        }
        if (!password.equals(confirmPassword)) throw new IllegalArgumentException("The passwords do not match.");
        if (users.existsByEmailIgnoreCase(cleanEmail)) throw new IllegalArgumentException("An account with this email already exists.");
        if (users.existsByStudentIdIgnoreCase(cleanStudentId)) throw new IllegalArgumentException("An account with this Student ID already exists.");

        String recoveryCode = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        User user = new User();
        user.setName(cleanName); user.setStudentId(cleanStudentId); user.setEmail(cleanEmail);
        user.setPassword(passwords.encode(password)); user.setPasswordRecoveryHash(passwords.encode(recoveryCode));
        user.setRole("STUDENT"); user.setDisabled(false);
        users.save(user);
        jdbc.update("insert into account_activity(email,event) values (?,?)", cleanEmail, "Account created");
        if (users.findByEmailIgnoreCase(adminEmail).isPresent()) {
            jdbc.update("insert into notifications(recipient_email,type,message) values (?,?,?)", adminEmail, "NEW_USER", "New student joined: " + cleanName);
        }
        return recoveryCode;
    }
}
