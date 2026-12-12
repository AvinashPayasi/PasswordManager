package com.passwordmanager;

public class CipherDataBlock {
    private final byte[] cipherText;
    private final byte[] iv;

    public CipherDataBlock(byte[] cipherText, byte[] iv){
        this.cipherText = cipherText;
        this.iv = iv;
    }

    public byte[] getCipherText(){
        return cipherText;
    }

    public byte[] getIV() {
        return iv;
    }
}

