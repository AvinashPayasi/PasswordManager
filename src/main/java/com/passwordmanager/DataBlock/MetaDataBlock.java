package com.passwordmanager.DataBlock;

import tools.jackson.databind.ObjectMapper;

public class MetaDataBlock{
    String username;
    String email;
    String keyword;
    String website;

    private MetaDataBlock(){}

    public MetaDataBlock(String username, String email, String keyword, String website) {
        this.username = username;
        this.email = email;
        this.keyword = keyword;
        this.website = website;
    }

    public byte[] serialize(){
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.writeValueAsBytes(this);
    }

    public static MetaDataBlock deserialize(byte[] json) {
        ObjectMapper objectMapper = new ObjectMapper();
        return objectMapper.readValue(json, MetaDataBlock.class);
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getKeyword() {
        return keyword;
    }

    public String getWebsite() {
        return website;
    }

    private void setUsername(){

    }

    private void setEmail(){

    }

    private void setKeyword(){

    }

    private void setWebsite(){

    }
}
