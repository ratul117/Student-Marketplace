package com.marketplace1;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;

/** SMTP sender configured only through environment variables; secrets are never stored in source. */
public final class EmailService {
    private EmailService() {}

    private static String env(String name) {
        String value=System.getenv(name); return value==null?"":value.trim();
    }

    public static boolean isConfigured() {
        return !env("STUDENT_MARKET_SMTP_HOST").isEmpty()
                && !env("STUDENT_MARKET_SMTP_USERNAME").isEmpty()
                && !env("STUDENT_MARKET_SMTP_PASSWORD").isEmpty()
                && !senderAddress().isEmpty();
    }

    private static String senderAddress() {
        String from=env("STUDENT_MARKET_SMTP_FROM");
        return from.isEmpty()?env("STUDENT_MARKET_SMTP_USERNAME"):from;
    }

    public static boolean sendPasswordResetCode(String recipient,String code) {
        if (!isConfigured()) return false;
        String host=env("STUDENT_MARKET_SMTP_HOST");
        String username=env("STUDENT_MARKET_SMTP_USERNAME");
        String password=System.getenv("STUDENT_MARKET_SMTP_PASSWORD");
        String port=env("STUDENT_MARKET_SMTP_PORT"); if (port.isEmpty()) port="587";
        boolean ssl=Boolean.parseBoolean(env("STUDENT_MARKET_SMTP_SSL"));
        boolean startTls=Boolean.parseBoolean(env("STUDENT_MARKET_SMTP_STARTTLS"));
        Properties properties=new Properties();
        properties.put("mail.smtp.host",host); properties.put("mail.smtp.port",port);
        properties.put("mail.smtp.auth","true"); properties.put("mail.smtp.connectiontimeout","10000");
        properties.put("mail.smtp.timeout","10000"); properties.put("mail.smtp.writetimeout","10000");
        properties.put("mail.smtp.ssl.enable",Boolean.toString(ssl));
        properties.put("mail.smtp.starttls.enable",Boolean.toString(startTls));
        properties.put("mail.smtp.starttls.required",Boolean.toString(startTls));
        Session session=Session.getInstance(properties,new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() { return new PasswordAuthentication(username,password); }
        });
        try {
            MimeMessage mail=new MimeMessage(session);
            mail.setFrom(new InternetAddress(senderAddress()));
            mail.setRecipients(Message.RecipientType.TO,InternetAddress.parse(recipient,false));
            mail.setSubject("Student Marketplace password reset code","UTF-8");
            mail.setText("Your Student Marketplace password reset code is: " + code
                    + "\n\nThis code expires in 15 minutes and can only be used once. If you did not request it, you can ignore this email.","UTF-8");
            Transport.send(mail);
            return true;
        } catch (Exception e) {
            System.err.println("Password reset email could not be sent: " + e.getClass().getSimpleName());
            return false;
        }
    }
}
