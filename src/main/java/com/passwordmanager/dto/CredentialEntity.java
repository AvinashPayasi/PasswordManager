package com.passwordmanager.dto;

import com.passwordmanager.DataBlock;
import java.util.UUID;

public class CredentialEntity {
    private final UUID credentialID;
    private final String metaDataBlock;
    private final String encryptedPasswordBlock;
    private final String activityBLock;

    public CredentialEntity(UUID credentialID, String metaDataBlock, String encryptedPasswordBlock, String activityBLock) {
        this.credentialID = credentialID;
        this.metaDataBlock = metaDataBlock;
        this.encryptedPasswordBlock = encryptedPasswordBlock;
        this.activityBLock = activityBLock;
    }

    public UUID getCredentialID() {
        return credentialID;
    }

    public String getMetaDataBlock() {
        return metaDataBlock;
    }

    public String getEncryptedPasswordBlock() {
        return encryptedPasswordBlock;
    }

    public String getActivityBLock() {
        return activityBLock;
    }
}
