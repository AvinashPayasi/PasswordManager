package com.passwordmanager.dto;

import com.passwordmanager.DataBlock.MetaDataBlock;

import java.util.UUID;

public class CredentialSummary {

    private UUID credentialID;
    private String username;
    private String email;
    private String website;
    private String keyword;

    public CredentialSummary(UUID credentialID, MetaDataBlock metaDataBlock){
        this.credentialID=credentialID;
        this.username=metaDataBlock.getUsername();
        this.email=metaDataBlock.getEmail();
        this.website=metaDataBlock.getWebsite();
        this.keyword=metaDataBlock.getKeyword();
    }

    public UUID getCredentialID() {
        return credentialID;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getWebsite() {
        return website;
    }

    public String getKeyword() {
        return keyword;
    }
}
