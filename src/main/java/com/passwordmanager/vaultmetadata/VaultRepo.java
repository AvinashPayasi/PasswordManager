package com.passwordmanager.vaultmetadata;

import com.passwordmanager.CurrentUserDetails;
import com.passwordmanager.DataBlock;
import com.passwordmanager.LogInVerificationDetails;
import com.passwordmanager.exceptions.InternalServerError;
import java.sql.*;
import java.time.Instant;
import java.util.UUID;

public class VaultRepo {

    public void saveUser(Connection connection, RegistrationDetails registrationDetails) throws SQLException {
        String query = "INSERT INTO vault_meta(verification_secret_key,verification_salt,encryption_salt,encrypted_data_key,data_key_iv,encrypted_data_key_recovery,data_key_iv_recovery, created_at, format_version) values(?,?,?,?,?,?,?,?,?)";
        try(PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setBytes(1, registrationDetails.getVerificationSecretKey());
            ps.setBytes(2, registrationDetails.getVerificationSalt());
            ps.setBytes(3, registrationDetails.getEncryptionSalt());
            ps.setBytes(4, registrationDetails.getEncryptedDataKey());
            ps.setBytes(5, registrationDetails.getDataKeyIV());
            ps.setBytes(6, registrationDetails.getEncryptedDataKeyRecovery());
            ps.setBytes(7, registrationDetails.getDataKeyIVRecovery());
            ps.setString(8, Instant.now().toString());
            ps.setInt(9, 1);
            ps.executeUpdate();
        }
    }

    public LogInVerificationDetails fetchLogInVerificationDetails(Connection con, String email) throws SQLException{
        try(PreparedStatement statement= con.prepareStatement("SELECT verification_secret_key, verification_salt, failed_login_attempts, locked_until FROM vault_meta")) {
            try(ResultSet resultset = statement.executeQuery()) {
                byte[] verificationSecretKey = resultset.getBytes("verification_secret_key");
                byte[] verificationSalt = resultset.getBytes("verification_salt");
                int failedLoginAttempts=resultset.getInt("failed_login_attempts");
                Instant lockedUntil = resultset.getString("locked_until") == null ? null : Instant.parse(resultset.getString("locked_until"));
                LogInVerificationDetails logInVerificationDetails= new LogInVerificationDetails(verificationSecretKey, verificationSalt, failedLoginAttempts, lockedUntil);
                return logInVerificationDetails;
            }
        }
    }

    public void updateLoginAttempts(Connection connection, LogInVerificationDetails logInVerificationDetails) throws SQLException{
        try(PreparedStatement preparedStatement=connection.prepareStatement("UPDATE vault_meta SET failed_login_attempts=?, locked_until=?")) {
            preparedStatement.setInt(1, logInVerificationDetails.getFailedLogInAttempts());
            preparedStatement.setObject(2, logInVerificationDetails.getLockedUntil());
            preparedStatement.executeUpdate();
        }
    }

    public CurrentUserDetails fetchCurrentUserDetails(Connection connection,UUID userId) throws SQLException{
        try(PreparedStatement preparedStatement=connection.prepareStatement("SELECT encrypted_data_key, encryption_salt, data_key_iv FROM vault_meta")){
            try(ResultSet resultSet=preparedStatement.executeQuery()){
                resultSet.next();
                byte[] encryptedDataKey=resultSet.getBytes("encrypted_data_key");
                byte[] encryptionSalt=resultSet.getBytes("encryption_salt");
                byte[] dataKeyIv=resultSet.getBytes("data_key_iv");
                return new CurrentUserDetails(encryptedDataKey,encryptionSalt,dataKeyIv);
            }
        }
    }

    public DataBlock fetchDataBlock(Connection connection, UUID userID) throws SQLException{
        try(PreparedStatement preparedStatement=connection.prepareStatement("SELECT encrypted_data_key_recovery, data_key_iv_recovery FROM vault_meta")){
            try(ResultSet resultSet=preparedStatement.executeQuery()){
                resultSet.next();
                byte[] encryptedDataKeyRecovery=resultSet.getBytes("encrypted_data_key_recovery");
                byte[] dataKeyIVRecovery=resultSet.getBytes(("data_key_iv_recovery"));
                return new DataBlock(encryptedDataKeyRecovery, dataKeyIVRecovery);
            }
        }
    }

    public void updateUser(Connection connection, UUID userID, RegistrationDetails registrationDetails) throws SQLException{
        try(PreparedStatement preparedStatement=connection.prepareStatement("UPDATE vault_meta SET verification_secret_key=?,verification_salt=?,encryption_salt=?,encrypted_data_key=?,data_key_iv=?,encrypted_data_key_recovery=?,data_key_iv_recovery=?")){
            preparedStatement.setBytes(1, registrationDetails.getVerificationSecretKey());
            preparedStatement.setBytes(2, registrationDetails.getVerificationSalt());
            preparedStatement.setBytes(3,registrationDetails.getEncryptionSalt());
            preparedStatement.setBytes(4, registrationDetails.getEncryptedDataKey());
            preparedStatement.setBytes(5, registrationDetails.getDataKeyIV());
            preparedStatement.setBytes(6, registrationDetails.getEncryptedDataKeyRecovery());
            preparedStatement.setBytes(7, registrationDetails.getDataKeyIVRecovery());
            int result=preparedStatement.executeUpdate();
            if(result!=1) {
                connection.rollback();
                throw new InternalServerError("Something went wrong");
            }
        }
    }
}