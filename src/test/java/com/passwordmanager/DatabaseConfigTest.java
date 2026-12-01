package com.passwordmanager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseConfigTest {

    @TempDir
    Path tempHome;

    private String originalUserHome;

    @BeforeEach
    void pointUserHomeToTempDir(){
        originalUserHome = System.getProperty("user.home");
        System.setProperty("user.home", tempHome.toString());
    }

    @AfterEach
    void restoreUserHome(){
        System.setProperty("user.home",originalUserHome);
    }

    private void createVaultFolder() throws IOException {
        Files.createDirectory(tempHome.resolve(".password_manager"));
    }

    @Test
    void shouldReturnWorkingConnection() throws Exception{
        createVaultFolder();

        try(Connection connection=DatabaseConfig.getConnection()){
            Statement statement= connection.createStatement();
            ResultSet resultSet=statement.executeQuery("SELECT 1");

            assertTrue(resultSet.next());
            assertEquals(1,resultSet.getInt(1));
        }
    }

    @Test
    void autoCommitShouldBeDisabled() throws Exception{
        createVaultFolder();

        try(Connection connection=DatabaseConfig.getConnection()){
            assertFalse(connection.getAutoCommit());
        }
    }

    @Test
    void shouldThrowSQLExceptionWhenDirectoryIsMissing(){

        assertThrows(SQLException.class, DatabaseConfig::getConnection);
    }

}