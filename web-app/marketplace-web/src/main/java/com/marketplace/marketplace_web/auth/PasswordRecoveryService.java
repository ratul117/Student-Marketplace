package com.marketplace.marketplace_web.auth;

import com.marketplace.marketplace_web.user.User;
import com.marketplace.marketplace_web.user.UserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;

@Service
public class PasswordRecoveryService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JdbcTemplate jdbc;
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String mailHost;
    private final String mailFrom;
    private final SecureRandom random = new SecureRandom();

    public PasswordRecoveryService(UserRepository users, PasswordEncoder passwords, JdbcTemplate jdbc,
                                  ObjectProvider<JavaMailSender> mailSenders,
                                  @Value("${spring.mail.host:}") String mailHost,
                                  @Value("${marketplace.mail-from:}") String mailFrom) {
        this.users=users; this.passwords=passwords; this.jdbc=jdbc; this.mailSenders=mailSenders;
        this.mailHost=mailHost; this.mailFrom=mailFrom;
    }

    @Transactional(noRollbackFor = IllegalStateException.class)
    public void sendCode(String rawEmail) {
        String email=rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        User user=users.findByEmailIgnoreCase(email).orElse(null);
        // Always return the same UI response so the page cannot reveal whether an address is registered.
        if (user == null || mailHost.isBlank() || mailFrom.isBlank()) return;
        long now=Instant.now().toEpochMilli();
        if (now-user.getEmailResetLastSent() < 60_000) return;
        long window=user.getEmailResetSendWindowStart();
        int count=user.getEmailResetSendCount();
        if (now-window > 60*60*1000L) { window=now; count=0; }
        if (count >= 5) return;
        String code=String.format(Locale.ROOT,"%06d",random.nextInt(1_000_000));
        user.setEmailResetCodeHash(passwords.encode(code)); user.setEmailResetExpiresAt(now+15*60*1000L);
        user.setEmailResetFailedAttempts(0); user.setEmailResetLockedUntil(0); user.setEmailResetLastSent(now);
        user.setEmailResetSendWindowStart(window); user.setEmailResetSendCount(count+1);
        SimpleMailMessage message=new SimpleMailMessage(); message.setFrom(mailFrom); message.setTo(user.getEmail());
        message.setSubject("Student Marketplace password reset");
        message.setText("Your password reset code is " + code + ". It expires in 15 minutes. If you did not request this, ignore this email.");
        try { mailSenders.getObject().send(message); }
        catch (RuntimeException ex) { user.setEmailResetCodeHash(null); user.setEmailResetExpiresAt(0); throw new IllegalStateException("Could not send the email. Check the SMTP settings.", ex); }
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void reset(String rawEmail, String code, String newPassword, String confirmation) {
        String email=rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        User user=users.findByEmailIgnoreCase(email).orElseThrow(()->new IllegalArgumentException("The email or recovery code is incorrect."));
        long now=Instant.now().toEpochMilli();
        if (user.getEmailResetLockedUntil()>now) throw new IllegalArgumentException("Too many incorrect code attempts. Please wait before trying again.");
        boolean emailCode=user.getEmailResetCodeHash()!=null && user.getEmailResetExpiresAt()>=now && passwords.matches(code==null?"":code.trim(),user.getEmailResetCodeHash());
        boolean recoveryCode=user.getPasswordRecoveryHash()!=null && passwords.matches(code==null?"":code.trim(),user.getPasswordRecoveryHash());
        if (!emailCode && !recoveryCode) {
            int attempts=user.getEmailResetFailedAttempts()+1; user.setEmailResetFailedAttempts(attempts);
            if (attempts>=5) user.setEmailResetLockedUntil(now+15*60*1000L);
            throw new IllegalArgumentException("The email or recovery code is incorrect.");
        }
        validatePassword(newPassword,confirmation);
        user.setPassword(passwords.encode(newPassword)); user.setEmailResetCodeHash(null); user.setEmailResetExpiresAt(0);
        user.setEmailResetFailedAttempts(0); user.setEmailResetLockedUntil(0);
        jdbc.update("insert into account_activity(email,event) values (?,?)",user.getEmail(),"Password reset");
        jdbc.update("insert into notifications(recipient_email,type,message) select email,'SECURITY_ALERT','Your account password was reset.' from users where lower(email)=lower(?) and security_alerts_enabled=true",user.getEmail());
    }

    private void validatePassword(String password,String confirmation) {
        if(password==null||password.length()<6||password.length()>128||password.matches(".*\\s.*")||!password.matches(".*[A-Z].*")||!password.matches(".*[a-z].*")||!password.matches(".*[0-9].*")||!password.matches(".*[^A-Za-z0-9].*"))
            throw new IllegalArgumentException("Password must be at least 6 characters and include an uppercase letter, a lowercase letter, a number, and a symbol.");
        if(!password.equals(confirmation)) throw new IllegalArgumentException("The passwords do not match.");
    }
}
