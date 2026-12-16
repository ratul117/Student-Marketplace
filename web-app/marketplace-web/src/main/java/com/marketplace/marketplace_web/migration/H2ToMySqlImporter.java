package com.marketplace.marketplace_web.migration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Copies local H2 rows into a freshly migrated MySQL database once. The H2 source is read-only. */
@Component
@Profile("mysql")
public class H2ToMySqlImporter implements ApplicationRunner {
    private static final List<String> TABLES_IN_FOREIGN_KEY_ORDER = List.of(
            "users", "products", "product_images", "saved_products", "notifications",
            "user_blocks", "user_reports", "seller_reviews", "chat_messages", "chat_presence",
            "support_messages", "admin_audit_log", "account_activity", "marketplace_orders",
            "legacy_import_log");

    private final JdbcTemplate mysql;
    private final String h2Url;
    private final boolean importH2;

    public H2ToMySqlImporter(JdbcTemplate mysql,
                             @Value("${marketplace.legacy-h2-url}") String h2Url,
                             @Value("${marketplace.legacy-h2-import:true}") boolean importH2) {
        this.mysql = mysql;
        this.h2Url = h2Url;
        this.importH2 = importH2;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long users = mysql.queryForObject("select count(*) from users", Long.class);
        if (users != null && users > 0) {
            System.out.println("MySQL already has users; skipped the one-time H2 data copy.");
            return;
        }
        if (!importH2) {
            System.out.println("H2 data import is disabled; MySQL is starting without copying local H2 rows.");
            return;
        }

        long copiedRows = 0;
        try (Connection source = DriverManager.getConnection(h2Url, "sa", "")) {
            source.setReadOnly(true);
            for (String table : TABLES_IN_FOREIGN_KEY_ORDER) {
                copiedRows += copyTable(source, table);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Could not read the existing H2 database. Stop the H2 app and set MARKETPLACE_LEGACY_H2_URL to the correct file URL. Set MARKETPLACE_LEGACY_H2_IMPORT=false only when intentionally starting with an empty MySQL database.", ex);
        }

        System.out.println("Copied " + copiedRows + " rows from the local H2 database to MySQL. The H2 source was not changed.");
    }

    private long copyTable(Connection source, String table) throws SQLException {
        try (Statement statement = source.createStatement(); ResultSet rows = statement.executeQuery("SELECT * FROM \"" + table.toUpperCase() + "\"")) {
            ResultSetMetaData metadata = rows.getMetaData();
            int columnCount = metadata.getColumnCount();
            List<String> targetColumns = new ArrayList<>(columnCount);
            for (int i = 1; i <= columnCount; i++) {
                String sourceColumn = metadata.getColumnLabel(i).toLowerCase();
                targetColumns.add(table.equals("products") && sourceColumn.equals("condition")
                        ? "product_condition" : sourceColumn);
            }

            String columnSql = String.join(",", targetColumns.stream().map(name -> "`" + name + "`").toList());
            String placeholders = String.join(",", targetColumns.stream().map(ignored -> "?").toList());
            String insertSql = "INSERT INTO `" + table + "` (" + columnSql + ") VALUES (" + placeholders + ")";
            long copied = 0;
            while (rows.next()) {
                Object[] values = new Object[columnCount];
                for (int i = 1; i <= columnCount; i++) values[i - 1] = rows.getObject(i);
                mysql.update(insertSql, values);
                copied++;
            }
            return copied;
        } catch (SQLException ex) {
            // A newer H2 schema can contain tables that are absent in older installations.
            if (isMissingTable(ex)) return 0;
            throw ex;
        }
    }

    private boolean isMissingTable(SQLException ex) {
        String state = ex.getSQLState();
        return state != null && state.startsWith("42") && ex.getMessage() != null
                && ex.getMessage().toLowerCase().contains("not found");
    }
}
