package com.passwordmanager.dto;

import java.util.UUID;

public class CredentialMetaBlock {
    private final UUID credentialID;
    private final String metaData;

    public CredentialMetaBlock(UUID credentialID, String metaData){
        this.credentialID = credentialID;
        this.metaData = metaData;
    }

    public UUID getCredentialID() {
        return credentialID;
    }

    public String getMetaData() {
        return metaData;
    }
}


