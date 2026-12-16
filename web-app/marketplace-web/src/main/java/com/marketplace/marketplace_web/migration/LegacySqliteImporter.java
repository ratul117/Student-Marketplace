package com.marketplace.marketplace_web.migration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

/** One-time, non-destructive copy from the old desktop SQLite database. */
@Component
public class LegacySqliteImporter implements ApplicationRunner {
    private final JdbcTemplate web;
    private final Path uploadDirectory;
    private final String configuredDatabase;
    private final boolean enabled;
    private final String adminEmail;
    private final Map<String, String> mediaCopies = new HashMap<>();

    public LegacySqliteImporter(JdbcTemplate web,
                                @Value("${marketplace.uploads-dir:./data/uploads}") String uploads,
                                @Value("${marketplace.legacy-db:}") String configuredDatabase,
                                @Value("${marketplace.legacy-import:true}") boolean enabled,
                                @Value("${marketplace.admin-email:admin01@email.com}") String adminEmail) {
        this.web = web;
        this.uploadDirectory = Paths.get(uploads).toAbsolutePath().normalize();
        this.configuredDatabase = configuredDatabase;
        this.enabled = enabled;
        this.adminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (!enabled) return;
        Path source = locateDatabase();
        if (source == null) return;
        String fingerprint = sha256(source);
        if (web.queryForObject("select count(*) from legacy_import_log where source_fingerprint=?", Integer.class, fingerprint) > 0) return;
        if (web.queryForObject("select count(*) from users", Long.class) > 0) {
            System.out.println("Legacy import skipped: web accounts already exist. The desktop database is unchanged.");
            return;
        }
        Class.forName("org.sqlite.JDBC");
        try (Connection old = DriverManager.getConnection("jdbc:sqlite:" + source)) {
            long rows = copyAll(old, source.getParent());
            web.update("insert into legacy_import_log(source_fingerprint, imported_by, row_count) values (?, ?, ?)", fingerprint, "system migration", rows);
            restartIdentities();
            System.out.println("Copied " + rows + " rows from the old marketplace database. The original database was not changed.");
        }
    }

