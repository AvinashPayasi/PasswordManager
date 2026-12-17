package com.passwordmanager.dto;

import com.passwordmanager.DataBlock.ActivityDataBlock;
import com.passwordmanager.DataBlock.MetaDataBlock;
import java.time.Instant;

public class CredentialResponse {

    private final String username;
    private final String email;
    private final String website;
    private final String keyword;
    private final Instant createdAt;
    private final Instant lastUpdated;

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


}
