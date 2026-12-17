package com.passwordmanager.dto;

import com.passwordmanager.DataBlock.ActivityDataBlock;
import com.passwordmanager.DataBlock.MetaDataBlock;
import java.time.Instant;

public class CredentialResponse {

    private String username;
    private String email;
    private String website;
    private String keyword;
    private Instant createdAt;
    private Instant lastUpdated;

    public CredentialResponse(MetaDataBlock metaDataBlock, ActivityDataBlock activityDataBlock){
        this.username = metaDataBlock.getUsername();
        this.email = metaDataBlock.getEmail();
        this.website = metaDataBlock.getWebsite();
        this.keyword = metaDataBlock.getKeyword();
        this.createdAt = activityDataBlock.getCreatedAt();
        this.lastUpdated = activityDataBlock.getLastUpdated();
    }

    public String getUsername(){
        return username;
    }

    public String getEmail(){
        return email;
    }

    public String getWebsite(){
        return website;
    }

    public String getKeyword(){
        return keyword;
    }

    public Instant getCreatedAt(){
        return createdAt;
    }

    public Instant getLastUpdated(){
        return lastUpdated;
    }

    public void setUsername(String username){
        this.username = username;
    }

    public void setEmail(String email){
        this.email = email;
    }

    public void setWebsite(String website){
        this.website = website;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public void setLastUpdated(Instant lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
