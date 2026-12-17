package com.passwordmanager.dto;

public class CredentialBlock {
    private final CredentialMetaBlock credentialMetaBlock;
    private final String activityDataBlock;


    public CredentialBlock(CredentialMetaBlock credentialMetaBlock, String activityDatBLock) {
        this.credentialMetaBlock = credentialMetaBlock;
        this.activityDataBlock = activityDatBLock;
    }

    public CredentialMetaBlock getCredentialMetaBlock() {
        return credentialMetaBlock;
    }

    public String getActivityDataBlock() {
        return activityDataBlock;
    }
}