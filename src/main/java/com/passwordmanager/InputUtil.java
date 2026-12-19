package com.passwordmanager;

import com.passwordmanager.exceptions.*;
import com.passwordmanager.state.State;
import com.passwordmanager.state.States;


import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class InputUtil {

    private final Scanner scanner=new Scanner(System.in);
    private final Terminal terminal = new Terminal();

    public String readLine(){
        String input=scanner.nextLine().trim();
        if(input.startsWith(":")) {
            readCommand(input);
        }
        return input;
    }

    public void readSavedRecoveryKey(){
        while(true){
            System.out.print("> ");
            String input=scanner.nextLine().trim().toLowerCase();
            if(input.equals(":saved")){
                break;
            }
        }
        System.out.println("\033[?1049l");
    }

    public void waitForEnter(){
        scanner.nextLine();
        System.out.println("\033[?1049l");
    }

    public byte[] readPassword(){
        byte[] password = terminal.readPasswordBytes();
        if(password[0] == ':'){
            String command = new String(password, StandardCharsets.UTF_8).trim();
            if(command.contains(":skip")){
                throw new InvalidCommandException("Password can't be skipped");
            }
            readCommand(command);
        }
        return password;
    }

    private String readCommand(String command){
        switch (command) {
                case ":skip" -> {
                    return null;
                }
                case ":back" -> throw new BackCommandException();
                case ":logout" -> {
                    throw new LogOutCommandException();
                }
                case ":recover" -> {
                    throw new RecoverAccountException();
                }
                case ":exit" -> {
                    throw new ExitCommandException();
                }
                default -> {
                    throw new InvalidCommandException(command + " is not a valid command");
                }
            }
    }

    public String readRecoveryKey(){
        String input=scanner.nextLine().trim();
        if(input.startsWith(":")) {
            String command = input.trim();
            if(command.contains(":skip")){
                throw new InvalidCommandException("Recovery key can't be skipped");
            }
            readCommand(command);
        }
        return input;
    }

}
