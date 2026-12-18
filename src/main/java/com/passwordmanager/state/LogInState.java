package com.passwordmanager.state;

import com.passwordmanager.Context;
import com.passwordmanager.vaultmetadata.VaultService;
import java.nio.charset.StandardCharsets;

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
        byte[] inputValue = context.getTerminal().readPasswordBytes();
        if(inputValue[0] == ':'){
            switch (new String(inputValue, StandardCharsets.UTF_8)){
                case ":recover":
                    return States.FORGET;
                case ":exit":
                    return States.EXIT;
                default:
                    System.out.println("Invalid command");
                    return States.LOGIN;
            }
        }else {
            vaultService.logInUser(inputValue);
        }
        return States.HOME;
    }


}
