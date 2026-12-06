package com.newgen.loanorigination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("13. TestDatabaseGuard Isolation & Fail-Fast Safety Tests")
class TestDatabaseGuardTest {

    @AfterEach
    void clearSystemProperty() {
        System.clearProperty("mysql.url");
    }

    @Test
    void testApprovedDefaultTestDatabaseUrl() {
        System.clearProperty("mysql.url");
        String url = TestDatabaseGuard.resolveAndValidateTestUrl();
        assertTrue(url.contains("/" + TestDatabaseGuard.APPROVED_TEST_DATABASE));
    }

    @Test
    void testConfigurationOverrideWithApprovedDatabase() {
        String customUrl = "jdbc:mysql://127.0.0.1:3306/newgen_loan_origination_test?useSSL=false";
        System.setProperty("mysql.url", customUrl);
        assertEquals(customUrl, TestDatabaseGuard.resolveAndValidateTestUrl());
    }

    @Test
    void testRejectsOriginalDemoDatabaseUrl() {
        System.setProperty("mysql.url",
                "jdbc:mysql://localhost:3306/newgen_loan_origination?useSSL=false");
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                TestDatabaseGuard::resolveAndValidateTestUrl);
        assertTrue(ex.getMessage().contains("SAFETY ABORT"));
        assertTrue(ex.getMessage().contains("newgen_loan_origination"));
    }

    @Test
    void testRejectsUnrelatedDatabaseName() {
        System.setProperty("mysql.url", "jdbc:mysql://localhost:3306/production_db?useSSL=false");
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                TestDatabaseGuard::resolveAndValidateTestUrl);
        assertTrue(ex.getMessage().contains("SAFETY ABORT"));
    }

    @Test
    void testRejectsMalformedOrMissingDatabaseName() {
        System.setProperty("mysql.url", "jdbc:mysql://localhost:3306/");
        assertThrows(IllegalStateException.class, TestDatabaseGuard::resolveAndValidateTestUrl);

        System.setProperty("mysql.url", "   ");
        assertThrows(IllegalStateException.class, TestDatabaseGuard::resolveAndValidateTestUrl);
    }

    @Test
    void testRejectsMismatchedConnectionCatalog() throws SQLException {
        Connection conn = mock(Connection.class);
        when(conn.getCatalog()).thenReturn("newgen_loan_origination");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> TestDatabaseGuard.verifyCatalog(conn));
        assertTrue(ex.getMessage().contains("SAFETY ABORT"));
    }

    @Test
    void testAcceptsMatchingConnectionCatalog() throws SQLException {
        Connection conn = mock(Connection.class);
        when(conn.getCatalog()).thenReturn(TestDatabaseGuard.APPROVED_TEST_DATABASE);

        assertDoesNotThrow(() -> TestDatabaseGuard.verifyCatalog(conn));
    }
}
