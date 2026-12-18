package com.passwordmanager.state;

import com.passwordmanager.Context;
import com.passwordmanager.exceptions.ExitCommandException;
import com.passwordmanager.exceptions.InvalidCredentialsException;
import com.passwordmanager.usercredentials.ConsoleFormatter;
import com.passwordmanager.vaultmetadata.VaultService;
import java.util.Arrays;

public class RegisterState implements State{

    private final Context context;
    private final VaultService vaultService;

    public RegisterState(Context context, VaultService vaultService){
        this.context=context;
        this.vaultService=vaultService;
    }

    @Override
    public States execute(){
        return interactiveMenu();
    }

    private States interactiveMenu(){
        System.out.println("----< Register >--------------------");
        System.out.print("Enter Master Password: ");
        byte[] password1 =context.getTerminal().readPasswordBytes();
        if(Arrays.equals(password1,":exit".getBytes())){
                throw new ExitCommandException();
        }
        System.out.print("Confirm Master Password: ");
        byte[] password2 =context.getTerminal().readPasswordBytes();
        if(Arrays.equals(password2,":exit".getBytes())){
                throw new ExitCommandException();
        }
        checkPassword(password1, password2);
        Arrays.fill(password2, (byte)0);
        String displayKey=vaultService.registerUser(password1);
        System.out.println("User registered successfully");
        ConsoleFormatter.formatDisplayKey(displayKey);
        context.getInputUtil().readSavedRecoveryKey();
        return States.LOGIN;
    }

    private void checkPassword(byte[] password1, byte[] password2){
        if(!Arrays.equals(password1, password2)){
            throw new InvalidCredentialsException("Password didn't match. Try again");
        }
        if (password1[0] == ':'){
            throw new InvalidCredentialsException("Master password shouldn't be start with ':'");
        }
    }
}
