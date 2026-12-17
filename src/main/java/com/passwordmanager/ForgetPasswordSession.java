package com.passwordmanager;

import java.util.Arrays;

public class ForgetPasswordSession {
    private byte[] dataKey;

    public byte[] getDataKey(){
        return dataKey;
    }

    public void setDataKey(byte[] dataKey) {
        this.dataKey = dataKey;
    }

    public void destroy(){
        if(dataKey!=null) {
            Arrays.fill(dataKey, (byte) 0);
            dataKey = null;
        }
    }
}
