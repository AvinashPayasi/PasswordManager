package com.passwordmanager.DataBlock;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

public class ActivityDataBlock {
    private Instant createdAt;
    private Instant lastUpdated;

    private ActivityDataBlock(){}

    public ActivityDataBlock(Instant createdAt, Instant lastUpdated){
        this.createdAt=createdAt;
        this.lastUpdated=lastUpdated;
    }

    public byte[] serialize() {
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.writeValueAsBytes(this);
    }

    public static ActivityDataBlock deserialize(byte[] json) {
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.readValue(json, ActivityDataBlock.class);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastUpdated() {
        return lastUpdated;
    }


}
