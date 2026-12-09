package com.passwordmanager;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.*;
import java.util.Set;

public class Initializer {
    private static final Set<PosixFilePermission> OWNER_ONLY = PosixFilePermissions.fromString("rwx------");
    private static final Set<PosixFilePermission> OWNER_ONLY_READ_WRITE = PosixFilePermissions.fromString("rw-------");

    public boolean initialize() throws SQLException, IOException {

        File file = new File(System.getProperty("user.home") + "/.password_manager");

        if (file.exists()){
            if(file.isDirectory()) {
                createTables();
            }else{
                throw new NotDirectoryException(file.getPath());
            }
        } else {
            if(supportsPosix()) {
                Files.createDirectory(file.toPath(), PosixFilePermissions.asFileAttribute(OWNER_ONLY));
            }else {
                Files.createDirectory(file.toPath());
            }
            createTables();
        }
        if(supportsPosix()) {
            Files.setPosixFilePermissions(file.toPath().resolve("password_manager.db"), OWNER_ONLY_READ_WRITE);
            Files.setPosixFilePermissions(file.toPath(), OWNER_ONLY);
        }
        return !isUserRegistered();  //true means no vault is registered yet
    }

    private boolean supportsPosix(){
        return FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
    }

    private void createTables() throws SQLException{
        try(Connection connection=DatabaseConfig.getConnection()){
            createVaultMetaTable(connection);
            createCredentialsTable(connection);
            connection.commit();
        }
    }

    private void createVaultMetaTable(Connection connection) throws SQLException{
        try (Statement statement = connection.createStatement()) {
            String query = """
                    CREATE TABLE IF NOT EXISTS vault_meta(
                        id SMALLINT NOT NULL UNIQUE CHECK(id=1) DEFAULT 1,
                        verification_secret_key BLOB NOT NULL CHECK(typeof(verification_secret_key) = 'blob' AND length(verification_secret_key) = 32),
                        verification_salt BLOB NOT NULL CHECK(typeof(verification_salt) = 'blob' AND length(verification_salt) = 32),
                        encryption_salt BLOB NOT NULL CHECK(typeof(encryption_salt) = 'blob' AND length(encryption_salt) = 32),
                        encrypted_data_key BLOB NOT NULL CHECK(typeof(encrypted_data_key) = 'blob' AND length(encrypted_data_key) = 48),
                        data_key_iv BLOB NOT NULL CHECK(typeof(data_key_iv) = 'blob' AND length(data_key_iv) = 12),
                        created_at TEXT NOT NULL,
                        failed_login_attempts SMALLINT DEFAULT 0,
                        locked_until TEXT,
                        encrypted_data_key_recovery BLOB NOT NULL CHECK(typeof(encrypted_data_key_recovery) = 'blob' AND length(encrypted_data_key_recovery) = 48),
                        data_key_iv_recovery BLOB NOT NULL CHECK(typeof(data_key_iv_recovery) = 'blob' AND length(data_key_iv_recovery) = 12),
                        format_version INTEGER NOT NULL DEFAULT 1
                    )""";
            statement.executeUpdate(query);
        }
    }

    private void createCredentialsTable(Connection connection) throws SQLException{
        try(Statement statement = connection.createStatement()){
            String query = """
                    CREATE TABLE IF NOT EXISTS credentials(
                        credential_id TEXT NOT NULL UNIQUE,
                        meta_data BLOB NOT NULL,
                        meta_data_iv BLOB NOT NULL CHECK(typeof(meta_data_iv) = 'blob' AND length(meta_data_iv) = 12),
                        encrypted_password BLOB NOT NULL,
                        password_iv BLOB NOT NULL CHECK(typeof(password_iv) = 'blob' AND length(password_iv) = 12),
                        activity BLOB NOT NULL,
                        activity_iv BLOB NOT NULL CHECK(typeof(activity_iv) = 'blob' AND length(activity_iv) = 12)
                    )""";
            statement.executeUpdate(query);
        }
    }

    private boolean isUserRegistered() throws SQLException{
        try(Connection connection=DatabaseConfig.getConnection()){
            try(Statement statement= connection.createStatement()){
                String query="SELECT EXISTS(SELECT * FROM vault_meta)";
                try(ResultSet resultSet= statement.executeQuery(query)){
                    if(resultSet.next()){
                        int value= resultSet.getInt(1);
                        return value==1;
                    }
                }
            }
        }
        return false;
    }
}
