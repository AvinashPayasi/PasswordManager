package com.passwordmanager.cryptography;

import com.passwordmanager.CurrentUserDetails;
import com.passwordmanager.CipherDataBlock;
import com.passwordmanager.DataBlock.ActivityDataBlock;
import com.passwordmanager.DataBlock.MetaDataBlock;
import com.passwordmanager.dto.CredentialMetaBlock;
import com.passwordmanager.dto.CredentialSummary;
import com.passwordmanager.dto.CredentialResponse;
import com.passwordmanager.exceptions.InternalServerError;
import com.passwordmanager.exceptions.InvalidRecoveryKeyException;
import com.passwordmanager.vaultmetadata.RegistrationDetails;
import javax.crypto.AEADBadTagException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class CryptoService {
    private final CryptoUtil cryptoUtil;

    public CryptoService(CryptoUtil cryptoUtil) {
        this.cryptoUtil = cryptoUtil;
    }

    public byte[] deriveSecretKey(byte[] key, byte[] salt) {
        return cryptoUtil.genSecretKey(key, salt);
    }

    public RegistrationDetails createVaultMetaData(byte[] password, byte[] dataKey, byte[] recoveryKey) {
        byte[] verificationSalt = cryptoUtil.genSalt();
        byte[] encryptionSalt = cryptoUtil.genSalt();
        byte[] verificationSecretKey = cryptoUtil.genSecretKey(password, verificationSalt);
        byte[] masterKey = cryptoUtil.genSecretKey(password, encryptionSalt);
        byte[] dataKeyIV = cryptoUtil.genIV();
        byte[] dataKeyIVRecovery = cryptoUtil.genIV();
        try {
            byte[] encryptedDataKey = cryptoUtil.encryptData(masterKey, dataKey, dataKeyIV);
            byte[] encryptedDataKeyRecovery = cryptoUtil.encryptData(recoveryKey, dataKey, dataKeyIVRecovery);
            RegistrationDetails registrationDetails = new RegistrationDetails(verificationSecretKey, verificationSalt,
                    encryptedDataKey, encryptionSalt, dataKeyIV, encryptedDataKeyRecovery, dataKeyIVRecovery);
            return registrationDetails;
        } catch (GeneralSecurityException generalSecurityException) {
            throw new InternalServerError("Something went wrong");
        }
    }

    public byte[] genDataKey() {
        return cryptoUtil.genDataKey();
    }

    public byte[] getDataKey(byte[] password, CurrentUserDetails currentUserDetails) {
        byte[] masterKey = cryptoUtil.genSecretKey(password, currentUserDetails.getEncryptionSalt());
        Arrays.fill(password, (byte) 0);
        try {
            byte[] dataKey = cryptoUtil.decryptData(masterKey, currentUserDetails.getEncryptedDataKey(),
                    currentUserDetails.getDataKeyIV());
            currentUserDetails.overwriteSensitiveInfo();
            return dataKey;
        }catch (GeneralSecurityException generalSecurityException){
            throw new InternalServerError("Something went wrong");
        }
    }

    public CipherDataBlock encryptData(byte[] key, byte[] data) {
        try {
            byte[] iv = cryptoUtil.genIV();
            byte[] encryptedData = cryptoUtil.encryptData(key, data, iv);
            Arrays.fill(data, (byte) 0);
            return new CipherDataBlock(encryptedData, iv);
        } catch (GeneralSecurityException generalSecurityException) {
            throw new InternalServerError("Something went wrong");
        }
    }

    public byte[] decryptData(byte[] key, CipherDataBlock cipherDataBlock) {
        try {
            byte[] encryptedData = cipherDataBlock.getCipherText();
            byte[] iv = cipherDataBlock.getIV();
            byte[] password = cryptoUtil.decryptData(key, encryptedData, iv);
            return password;
        } catch (AEADBadTagException aeadBadTagException) {
            throw new InvalidRecoveryKeyException("Invalid Recovery Key");
        } catch (GeneralSecurityException generalSecurityException) {
            throw new InternalServerError("Something went wrong");
        } /*
           * finally {
           * Arrays.fill(key,(byte)0); //Causing Invalid Recovery Key Bug
           * }
           */
    }

    public String encryptDataV2(UUID credentialID, byte[] key, byte[] data, Column columnName){
        try {
            byte[] iv = cryptoUtil.genIV();
            byte[] aad = generateAAD(credentialID, columnName);
            byte[] encryptedData = cryptoUtil.encryptDataV2(key, data, iv, aad);
            Arrays.fill(data, (byte) 0);
            String encodedData = cryptoUtil.encodeData(iv, encryptedData);
            return encodedData;
        } catch (GeneralSecurityException generalSecurityException) {
            throw new InternalServerError("Something went wrong");
        }
    }

    public byte[] decryptDataV2(UUID credentialID, byte[] key, String encodedData, Column columnName){
        CipherDataBlock cipherDataBlock = cryptoUtil.decodeData(encodedData);
        try {
            byte[] encryptedData = cipherDataBlock.getCipherText();
            byte[] iv = cipherDataBlock.getIV();
            byte[] aad = generateAAD(credentialID, columnName);
            byte[] password = cryptoUtil.decryptDataV2(key, encryptedData, iv, aad);
            return password;
        } catch (AEADBadTagException aeadBadTagException) {
            throw new InvalidRecoveryKeyException("Invalid Recovery Key");
        } catch (GeneralSecurityException generalSecurityException) {
            throw new InternalServerError("Something went wrong");
        }
    }

    public byte[] generateAAD(UUID credentialID, Column columnName){
        byte[] credentialID1 = credentialID.toString().getBytes();
        byte[] column = columnName.toString().getBytes();

        byte[] aad = new byte[credentialID1.length + column.length];

        System.arraycopy(credentialID1, 0, aad, 0, credentialID1.length);
        System.arraycopy(column, 0, aad, credentialID1.length, column.length);

        return aad;
    }

    public List<CredentialSummary> decryptCredentialResult(byte[] key, List<CredentialMetaBlock> credentialMetaBlocks){
        List<CredentialSummary> credentials = new ArrayList<>();
        for( CredentialMetaBlock credentialMetaBlock : credentialMetaBlocks){
            byte[] serializedData = decryptDataV2(credentialMetaBlock.getCredentialID(), key, credentialMetaBlock.getMetaData(), Column.META_DATA_BLOCK);
            MetaDataBlock metaDataBlock = MetaDataBlock.deserialize(serializedData);
            credentials.add(new CredentialSummary(credentialMetaBlock.getCredentialID(), metaDataBlock));
        }
        return credentials;
    }

    public CredentialResponse decryptCredentialBlock(byte[] key, CredentialMetaBlock credentialMetaBlock, String activityDataBlock){
        byte[] serializedMetaData = decryptDataV2(credentialMetaBlock.getCredentialID(), key, credentialMetaBlock.getMetaData(), Column.META_DATA_BLOCK);
        byte[] serializedActivityData = decryptDataV2(credentialMetaBlock.getCredentialID(), key, activityDataBlock, Column.ACTIVITY_BLOCK);
        MetaDataBlock metaDataBlock = MetaDataBlock.deserialize(serializedMetaData);
        ActivityDataBlock activityDataBlock1 = ActivityDataBlock.deserialize(serializedActivityData);
        return new CredentialResponse(metaDataBlock, activityDataBlock1);
    }
}
