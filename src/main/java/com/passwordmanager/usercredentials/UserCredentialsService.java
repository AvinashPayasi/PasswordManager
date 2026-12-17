package com.passwordmanager.usercredentials;

import java.lang.String;
import com.passwordmanager.*;
import com.passwordmanager.DataBlock.ActivityDataBlock;
import com.passwordmanager.DataBlock.MetaDataBlock;
import com.passwordmanager.cryptography.Column;
import com.passwordmanager.cryptography.CryptoService;
import com.passwordmanager.dto.*;
import com.passwordmanager.exceptions.CredentialNotFoundException;
import com.passwordmanager.exceptions.InvalidEmailException;
import com.passwordmanager.exceptions.translator.SQLExceptionTranslator;
import com.passwordmanager.dto.CredentialBlock;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class UserCredentialsService {
    private final UserCredentialsRepo userCredentialsRepo;
    private final CryptoService cryptoService;
    private final Context context;
    private final SQLExceptionTranslator handler;


    public UserCredentialsService(UserCredentialsRepo userCredentialsRepo, CryptoService cryptoService, Context context, SQLExceptionTranslator handler){//, CryptoUtil cryptoUtil){
        this.userCredentialsRepo = userCredentialsRepo;
        this.cryptoService=cryptoService;
        this.context=context;
        this.handler=handler;
    }

    public void saveUserCredentials(MetaDataBlock metaDataBlock, byte[] password){
        try(Connection connection = DatabaseConfig.getConnection()){
            UUID credentialID = UUID.randomUUID();
            byte[] serializedMetaData = metaDataBlock.serialize();
            byte[] serializedActivityData = new ActivityDataBlock(Instant.now(), null).serialize();
            String metaData = cryptoService.encryptDataV2(credentialID, context.getCurrentUser().getDataKey(), serializedMetaData, Column.META_DATA_BLOCK);
            String activityData = cryptoService.encryptDataV2(credentialID, context.getCurrentUser().getDataKey(), serializedActivityData, Column.ACTIVITY_BLOCK);
        String passwordData = cryptoService.encryptDataV2(credentialID, context.getCurrentUser().getDataKey(), password, Column.ENCRYPTED_PASSWORD_BLOCK);
            CredentialEntity credentialEntity =new CredentialEntity(credentialID, metaData, passwordData, activityData);
            userCredentialsRepo.saveUserCredentials(connection, credentialEntity);
            connection.commit();
        } catch (SQLException sqlException) {
            throw handler.translate(sqlException);
        }
    }

    private String validateUsername(String username){
        String username1=username.trim().toLowerCase();
        if(username1.equals(":skip")){
                return null;
        }
        return username1;
    }

    private String validateEmail(String email){
        String email1=email.trim().toLowerCase();
        if(!EmailValidatorUtil.isValidEmail(email1)){
            throw new InvalidEmailException("Enter valid email address");
        }
        return email1;
    }

    /*public List<CredentialSummary> fetchCredentialList(String searchValue){
        try(Connection connection=DatabaseConfig.getConnection()){
            String value=searchValue.trim();
            //UUID userID=context.getCurrentUser().getUserId();
            *//*List<CredentialSummary> credentials=userCredentialsRepo.fetchCredentialsList(connection, userID, value);
            if(credentials.isEmpty()){
                throw new CredentialNotFoundException("No credential found for value: '"+value+"'");
            }*//*
            return null; //credentials;
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }*/

    public CredentialResponse fetchUserCredential(UUID credentialID){
        try(Connection connection=DatabaseConfig.getConnection()) {
            CredentialBlock credentialBlock = userCredentialsRepo.fetchUserCredential(connection, credentialID);
            return cryptoService.decryptCredentialBlock(context.getCurrentUser().getDataKey(), credentialBlock.getCredentialMetaBlock(), credentialBlock.getActivityDataBlock());
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }

    public byte[] fetchPassword(UUID credentialID){
        try(Connection connection=DatabaseConfig.getConnection()){
            String encryptedPasswordBlock = userCredentialsRepo.fetchEncryptedPasswordBlock(connection, credentialID);
            byte[] password=cryptoService.decryptDataV2(credentialID, context.getCurrentUser().getDataKey(), encryptedPasswordBlock, Column.ENCRYPTED_PASSWORD_BLOCK);
            return password;
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }

    /*public void editCredential(EditCredentialRequest request, UUID credentialID){
        try(Connection connection= DatabaseConfig.getConnection()){
            String email;
            if(request.getEmail()==null){
                email=null;
            }else{
                email=validateEmail(request.getEmail());
            }
            CredentialEntity entity;
            if(request.getPassword()==null){
                //entity=new CredentialEntity(context.getCurrentUser().getUserId(), request.getUsername(), request.getWebsite(), email, request.getKeyword(), new CipherDataBlock(null, null));
            }else{
                CipherDataBlock cipherDataBlock =cryptoService.encryptData(context.getCurrentUser().getDataKey(), request.getPassword());
                //entity=new CredentialEntity(context.getCurrentUser().getUserId(), request.getUsername(), request.getWebsite(), email , request.getKeyword(), cipherDataBlock);
            }
            //userCredentialsRepo.updateCredential(connection, entity, Instant.now(), credentialID);
            connection.commit();
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }*/

    public void deleteCredential(UUID credentialID){
        try(Connection connection= DatabaseConfig.getConnection()){
            userCredentialsRepo.deleteCredential(connection, credentialID);
            connection.commit();
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }

    public List<CredentialSummary> fetchAllCredentials(){
        try(Connection connection=DatabaseConfig.getConnection()) {
            List<CredentialMetaBlock> credentialMetaBlocks = userCredentialsRepo.fetchAllCredentials(connection);
            if(credentialMetaBlocks.isEmpty()){
                throw new CredentialNotFoundException("No credential found");
            }
             return cryptoService.decryptCredentialResult(context.getCurrentUser().getDataKey(), credentialMetaBlocks);
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }
}