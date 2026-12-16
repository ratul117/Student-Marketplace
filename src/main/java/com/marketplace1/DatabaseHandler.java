package com.marketplace1;

import java.io.IOException;
import java.sql.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class DatabaseHandler {
    private static final Path DATA_DIRECTORY = resolveDataDirectory();
    private static final Path PRODUCT_IMAGE_DIRECTORY = DATA_DIRECTORY.resolve("product-images");
    private static final String DB_URL = "jdbc:sqlite:" + DATA_DIRECTORY.resolve("marketplace.db");
    private static final String ADMIN_EMAIL = "admin01@email.com";
    private static final int PASSWORD_ITERATIONS = 120_000;
    private static final SecureRandom PASSWORD_RANDOM = new SecureRandom();
    private static boolean legacyTitleColumn;

    static {
        try {
            Files.createDirectories(DATA_DIRECTORY);
            Files.createDirectories(PRODUCT_IMAGE_DIRECTORY);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        createTables();
    }

    private static Path resolveDataDirectory() {
        if (Boolean.getBoolean("studentmarketplace.installed")) {
            String localAppData = System.getenv("LOCALAPPDATA");
            Path baseDirectory = localAppData == null || localAppData.trim().isEmpty()
                    ? Paths.get(System.getProperty("user.home"))
                    : Paths.get(localAppData);
            return baseDirectory.resolve("StudentMarketplace");
        }
        return Paths.get("").toAbsolutePath().normalize();
    }

    public static Path getProductImageDirectory() {
        return PRODUCT_IMAGE_DIRECTORY;
    }

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private static void createTables() {
        String usersTable = "CREATE TABLE IF NOT EXISTS users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT, "
                + "student_id TEXT UNIQUE, "
                + "email TEXT UNIQUE, "
                + "password TEXT, "
                + "role TEXT, is_disabled INTEGER DEFAULT 0);";

        String productsTable = "CREATE TABLE IF NOT EXISTS products ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT, "
                + "description TEXT, "
                + "price REAL, "
                + "category TEXT DEFAULT 'General', "
                + "seller_email TEXT, "
                + "is_sold INTEGER DEFAULT 0, "
                + "buyer_email TEXT, "
                + "image_path TEXT, payment_method TEXT, sold_at TEXT, condition TEXT DEFAULT 'Good', negotiable INTEGER DEFAULT 0, custom_attributes TEXT, video_path TEXT, listing_state TEXT DEFAULT 'PUBLISHED', expires_at TEXT);";
        String productImagesTable = "CREATE TABLE IF NOT EXISTS product_images (product_id INTEGER NOT NULL, image_path TEXT NOT NULL, sort_order INTEGER DEFAULT 0, PRIMARY KEY(product_id,image_path));";
        String notificationsTable = "CREATE TABLE IF NOT EXISTS notifications ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "recipient_email TEXT NOT NULL, "
                + "type TEXT NOT NULL, "
                + "product_id INTEGER, "
                + "product_name TEXT, "
                + "message TEXT NOT NULL, "
                + "created_at TEXT DEFAULT CURRENT_TIMESTAMP, "
                + "is_read INTEGER DEFAULT 0);";
        String blocksTable = "CREATE TABLE IF NOT EXISTS user_blocks ("
                + "blocker_email TEXT NOT NULL, blocked_email TEXT NOT NULL, created_at TEXT DEFAULT CURRENT_TIMESTAMP, "
                + "PRIMARY KEY(blocker_email, blocked_email));";
        String reportsTable = "CREATE TABLE IF NOT EXISTS user_reports ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, reporter_email TEXT NOT NULL, reported_email TEXT NOT NULL, "
                + "product_id INTEGER, reason TEXT NOT NULL, details TEXT, status TEXT DEFAULT 'OPEN', created_at TEXT DEFAULT CURRENT_TIMESTAMP);";
        String reviewsTable = "CREATE TABLE IF NOT EXISTS seller_reviews ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, product_id INTEGER NOT NULL, reviewer_email TEXT NOT NULL, "
                + "rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5), comment TEXT, created_at TEXT DEFAULT CURRENT_TIMESTAMP, "
                + "UNIQUE(product_id, reviewer_email));";
        String messagesTable = "CREATE TABLE IF NOT EXISTS chat_messages ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, product_id INTEGER NOT NULL, sender_email TEXT NOT NULL, "
                + "recipient_email TEXT NOT NULL, message TEXT NOT NULL, created_at TEXT DEFAULT CURRENT_TIMESTAMP, is_read INTEGER DEFAULT 0);";
        String savedProductsTable = "CREATE TABLE IF NOT EXISTS saved_products ("
                + "user_email TEXT NOT NULL, product_id INTEGER NOT NULL, saved_at TEXT DEFAULT CURRENT_TIMESTAMP, "
                + "PRIMARY KEY(user_email, product_id));";
        String supportMessagesTable = "CREATE TABLE IF NOT EXISTS support_messages ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, sender_email TEXT NOT NULL, recipient_email TEXT NOT NULL, "
                + "message TEXT NOT NULL, created_at TEXT DEFAULT CURRENT_TIMESTAMP, is_read INTEGER DEFAULT 0);";
        String adminAuditTable = "CREATE TABLE IF NOT EXISTS admin_audit_log ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, actor_email TEXT NOT NULL, action TEXT NOT NULL, "
                + "target_type TEXT, target_ref TEXT, created_at TEXT DEFAULT CURRENT_TIMESTAMP);";
        String accountActivityTable = "CREATE TABLE IF NOT EXISTS account_activity ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, email TEXT NOT NULL, event TEXT NOT NULL, "
                + "created_at TEXT DEFAULT CURRENT_TIMESTAMP);";

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute(usersTable);
            stmt.execute(productsTable);
            stmt.execute(productImagesTable);
            stmt.execute(notificationsTable);
            stmt.execute(blocksTable);
            stmt.execute(reportsTable);
            stmt.execute(reviewsTable);
            stmt.execute(messagesTable);
            ensureColumn(conn, "chat_messages", "message_type", "TEXT DEFAULT 'TEXT'");
            ensureColumn(conn, "chat_messages", "attachment_path", "TEXT");
            ensureColumn(conn, "chat_messages", "offer_amount", "REAL");
            stmt.execute("CREATE TABLE IF NOT EXISTS chat_presence (email TEXT PRIMARY KEY, last_seen_epoch INTEGER DEFAULT 0, typing_until_epoch INTEGER DEFAULT 0)");
            stmt.execute(savedProductsTable);
            stmt.execute(supportMessagesTable);
            stmt.execute(adminAuditTable);
            stmt.execute(accountActivityTable);
            ensureColumn(conn, "users", "show_online_status", "INTEGER DEFAULT 1");
            ensureColumn(conn, "users", "is_disabled", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "phone", "TEXT");
            ensureColumn(conn, "users", "campus", "TEXT");
            ensureColumn(conn, "users", "department", "TEXT");
            ensureColumn(conn, "users", "study_year", "TEXT");
            ensureColumn(conn, "users", "location", "TEXT");
            ensureColumn(conn, "users", "bio", "TEXT");
            ensureColumn(conn, "users", "profile_image", "TEXT");
            ensureColumn(conn, "users", "password_recovery_hash", "TEXT");
            ensureColumn(conn, "users", "recovery_failed_attempts", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "recovery_locked_until", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "email_reset_code_hash", "TEXT");
            ensureColumn(conn, "users", "email_reset_expires_at", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "email_reset_failed_attempts", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "email_reset_locked_until", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "email_reset_last_sent", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "email_reset_send_window_start", "INTEGER DEFAULT 0");
            ensureColumn(conn, "users", "email_reset_send_count", "INTEGER DEFAULT 0");
            ensureColumn(conn, "user_reports", "status", "TEXT DEFAULT 'OPEN'");
            ensureColumn(conn, "products", "payment_method", "TEXT");
            ensureColumn(conn, "products", "sold_at", "TEXT");
            ensureColumn(conn, "products", "listing_status", "TEXT DEFAULT 'AVAILABLE'");
            ensureColumn(conn, "products", "condition", "TEXT DEFAULT 'Good'");
            ensureColumn(conn, "products", "negotiable", "INTEGER DEFAULT 0");
            ensureColumn(conn, "products", "custom_attributes", "TEXT");
            ensureColumn(conn, "products", "video_path", "TEXT");
            ensureColumn(conn, "products", "listing_state", "TEXT DEFAULT 'PUBLISHED'");
            ensureColumn(conn, "products", "expires_at", "TEXT");
            migrateLegacyPasswords(conn);
            migrateProducts(conn);
            try (Statement migrateImages = conn.createStatement()) { migrateImages.executeUpdate("INSERT OR IGNORE INTO product_images(product_id,image_path,sort_order) SELECT id,image_path,0 FROM products WHERE image_path IS NOT NULL AND image_path<>''"); }
            migrateSoldNotifications(conn);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void ensureColumn(Connection conn, String table, String column, String type) throws SQLException {
        boolean found = false;
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) if (column.equalsIgnoreCase(rs.getString("name"))) found = true;
        }
        if (!found) try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    public static String configuredAdminEmail() { return ADMIN_EMAIL; }

    public static boolean isAdminAccountRegistered() {
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement("SELECT 1 FROM users WHERE lower(email)=lower(?)")) {
            stmt.setString(1,ADMIN_EMAIL); try(ResultSet rs=stmt.executeQuery()){return rs.next();}
        } catch(SQLException e){e.printStackTrace();return true;}
    }

    /** One-time admin bootstrap. The configured address is fixed, and the password is hashed before storage. */
    public static String createAdminAccount(String name,String password) {
        if(name==null || name.trim().length()<2 || name.trim().length()>80 || password==null || password.length()<6 || password.length()>128 || password.matches(".*\\s.*")) return null;
        String recoveryCode=createRecoveryCodeValue();
        String sql="INSERT INTO users(name,student_id,email,password,role,password_recovery_hash) VALUES(?,NULL,?,?,?,?)";
        try(Connection conn=connect()) {
            conn.setAutoCommit(false);
            try(PreparedStatement check=conn.prepareStatement("SELECT 1 FROM users WHERE lower(email)=lower(?)")) {
                check.setString(1,ADMIN_EMAIL); try(ResultSet rs=check.executeQuery()){if(rs.next()){conn.rollback();return null;}}
            }
            try(PreparedStatement insert=conn.prepareStatement(sql)) {
                insert.setString(1,name.trim()); insert.setString(2,ADMIN_EMAIL); insert.setString(3,hashPassword(password)); insert.setString(4,"Admin"); insert.setString(5,hashPassword(recoveryCode)); insert.executeUpdate();
            }
            conn.commit(); return recoveryCode;
        } catch(SQLException e){e.printStackTrace();return null;}
    }
    public static boolean isAdmin(String email) {
        return email != null && ADMIN_EMAIL.equalsIgnoreCase(email.trim());
    }

    private static boolean adminAllowed(String email) {
        if (isAdmin(email)) return true;
        System.err.println("Blocked an unauthorized admin operation.");
        return false;
    }

    public static int[] getAdminCounts(String adminEmail) {
        if (!adminAllowed(adminEmail)) return new int[]{0, 0, 0};
        int[] counts = new int[3];
        String[] queries = {
                "SELECT COUNT(*) FROM users WHERE COALESCE(is_disabled,0)=0",
                "SELECT COUNT(*) FROM products WHERE is_sold=0",
                "SELECT COUNT(*) FROM user_reports WHERE status='OPEN'"
        };
        try (Connection conn = connect()) {
            for (int i = 0; i < queries.length; i++)
                try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(queries[i])) {
                    if (rs.next()) counts[i] = rs.getInt(1);
                }
        } catch (SQLException e) { e.printStackTrace(); }
        return counts;
    }

    private static void recordAdminAudit(String actorEmail, String action, String targetType, String targetRef) {
        if (!isAdmin(actorEmail)) return;
        String sql = "INSERT INTO admin_audit_log(actor_email,action,target_type,target_ref) VALUES(?,?,?,?)";
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setString(1,actorEmail.trim()); stmt.setString(2,action); stmt.setString(3,targetType); stmt.setString(4,targetRef);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static class AdminAuditEvent {
        public final int id;
        public final String actorEmail, action, targetType, targetRef, createdAt;
        AdminAuditEvent(int id,String actorEmail,String action,String targetType,String targetRef,String createdAt) {
            this.id=id; this.actorEmail=actorEmail; this.action=action; this.targetType=targetType;
            this.targetRef=targetRef; this.createdAt=createdAt;
        }
    }

    public static List<AdminAuditEvent> getAdminAuditLog(String adminEmail) {
        List<AdminAuditEvent> events=new ArrayList<>();
        if (!adminAllowed(adminEmail)) return events;
        String sql="SELECT id,actor_email,action,target_type,target_ref,created_at FROM admin_audit_log ORDER BY id DESC LIMIT 500";
        try (Connection conn=connect(); Statement stmt=conn.createStatement(); ResultSet rs=stmt.executeQuery(sql)) {
            while (rs.next()) events.add(new AdminAuditEvent(rs.getInt("id"),rs.getString("actor_email"),
                    rs.getString("action"),rs.getString("target_type"),rs.getString("target_ref"),rs.getString("created_at")));
        } catch(SQLException e) { e.printStackTrace(); }
        return events;
    }

    public static class AdminUser {
        public final String name, email, studentId, role;
        public final boolean disabled;
        AdminUser(String name, String email, String studentId, String role, boolean disabled) {
            this.name=name; this.email=email; this.studentId=studentId; this.role=role; this.disabled=disabled;
        }
        @Override public String toString() { return name + " · " + email + " · " + (disabled ? "SUSPENDED" : "ACTIVE"); }
    }

    public static List<AdminUser> getAdminUsers(String adminEmail) {
        List<AdminUser> users = new ArrayList<>();
        if (!adminAllowed(adminEmail)) return users;
        try (Connection conn = connect(); Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT name,email,student_id,role,COALESCE(is_disabled,0) disabled FROM users ORDER BY name COLLATE NOCASE")) {
            while (rs.next()) users.add(new AdminUser(rs.getString("name"), rs.getString("email"),
                    rs.getString("student_id"), rs.getString("role"), rs.getInt("disabled") != 0));
        } catch (SQLException e) { e.printStackTrace(); }
        return users;
    }

    public static boolean setUserDisabled(String adminEmail, String targetEmail, boolean disabled) {
        if (!adminAllowed(adminEmail) || targetEmail == null || isAdmin(targetEmail)) return false;
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement("UPDATE users SET is_disabled=? WHERE lower(email)=lower(?)")) {
            stmt.setInt(1, disabled ? 1 : 0); stmt.setString(2, targetEmail);
            boolean changed=stmt.executeUpdate()==1;
            if (changed) recordAdminAudit(adminEmail,disabled?"User suspended":"User restored","USER",targetEmail.trim());
            return changed;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static boolean changePassword(String email, String currentPassword, String newPassword) {
        if (email == null || currentPassword == null || !isStrongPassword(newPassword)) return false;
        try (Connection conn = connect(); PreparedStatement verify = conn.prepareStatement(
                "SELECT password FROM users WHERE lower(email)=lower(?) AND COALESCE(is_disabled,0)=0")) {
            verify.setString(1, email.trim());
            try (ResultSet rs = verify.executeQuery()) {
                if (!rs.next() || !verifyPassword(currentPassword, rs.getString("password"))) return false;
            }
            try (PreparedStatement update = conn.prepareStatement("UPDATE users SET password=?,email_reset_code_hash=NULL,email_reset_expires_at=0,email_reset_failed_attempts=0,email_reset_locked_until=0 WHERE lower(email)=lower(?)")) {
                update.setString(1, hashPassword(newPassword));
                update.setString(2, email.trim());
                boolean changed=update.executeUpdate() == 1;
                if (changed) recordAccountActivity(conn,email,"Password changed");
                return changed;
            }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Admin-assisted reset; only the fixed admin account may set a new password. */
    public static boolean adminSetUserPassword(String adminEmail, String targetEmail, String newPassword) {
        if (!adminAllowed(adminEmail) || targetEmail == null || isAdmin(targetEmail) || !isStrongPassword(newPassword)) return false;
        String sql = "UPDATE users SET password=?,password_recovery_hash=NULL,recovery_failed_attempts=0,recovery_locked_until=0,email_reset_code_hash=NULL,email_reset_expires_at=0,email_reset_failed_attempts=0,email_reset_locked_until=0 WHERE lower(email)=lower(?)";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, hashPassword(newPassword));
            stmt.setString(2, targetEmail.trim());
            boolean changed=stmt.executeUpdate()==1;
            if (changed) recordAdminAudit(adminEmail,"Temporary password set","USER",targetEmail.trim());
            return changed;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static class SupportMessage {
        public final int id;
        public final String senderName, senderEmail, recipientEmail, message, createdAt;
        public final boolean mine;
        SupportMessage(int id, String senderName, String senderEmail, String recipientEmail, String message, String createdAt, boolean mine) {
            this.id=id; this.senderName=senderName; this.senderEmail=senderEmail; this.recipientEmail=recipientEmail;
            this.message=message; this.createdAt=createdAt; this.mine=mine;
        }
    }

    public static boolean sendSupportMessage(String senderEmail, String recipientEmail, String message) {
        if (senderEmail == null || recipientEmail == null || message == null || message.trim().isEmpty() || message.trim().length() > 2000) return false;
        boolean fromAdmin = isAdmin(senderEmail);
        if (fromAdmin) {
            if (!adminAllowed(senderEmail) || isAdmin(recipientEmail)) return false;
        } else if (!isAdmin(recipientEmail)) return false;
        String sql = "INSERT INTO support_messages(sender_email,recipient_email,message) "
                + "SELECT ?,?,? WHERE EXISTS (SELECT 1 FROM users WHERE lower(email)=lower(?) AND COALESCE(is_disabled,0)=0)";
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setString(1, senderEmail.trim()); stmt.setString(2, recipientEmail.trim());
            stmt.setString(3, message.trim()); stmt.setString(4, fromAdmin ? recipientEmail.trim() : senderEmail.trim());
            boolean sent=stmt.executeUpdate()==1;
            if (sent && fromAdmin) recordAdminAudit(senderEmail,"Private support reply sent","USER",recipientEmail.trim());
            return sent;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static List<SupportMessage> getSupportMessages(String userEmail) {
        List<SupportMessage> result = new ArrayList<>();
        String sql = "SELECT m.id,m.sender_email,m.recipient_email,m.message,m.created_at,"
                + "COALESCE(NULLIF(u.name,''),'Student') sender_name FROM support_messages m "
                + "LEFT JOIN users u ON lower(u.email)=lower(m.sender_email) "
                + "WHERE lower(m.sender_email)=lower(?) OR lower(m.recipient_email)=lower(?) ORDER BY m.id ASC";
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setString(1,userEmail); stmt.setString(2,userEmail);
            try (ResultSet rs=stmt.executeQuery()) {
                while (rs.next()) {
                    String sender=rs.getString("sender_email");
                    result.add(new SupportMessage(rs.getInt("id"),rs.getString("sender_name"),sender,
                            rs.getString("recipient_email"),rs.getString("message"),rs.getString("created_at"),
                            sender != null && sender.equalsIgnoreCase(userEmail)));
                }
            }
            try (PreparedStatement mark=conn.prepareStatement("UPDATE support_messages SET is_read=1 WHERE lower(recipient_email)=lower(?)")) {
                mark.setString(1,userEmail); mark.executeUpdate();
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return result;
    }

    public static List<SupportMessage> getAdminSupportMessages(String adminEmail) {
        List<SupportMessage> result = new ArrayList<>();
        if (!adminAllowed(adminEmail)) return result;
        String sql = "SELECT m.id,m.sender_email,m.recipient_email,m.message,m.created_at,"
                + "COALESCE(NULLIF(u.name,''),'Student') sender_name FROM support_messages m "
                + "LEFT JOIN users u ON lower(u.email)=lower(m.sender_email) ORDER BY m.id DESC";
        try (Connection conn=connect(); Statement stmt=conn.createStatement(); ResultSet rs=stmt.executeQuery(sql)) {
            while (rs.next()) result.add(new SupportMessage(rs.getInt("id"),rs.getString("sender_name"),
                    rs.getString("sender_email"),rs.getString("recipient_email"),rs.getString("message"),rs.getString("created_at"),
                    rs.getString("sender_email") != null && rs.getString("sender_email").equalsIgnoreCase(adminEmail)));
            try (PreparedStatement mark=conn.prepareStatement("UPDATE support_messages SET is_read=1 WHERE lower(recipient_email)=lower(?)")) {
                mark.setString(1,adminEmail); mark.executeUpdate();
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return result;
    }

    public static class AdminReport {
        public final int id;
        public final String reason, details, status, summary;
        AdminReport(int id, String reason, String details, String status, String summary) {
            this.id=id; this.reason=reason; this.details=details; this.status=status; this.summary=summary;
        }
        @Override public String toString() { return "#" + id + " · " + reason + " · " + status; }
    }

    public static class AdminOrder {
        public final int productId;
        public final String productName, category, paymentMethod, purchasedAt;
        public final double price;
        public final String buyerName, buyerEmail, buyerStudentId, sellerName, sellerEmail, sellerStudentId;
        AdminOrder(int productId, String productName, String category, double price, String paymentMethod, String purchasedAt,
                   String buyerName, String buyerEmail, String buyerStudentId, String sellerName, String sellerEmail, String sellerStudentId) {
            this.productId=productId; this.productName=productName; this.category=category; this.price=price;
            this.paymentMethod=paymentMethod; this.purchasedAt=purchasedAt; this.buyerName=buyerName; this.buyerEmail=buyerEmail;
            this.buyerStudentId=buyerStudentId; this.sellerName=sellerName; this.sellerEmail=sellerEmail; this.sellerStudentId=sellerStudentId;
        }
        @Override public String toString() { return productName + " · " + buyerName + " · BDT " + String.format(java.util.Locale.ROOT, "%.2f", price); }
    }

    public static class AdminOrderMessage {
        public final String senderName, senderEmail, senderRole, message, sentAt;
        AdminOrderMessage(String senderName, String senderEmail, String senderRole, String message, String sentAt) {
            this.senderName=senderName; this.senderEmail=senderEmail; this.senderRole=senderRole; this.message=message; this.sentAt=sentAt;
        }
    }

    public static List<AdminOrder> getAdminOrders(String adminEmail) {
        List<AdminOrder> orders = new ArrayList<>();
        if (!adminAllowed(adminEmail)) return orders;
        String sql = "SELECT p.id,p.name,p.category,p.price,COALESCE(NULLIF(p.payment_method,''),'Not recorded') payment_method,"
                + "COALESCE(p.sold_at,(SELECT MIN(n.created_at) FROM notifications n WHERE n.product_id=p.id AND n.type='SOLD'),'Earlier purchase') purchased_at,"
                + "COALESCE(NULLIF(b.name,''),'Student') buyer_name,b.email buyer_email,b.student_id buyer_student_id,"
                + "COALESCE(NULLIF(s.name,''),'Student') seller_name,s.email seller_email,s.student_id seller_student_id "
                + "FROM products p LEFT JOIN users b ON lower(b.email)=lower(p.buyer_email) "
                + "LEFT JOIN users s ON lower(s.email)=lower(p.seller_email) "
                + "WHERE p.is_sold=1 AND p.buyer_email IS NOT NULL ORDER BY p.sold_at DESC,p.id DESC";
        try (Connection conn=connect(); Statement stmt=conn.createStatement(); ResultSet rs=stmt.executeQuery(sql)) {
            while (rs.next()) orders.add(new AdminOrder(rs.getInt("id"), rs.getString("name"), rs.getString("category"),
                    rs.getDouble("price"), rs.getString("payment_method"), rs.getString("purchased_at"), rs.getString("buyer_name"),
                    rs.getString("buyer_email"), rs.getString("buyer_student_id"), rs.getString("seller_name"), rs.getString("seller_email"), rs.getString("seller_student_id")));
        } catch (SQLException e) { e.printStackTrace(); }
        return orders;
    }

    public static List<AdminOrderMessage> getAdminOrderMessages(String adminEmail, int productId) {
        List<AdminOrderMessage> messages = new ArrayList<>();
        if (!adminAllowed(adminEmail)) return messages;
        String sql = "SELECT COALESCE(NULLIF(u.name,''),'Student') sender_name,u.email sender_email,"
                + "CASE WHEN lower(m.sender_email)=lower(p.buyer_email) THEN 'Buyer' ELSE 'Seller' END sender_role,"
                + "m.message,m.created_at FROM products p JOIN chat_messages m ON m.product_id=p.id "
                + "JOIN users u ON lower(u.email)=lower(m.sender_email) "
                + "WHERE p.id=? AND p.is_sold=1 AND lower(m.sender_email) IN (lower(p.buyer_email),lower(p.seller_email)) "
                + "AND lower(m.recipient_email) IN (lower(p.buyer_email),lower(p.seller_email)) ORDER BY m.id ASC";
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs=stmt.executeQuery()) {
                while (rs.next()) messages.add(new AdminOrderMessage(rs.getString("sender_name"), rs.getString("sender_email"),
                        rs.getString("sender_role"), rs.getString("message"), rs.getString("created_at")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return messages;
    }

    public static List<AdminReport> getAdminReports(String adminEmail) {
        List<AdminReport> reports = new ArrayList<>();
        if (!adminAllowed(adminEmail)) return reports;
        String sql = "SELECT r.id,r.reason,r.details,COALESCE(r.status,'OPEN') status,r.created_at, "
                + "COALESCE(NULLIF(reporter.name,''),'Student') reporter,COALESCE(NULLIF(target.name,''),'Former student') target, "
                + "COALESCE(p.name,'Removed listing') product FROM user_reports r "
                + "LEFT JOIN users reporter ON lower(reporter.email)=lower(r.reporter_email) "
                + "LEFT JOIN users target ON lower(target.email)=lower(r.reported_email) LEFT JOIN products p ON p.id=r.product_id ORDER BY r.id DESC";
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String summary = "Listing: " + rs.getString("product") + "\nReported seller: " + rs.getString("target")
                        + "\nReported by: " + rs.getString("reporter") + "\nReason: " + rs.getString("reason")
                        + "\nDetails: " + (rs.getString("details") == null ? "(none)" : rs.getString("details"))
                        + "\nSubmitted: " + rs.getString("created_at");
                reports.add(new AdminReport(rs.getInt("id"), rs.getString("reason"), rs.getString("details"), rs.getString("status"), summary));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return reports;
    }

    public static boolean reviewReport(String adminEmail, int reportId, String status) {
        if (!adminAllowed(adminEmail) || !("RESOLVED".equals(status) || "DISMISSED".equals(status))) return false;
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement("UPDATE user_reports SET status=? WHERE id=?")) {
            stmt.setString(1,status); stmt.setInt(2,reportId);
            boolean changed=stmt.executeUpdate()==1;
            if (changed) recordAdminAudit(adminEmail,"Report " + status.toLowerCase(java.util.Locale.ROOT),"REPORT","#" + reportId);
            return changed;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static boolean deleteProductAsAdmin(String adminEmail, int productId) {
        if (!adminAllowed(adminEmail)) return false;
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement("DELETE FROM products WHERE id=? AND is_sold=0")) {
            stmt.setInt(1,productId);
            boolean removed=stmt.executeUpdate()==1;
            if (removed) recordAdminAudit(adminEmail,"Listing removed","PRODUCT","#" + productId);
            return removed;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static List<String> getAdminProducts(String adminEmail) {
        if (!adminAllowed(adminEmail)) return new ArrayList<>();
        return getProductRows("SELECT p.*, COALESCE(NULLIF(u.name,''),'Student seller') AS seller_name FROM products p "
                + "LEFT JOIN users u ON lower(u.email)=lower(p.seller_email) WHERE p.is_sold=0 ORDER BY p.id DESC");
    }

    /** Upgrade older plaintext credentials when opening an existing local database. */
    private static void migrateLegacyPasswords(Connection conn) throws SQLException {
        List<String[]> legacy = new ArrayList<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT id, password FROM users")) {
            while (rs.next()) {
                String stored = rs.getString("password");
                if (stored != null && !stored.startsWith("pbkdf2$")) legacy.add(new String[]{rs.getString("id"), stored});
            }
        }
        try (PreparedStatement update = conn.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
            for (String[] row : legacy) {
                update.setString(1, hashPassword(row[1]));
                update.setString(2, row[0]);
                update.addBatch();
            }
            if (!legacy.isEmpty()) update.executeBatch();
        }
    }

    private static String hashPassword(String password) {
        byte[] salt = new byte[16];
        PASSWORD_RANDOM.nextBytes(salt);
        byte[] hash = derivePassword(password, salt, PASSWORD_ITERATIONS);
        return "pbkdf2$" + PASSWORD_ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    private static boolean verifyPassword(String password, String stored) {
        if (password == null || stored == null) return false;
        try {
            String[] parts = stored.split("\\$", -1);
            if (parts.length != 4 || !"pbkdf2".equals(parts[0])) return false;
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 1 || iterations > 1_000_000) return false;
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            return MessageDigest.isEqual(expected, derivePassword(password, salt, iterations));
        } catch (IllegalArgumentException e) { return false; }
    }

    private static byte[] derivePassword(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing is unavailable", e);
        } finally { spec.clearPassword(); }
    }

    /** Keeps databases created by earlier project versions usable. */
    private static void migrateProducts(Connection conn) throws SQLException {
        java.util.Set<String> columns = new java.util.HashSet<>();
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("PRAGMA table_info(products)")) {
            while (rs.next()) columns.add(rs.getString("name").toLowerCase());
        }
        legacyTitleColumn = columns.contains("title");
        boolean needsSoldMigration = !columns.contains("is_sold");

        String[][] additions = {
                {"name", "TEXT"}, {"description", "TEXT"}, {"price", "REAL DEFAULT 0"},
                {"category", "TEXT DEFAULT 'General'"}, {"seller_email", "TEXT"},
                {"is_sold", "INTEGER DEFAULT 0"}, {"buyer_email", "TEXT"}, {"image_path", "TEXT"},
                {"payment_method", "TEXT"}, {"sold_at", "TEXT"}, {"listing_status", "TEXT DEFAULT 'AVAILABLE'"}
        };
        try (Statement stmt = conn.createStatement()) {
            for (String[] addition : additions) {
                if (!columns.contains(addition[0])) stmt.execute("ALTER TABLE products ADD COLUMN " + addition[0] + " " + addition[1]);
            }
            if (columns.contains("title")) stmt.executeUpdate("UPDATE products SET name = title WHERE name IS NULL OR name = ''");
            if (needsSoldMigration && columns.contains("status")) {
                stmt.executeUpdate("UPDATE products SET is_sold = CASE WHEN lower(status) IN ('available','reserved') THEN 0 ELSE 1 END");
                stmt.executeUpdate("UPDATE products SET listing_status = CASE WHEN lower(status)='reserved' THEN 'RESERVED' ELSE 'AVAILABLE' END WHERE is_sold=0");
            }
            if (columns.contains("seller_id")) {
                stmt.executeUpdate("UPDATE products SET seller_email = (SELECT email FROM users WHERE users.id = products.seller_id) WHERE seller_email IS NULL OR seller_email = ''");
            }
        }
    }

    /** Adds read-only history entries for purchases made before notifications existed. */
    private static void migrateSoldNotifications(Connection conn) throws SQLException {
        String sellerSql = "INSERT INTO notifications(recipient_email, type, product_id, product_name, message, is_read) "
                + "SELECT p.seller_email, 'SOLD', p.id, p.name, 'Your listing was purchased by ' || COALESCE(NULLIF(buyer.name,''),'another student') || '.', 1 "
                + "FROM products p LEFT JOIN users buyer ON lower(buyer.email) = lower(p.buyer_email) "
                + "WHERE p.is_sold = 1 AND p.seller_email IS NOT NULL AND p.seller_email <> '' "
                + "AND buyer.id IS NOT NULL "
                + "AND p.buyer_email IS NOT NULL AND NOT EXISTS (SELECT 1 FROM notifications n "
                + "WHERE n.recipient_email = p.seller_email AND n.type = 'SOLD' AND n.product_id = p.id)";
        String buyerSql = "INSERT INTO notifications(recipient_email, type, product_id, product_name, message, is_read) "
                + "SELECT p.buyer_email, 'PURCHASED', p.id, p.name, 'You purchased this item from ' || COALESCE(NULLIF(seller.name,''),'another student') || '.', 1 "
                + "FROM products p LEFT JOIN users seller ON lower(seller.email) = lower(p.seller_email) "
                + "WHERE p.is_sold = 1 AND p.buyer_email IS NOT NULL AND p.buyer_email <> '' "
                + "AND seller.id IS NOT NULL "
                + "AND NOT EXISTS (SELECT 1 FROM notifications n "
                + "WHERE n.recipient_email = p.buyer_email AND n.type = 'PURCHASED' AND n.product_id = p.id)";
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sellerSql);
            stmt.executeUpdate(buyerSql);
        }
    }

    public static boolean registerUser(String name, String studentId, String email, String password, String role) {
        return registerUserWithRecoveryCode(name, studentId, email, password, role) != null;
    }

    /** Creates an account and returns its one-time recovery code for the user to save. */
    public static String registerUserWithRecoveryCode(String name, String studentId, String email, String password, String role) {
        String registrationError = validateRegistration(name, studentId, email, password);
        if (!registrationError.isEmpty()) {
            System.err.println("Registration rejected: " + registrationError);
            return null;
        }
        String recoveryCode = createRecoveryCodeValue();
        String duplicateSql = "SELECT 1 FROM users WHERE lower(email)=lower(?) OR lower(student_id)=lower(?)";
        String sql = "INSERT INTO users(name, student_id, email, password, role, password_recovery_hash) VALUES(?,?,?,?,?,?)";
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement duplicate = conn.prepareStatement(duplicateSql)) {
                duplicate.setString(1, email.trim());
                duplicate.setString(2, studentId.trim());
                try (ResultSet rs = duplicate.executeQuery()) {
                    if (rs.next()) { conn.rollback(); return null; }
                }
            }
            try (PreparedStatement insert = conn.prepareStatement(sql)) {
                insert.setString(1, name.trim());
                insert.setString(2, studentId.trim());
                insert.setString(3, email.trim().toLowerCase(java.util.Locale.ROOT));
                insert.setString(4, hashPassword(password));
                insert.setString(5, "Student");
                insert.setString(6, hashPassword(recoveryCode));
                insert.executeUpdate();
            }
            try (PreparedStatement notify = conn.prepareStatement("INSERT INTO notifications(recipient_email,type,product_id,product_name,message) VALUES(?, 'ADMIN_NEW_USER', NULL, ?, ?)")) {
                notify.setString(1, ADMIN_EMAIL); notify.setString(2, name.trim());
                notify.setString(3, "Email: " + email.trim().toLowerCase(java.util.Locale.ROOT) + "  ·  Student ID: " + studentId.trim());
                notify.executeUpdate();
            }
            try (PreparedStatement audit = conn.prepareStatement("INSERT INTO admin_audit_log(actor_email,action,target_type,target_ref) VALUES(?, 'New student registered', 'USER', ?)")) {
                audit.setString(1, ADMIN_EMAIL); audit.setString(2, email.trim().toLowerCase(java.util.Locale.ROOT)); audit.executeUpdate();
            }
            conn.commit();
            return recoveryCode;
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    private static String createRecoveryCodeValue() {
        return String.format(java.util.Locale.ROOT, "%06d", PASSWORD_RANDOM.nextInt(1_000_000));
    }

    /** Generates/replaces the recovery code only after verifying the signed-in user's password. */
    public static String regenerateRecoveryCode(String email, String currentPassword) {
        if (email == null || currentPassword == null || currentPassword.isEmpty()) return null;
        String code = createRecoveryCodeValue();
        try (Connection conn = connect(); PreparedStatement verify = conn.prepareStatement(
                "SELECT password FROM users WHERE lower(email)=lower(?) AND COALESCE(is_disabled,0)=0")) {
            verify.setString(1, email.trim());
            try (ResultSet rs = verify.executeQuery()) {
                if (!rs.next() || !verifyPassword(currentPassword, rs.getString("password"))) return null;
            }
            try (PreparedStatement update = conn.prepareStatement("UPDATE users SET password_recovery_hash=?,recovery_failed_attempts=0,recovery_locked_until=0,email_reset_code_hash=NULL,email_reset_expires_at=0,email_reset_failed_attempts=0,email_reset_locked_until=0 WHERE lower(email)=lower(?)")) {
                update.setString(1, hashPassword(code));
                update.setString(2, email.trim());
                boolean changed=update.executeUpdate() == 1;
                if (changed) recordAccountActivity(conn,email,"Recovery code regenerated");
                return changed ? code : null;
            }
        } catch (SQLException e) { e.printStackTrace(); return null; }
    }

    public enum EmailResetRequestStatus { SENT, NOT_CONFIGURED, INVALID_EMAIL, RATE_LIMITED, DELIVERY_FAILED }

    /** Requests a short-lived code through SMTP without revealing whether an address is registered. */
    public static EmailResetRequestStatus requestEmailPasswordReset(String email) {
        if (!EmailService.isConfigured()) return EmailResetRequestStatus.NOT_CONFIGURED;
        if (!isValidEmail(email)) return EmailResetRequestStatus.INVALID_EMAIL;
        long now=System.currentTimeMillis()/1000L;
        long lastSent,windowStart; int sentCount;
        try (Connection conn=connect(); PreparedStatement find=conn.prepareStatement(
                "SELECT email_reset_last_sent,email_reset_send_window_start,email_reset_send_count FROM users WHERE lower(email)=lower(?) AND COALESCE(is_disabled,0)=0")) {
            find.setString(1,email.trim());
            try (ResultSet rs=find.executeQuery()) {
                if (!rs.next()) return EmailResetRequestStatus.SENT; // same outward response for unknown addresses
                lastSent=rs.getLong("email_reset_last_sent"); windowStart=rs.getLong("email_reset_send_window_start"); sentCount=rs.getInt("email_reset_send_count");
            }
            if (now-lastSent<60 || (now-windowStart<24*60*60 && sentCount>=5)) return EmailResetRequestStatus.RATE_LIMITED;
            String code=createRecoveryCodeValue();
            if (!EmailService.sendPasswordResetCode(email.trim(),code)) return EmailResetRequestStatus.DELIVERY_FAILED;
            boolean resetWindow=windowStart==0 || now-windowStart>=24*60*60;
            long newWindow=resetWindow?now:windowStart;
            int newCount=resetWindow?1:sentCount+1;
            try (PreparedStatement update=conn.prepareStatement("UPDATE users SET email_reset_code_hash=?,email_reset_expires_at=?,email_reset_failed_attempts=0,email_reset_locked_until=0,email_reset_last_sent=?,email_reset_send_window_start=?,email_reset_send_count=? WHERE lower(email)=lower(?)")) {
                update.setString(1,hashPassword(code)); update.setLong(2,now+15*60); update.setLong(3,now);
                update.setLong(4,newWindow); update.setInt(5,newCount); update.setString(6,email.trim());
                return update.executeUpdate()==1?EmailResetRequestStatus.SENT:EmailResetRequestStatus.DELIVERY_FAILED;
            }
        } catch(SQLException e) { e.printStackTrace(); return EmailResetRequestStatus.DELIVERY_FAILED; }
    }

    /** Verifies and consumes an emailed, short-lived password-reset code. */
    public static boolean resetPasswordWithEmailCode(String email,String emailCode,String newPassword) {
        if (!isValidEmail(email) || emailCode==null || newPassword==null || !isStrongPassword(newPassword)) return false;
        try (Connection conn=connect()) {
            conn.setAutoCommit(false);
            String storedHash; long expiresAt,lockedUntil; int attempts;
            try (PreparedStatement find=conn.prepareStatement("SELECT email_reset_code_hash,COALESCE(email_reset_expires_at,0) expires,COALESCE(email_reset_failed_attempts,0) attempts,COALESCE(email_reset_locked_until,0) locked FROM users WHERE lower(email)=lower(?) AND COALESCE(is_disabled,0)=0")) {
                find.setString(1,email.trim());
                try (ResultSet rs=find.executeQuery()) {
                    if (!rs.next()) { conn.rollback(); return false; }
                    storedHash=rs.getString("email_reset_code_hash"); expiresAt=rs.getLong("expires");
                    attempts=rs.getInt("attempts"); lockedUntil=rs.getLong("locked");
                }
            }
            long now=System.currentTimeMillis()/1000L;
            if (lockedUntil>now || expiresAt<now || storedHash==null) { conn.rollback(); return false; }
            String code=emailCode.trim();
            boolean valid=code.matches("\\d{6}") && verifyPassword(code,storedHash);
            if (!valid) {
                long nextLock=attempts+1>=5?now+15*60:0;
                try (PreparedStatement fail=conn.prepareStatement("UPDATE users SET email_reset_failed_attempts=email_reset_failed_attempts+1,email_reset_locked_until=CASE WHEN email_reset_failed_attempts+1>=5 THEN ? ELSE 0 END WHERE lower(email)=lower(?)")) {
                    fail.setLong(1,nextLock); fail.setString(2,email.trim()); fail.executeUpdate();
                }
                conn.commit(); return false;
            }
            try (PreparedStatement update=conn.prepareStatement("UPDATE users SET password=?,password_recovery_hash=NULL,recovery_failed_attempts=0,recovery_locked_until=0,email_reset_code_hash=NULL,email_reset_expires_at=0,email_reset_failed_attempts=0,email_reset_locked_until=0 WHERE lower(email)=lower(?)")) {
                update.setString(1,hashPassword(newPassword)); update.setString(2,email.trim());
                boolean changed=update.executeUpdate()==1;
                if (changed) conn.commit(); else conn.rollback();
                return changed;
            }
        } catch(SQLException e) { e.printStackTrace(); return false; }
    }

    /** Verifies and consumes a one-time recovery code while setting a new password. */
    public static boolean resetPasswordWithRecoveryCode(String email, String recoveryCode, String newPassword) {
        if (!isValidEmail(email) || recoveryCode == null || newPassword == null || !isStrongPassword(newPassword)) return false;
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            String storedHash;
            int failedAttempts;
            long lockedUntil;
            try (PreparedStatement find = conn.prepareStatement("SELECT password_recovery_hash,COALESCE(recovery_failed_attempts,0) attempts,COALESCE(recovery_locked_until,0) locked_until FROM users WHERE lower(email)=lower(?) AND COALESCE(is_disabled,0)=0")) {
                find.setString(1, email.trim());
                try (ResultSet rs = find.executeQuery()) {
                    if (!rs.next()) { conn.rollback(); return false; }
                    storedHash = rs.getString("password_recovery_hash");
                    failedAttempts = rs.getInt("attempts");
                    lockedUntil = rs.getLong("locked_until");
                }
            }
            long now = System.currentTimeMillis() / 1000L;
            if (lockedUntil > now) { conn.rollback(); return false; }
            String normalizedCode = recoveryCode.trim().toUpperCase(java.util.Locale.ROOT);
            boolean currentFormat=normalizedCode.matches("\\d{6}");
            boolean legacyFormat=normalizedCode.matches("[A-F0-9]{8}(-[A-F0-9]{8}){3}");
            boolean validCode = (currentFormat || legacyFormat) && verifyPassword(normalizedCode, storedHash);
            if (!validCode) {
                long nextLock = failedAttempts + 1 >= 5 ? now + 15 * 60 : 0;
                try (PreparedStatement fail = conn.prepareStatement("UPDATE users SET recovery_failed_attempts=recovery_failed_attempts+1,recovery_locked_until=CASE WHEN recovery_failed_attempts+1>=5 THEN ? ELSE 0 END WHERE lower(email)=lower(?)")) {
                    fail.setLong(1,nextLock); fail.setString(2,email.trim()); fail.executeUpdate();
                }
                conn.commit();
                return false;
            }
            try (PreparedStatement update = conn.prepareStatement("UPDATE users SET password=?,password_recovery_hash=NULL,recovery_failed_attempts=0,recovery_locked_until=0,email_reset_code_hash=NULL,email_reset_expires_at=0,email_reset_failed_attempts=0,email_reset_locked_until=0 WHERE lower(email)=lower(?)")) {
                update.setString(1, hashPassword(newPassword));
                update.setString(2, email.trim());
                boolean updated = update.executeUpdate() == 1;
                if (updated) conn.commit(); else conn.rollback();
                return updated;
            }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Shared registration rules used by both JavaFX registration screens and the database layer. */
    public static String validateRegistration(String name, String studentId, String email, String password) {
        if (name == null || name.trim().isEmpty()) return "Enter your full name.";
        if (name.trim().length() > 80) return "Name must be 80 characters or fewer.";
        if (studentId == null || studentId.trim().isEmpty()) return "Enter your student ID.";
        if (studentId.trim().length() > 50) return "Student ID must be 50 characters or fewer.";
        if (!isValidEmail(email)) return "Enter a valid email address, for example name@example.com.";
        if (email.trim().equalsIgnoreCase(ADMIN_EMAIL)) return "This address is reserved for the marketplace administrator. Use Admin account setup.";
        if (!isStrongPassword(password)) return "Password must be at least 6 characters and include uppercase, lowercase, a number, and a symbol; spaces are not allowed.";
        return "";
    }

    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        String value = email.trim();
        if (value.length() > 254 || value.contains("..")) return false;
        return value.matches("(?i)^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");
    }

    public static boolean isStrongPassword(String password) {
        if (password == null || password.length() < 6 || password.length() > 128 || password.matches(".*\\s.*")) return false;
        boolean upper = false, lower = false, digit = false, symbol = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) upper = true;
            else if (Character.isLowerCase(c)) lower = true;
            else if (Character.isDigit(c)) digit = true;
            else symbol = true;
        }
        return upper && lower && digit && symbol;
    }

    public static boolean loginUser(String email, String password) {
        String sql = "SELECT password FROM users WHERE lower(email) = lower(?) AND COALESCE(is_disabled,0)=0";
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (!rs.next() || !verifyPassword(password, rs.getString("password"))) return false;
            }
            recordAccountActivity(conn, email, "Signed in");
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void recordAccountActivity(Connection conn, String email, String event) throws SQLException {
        try (PreparedStatement stmt=conn.prepareStatement("INSERT INTO account_activity(email,event) VALUES(?,?)")) {
            stmt.setString(1,email.trim().toLowerCase(java.util.Locale.ROOT)); stmt.setString(2,event); stmt.executeUpdate();
        }
    }

    public static class StudentProfile {
        public final String name, studentId, email, phone, campus, department, studyYear, location, bio, imagePath;
        StudentProfile(String name, String studentId, String email, String phone, String campus, String department, String studyYear, String location, String bio, String imagePath) {
            this.name=name; this.studentId=studentId; this.email=email; this.phone=phone; this.campus=campus; this.department=department; this.studyYear=studyYear; this.location=location; this.bio=bio; this.imagePath=imagePath;
        }
    }

    public static StudentProfile getStudentProfile(String email) {
        String sql="SELECT COALESCE(name,''),COALESCE(student_id,''),email,COALESCE(phone,''),COALESCE(campus,''),COALESCE(department,''),COALESCE(study_year,''),COALESCE(location,''),COALESCE(bio,''),COALESCE(profile_image,'') FROM users WHERE lower(email)=lower(?)";
        try(Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)){ stmt.setString(1,email); try(ResultSet rs=stmt.executeQuery()){ if(rs.next()) return new StudentProfile(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getString(7),rs.getString(8),rs.getString(9),rs.getString(10)); } } catch(SQLException e){e.printStackTrace();} return null;
    }

    public static boolean updateStudentProfile(String email,String name,String studentId,String phone,String campus,String department,String studyYear,String location,String bio,String imagePath) {
        if(email==null || name==null || name.trim().length()<2 || name.trim().length()>60 || studentId==null || studentId.trim().length()<2 || studentId.trim().length()>40) return false;
        if(lengthOver(phone,40)||lengthOver(campus,100)||lengthOver(department,100)||lengthOver(studyYear,40)||lengthOver(location,120)||lengthOver(bio,500)||lengthOver(imagePath,2000)) return false;
        String sql="UPDATE users SET name=?,student_id=?,phone=?,campus=?,department=?,study_year=?,location=?,bio=?,profile_image=? WHERE lower(email)=lower(?)";
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement(sql)){stmt.setString(1,name.trim());stmt.setString(2,studentId.trim());stmt.setString(3,safeTrim(phone));stmt.setString(4,safeTrim(campus));stmt.setString(5,safeTrim(department));stmt.setString(6,safeTrim(studyYear));stmt.setString(7,safeTrim(location));stmt.setString(8,safeTrim(bio));stmt.setString(9,imagePath==null||imagePath.trim().isEmpty()?null:imagePath.trim());stmt.setString(10,email.trim());return stmt.executeUpdate()==1;}catch(SQLException e){e.printStackTrace();return false;}
    }

    private static boolean lengthOver(String value,int max){return value!=null&&value.trim().length()>max;}
    private static String safeTrim(String value){return value==null?null:value.trim();}

    public static boolean addProduct(String name, String description, double price, String category, String sellerEmail) {
        return addProduct(name,description,price,category,sellerEmail,null);
    }

    public static boolean addProduct(String name,String description,double price,String category,String sellerEmail,String imagePath) {
        List<String> images=new ArrayList<>(); if(imagePath!=null&&!imagePath.trim().isEmpty())images.add(imagePath);
        return addProductFull(name,description,price,category,sellerEmail,images,null,"Good",false,"","PUBLISHED",30);
    }

    public static boolean addProductFull(String name,String description,double price,String category,String sellerEmail,
                                        List<String> imagePaths,String videoPath,String condition,boolean negotiable,
                                        String attributes,String state,int expiryDays) {
        if(!validListing(name,description,price,category,imagePaths,videoPath,condition,attributes,state,expiryDays))return false;
        String primary=imagePaths.isEmpty()?null:imagePaths.get(0);
        String columns=legacyTitleColumn?"title,name,description,price,category,seller_email,is_sold,image_path,condition,negotiable,custom_attributes,video_path,listing_state":"name,description,price,category,seller_email,is_sold,image_path,condition,negotiable,custom_attributes,video_path,listing_state";
        int count=legacyTitleColumn?13:12;
        String sql="INSERT INTO products("+columns+") VALUES("+String.join(",",java.util.Collections.nCopies(count,"?"))+")";
        try(Connection conn=connect()){
            conn.setAutoCommit(false);
            int productId;
            try(PreparedStatement stmt=conn.prepareStatement(sql)){
                int i=1;if(legacyTitleColumn)stmt.setString(i++,name.trim());
                stmt.setString(i++,name.trim());stmt.setString(i++,description.trim());stmt.setDouble(i++,price);stmt.setString(i++,category.trim());stmt.setString(i++,sellerEmail.trim());stmt.setInt(i++,0);stmt.setString(i++,primary);stmt.setString(i++,condition);stmt.setInt(i++,negotiable?1:0);stmt.setString(i++,trimOrNull(attributes));stmt.setString(i++,trimOrNull(videoPath));stmt.setString(i,state);
                stmt.executeUpdate();
            }
            try(Statement id=conn.createStatement();ResultSet rs=id.executeQuery("SELECT last_insert_rowid()")){if(!rs.next()){conn.rollback();return false;}productId=rs.getInt(1);}
            insertProductImages(conn,productId,imagePaths);
            setListingExpiry(conn,productId,state,expiryDays);
            conn.commit();return true;
        }catch(SQLException e){e.printStackTrace();return false;}
    }

    public static boolean updateProduct(int productId,String name,String description,double price,String category,String sellerEmail,String imagePath) {
        List<String> images=new ArrayList<>();if(imagePath!=null&&!imagePath.trim().isEmpty())images.add(imagePath);
        return updateProductFull(productId,name,description,price,category,sellerEmail,images,null,"Good",false,"","PUBLISHED",30);
    }

    public static boolean updateProductFull(int productId,String name,String description,double price,String category,String sellerEmail,
                                            List<String> imagePaths,String videoPath,String condition,boolean negotiable,
                                            String attributes,String state,int expiryDays) {
        if(!validListing(name,description,price,category,imagePaths,videoPath,condition,attributes,state,expiryDays))return false;
        String primary=imagePaths.isEmpty()?null:imagePaths.get(0);
        String set=legacyTitleColumn?"title=?,name=?,description=?,price=?,category=?,image_path=?,condition=?,negotiable=?,custom_attributes=?,video_path=?,listing_state=?":"name=?,description=?,price=?,category=?,image_path=?,condition=?,negotiable=?,custom_attributes=?,video_path=?,listing_state=?";
        try(Connection conn=connect()){
            conn.setAutoCommit(false);double oldPrice;
            try(PreparedStatement find=conn.prepareStatement("SELECT price FROM products WHERE id=? AND lower(seller_email)=lower(?) AND is_sold=0")){find.setInt(1,productId);find.setString(2,sellerEmail);try(ResultSet rs=find.executeQuery()){if(!rs.next()){conn.rollback();return false;}oldPrice=rs.getDouble(1);}}
            try(PreparedStatement stmt=conn.prepareStatement("UPDATE products SET "+set+" WHERE id=? AND lower(seller_email)=lower(?) AND is_sold=0")){
                int i=1;if(legacyTitleColumn)stmt.setString(i++,name.trim());stmt.setString(i++,name.trim());stmt.setString(i++,description.trim());stmt.setDouble(i++,price);stmt.setString(i++,category.trim());stmt.setString(i++,primary);stmt.setString(i++,condition);stmt.setInt(i++,negotiable?1:0);stmt.setString(i++,trimOrNull(attributes));stmt.setString(i++,trimOrNull(videoPath));stmt.setString(i++,state);stmt.setInt(i++,productId);stmt.setString(i,sellerEmail);if(stmt.executeUpdate()!=1){conn.rollback();return false;}}
            try(PreparedStatement delete=conn.prepareStatement("DELETE FROM product_images WHERE product_id=?")){delete.setInt(1,productId);delete.executeUpdate();}
            insertProductImages(conn,productId,imagePaths);setListingExpiry(conn,productId,state,expiryDays);
            if(Math.abs(oldPrice-price)>0.005)insertWishlistAlert(conn,productId,name,"SAVED_PRICE","The listing price changed to BDT "+price+".");
            conn.commit();return true;
        }catch(SQLException e){e.printStackTrace();return false;}
    }

    private static boolean validListing(String name,String description,double price,String category,List<String> images,String videoPath,String condition,String attributes,String state,int expiryDays){
        if(name==null||name.trim().isEmpty()||name.trim().length()>120||description==null||description.trim().isEmpty()||description.trim().length()>3000||!Double.isFinite(price)||price<=0||category==null||category.trim().isEmpty()||category.trim().length()>80)return false;
        if(images==null||images.size()>6||lengthOver(videoPath,2000)||lengthOver(attributes,1200)||!("New".equals(condition)||"Like New".equals(condition)||"Good".equals(condition)||"Used".equals(condition))||!("DRAFT".equals(state)||"PUBLISHED".equals(state)))return false;
        if(!"DRAFT".equals(state)&&expiryDays!=0&&expiryDays!=7&&expiryDays!=30&&expiryDays!=60&&expiryDays!=90)return false;
        for(String image:images)if(image==null||image.trim().isEmpty()||image.trim().length()>2000)return false;
        return true;
    }

    private static String trimOrNull(String value){return value==null||value.trim().isEmpty()?null:value.trim();}

    private static void insertProductImages(Connection conn,int productId,List<String> imagePaths)throws SQLException{
        try(PreparedStatement stmt=conn.prepareStatement("INSERT OR IGNORE INTO product_images(product_id,image_path,sort_order) VALUES(?,?,?)")){
            for(int i=0;i<imagePaths.size();i++){stmt.setInt(1,productId);stmt.setString(2,imagePaths.get(i));stmt.setInt(3,i);stmt.addBatch();}stmt.executeBatch();
        }
    }

    private static void setListingExpiry(Connection conn,int productId,String state,int expiryDays)throws SQLException{
        String sql="UPDATE products SET expires_at=CASE WHEN ?='PUBLISHED' AND ?>0 THEN datetime('now','+' || ? || ' days') ELSE NULL END WHERE id=?";
        try(PreparedStatement stmt=conn.prepareStatement(sql)){stmt.setString(1,state);stmt.setInt(2,expiryDays);stmt.setInt(3,expiryDays);stmt.setInt(4,productId);stmt.executeUpdate();}
    }

    private static void expireListings(){
        try(Connection conn=connect();Statement stmt=conn.createStatement()){
            stmt.executeUpdate("UPDATE products SET listing_state='EXPIRED' WHERE is_sold=0 AND listing_state='PUBLISHED' AND expires_at IS NOT NULL AND datetime(expires_at)<=CURRENT_TIMESTAMP");
        }catch(SQLException e){e.printStackTrace();}
    }

    public static List<String> getProductImages(int productId){
        List<String> images=new ArrayList<>();
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("SELECT image_path FROM product_images WHERE product_id=? ORDER BY sort_order,image_path")){
            stmt.setInt(1,productId);try(ResultSet rs=stmt.executeQuery()){while(rs.next())images.add(rs.getString(1));}
        }catch(SQLException e){e.printStackTrace();}
        if(images.isEmpty()){
            try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("SELECT image_path FROM products WHERE id=? AND image_path IS NOT NULL AND image_path<>''")){stmt.setInt(1,productId);try(ResultSet rs=stmt.executeQuery()){if(rs.next())images.add(rs.getString(1));}}catch(SQLException e){e.printStackTrace();}
        }
        return images;
    }
    public static boolean updateListingStatus(int productId,String sellerEmail,String status) {
        if(!"AVAILABLE".equals(status)&&!"RESERVED".equals(status)) return false;
        try(Connection conn=connect()){
            conn.setAutoCommit(false);
            String oldStatus=null, productName="Listing";
            try(PreparedStatement find=conn.prepareStatement("SELECT name,COALESCE(listing_status,'AVAILABLE') FROM products WHERE id=? AND lower(seller_email)=lower(?) AND is_sold=0")){
                find.setInt(1,productId); find.setString(2,sellerEmail);
                try(ResultSet rs=find.executeQuery()){if(!rs.next()){conn.rollback();return false;} productName=rs.getString(1);oldStatus=rs.getString(2);}
            }
            if(status.equalsIgnoreCase(oldStatus)){conn.rollback();return true;}
            try(PreparedStatement update=conn.prepareStatement("UPDATE products SET listing_status=? WHERE id=? AND lower(seller_email)=lower(?) AND is_sold=0 AND listing_state='PUBLISHED'")){
                update.setString(1,status);update.setInt(2,productId);update.setString(3,sellerEmail);
                if(update.executeUpdate()!=1){conn.rollback();return false;}
            }
            String msg="Listing status changed to "+("AVAILABLE".equals(status)?"Available":"Reserved")+".";
            insertWishlistAlert(conn,productId,productName,"SAVED_STATUS",msg);
            conn.commit();return true;
        }catch(SQLException e){e.printStackTrace();return false;}
    }

    private static void insertWishlistAlert(Connection conn,int productId,String productName,String type,String message)throws SQLException{
        String sql="INSERT INTO notifications(recipient_email,type,product_id,product_name,message) "
                +"SELECT s.user_email,?,?,?,? FROM saved_products s JOIN products p ON p.id=s.product_id "
                +"WHERE p.id=? AND lower(s.user_email)<>lower(p.seller_email)";
        try(PreparedStatement stmt=conn.prepareStatement(sql)){
            stmt.setString(1,type);stmt.setInt(2,productId);stmt.setString(3,productName);stmt.setString(4,message);stmt.setInt(5,productId);stmt.executeUpdate();
        }
    }
    public static List<String> getAllProducts() {
        expireListings();
        String sql = "SELECT p.*, COALESCE(NULLIF(u.name,''),'Student seller') AS seller_name "
                + "FROM products p LEFT JOIN users u ON lower(u.email) = lower(p.seller_email) WHERE p.is_sold=0 AND p.listing_state='PUBLISHED' AND (p.expires_at IS NULL OR datetime(p.expires_at)>CURRENT_TIMESTAMP) ORDER BY p.id DESC";
        return getProductRows(sql);
    }

    public static List<String> getAllProducts(String viewerEmail) {
        expireListings();
        String sql = "SELECT p.*, COALESCE(NULLIF(u.name,''),'Student seller') AS seller_name "
                + "FROM products p LEFT JOIN users u ON lower(u.email) = lower(p.seller_email) "
                + "WHERE p.is_sold=0 AND p.listing_state='PUBLISHED' AND (p.expires_at IS NULL OR datetime(p.expires_at)>CURRENT_TIMESTAMP) AND COALESCE(u.is_disabled,0)=0 AND NOT EXISTS (SELECT 1 FROM user_blocks b "
                + "WHERE lower(b.blocker_email) = lower(?) AND lower(b.blocked_email) = lower(p.seller_email)) "
                + "ORDER BY p.id DESC";
        return getProductRows(sql, viewerEmail);
    }

    public static boolean setProductSaved(String userEmail, int productId, boolean saved) {
        String sql = saved
                ? "INSERT OR IGNORE INTO saved_products(user_email,product_id) SELECT ?,id FROM products WHERE id=? AND is_sold=0 AND listing_state='PUBLISHED' AND (expires_at IS NULL OR datetime(expires_at)>CURRENT_TIMESTAMP)"
                : "DELETE FROM saved_products WHERE lower(user_email)=lower(?) AND product_id=?";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userEmail);
            stmt.setInt(2, productId);
            return stmt.executeUpdate() > 0 || (!saved && !isProductSaved(userEmail, productId));
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean isProductSaved(String userEmail, int productId) {
        String sql = "SELECT 1 FROM saved_products WHERE lower(user_email)=lower(?) AND product_id=?";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userEmail);
            stmt.setInt(2, productId);
            try (ResultSet rs = stmt.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static List<String> getSavedProducts(String userEmail) {
        expireListings();
        String sql = "SELECT p.*, COALESCE(NULLIF(u.name,''),'Student seller') AS seller_name "
                + "FROM saved_products s JOIN products p ON p.id=s.product_id "
                + "LEFT JOIN users u ON lower(u.email)=lower(p.seller_email) "
                + "WHERE lower(s.user_email)=lower(?) AND p.is_sold=0 AND p.listing_state='PUBLISHED' AND (p.expires_at IS NULL OR datetime(p.expires_at)>CURRENT_TIMESTAMP) AND COALESCE(u.is_disabled,0)=0 "
                + "AND NOT EXISTS (SELECT 1 FROM user_blocks b WHERE lower(b.blocker_email)=lower(?) AND lower(b.blocked_email)=lower(p.seller_email)) "
                + "ORDER BY s.saved_at DESC";
        List<String> products = new ArrayList<>();
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userEmail);
            stmt.setString(2, userEmail);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) products.add(productRow(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return products;
    }

    public static boolean isProductAvailableTo(int productId, String viewerEmail) {
        String sql = "SELECT 1 FROM products p WHERE p.id = ? AND p.is_sold=0 AND p.listing_state='PUBLISHED' AND (p.expires_at IS NULL OR datetime(p.expires_at)>CURRENT_TIMESTAMP) AND NOT EXISTS "
                + "(SELECT 1 FROM user_blocks b WHERE lower(b.blocker_email) = lower(?) AND lower(b.blocked_email) = lower(p.seller_email))";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            stmt.setString(2, viewerEmail);
            try (ResultSet rs = stmt.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static boolean blockSeller(String blockerEmail, int productId) {
        String sql = "INSERT OR IGNORE INTO user_blocks(blocker_email, blocked_email) "
                + "SELECT ?, seller_email FROM products WHERE id = ? AND lower(seller_email) <> lower(?)";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, blockerEmail);
            stmt.setInt(2, productId);
            stmt.setString(3, blockerEmail);
            return stmt.executeUpdate() == 1;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static boolean unblockSeller(String blockerEmail, String blockedEmail) {
        String sql = "DELETE FROM user_blocks WHERE lower(blocker_email) = lower(?) AND lower(blocked_email) = lower(?)";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, blockerEmail);
            stmt.setString(2, blockedEmail);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static class BlockedUser {
        private final String email;
        private final String name;
        public BlockedUser(String email, String name) { this.email = email; this.name = name; }
        public String getEmail() { return email; }
        public String getName() { return name; }
        @Override public String toString() { return name; }
    }

    public static List<BlockedUser> getBlockedUsers(String blockerEmail) {
        List<BlockedUser> users = new ArrayList<>();
        String sql = "SELECT b.blocked_email, COALESCE(NULLIF(u.name,''),'Student') AS display_name "
                + "FROM user_blocks b LEFT JOIN users u ON lower(u.email) = lower(b.blocked_email) "
                + "WHERE lower(b.blocker_email) = lower(?) ORDER BY display_name COLLATE NOCASE";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, blockerEmail);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) users.add(new BlockedUser(rs.getString("blocked_email"), rs.getString("display_name")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return users;
    }

    public static boolean reportSeller(String reporterEmail, int productId, String reason, String details) {
        String sql = "INSERT INTO user_reports(reporter_email, reported_email, product_id, reason, details) "
                + "SELECT ?, seller_email, id, ?, ? FROM products WHERE id = ? AND lower(seller_email) <> lower(?)";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, reporterEmail);
            stmt.setString(2, reason);
            stmt.setString(3, details == null ? "" : details.trim());
            stmt.setInt(4, productId);
            stmt.setString(5, reporterEmail);
            return stmt.executeUpdate() == 1;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static boolean deleteAccount(String email, String password) {
        String verifySql = "SELECT password FROM users WHERE lower(email) = lower(?)";
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement verify = conn.prepareStatement(verifySql)) {
                verify.setString(1, email);
                try (ResultSet rs = verify.executeQuery()) {
                    if (!rs.next() || !verifyPassword(password, rs.getString("password"))) { conn.rollback(); return false; }
                }
            }
            List<String> imagePaths = new ArrayList<>();
            String imageSql = "SELECT image_path FROM products WHERE (lower(seller_email) = lower(?) OR lower(buyer_email) = lower(?)) AND image_path IS NOT NULL";
            try (PreparedStatement images = conn.prepareStatement(imageSql)) {
                images.setString(1, email);
                images.setString(2, email);
                try (ResultSet rs = images.executeQuery()) {
                    while (rs.next()) imagePaths.add(rs.getString("image_path"));
                }
            }
            try(PreparedStatement chat=conn.prepareStatement("DELETE FROM chat_messages WHERE lower(sender_email)=lower(?) OR lower(recipient_email)=lower(?)")){chat.setString(1,email);chat.setString(2,email);chat.executeUpdate();}
            try(PreparedStatement reviews=conn.prepareStatement("DELETE FROM seller_reviews WHERE lower(reviewer_email)=lower(?) OR product_id IN (SELECT id FROM products WHERE lower(seller_email)=lower(?))")){reviews.setString(1,email);reviews.setString(2,email);reviews.executeUpdate();}
            try(PreparedStatement presence=conn.prepareStatement("DELETE FROM chat_presence WHERE lower(email)=lower(?)")){presence.setString(1,email);presence.executeUpdate();}
            String[] deletes = {
                    "DELETE FROM notifications WHERE lower(recipient_email) = lower(?) OR product_id IN (SELECT id FROM products WHERE lower(seller_email) = lower(?) OR lower(buyer_email) = lower(?))",
                    "DELETE FROM user_reports WHERE lower(reporter_email) = lower(?) OR lower(reported_email) = lower(?)",
                    "DELETE FROM user_blocks WHERE lower(blocker_email) = lower(?) OR lower(blocked_email) = lower(?)",
                    "DELETE FROM saved_products WHERE lower(user_email)=lower(?) OR product_id IN (SELECT id FROM products WHERE lower(seller_email)=lower(?))",
                    "DELETE FROM support_messages WHERE lower(sender_email)=lower(?) OR lower(recipient_email)=lower(?)",
                    "DELETE FROM products WHERE lower(seller_email) = lower(?) OR lower(buyer_email) = lower(?)",
                    "DELETE FROM users WHERE lower(email) = lower(?)"
            };
            for (int i = 0; i < deletes.length; i++) {
                try (PreparedStatement stmt = conn.prepareStatement(deletes[i])) {
                    if (i == 6) stmt.setString(1, email);
                    else if (i == 0) { stmt.setString(1, email); stmt.setString(2, email); stmt.setString(3, email); }
                    else { stmt.setString(1, email); stmt.setString(2, email); }
                    stmt.executeUpdate();
                }
            }
            try(PreparedStatement clearActivity=conn.prepareStatement("DELETE FROM account_activity WHERE lower(email)=lower(?)")){clearActivity.setString(1,email);clearActivity.executeUpdate();}
            conn.commit();
            Path imageDirectory = getProductImageDirectory().toAbsolutePath().normalize();
            for (String imagePath : imagePaths) {
                try {
                    Path candidate = Paths.get(imagePath).toAbsolutePath().normalize();
                    if (candidate.startsWith(imageDirectory)) Files.deleteIfExists(candidate);
                } catch (Exception ignored) { /* Keep account removal successful if an old photo is already missing. */ }
            }
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static List<String> getMyProducts(String sellerEmail) {
        expireListings();
        String sql = "SELECT p.*, COALESCE(NULLIF(u.name,''),'Student seller') AS seller_name "
                + "FROM products p LEFT JOIN users u ON lower(u.email) = lower(p.seller_email) "
                + "WHERE p.is_sold=0 AND lower(p.seller_email)=lower(?) ORDER BY CASE p.listing_state WHEN 'DRAFT' THEN 0 WHEN 'EXPIRED' THEN 1 ELSE 2 END,p.id DESC";
        return getProductRows(sql, sellerEmail);
    }

    private static List<String> getProductRows(String sql) {
        List<String> products = new ArrayList<>();
        try (Connection conn = connect(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                products.add(productRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

    private static List<String> getProductRows(String sql, String sellerEmail) {
        List<String> products = new ArrayList<>();
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, sellerEmail);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) products.add(productRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

    private static String productRow(ResultSet rs) throws SQLException {
        String category=rs.getString("category");if(category==null||category.isEmpty())category="General";
        int id=rs.getInt("id");String state=rs.getString("listing_state");if(state==null)state="PUBLISHED";
        String expires=rs.getString("expires_at");List<String> photos=getProductImages(id);
        return "ID: "+id+" | Title: "+clean(rs.getString("name"))+" | Desc: "+clean(rs.getString("description"))
                +" | Price: "+rs.getDouble("price")+" | Category: "+clean(category)+" | Seller: "+clean(rs.getString("seller_name"))
                +" | Image: "+clean(rs.getString("image_path"))+" | Images: "+clean(String.join(";;",photos))
                +" | Status: "+("RESERVED".equalsIgnoreCase(rs.getString("listing_status"))?"Reserved":"Available")
                +" | Condition: "+clean(rs.getString("condition"))+" | Negotiable: "+(rs.getInt("negotiable")!=0?"Yes":"No")
                +" | Attributes: "+clean(rs.getString("custom_attributes"))+" | Video: "+clean(rs.getString("video_path"))
                +" | Listing: "+state+" | Expires: "+(expires==null?"No expiry":expires);
    }
    public static boolean isSeller(int productId, String email) {
        String sql = "SELECT 1 FROM products WHERE id = ? AND lower(seller_email) = lower(?)";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            stmt.setString(2, email);
            try (ResultSet rs = stmt.executeQuery()) { return rs.next(); }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // '|' চিহ্ন আমাদের string format ভেঙে দেয়, তাই সরিয়ে দেওয়া হচ্ছে
    private static String clean(String s) {
        return s == null ? "" : s.replace("|", "/");
    }

    public static boolean buyProduct(int productId, String buyerEmail) {
        return buyProduct(productId, buyerEmail, "Cash at meetup");
    }

    public static boolean buyProduct(int productId, String buyerEmail, String paymentMethod) {
        if (paymentMethod == null || !(paymentMethod.equals("Cash at meetup")
                || paymentMethod.equals("bKash at meetup") || paymentMethod.equals("Nagad at meetup"))) return false;
        String findSql = "SELECT p.name, p.seller_email, "
                + "COALESCE(NULLIF(seller.name,''),'another student') AS seller_name, "
                + "COALESCE(NULLIF(buyer.name,''),'another student') AS buyer_name "
                + "FROM products p LEFT JOIN users seller ON lower(seller.email) = lower(p.seller_email) "
                + "LEFT JOIN users buyer ON lower(buyer.email) = lower(?) WHERE p.id = ? AND p.is_sold=0 AND p.listing_state='PUBLISHED' AND (p.expires_at IS NULL OR datetime(p.expires_at)>CURRENT_TIMESTAMP) AND upper(COALESCE(p.listing_status,'AVAILABLE'))='AVAILABLE' "
                + "AND COALESCE(seller.is_disabled,0)=0 "
                + "AND NOT EXISTS (SELECT 1 FROM user_blocks b WHERE lower(b.blocker_email) = lower(?) AND lower(b.blocked_email) = lower(p.seller_email))";
        String updateSql = "UPDATE products SET is_sold = 1, buyer_email = ?, payment_method=?, sold_at=CURRENT_TIMESTAMP WHERE id = ? AND is_sold=0 AND listing_state='PUBLISHED' AND (expires_at IS NULL OR datetime(expires_at)>CURRENT_TIMESTAMP) AND upper(COALESCE(listing_status,'AVAILABLE'))='AVAILABLE'";
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            String productName;
            String sellerEmail;
            String sellerName;
            String buyerName;
            try (PreparedStatement find = conn.prepareStatement(findSql)) {
                find.setString(1, buyerEmail);
                find.setInt(2, productId);
                find.setString(3, buyerEmail);
                try (ResultSet rs = find.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return false;
                    }
                    productName = rs.getString("name");
                    sellerEmail = rs.getString("seller_email");
                    sellerName = rs.getString("seller_name");
                    buyerName = rs.getString("buyer_name");
                }
            }
            if (sellerEmail == null || sellerEmail.equalsIgnoreCase(buyerEmail)) {
                conn.rollback();
                return false;
            }
            try (PreparedStatement update = conn.prepareStatement(updateSql)) {
                update.setString(1, buyerEmail);
                update.setString(2, paymentMethod);
                update.setInt(3, productId);
                if (update.executeUpdate() != 1) {
                    conn.rollback();
                    return false;
                }
            }
            createNotification(conn, sellerEmail, "SOLD", productId, productName,
                    "Your listing was reserved by " + buyerName + ". Payment preference: " + paymentMethod + ". Arrange payment and handover directly with the buyer.");
            createNotification(conn, buyerEmail, "PURCHASED", productId, productName,
                    "You reserved this item from " + sellerName + ". Payment preference: " + paymentMethod + ". Arrange payment and handover directly with the seller.");
            String paymentWording = paymentMethod.startsWith("Cash") ? "cash" : "online via " + paymentMethod.substring(0, paymentMethod.indexOf(' '));
            String openingMessage = "Hi " + sellerName + "! I want to buy “" + productName + "” and pay "
                    + paymentWording + " at our campus meetup. Please message me so we can agree on a time and place.";
            try (PreparedStatement message = conn.prepareStatement(
                    "INSERT INTO chat_messages(product_id,sender_email,recipient_email,message) VALUES(?,?,?,?)")) {
                message.setInt(1, productId);
                message.setString(2, buyerEmail);
                message.setString(3, sellerEmail);
                message.setString(4, openingMessage);
                message.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void createNotification(Connection conn, String recipient, String type, int productId,
                                           String productName, String message) throws SQLException {
        String sql = "INSERT INTO notifications(recipient_email, type, product_id, product_name, message) VALUES(?,?,?,?,?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, recipient);
            stmt.setString(2, type);
            stmt.setInt(3, productId);
            stmt.setString(4, productName);
            stmt.setString(5, message);
            stmt.executeUpdate();
        }
    }

    public static class Notification {
        private final int id;
        private final String type;
        private final int productId;
        private final String productName;
        private final String message;
        private final String createdAt;
        private final boolean read;

        public Notification(int id, String type, int productId, String productName, String message, String createdAt, boolean read) {
            this.id = id;
            this.type = type;
            this.productId = productId;
            this.productName = productName;
            this.message = message;
            this.createdAt = createdAt;
            this.read = read;
        }
        public int getId() { return id; }
        public String getType() { return type; }
        public int getProductId() { return productId; }
        public String getProductName() { return productName; }
        public String getMessage() { return message; }
        public String getCreatedAt() { return createdAt; }
        public boolean isRead() { return read; }
    }

    public static List<Notification> getNotifications(String email) {
        List<Notification> result = new ArrayList<>();
        String sql = "SELECT n.id, n.type, n.product_id, n.product_name, "
                + "CASE WHEN n.type = 'SOLD' THEN 'Buyer: ' || COALESCE(NULLIF(buyer.name,''),'another student') "
                + "WHEN n.type = 'PURCHASED' THEN 'Seller: ' || COALESCE(NULLIF(seller.name,''),'another student') ELSE n.message END AS safe_message, "
                + "n.created_at, n.is_read FROM notifications n "
                + "LEFT JOIN products p ON p.id = n.product_id "
                + "LEFT JOIN users buyer ON lower(buyer.email) = lower(p.buyer_email) "
                + "LEFT JOIN users seller ON lower(seller.email) = lower(p.seller_email) "
                + "WHERE n.recipient_email = ? ORDER BY n.id DESC";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) result.add(new Notification(rs.getInt("id"), rs.getString("type"),
                        rs.getInt("product_id"), rs.getString("product_name"), rs.getString("safe_message"),
                        rs.getString("created_at"), rs.getInt("is_read") != 0));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    public static List<Notification> getAdminSignupNotifications(String adminEmail) {
        List<Notification> result = new ArrayList<>();
        if (!adminAllowed(adminEmail)) return result;
        String sql = "SELECT id,type,COALESCE(product_id,0) product_id,product_name,message,created_at,is_read FROM notifications WHERE lower(recipient_email)=lower(?) AND type='ADMIN_NEW_USER' ORDER BY id DESC LIMIT 300";
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setString(1,adminEmail.trim());
            try (ResultSet rs=stmt.executeQuery()) { while (rs.next()) result.add(new Notification(rs.getInt("id"),rs.getString("type"),rs.getInt("product_id"),rs.getString("product_name"),rs.getString("message"),rs.getString("created_at"),rs.getInt("is_read")!=0)); }
        } catch(SQLException e) { e.printStackTrace(); }
        return result;
    }

    public static int countUnreadAdminSignupNotifications(String adminEmail) {
        if (!adminAllowed(adminEmail)) return 0;
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement("SELECT COUNT(*) FROM notifications WHERE lower(recipient_email)=lower(?) AND type='ADMIN_NEW_USER' AND is_read=0")) {
            stmt.setString(1,adminEmail.trim()); try (ResultSet rs=stmt.executeQuery()) { return rs.next()?rs.getInt(1):0; }
        } catch(SQLException e) { e.printStackTrace(); return 0; }
    }

    public static void markAllAdminSignupNotificationsRead(String adminEmail) {
        if (!adminAllowed(adminEmail)) return;
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement("UPDATE notifications SET is_read=1 WHERE lower(recipient_email)=lower(?) AND type='ADMIN_NEW_USER' AND is_read=0")) {
            stmt.setString(1,adminEmail.trim()); stmt.executeUpdate();
        } catch(SQLException e) { e.printStackTrace(); }
    }
    public static int countUnreadNotifications(String email) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE recipient_email = ? AND is_read = 0";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    public static void markNotificationRead(int notificationId, String email) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE id = ? AND recipient_email = ?";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, notificationId);
            stmt.setString(2, email);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static void markAllNotificationsRead(String email) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE recipient_email = ? AND is_read = 0";
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, email);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public static boolean deleteProduct(int productId,String sellerEmail){
        try(Connection conn=connect()){conn.setAutoCommit(false);try(PreparedStatement images=conn.prepareStatement("DELETE FROM product_images WHERE product_id=?")){images.setInt(1,productId);images.executeUpdate();}try(PreparedStatement stmt=conn.prepareStatement("DELETE FROM products WHERE id=? AND lower(seller_email)=lower(?) AND is_sold=0")){stmt.setInt(1,productId);stmt.setString(2,sellerEmail);if(stmt.executeUpdate()!=1){conn.rollback();return false;}}conn.commit();return true;}catch(SQLException e){e.printStackTrace();return false;}
    }
    public static List<String> getSoldNotifications(String sellerEmail) {
        List<String> notifications = new ArrayList<>();
        String sql = "SELECT p.name, p.price, p.image_path, COALESCE(NULLIF(u.name,''),'another student') AS buyer_name "
                + "FROM products p LEFT JOIN users u ON lower(u.email) = lower(p.buyer_email) "
                + "WHERE lower(p.seller_email) = lower(?) AND p.is_sold = 1";
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, sellerEmail);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                String notif = "SOLD: " + rs.getString("name") +
                        " | Price: BDT " + rs.getDouble("price") +
                        " | Buyer: " + rs.getString("buyer_name") +
                        " | Photo: " + clean(rs.getString("image_path"));
                notifications.add(notif);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return notifications;
    }

    public static class ChatMessage {
        public final int id;
        public final String senderName, message, createdAt;
        public final boolean mine;
        public final String messageType, attachmentPath;
        public final double offerAmount;
        ChatMessage(int id, String senderName, String message, String createdAt, boolean mine, String messageType, String attachmentPath, double offerAmount) {
            this.id=id; this.senderName=senderName; this.message=message; this.createdAt=createdAt; this.mine=mine;
            this.messageType=messageType; this.attachmentPath=attachmentPath; this.offerAmount=offerAmount;
        }
        @Override public String toString() { return (mine ? "You" : senderName) + "  ·  " + createdAt + "\n" + message; }
    }

    public static class ChatConversation {
        public final int productId;
        public final String productName, otherName, otherEmail, lastMessage, createdAt;
        public final int unread;
        ChatConversation(int productId, String productName, String otherName, String otherEmail, String lastMessage, String createdAt, int unread) {
            this.productId=productId; this.productName=productName; this.otherName=otherName;
            this.otherEmail=otherEmail; this.lastMessage=lastMessage; this.createdAt=createdAt; this.unread=unread;
        }
        @Override public String toString() {
            return otherName + "  ·  " + productName + (unread > 0 ? "  ·  " + unread + " new" : "") + "\n" + lastMessage;
        }
    }

    private static String chatPartner(Connection conn, String userEmail, int productId, String otherEmail) throws SQLException {
        String sql = "SELECT p.seller_email,p.buyer_email,p.is_sold,COALESCE(s.is_disabled,0) seller_disabled,COALESCE(b.is_disabled,0) buyer_disabled "
                + "FROM products p LEFT JOIN users s ON lower(s.email)=lower(p.seller_email) "
                + "LEFT JOIN users b ON lower(b.email)=lower(p.buyer_email) WHERE p.id=?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                String seller = rs.getString("seller_email"), buyer = rs.getString("buyer_email");
                boolean sold = rs.getInt("is_sold") != 0;
                if (seller == null || otherEmail == null || otherEmail.equalsIgnoreCase(userEmail)) return null;
                if (seller.equalsIgnoreCase(userEmail)) {
                    if (rs.getInt("seller_disabled") != 0 || otherEmail.equalsIgnoreCase(seller)) return null;
                    if (sold) return buyer != null && otherEmail.equalsIgnoreCase(buyer) && rs.getInt("buyer_disabled") == 0 ? buyer : null;
                    try (PreparedStatement prior = conn.prepareStatement("SELECT 1 FROM chat_messages WHERE product_id=? AND ((lower(sender_email)=lower(?) AND lower(recipient_email)=lower(?)) OR (lower(sender_email)=lower(?) AND lower(recipient_email)=lower(?))) LIMIT 1")) {
                        prior.setInt(1,productId); prior.setString(2,seller); prior.setString(3,otherEmail); prior.setString(4,otherEmail); prior.setString(5,seller);
                        try (ResultSet hasChat=prior.executeQuery()) { return hasChat.next() ? otherEmail : null; }
                    }
                }
                if (!otherEmail.equalsIgnoreCase(seller) || rs.getInt("seller_disabled") != 0) return null;
                if (!sold) return seller;
                return buyer != null && buyer.equalsIgnoreCase(userEmail) && rs.getInt("buyer_disabled") == 0 ? seller : null;
            }
        }
    }

    private static boolean isBlocked(Connection conn, String first, String second) throws SQLException {
        String sql = "SELECT 1 FROM user_blocks WHERE (lower(blocker_email)=lower(?) AND lower(blocked_email)=lower(?)) "
                + "OR (lower(blocker_email)=lower(?) AND lower(blocked_email)=lower(?)) LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, first); stmt.setString(2, second); stmt.setString(3, second); stmt.setString(4, first);
            try (ResultSet rs = stmt.executeQuery()) { return rs.next(); }
        }
    }

    public static String getChatCounterpart(String userEmail, int productId) {
        try (Connection conn=connect()) {
            String sql="SELECT seller_email,buyer_email,is_sold FROM products WHERE id=?";
            try (PreparedStatement stmt=conn.prepareStatement(sql)) {
                stmt.setInt(1,productId);
                try(ResultSet rs=stmt.executeQuery()) {
                    if(!rs.next()) return null;
                    String seller=rs.getString("seller_email"),buyer=rs.getString("buyer_email");
                    if(seller==null || seller.equalsIgnoreCase(userEmail)) return null;
                    if(rs.getInt("is_sold")!=0 && (buyer==null || !buyer.equalsIgnoreCase(userEmail))) return null;
                    return seller;
                }
            }
        } catch(SQLException e){e.printStackTrace();return null;}
    }

    public static boolean sendChatMessage(String senderEmail, int productId, String otherEmail, String message) {
        return sendChatPayload(senderEmail,productId,otherEmail,message,"TEXT",null,null);
    }

    public static boolean sendChatImage(String senderEmail,int productId,String otherEmail,String caption,String imagePath) {
        if(imagePath==null||imagePath.trim().isEmpty()||imagePath.trim().length()>2000)return false;
        return sendChatPayload(senderEmail,productId,otherEmail,caption,"IMAGE",imagePath.trim(),null);
    }

    public static boolean sendChatOffer(String senderEmail,int productId,String otherEmail,double amount,String note) {
        if(!Double.isFinite(amount)||amount<=0)return false;
        return sendChatPayload(senderEmail,productId,otherEmail,note,"OFFER",null,amount);
    }

    private static boolean sendChatPayload(String senderEmail,int productId,String otherEmail,String message,String type,String attachment,Double offerAmount) {
        if(senderEmail==null||message==null||message.trim().length()>1500||(!"IMAGE".equals(type)&&message.trim().isEmpty()))return false;
        String sql = "INSERT INTO chat_messages(product_id,sender_email,recipient_email,message,message_type,attachment_path,offer_amount) VALUES(?,?,?,?,?,?,?)";
        try (Connection conn = connect()) {
            String recipient = chatPartner(conn, senderEmail, productId, otherEmail);
            if (recipient == null || isBlocked(conn, senderEmail, recipient)) return false;
            try (PreparedStatement status = conn.prepareStatement("SELECT COALESCE(is_disabled,0) FROM users WHERE lower(email)=lower(?)")) {
                status.setString(1, senderEmail);
                try (ResultSet rs = status.executeQuery()) { if (!rs.next() || rs.getInt(1) != 0) return false; }
            }
            try (PreparedStatement status = conn.prepareStatement("SELECT COALESCE(is_disabled,0) FROM users WHERE lower(email)=lower(?)")) {
                status.setString(1, recipient);
                try (ResultSet rs = status.executeQuery()) { if (!rs.next() || rs.getInt(1) != 0) return false; }
            }
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, productId); stmt.setString(2, senderEmail); stmt.setString(3, recipient); stmt.setString(4, message.trim());
                stmt.setString(5,type);stmt.setString(6,attachment);if(offerAmount==null)stmt.setNull(7,Types.REAL);else stmt.setDouble(7,offerAmount);
                if(stmt.executeUpdate()!=1)return false;
            }
            try(PreparedStatement notify=conn.prepareStatement("INSERT INTO notifications(recipient_email,type,product_id,product_name,message) SELECT ?, 'MESSAGE', p.id, p.name, 'New message about ' || p.name FROM products p WHERE p.id=?")){
                notify.setString(1,recipient);notify.setInt(2,productId);notify.executeUpdate();
            }
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static List<ChatMessage> getChatMessages(String userEmail, int productId, String otherEmail) {
        List<ChatMessage> messages = new ArrayList<>();
        String sql = "SELECT m.id,m.message,m.created_at,m.sender_email,COALESCE(NULLIF(u.name,''),'Student') sender_name,COALESCE(m.message_type,'TEXT') message_type,m.attachment_path,COALESCE(m.offer_amount,0) offer_amount "
                + "FROM chat_messages m LEFT JOIN users u ON lower(u.email)=lower(m.sender_email) "
                + "WHERE m.product_id=? AND ((lower(m.sender_email)=lower(?) AND lower(m.recipient_email)=lower(?)) "
                + "OR (lower(m.sender_email)=lower(?) AND lower(m.recipient_email)=lower(?))) "
                + "ORDER BY m.id ASC";
        try (Connection conn = connect()) {
            String partner = chatPartner(conn, userEmail, productId, otherEmail);
            if (partner == null || isBlocked(conn, userEmail, partner)) return messages;
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1,productId); stmt.setString(2,userEmail); stmt.setString(3,partner);
                stmt.setString(4,partner); stmt.setString(5,userEmail);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) messages.add(new ChatMessage(rs.getInt("id"), rs.getString("sender_name"),
                            rs.getString("message"), rs.getString("created_at"), userEmail.equalsIgnoreCase(rs.getString("sender_email")),rs.getString("message_type"),rs.getString("attachment_path"),rs.getDouble("offer_amount")));
                }
            }
            try (PreparedStatement read = conn.prepareStatement("UPDATE chat_messages SET is_read=1 WHERE product_id=? AND lower(recipient_email)=lower(?) AND lower(sender_email)=lower(?)")) {
                read.setInt(1,productId); read.setString(2,userEmail); read.setString(3,partner); read.executeUpdate();
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return messages;
    }

    public static List<ChatConversation> getChatConversations(String userEmail) {
        List<ChatConversation> conversations = new ArrayList<>();
        String pairsSql = "SELECT DISTINCT product_id, CASE WHEN lower(sender_email)=lower(?) THEN recipient_email ELSE sender_email END partner "
                + "FROM chat_messages WHERE lower(sender_email)=lower(?) OR lower(recipient_email)=lower(?)";
        try (Connection conn = connect(); PreparedStatement pairs = conn.prepareStatement(pairsSql)) {
            pairs.setString(1,userEmail); pairs.setString(2,userEmail); pairs.setString(3,userEmail);
            try (ResultSet rs = pairs.executeQuery()) {
                while (rs.next()) {
                    int productId = rs.getInt("product_id"); String partner = rs.getString("partner");
                    if (partner == null || isBlocked(conn,userEmail,partner)) continue;
                    String partnerName = "Student", productName = "Listing", last = ""; String time = ""; int unread = 0;
                    try (PreparedStatement info = conn.prepareStatement("SELECT COALESCE(NULLIF(u.name,''),'Student'),COALESCE(p.name,'Listing') FROM users u,products p WHERE lower(u.email)=lower(?) AND p.id=?")) {
                        info.setString(1,partner); info.setInt(2,productId);
                        try (ResultSet data = info.executeQuery()) { if (data.next()) { partnerName=data.getString(1); productName=data.getString(2); } }
                    }
                    try (PreparedStatement latest = conn.prepareStatement("SELECT message,created_at,COALESCE(message_type,'TEXT') message_type,COALESCE(offer_amount,0) offer_amount FROM chat_messages WHERE product_id=? AND ((lower(sender_email)=lower(?) AND lower(recipient_email)=lower(?)) OR (lower(sender_email)=lower(?) AND lower(recipient_email)=lower(?))) ORDER BY id DESC LIMIT 1")) {
                        latest.setInt(1,productId); latest.setString(2,userEmail); latest.setString(3,partner); latest.setString(4,partner); latest.setString(5,userEmail);
                        try (ResultSet data = latest.executeQuery()) { if (data.next()) { String type=data.getString("message_type");last="IMAGE".equals(type)?"Photo":"OFFER".equals(type)?"Offer · BDT "+data.getDouble("offer_amount"):data.getString("message");time=data.getString("created_at"); } }
                    }
                    try (PreparedStatement unreadStmt = conn.prepareStatement("SELECT COUNT(*) FROM chat_messages WHERE product_id=? AND lower(recipient_email)=lower(?) AND lower(sender_email)=lower(?) AND is_read=0")) {
                        unreadStmt.setInt(1,productId); unreadStmt.setString(2,userEmail); unreadStmt.setString(3,partner);
                        try (ResultSet data=unreadStmt.executeQuery()) { if (data.next()) unread=data.getInt(1); }
                    }
                    conversations.add(new ChatConversation(productId,productName,partnerName,partner,last,time,unread));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        conversations.sort((a,b) -> b.createdAt.compareTo(a.createdAt));
        return conversations;
    }

    public static void updateChatPresence(String email,boolean online,boolean typing) {
        if(email==null||email.trim().isEmpty())return;
        long now=System.currentTimeMillis()/1000L;
        try(Connection conn=connect()){
            boolean visible=isOnlineStatusVisible(email);
            try(PreparedStatement stmt=conn.prepareStatement("INSERT INTO chat_presence(email,last_seen_epoch,typing_until_epoch) VALUES(?,?,?) ON CONFLICT(email) DO UPDATE SET last_seen_epoch=excluded.last_seen_epoch,typing_until_epoch=excluded.typing_until_epoch")){
                stmt.setString(1,email.trim().toLowerCase(java.util.Locale.ROOT));stmt.setLong(2,online&&visible?now:0);stmt.setLong(3,online&&visible&&typing?now+6:0);stmt.executeUpdate();
            }
        }catch(SQLException e){e.printStackTrace();}
    }

    public static void touchChatPresence(String email) {
        if(email==null||email.trim().isEmpty())return;
        if(!isOnlineStatusVisible(email)){updateChatPresence(email,false,false);return;}
        long now=System.currentTimeMillis()/1000L;
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("INSERT INTO chat_presence(email,last_seen_epoch,typing_until_epoch) VALUES(?,?,0) ON CONFLICT(email) DO UPDATE SET last_seen_epoch=excluded.last_seen_epoch")){
            stmt.setString(1,email.trim().toLowerCase(java.util.Locale.ROOT));stmt.setLong(2,now);stmt.executeUpdate();
        }catch(SQLException e){e.printStackTrace();}
    }

    public static boolean isChatUserOnline(String email) { return isOnlineStatusVisible(email) && presenceValue(email,"last_seen_epoch")>System.currentTimeMillis()/1000L-30; }
    public static boolean isChatUserTyping(String email) { return isOnlineStatusVisible(email) && presenceValue(email,"typing_until_epoch")>System.currentTimeMillis()/1000L; }

    public static boolean isOnlineStatusVisible(String email) {
        if(email==null)return false;
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("SELECT COALESCE(show_online_status,1) FROM users WHERE lower(email)=lower(?)")){
            stmt.setString(1,email.trim());try(ResultSet rs=stmt.executeQuery()){return rs.next()&&rs.getInt(1)!=0;}
        }catch(SQLException e){e.printStackTrace();return true;}
    }

    public static boolean setOnlineStatusVisible(String email,boolean visible) {
        if(email==null||email.trim().isEmpty())return false;
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("UPDATE users SET show_online_status=? WHERE lower(email)=lower(?)")){
            stmt.setInt(1,visible?1:0);stmt.setString(2,email.trim());boolean changed=stmt.executeUpdate()==1;
            if(changed){recordAccountActivity(conn,email,visible?"Online status enabled":"Online status hidden");if(!visible)updateChatPresence(email,false,false);}
            return changed;
        }catch(SQLException e){e.printStackTrace();return false;}
    }

    public static boolean hasRecoveryCode(String email) {
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("SELECT password_recovery_hash FROM users WHERE lower(email)=lower(?)")){
            stmt.setString(1,email);try(ResultSet rs=stmt.executeQuery()){return rs.next()&&rs.getString(1)!=null&&!rs.getString(1).trim().isEmpty();}
        }catch(SQLException e){e.printStackTrace();return false;}
    }

    public static List<String> getAccountActivity(String email) {
        List<String> events=new ArrayList<>();
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("SELECT event,created_at FROM account_activity WHERE lower(email)=lower(?) ORDER BY id DESC LIMIT 12")){
            stmt.setString(1,email);try(ResultSet rs=stmt.executeQuery()){while(rs.next())events.add(rs.getString("event")+" · "+rs.getString("created_at"));}
        }catch(SQLException e){e.printStackTrace();}return events;
    }

    public static List<String> getMySafetyReports(String email) {
        List<String> reports=new ArrayList<>();
        String sql="SELECT r.reason,r.status,r.created_at,COALESCE(NULLIF(p.name,''),'Marketplace') item FROM user_reports r LEFT JOIN products p ON p.id=r.product_id WHERE lower(r.reporter_email)=lower(?) ORDER BY r.id DESC LIMIT 30";
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement(sql)){
            stmt.setString(1,email);try(ResultSet rs=stmt.executeQuery()){while(rs.next())reports.add(rs.getString("reason")+" · "+rs.getString("item")+" · "+rs.getString("status")+" · "+rs.getString("created_at"));}
        }catch(SQLException e){e.printStackTrace();}return reports;
    }
    private static long presenceValue(String email,String column) {
        if(email==null)return 0;
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("SELECT "+column+" FROM chat_presence WHERE lower(email)=lower(?)")){
            stmt.setString(1,email);try(ResultSet rs=stmt.executeQuery()){return rs.next()?rs.getLong(1):0;}
        }catch(SQLException e){e.printStackTrace();return 0;}
    }

    public static boolean blockChatUser(String blockerEmail,String otherEmail) {
        if(blockerEmail==null||otherEmail==null||blockerEmail.equalsIgnoreCase(otherEmail))return false;
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("INSERT OR IGNORE INTO user_blocks(blocker_email,blocked_email) SELECT ?,email FROM users WHERE lower(email)=lower(?) AND COALESCE(is_disabled,0)=0")){
            stmt.setString(1,blockerEmail);stmt.setString(2,otherEmail);return stmt.executeUpdate()==1;
        }catch(SQLException e){e.printStackTrace();return false;}
    }

    public static boolean reportConversation(String reporterEmail,int productId,String otherEmail,String details) {
        if(reporterEmail==null||otherEmail==null||details==null||details.trim().isEmpty()||details.trim().length()>1000)return false;
        try(Connection conn=connect()){
            String partner=chatPartner(conn,reporterEmail,productId,otherEmail);if(partner==null)return false;
            try(PreparedStatement stmt=conn.prepareStatement("INSERT INTO user_reports(reporter_email,reported_email,product_id,reason,details) VALUES(?,?,?,'CHAT_CONCERN',?)")){
                stmt.setString(1,reporterEmail);stmt.setString(2,partner);stmt.setInt(3,productId);stmt.setString(4,details.trim());return stmt.executeUpdate()==1;
            }
        }catch(SQLException e){e.printStackTrace();return false;}
    }

    public static int countUnreadChatMessages(String userEmail) {
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement("SELECT COUNT(*) FROM chat_messages WHERE lower(recipient_email)=lower(?) AND is_read=0")){
            stmt.setString(1,userEmail);try(ResultSet rs=stmt.executeQuery()){return rs.next()?rs.getInt(1):0;}
        }catch(SQLException e){e.printStackTrace();return 0;}
    }

    public static boolean hasPurchasedProduct(String buyerEmail, int productId) {
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement("SELECT 1 FROM products WHERE id=? AND is_sold=1 AND lower(buyer_email)=lower(?)")) {
            stmt.setInt(1,productId); stmt.setString(2,buyerEmail); try (ResultSet rs=stmt.executeQuery()) { return rs.next(); }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static boolean addSellerReview(String reviewerEmail, int productId, int rating, String comment) {
        if (rating < 1 || rating > 5 || comment == null || comment.trim().length() > 600 || !hasPurchasedProduct(reviewerEmail,productId)) return false;
        String sql = "INSERT INTO seller_reviews(product_id,reviewer_email,rating,comment) VALUES(?,?,?,?) "
                + "ON CONFLICT(product_id,reviewer_email) DO UPDATE SET rating=excluded.rating,comment=excluded.comment,created_at=CURRENT_TIMESTAMP";
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setInt(1,productId); stmt.setString(2,reviewerEmail); stmt.setInt(3,rating); stmt.setString(4,comment.trim());
            return stmt.executeUpdate()==1;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public static String getSellerRatingForProduct(int productId) {
        String sql = "SELECT AVG(r.rating) avg_rating,COUNT(r.id) total FROM products p LEFT JOIN seller_reviews r "
                + "ON lower(r.reviewer_email)<>lower(p.seller_email) AND r.product_id IN (SELECT id FROM products WHERE lower(seller_email)=lower(p.seller_email)) WHERE p.id=? GROUP BY p.id";
        try (Connection conn=connect(); PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setInt(1,productId); try (ResultSet rs=stmt.executeQuery()) {
                if (rs.next() && rs.getInt("total")>0) return String.format(java.util.Locale.ROOT,"%.1f (%d reviews)",rs.getDouble("avg_rating"),rs.getInt("total"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return "No reviews yet";
    }

    public static List<String> getSellerReviewsForProduct(int productId) {
        List<String> reviews=new ArrayList<>();
        String sql="SELECT r.rating,r.comment,COALESCE(NULLIF(u.name,''),'Student') reviewer,r.created_at FROM products p "
                + "JOIN products seller_products ON lower(seller_products.seller_email)=lower(p.seller_email) "
                + "JOIN seller_reviews r ON r.product_id=seller_products.id LEFT JOIN users u ON lower(u.email)=lower(r.reviewer_email) "
                + "WHERE p.id=? ORDER BY r.id DESC LIMIT 8";
        try(Connection conn=connect();PreparedStatement stmt=conn.prepareStatement(sql)) {
            stmt.setInt(1,productId); try(ResultSet rs=stmt.executeQuery()) {
                while(rs.next()) reviews.add(repeatCharacter('★', rs.getInt("rating"))+"  ·  "+rs.getString("reviewer")+"\n"+(rs.getString("comment")==null?"":rs.getString("comment")));
            }
        } catch(SQLException e){e.printStackTrace();}
        return reviews;
    }

    private static String repeatCharacter(char character, int count) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < count; i++) result.append(character);
        return result.toString();
    }

    public static List<String> getMyPurchases(String buyerEmail) {
        List<String> purchases = new ArrayList<>();
        String sql = "SELECT p.id, p.name, p.description, p.price, p.category, "
                + "COALESCE(NULLIF(u.name,''),'Student seller') AS seller_name, p.image_path "
                + "FROM products p LEFT JOIN users u ON lower(u.email) = lower(p.seller_email) "
                + "WHERE lower(p.buyer_email) = lower(?) AND p.is_sold = 1 ORDER BY p.id DESC";
        try (Connection conn = connect(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, buyerEmail);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                String purchase = "ID: " + rs.getInt("id") +
                        " | Title: " + clean(rs.getString("name")) +
                        " | Desc: " + clean(rs.getString("description")) +
                        " | Price: " + rs.getDouble("price") +
                        " | Category: " + clean(rs.getString("category")) +
                        " | Seller: " + clean(rs.getString("seller_name")) +
                        " | Image: " + clean(rs.getString("image_path"));
                purchases.add(purchase);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return purchases;
    }
}
