package com.newgen.loanorigination;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fail-fast safety guard ensuring real MySQL integration tests only ever target
 * the dedicated isolated test database ({@code newgen_loan_origination_test})
 * and never silently fall back to the demo/application database.
 */
public final class TestDatabaseGuard {

    public static final String APPROVED_TEST_DATABASE = "newgen_loan_origination_test";
    public static final String DEFAULT_TEST_MYSQL_URL =
            "jdbc:mysql://localhost:3306/" + APPROVED_TEST_DATABASE +
            "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";

    private static final Pattern MYSQL_DB_PATTERN = Pattern.compile("^jdbc:mysql://[^/]+/([^?;]+)");

    private TestDatabaseGuard() {
    }

    /**
     * Resolves the MySQL test URL from {@code -Dmysql.url}, {@code DB_URL}, or
     * {@link #DEFAULT_TEST_MYSQL_URL}, and fails fast if the target database
     * is not {@link #APPROVED_TEST_DATABASE}.
     */
    public static String resolveAndValidateTestUrl() {
        String url = System.getProperty("mysql.url",
                System.getenv().getOrDefault("DB_URL", DEFAULT_TEST_MYSQL_URL));

        if (url == null || url.isBlank()) {
            throw new IllegalStateException("SAFETY ABORT: MySQL test JDBC URL is blank.");
        }

        Matcher matcher = MYSQL_DB_PATTERN.matcher(url.trim());
        if (!matcher.find()) {
            throw new IllegalStateException(
                    "SAFETY ABORT: Could not parse database name from JDBC URL: " + url);
        }

        String dbName = matcher.group(1);
        if (!APPROVED_TEST_DATABASE.equals(dbName)) {
            throw new IllegalStateException(String.format(
                    "SAFETY ABORT: Integration tests must target '%s', but resolved database '%s'. " +
                    "Refusing to connect to avoid modifying the demo/application database.",
                    APPROVED_TEST_DATABASE, dbName));
        }
        return url;
    }

    /**
     * Verifies the active JDBC connection catalog matches {@link #APPROVED_TEST_DATABASE}.
     */
    public static void verifyCatalog(Connection conn) throws SQLException {
        String catalog = conn.getCatalog();
        if (!APPROVED_TEST_DATABASE.equals(catalog)) {
            throw new IllegalStateException(String.format(
                    "SAFETY ABORT: Connected catalog '%s' does not match approved test database '%s'.",
                    catalog, APPROVED_TEST_DATABASE));
        }
    }
}
