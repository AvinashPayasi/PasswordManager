package com.passwordmanager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.sql.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class InitializerTest {

    @TempDir
    Path tempHome;

    private String originalHome;
    private File file;

    @BeforeEach
    public void pointUserHomeToTempDir(){
        originalHome = System.getProperty("user.home");
        System.setProperty("user.home",tempHome.toString());
        file = new File(System.getProperty("user.home")+"/.password_manager");
    }

    @AfterEach
    public void restoreUserHome(){
        System.setProperty("user.home", originalHome);
    }

    @Test
    public void shouldThrowNotDirectoryExceptionForRegularFileInsteadOfDirectory() throws IOException {
        String testData= "Test data, file & data must be preserved when program tries to create directory";

        Files.createFile(file.toPath());
        Files.writeString(file.toPath() , testData, StandardOpenOption.WRITE);

        assertEquals(testData, Files.readString(file.toPath())); //check file contains test data

        Initializer initializer=new Initializer();

        assertTrue(Files.isRegularFile(file.toPath()));
        NotDirectoryException notDirectoryException=assertThrows(NotDirectoryException.class,
                () -> initializer.initialize());
        assertEquals(file.toPath(), Path.of(notDirectoryException.getFile()));
        assertEquals(testData, Files.readString(file.toPath())); //check file contains test data
    }

    private boolean isTableExists(Table tableName) throws SQLException{
        try(Connection connection=DatabaseConfig.getConnection()){
            try(PreparedStatement statement=connection.prepareStatement("""
                    SELECT name FROM sqlite_master WHERE type='table' AND name = ?
                    """)){
                statement.setString(1, tableName.toString());
                try(ResultSet resultSet = statement.executeQuery()){
                    if(resultSet.next()){
                        String res = resultSet.getString(1);
                        return res.equals(tableName.toString());
                    }
                }
            }
        }
        return false;
    }

    @Test
    public void shouldReturnTrueAndCreateBothTablesIfDirectoryAlreadyExists() throws IOException, SQLException{
        Files.createDirectory(file.toPath());

        Initializer initializer = new Initializer();

        assertTrue(Files.isDirectory(file.toPath()));
        assertTrue(initializer.initialize());
        assertTrue(isTableExists(Table.credentials));
        assertTrue(isTableExists(Table.vault_meta));
    }

    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC})
    public void shouldCreateDirectoryWithValidPermissionsAndDBInsideDirectoryIfDirectoryNotExists() throws SQLException, IOException{
        assertFalse(Files.exists(file.toPath())); //check directory not exists before initialization

        Initializer initializer = new Initializer();
        initializer.initialize();
        String directoryPermission = PosixFilePermissions.toString(Files.getPosixFilePermissions(file.toPath()));

        assertTrue(Files.isDirectory(file.toPath()));
        assertEquals("rwx------", directoryPermission);
        assertTrue(Files.exists(file.toPath().resolve("password_manager.db")));
    }

    @Test
    public void shouldUseExistingDirectoryIfDirectoryAlreadyExists() throws IOException, SQLException{
        Files.createDirectory(file.toPath());
        Files.createFile(file.toPath().resolve("marker_file")); //added extra file

        Initializer initializer = new Initializer();

        assertTrue(Files.exists(file.toPath())); //check directory already exists before initialization
        initializer.initialize();

        assertTrue(Files.exists(file.toPath().resolve("marker_file")));
    }

    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC})
    public void shouldAlwaysSetPermissionEvenIfDirectoryAlreadyExistsToEnsurePermissionConsistency() throws IOException, SQLException{
        Files.createDirectory(file.toPath());
        Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString("rwxrw-r--"));

        assertNotEquals("rwx------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file.toPath())));

        Initializer initializer=new Initializer();
        initializer.initialize();

        assertEquals("rwx------",PosixFilePermissions.toString(Files.getPosixFilePermissions(file.toPath())));
    }

    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC})
    public void shouldCreateDBWithValidPermissionIfDBNotExists() throws IOException, SQLException{
        Path dbPath = file.toPath().resolve("password_manager.db");

        Files.createDirectory(file.toPath());

        //db not exist before initialization
        assertFalse(Files.exists(dbPath));

        Initializer initializer = new Initializer();
        initializer.initialize();

        assertTrue(Files.exists(dbPath));
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dbPath)));
    }

    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC})
    public void shouldSetValidPermissionEvenDBExistsToEnsurePermissionConsistency() throws IOException, SQLException{
        Path dbPath = file.toPath().resolve("password_manager.db");

        Files.createDirectory(file.toPath());
        Files.createFile(dbPath); //create db
        Files.setPosixFilePermissions(dbPath, PosixFilePermissions.fromString("rwxrw-r--"));

        assertTrue(Files.exists(dbPath)); //check db already exists before initialization
        assertNotEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dbPath)));

        Initializer initializer=new Initializer();
        initializer.initialize();

        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(dbPath)));
    }

    private void createTable(Table tableName) throws SQLException{
        if(tableName.equals(Table.credentials)){
            createCredentialsTable();
        }else if(tableName.equals(Table.vault_meta)){
            createVaultMetaTable();
        }
    }

    //helper method for createTable()
    private void createVaultMetaTable() throws SQLException{
        try(Connection connection = DatabaseConfig.getConnection()) {
            try (Statement statement = connection.createStatement()) {
                String query = """
                        CREATE TABLE IF NOT EXISTS vault_meta(
                            id SMALLINT NOT NULL UNIQUE CHECK(id=1),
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
                connection.commit();
            }
        }
    }

    //helper method for createTable()
    private void createCredentialsTable() throws SQLException{
        try(Connection connection = DatabaseConfig.getConnection()) {
            try (Statement statement = connection.createStatement()) {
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
                connection.commit();
            }
        }
    }

    private void insertValuesInTable(Table tableName) throws SQLException{
        if(tableName.equals(Table.credentials)){
            insertValuesInCredentials();
        }else if(tableName.equals(Table.vault_meta)){
            insertValuesInVaultMeta();
        }
    }

    //helper method of insertValuesInTable()
    private void insertValuesInVaultMeta() throws SQLException{
        try(Connection connection =  DatabaseConfig.getConnection()){
            try(Statement statement=connection.createStatement()){
                String queryForVaultMeta = """
                        INSERT INTO vault_meta (
                            id,verification_secret_key,verification_salt,encryption_salt,encrypted_data_key,data_key_iv,created_at,failed_login_attempts,locked_until,encrypted_data_key_recovery,data_key_iv_recovery,format_version
                        ) VALUES (
                            1,randomblob(32),randomblob(32),randomblob(32),randomblob(48),randomblob(12),datetime('now'),0,NULL,randomblob(48),randomblob(12),1
                        );
                        """;
                statement.executeUpdate(queryForVaultMeta);
                connection.commit();
            }
        }
    }

    //helper method of insertValuesInTable()
    private void insertValuesInCredentials() throws SQLException {
        try(Connection connection = DatabaseConfig.getConnection()){
            try(Statement statement=connection.createStatement()) {
                String query = """
                        INSERT INTO credentials (
                            credential_id,meta_data,meta_data_iv,encrypted_password,password_iv,activity,activity_iv
                        ) VALUES (
                            'test-credential-001',randomblob(64),randomblob(12),randomblob(48),randomblob(12),randomblob(32),randomblob(12)
                        );
                        """;

                statement.executeUpdate(query);
                connection.commit();
            }
        }
    }

    private boolean isTableContainsData(Table tableName) throws SQLException{
        try(Connection connection = DatabaseConfig.getConnection()){
            try(PreparedStatement statement = connection.prepareStatement("SELECT EXISTS(SELECT 1 FROM "+ tableName.toString() +")")){
                try(ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        int result = resultSet.getInt(1);
                        return result == 1;
                    }
                }
            }
        }
        return false;
    }

    private String fetchIdFromTable(String idName, String tableName) throws SQLException{
        try(Connection connection = DatabaseConfig.getConnection()){
            try(Statement statement = connection.createStatement()){
                String query ="SELECT "+idName+" FROM "+tableName;
                try(ResultSet resultSet=statement.executeQuery(query)){
                    if(resultSet.next()){
                        String id = resultSet.getString(1);
                        return id;
                    }
                }
            }
        }
        return null;
    }

    @Test
    public void shouldUseExistingTablesIfTableAlreadyExists() throws IOException, SQLException {
        Path dbPath = file.toPath().resolve("password_manager.db");

        Files.createDirectory(file.toPath());
        Files.createFile(dbPath);
        createTable(Table.vault_meta);
        createTable(Table.credentials);
        insertValuesInTable(Table.credentials);
        insertValuesInTable(Table.vault_meta);

        //check both tables exists before initialization
        assertTrue(isTableExists(Table.credentials));
        assertTrue(isTableExists(Table.vault_meta));

        //check both tables data before initialization
        assertEquals("1", fetchIdFromTable("id", "vault_meta"));
        assertEquals("test-credential-001", fetchIdFromTable("credential_id", "credentials"));

        Initializer initializer = new Initializer();
        initializer.initialize();

        assertEquals("1", fetchIdFromTable("id", "vault_meta"));
        assertEquals("test-credential-001", fetchIdFromTable("credential_id", "credentials"));

        initializer.initialize();

        assertEquals("1", fetchIdFromTable("id", "vault_meta"));
        assertEquals("test-credential-001", fetchIdFromTable("credential_id", "credentials"));
    }

    @Test
    public void shouldReturnTrueWhenDirectoryNotExists() throws IOException, SQLException {
        assertFalse(Files.exists(file.toPath())); //check directory didn't exist

        Initializer initializer = new Initializer();

        assertTrue(initializer.initialize());
    }

    @Test
    public void shouldReturnTrueWhenDirectoryExistsButUserNotExists() throws IOException, SQLException{
        Files.createDirectory(file.toPath());
        Files.createFile(file.toPath().resolve("password_manager.db"));
        createTable(Table.vault_meta);

        assertTrue(Files.exists(file.toPath())); //check directory already exists
        assertTrue(Files.exists(file.toPath().resolve("password_manager.db"))); //check db exists
        assertTrue(isTableExists(Table.vault_meta)); //check vault_meta table already exists
        assertFalse(isTableContainsData(Table.vault_meta)); //check user not exists yet

        Initializer initializer = new Initializer();

        assertTrue(initializer.initialize());
    }

    @Test
    public void shouldReturnFalseWhenUserAlreadyExists() throws IOException, SQLException{
        Files.createDirectory(file.toPath());
        Files.createFile(file.toPath().resolve("password_manager.db"));
        createTable(Table.vault_meta);
        createTable(Table.credentials);
        insertValuesInTable(Table.vault_meta);

        assertTrue(isTableContainsData(Table.vault_meta)); //check user already exists

        Initializer initializer = new Initializer();

        assertFalse(initializer.initialize());
    }

    //arguments for shouldCreateMissingTableWithoutDestroyingExistingTable() test
    static Stream<Arguments> tableArguments(){
        return Stream.of(
                Arguments.of(Table.vault_meta, Table.credentials),
                Arguments.of(Table.credentials, Table.vault_meta)
        );
    }

    @ParameterizedTest
    @MethodSource("tableArguments")
    public void shouldCreateMissingTableWithoutDestroyingExistingTable(Table missingTable, Table existingTable) throws SQLException, IOException{
        Files.createDirectory(file.toPath());
        Files.createFile(file.toPath().resolve("password_manager.db"));
        createTable(existingTable);
        insertValuesInTable(existingTable);

        assertFalse(isTableExists(missingTable)); //check missingTable not exists
        assertTrue(isTableExists(existingTable)); //check existingTable exists
        assertTrue(isTableContainsData(existingTable)); //check existingTable contains data

        Initializer initializer= new Initializer();
        initializer.initialize();

        assertTrue(isTableExists(missingTable)); //check missingTable get created
        assertTrue(isTableExists(existingTable)); //check existingTable is not destroyed
        assertTrue(isTableContainsData(existingTable)); //check existingTable data preserved
    }

}

enum Table {
    vault_meta,
    credentials
}
