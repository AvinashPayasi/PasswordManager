package com.passwordmanager.state;

import com.passwordmanager.Context;
import com.passwordmanager.vaultmetadata.VaultService;

public class LogInState implements State{

    private final Context context;
    private final VaultService vaultService;

    public LogInState(Context context, VaultService vaultService){
        this.context=context;
        this.vaultService=vaultService;
    }

    public States execute(){
        return interactiveMenu();
    }

    public States interactiveMenu(){
        System.out.println("----< Log In >----------------------");
        System.out.println("Enter master password: ");
        System.out.print("> ");
        byte[] inputValue = context.getInputUtil().readPassword();
        vaultService.logInUser(inputValue);
        return States.HOME;
    }


}
