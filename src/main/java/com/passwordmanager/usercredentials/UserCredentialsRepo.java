package com.passwordmanager.usercredentials;

import com.passwordmanager.dto.*;
import com.passwordmanager.exceptions.CredentialNotFoundException;
import com.passwordmanager.exceptions.InternalServerError;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class UserCredentialsRepo {

    public boolean saveUserCredentials(Connection connection, CredentialEntity credentialEntity) throws SQLException{
        try (PreparedStatement preparedStatement=connection.prepareStatement("INSERT INTO credentials(credential_id, meta_data_block, encrypted_password_block, activity_block) VALUES(?, ?, ?, ?)"))
        {
            preparedStatement.setObject(1, credentialEntity.getCredentialID());
            preparedStatement.setString(2, credentialEntity.getMetaData());
            preparedStatement.setString(3, credentialEntity.getPasswordData());
            preparedStatement.setString(4, credentialEntity.getActivityData());
            preparedStatement.executeUpdate();
            return true;
        }
    }

    /*public List<CredentialSummary> fetchCredentialsList(Connection connection, UUID userID, String value) throws SQLException{
        try(PreparedStatement preparedStatement=connection.prepareStatement("SELECT credential_id, username, email, website, keyword FROM user_credentials WHERE user_id=? AND (username ILIKE ? OR email ILIKE ? OR keyword ILIKE ? OR WEBSITE ILIKE ?)")) {
            preparedStatement.setObject(1, userID);
            preparedStatement.setString(2, "%"+value+"%");
            preparedStatement.setString(3, "%"+value+"%");
            preparedStatement.setString(4, "%"+value+"%");
            preparedStatement.setString(5, "%"+value+"%");

            try (ResultSet resultSet = preparedStatement.executeQuery()) {

                List<CredentialSummary> credentials = new ArrayList<>();

                while(resultSet.next()) {
                    int credentialID = resultSet.getInt("credential_id");
                    String username=resultSet.getString("username");
                    String email = resultSet.getString("email");
                    String website = resultSet.getString("website");
                    String keyword = resultSet.getString("keyword");
                    CredentialSummary credentialSummary = null;//new CredentialSummary(credentialID, username ,email, website, keyword);
                    credentials.add(credentialSummary);
                }

                return credentials;
            }
        }
    }
    */

    public CredentialBlock fetchUserCredential(Connection connection, UUID credentialID) throws SQLException {
        try (PreparedStatement preparedStatement = connection.prepareStatement("SELECT meta_data_block, activity_block FROM credentials WHERE credential_id=?")) {
            preparedStatement.setString(1, credentialID.toString());
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (resultSet.next()) {
                    String metaDataBlock = resultSet.getString("meta_data_block");
                    String activityBlock = resultSet.getString("activity_block");
                    CredentialBlock credentialBlock = new CredentialBlock(new CredentialMetaBlock(credentialID, metaDataBlock), activityBlock);
                    return credentialBlock;
                } else {
                    throw new CredentialNotFoundException("No credential Found");
                }
            }
        }
    }

    public String fetchEncryptedPasswordBlock(Connection connection, UUID credentialID) throws SQLException{
        try(PreparedStatement statement=connection.prepareStatement("SELECT encrypted_password_block FROM credentials WHERE credential_id=?")){
            statement.setString(1, credentialID.toString());
            try(ResultSet resultSet=statement.executeQuery()){
                if(resultSet.next()) {
                    String encryptedPasswordBlock = resultSet.getString("encrypted_password_block");
                    return encryptedPasswordBlock;
                }else {
                    throw new InternalServerError("Something went wrong");
                }
            }
        }
    }

    public void updateCredential(Connection connection, String encryptedMetaData, String encryptedActivityData, UUID credentialID) throws SQLException{
        try(PreparedStatement statement= connection.prepareStatement("UPDATE credentials SET meta_data_block = ?, activity_block = ? WHERE credential_id = ?" )){
            statement.setString(1, encryptedMetaData);
            statement.setString(2, encryptedActivityData);
            statement.setObject(3, credentialID);
            int updatedRows = statement.executeUpdate();
            if(updatedRows==1){}
            else if(updatedRows==0){
                throw new CredentialNotFoundException("No credential found");
            }else{
                throw new InternalServerError("Something went wrong");
            }
        }
    }

    public void updateCredential(Connection connection, String encryptedMetaData, String encryptedActivityData, String encryptedPasswordData, UUID credentialID) throws SQLException{
        try(PreparedStatement statement= connection.prepareStatement("UPDATE credentials SET meta_data_block = ?, activity_block = ?, encrypted_password_block = ? WHERE credential_id = ?" )){
            statement.setString(1, encryptedMetaData);
            statement.setString(2, encryptedActivityData);
            statement.setString(3, encryptedPasswordData);
            statement.setObject(4, credentialID);
            int updatedRows = statement.executeUpdate();
            if(updatedRows==1){}
            else if(updatedRows==0){
                throw new CredentialNotFoundException("No credential found");
            }else{
                throw new InternalServerError("Something went wrong");
            }
        }
    }

    public void deleteCredential(Connection connection, UUID credentialID) throws SQLException{
        try(PreparedStatement statement=connection.prepareStatement("DELETE FROM credentials WHERE credential_id=?")){
            statement.setObject(1, credentialID);
            int deletedRows=statement.executeUpdate();
            if(deletedRows==1){}
            else if(deletedRows==0){
                throw new CredentialNotFoundException("No credential found");
            }else{
                connection.rollback();
                throw new InternalServerError("Something went wrong");
            }
        }
    }

    public List<CredentialMetaBlock> fetchAllCredentials(Connection connection) throws SQLException{
        try(PreparedStatement statement=connection.prepareStatement("SELECT credential_id, meta_data_block FROM credentials")){
            try(ResultSet resultSet=statement.executeQuery()){

                List<CredentialMetaBlock> credentials=new ArrayList<>();

                while(resultSet.next()){
                    UUID credentialID = UUID.fromString(resultSet.getString("credential_id"));
                    String metaData = resultSet.getString("meta_data_block");
                    CredentialMetaBlock credential = new CredentialMetaBlock(credentialID, metaData);
                    credentials.add(credential);
                }
                return credentials;
            }
        }
    }

}
