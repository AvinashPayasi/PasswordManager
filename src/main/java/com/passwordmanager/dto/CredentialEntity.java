package com.passwordmanager.dto;

import java.util.UUID;

public class CredentialEntity {
    private final UUID credentialID;
    private final String metaData;
    private final String passwordData;
    private final String activityData;

    public CredentialEntity(UUID credentialID, String metaData, String passwordData, String activityData) {
        this.credentialID = credentialID;
        this.metaData = metaData;
        this.passwordData = passwordData;
        this.activityData = activityData;
    }

    public UUID getCredentialID() {
        return credentialID;
    }

    public String getMetaData() {
        return metaData;
    }

    public String getPasswordData() {
        return passwordData;
    }

    public String getActivityData() {
        return activityData;
    }
}