    @Transactional
    public long copyAll(Connection old, Path oldDirectory) throws Exception {
        long rows = 0;
        try (Statement s = old.createStatement(); ResultSet r = s.executeQuery("select id,name,student_id,email,password,role,is_disabled,phone,campus,department,study_year,location,bio,profile_image,show_online_status,password_recovery_hash,recovery_failed_attempts,recovery_locked_until,email_reset_code_hash,email_reset_expires_at,email_reset_failed_attempts,email_reset_locked_until,email_reset_last_sent,email_reset_send_window_start,email_reset_send_count from Users order by id")) {
            while (r.next()) {
                web.update("insert into users(id,name,student_id,email,password,role,is_disabled,phone,campus,department,study_year,location,bio,profile_image,show_online_status,password_recovery_hash,recovery_failed_attempts,recovery_locked_until,email_reset_code_hash,email_reset_expires_at,email_reset_failed_attempts,email_reset_locked_until,email_reset_last_sent,email_reset_send_window_start,email_reset_send_count) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        r.getLong("id"), r.getString("name"), r.getString("student_id"), r.getString("email"), r.getString("password"),
                        safeRole(r.getString("role"), r.getString("email")), r.getInt("is_disabled") != 0, r.getString("phone"), r.getString("campus"), r.getString("department"), r.getString("study_year"), r.getString("location"), r.getString("bio"), copyMedia(r.getString("profile_image"),oldDirectory), r.getInt("show_online_status") != 0,
                        r.getString("password_recovery_hash"), r.getInt("recovery_failed_attempts"), r.getLong("recovery_locked_until"), r.getString("email_reset_code_hash"), r.getLong("email_reset_expires_at"), r.getInt("email_reset_failed_attempts"), r.getLong("email_reset_locked_until"), r.getLong("email_reset_last_sent"), r.getLong("email_reset_send_window_start"), r.getInt("email_reset_send_count"));
                rows++;
            }
        }

        Map<Long, Long> productIds = new HashMap<>();
        try (Statement s = old.createStatement(); ResultSet r = s.executeQuery("select id,title,description,category,price,status,buyer_email,image_path,name,seller_email,is_sold,payment_method,sold_at,listing_status,condition,negotiable,custom_attributes,video_path,listing_state,expires_at from Products order by id")) {
            while (r.next()) {
                long id = r.getLong("id");
                String image = copyMedia(r.getString("image_path"), oldDirectory);
                String video = copyMedia(r.getString("video_path"), oldDirectory);
                String state = normalizedState(r.getString("listing_state"), r.getString("status"));
                String listingStatus = normalizedStatus(r.getString("listing_status"), r.getString("status"));
                Timestamp soldAt = timestamp(r.getString("sold_at")), expiresAt = timestamp(r.getString("expires_at"));
                String title = Optional.ofNullable(r.getString("name")).filter(v -> !v.isBlank()).orElse(r.getString("title"));
                web.update("insert into products(id,name,description,price,category,seller_email,is_sold,buyer_email,image_path,payment_method,sold_at,product_condition,negotiable,custom_attributes,video_path,listing_state,listing_status,expires_at,created_at) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        id, title, Optional.ofNullable(r.getString("description")).orElse(""), r.getBigDecimal("price"), Optional.ofNullable(r.getString("category")).orElse("Others"), r.getString("seller_email"), r.getInt("is_sold") != 0 || "SOLD".equals(normalizedStatus("", r.getString("status"))), r.getString("buyer_email"), image, r.getString("payment_method"), soldAt, Optional.ofNullable(r.getString("condition")).orElse("Good"), r.getInt("negotiable") != 0, r.getString("custom_attributes"), video, state, listingStatus, expiresAt, LocalDateTime.now());
                productIds.put(id, id); rows++;
            }
        }

        try (Statement s = old.createStatement(); ResultSet r = s.executeQuery("select product_id,image_path,sort_order from product_images order by product_id,sort_order")) {
            while (r.next()) {
                long productId = r.getLong("product_id");
                String image = copyMedia(r.getString("image_path"), oldDirectory);
                if (image != null && productIds.containsKey(productId)) {
                    web.update("merge into product_images(product_id,sort_order,image_path) key(product_id,sort_order) values (?,?,?)", productId, r.getInt("sort_order"), image);
                    rows++;
                }
            }
        }
        // Keep the primary image in the ordered gallery if the old DB had only image_path.
        web.update("insert into product_images(product_id,sort_order,image_path) select id,0,image_path from products p where image_path is not null and not exists(select 1 from product_images i where i.product_id=p.id)");
        rows += copySimple(old, "saved_products", "user_email,product_id,saved_at", "user_email,product_id,saved_at", "user_email,product_id,saved_at", 3);
        rows += copySimple(old, "notifications", "id,recipient_email,type,product_id,product_name,message,created_at,is_read", "id,recipient_email,type,product_id,product_name,message,created_at,is_read", "id,recipient_email,type,product_id,product_name,message,created_at,is_read", 8);
        rows += copySimple(old, "user_blocks", "blocker_email,blocked_email,created_at", "blocker_email,blocked_email,created_at", "blocker_email,blocked_email,created_at", 3);
        rows += copySimple(old, "user_reports", "id,reporter_email,reported_email,product_id,reason,details,status,created_at", "id,reporter_email,reported_email,product_id,reason,details,status,created_at", "id,reporter_email,reported_email,product_id,reason,details,status,created_at", 8);
        rows += copySimple(old, "seller_reviews", "id,product_id,reviewer_email,rating,comment,created_at", "id,product_id,reviewer_email,rating,comment,created_at", "id,product_id,reviewer_email,rating,comment,created_at", 6);
        rows += copyChatMessages(old,oldDirectory);
        rows += copySimple(old, "support_messages", "id,sender_email,recipient_email,message,created_at,is_read", "id,sender_email,recipient_email,message,created_at,is_read", "id,sender_email,recipient_email,message,created_at,is_read", 6);
        rows += copySimple(old, "admin_audit_log", "id,actor_email,action,target_type,target_ref,created_at", "id,actor_email,action,target_type,target_ref,created_at", "id,actor_email,action,target_type,target_ref,created_at", 6);
        rows += copySimple(old, "account_activity", "id,email,event,created_at", "id,email,event,created_at", "id,email,event,created_at", 4);
        rows += copyPresence(old);
        return rows;
    }

    private long copySimple(Connection old, String table, String select, String columns, String ignored, int count) throws Exception {
        long total = 0;
        try (Statement s = old.createStatement(); ResultSet r = s.executeQuery("select " + select + " from " + table)) {
            while (r.next()) {
                Object[] values = new Object[count];
                for (int i = 0; i < count; i++) values[i] = convertTimestamp(table, i, r.getObject(i + 1));
                String marks = String.join(",", Collections.nCopies(count, "?"));
                web.update("insert into " + table + "(" + columns + ") values (" + marks + ")", values);
                total++;
            }
        }
        return total;
    }

    private long copyPresence(Connection old) throws Exception {
        long total = 0;
        try (Statement s = old.createStatement(); ResultSet r = s.executeQuery("select email,last_seen_epoch,typing_until_epoch from chat_presence")) {
            while (r.next()) { web.update("insert into chat_presence(email,last_seen_epoch,typing_until_epoch) values (?,?,?)", r.getString(1), r.getLong(2), r.getLong(3)); total++; }
        }
        return total;
    }

    private long copyChatMessages(Connection old,Path oldDirectory)throws Exception{
        long total=0;
        try(Statement s=old.createStatement();ResultSet r=s.executeQuery("select id,product_id,sender_email,recipient_email,message,created_at,is_read,message_type,attachment_path,offer_amount from chat_messages order by id")){
            while(r.next()){
                String attachment=copyMedia(r.getString("attachment_path"),oldDirectory);
                web.update("insert into chat_messages(id,product_id,sender_email,recipient_email,message,created_at,is_read,message_type,attachment_path,offer_amount) values (?,?,?,?,?,?,?,?,?,?)",
                        r.getLong("id"),r.getLong("product_id"),r.getString("sender_email"),r.getString("recipient_email"),r.getString("message"),timestamp(r.getString("created_at")),r.getInt("is_read")!=0,r.getString("message_type"),attachment,r.getBigDecimal("offer_amount"));
                total++;
            }
        }
        return total;
    }

    private Object convertTimestamp(String table, int index, Object value) {
        if (value == null) return null;
        boolean timestamp = (table.equals("saved_products") && index == 2)
                || (table.equals("notifications") && index == 6)
                || (table.equals("user_blocks") && index == 2)
                || (table.equals("user_reports") && index == 7)
                || (table.equals("seller_reviews") && index == 5)
                || (table.equals("chat_messages") && index == 5)
                || (table.equals("support_messages") && index == 4)
                || (table.equals("admin_audit_log") && index == 5)
                || (table.equals("account_activity") && index == 3);
        return timestamp ? timestamp(value.toString()) : value;
    }

    private String safeRole(String role, String email) { return "ADMIN".equalsIgnoreCase(role) || email != null && email.equalsIgnoreCase(adminEmail) ? "ADMIN" : "STUDENT"; }
    private String normalizedState(String value, String oldStatus) { return "DRAFT".equalsIgnoreCase(value) ? "DRAFT" : "PUBLISHED"; }
    private String normalizedStatus(String value, String oldStatus) {
        if ("SOLD".equalsIgnoreCase(value) || "Sold".equalsIgnoreCase(oldStatus) || "SOLD".equalsIgnoreCase(oldStatus)) return "SOLD";
        if ("RESERVED".equalsIgnoreCase(value)) return "RESERVED";
        return "AVAILABLE";
    }

    private Timestamp timestamp(String value) {
        if (value == null || value.isBlank()) return null;
        try { return Timestamp.valueOf(value.replace('T', ' ')); } catch (IllegalArgumentException ignored) { return null; }
    }

    private String copyMedia(String oldValue, Path oldDirectory) throws Exception {
        if (oldValue == null || oldValue.isBlank()) return null;
        if (mediaCopies.containsKey(oldValue)) return mediaCopies.get(oldValue);
        Path original = Paths.get(oldValue);
        Path file = original.isAbsolute() ? original : oldDirectory.resolve(original).normalize();
        if (!Files.isRegularFile(file)) return null;
        String filename = UUID.randomUUID() + extension(file.getFileName().toString());
        Files.createDirectories(uploadDirectory);
        Files.copy(file, uploadDirectory.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
        String url = "/uploads/" + filename;
        mediaCopies.put(oldValue, url);
        return url;
    }

    private String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 && name.length() - dot <= 10 ? name.substring(dot).toLowerCase(Locale.ROOT) : ".bin";
    }

    private Path locateDatabase() {
        if (configuredDatabase != null && !configuredDatabase.isBlank()) {
            Path p = Paths.get(configuredDatabase).toAbsolutePath().normalize(); return Files.isRegularFile(p) ? p : null;
        }
        for (Path p : List.of(Paths.get("marketplace.db"), Paths.get("../marketplace.db"), Paths.get("../../marketplace.db"))) {
            Path absolute = p.toAbsolutePath().normalize(); if (Files.isRegularFile(absolute)) return absolute;
        }
        return null;
    }

    private String sha256(Path path) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(path)) { byte[] buffer = new byte[8192]; int read; while ((read = input.read(buffer)) > 0) digest.update(buffer, 0, read); }
        return HexFormat.of().formatHex(digest.digest());
    }

    private void restartIdentities() {
        for (String table : List.of("users", "products", "notifications", "user_reports", "seller_reviews", "chat_messages", "support_messages", "admin_audit_log", "account_activity")) {
            Long next = web.queryForObject("select coalesce(max(id),0)+1 from " + table, Long.class);
            web.execute("alter table " + table + " alter column id restart with " + next);
        }
    }
}
