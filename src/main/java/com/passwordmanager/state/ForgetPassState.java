package com.passwordmanager.state;

import com.passwordmanager.Context;
import com.passwordmanager.ForgetPasswordSession;
import com.passwordmanager.exceptions.ExitCommandException;
import com.passwordmanager.exceptions.InvalidCredentialsException;
import com.passwordmanager.usercredentials.ConsoleFormatter;
import com.passwordmanager.vaultmetadata.VaultService;
import java.util.Arrays;

public class ForgetPassState implements State{

    private final Context context;
    private final VaultService vaultService;

    public ForgetPassState(Context context, VaultService vaultService){
        this.context=context;
        this.vaultService=vaultService;
    }

    @Override
    public States execute() {
        System.out.println("----< Forget Password >-------------");
        context.setForgetPasswordSession(new ForgetPasswordSession());
        String displayKey = getDisplayKey();
        vaultService.recoverDataKey(displayKey);
        byte[] password = getNewPassword();
        String recoveryKey = vaultService.setupNewPassword(password);
        Arrays.fill(password,(byte)0);
        ConsoleFormatter.formatDisplayKey(recoveryKey);
        context.getInputUtil().readSavedRecoveryKey();
        context.deleteForgetPasswordSession();
        System.out.println("Password updated successfully");
        return States.LOGIN;
    }

    /*private void verifyEmail() {
        System.out.print("Email: ");
        String email = context.getInputUtil().readLine();
        vaultService.verifyEmail(email);

    }*/

    private String getDisplayKey(){
        System.out.print("Recovery Key: ");
        String displayKey= context.getInputUtil().readLine();
        return displayKey;
    }

    private byte[] getNewPassword() {
        while(true) {
            System.out.print("New Password: ");
            byte[] newPass = context.getTerminal().readPasswordBytes();
            if(Arrays.equals(newPass,":exit".getBytes())){
                throw new ExitCommandException();
            }
            System.out.print("Confirm Password: ");
            byte[] confirmPass = context.getTerminal().readPasswordBytes();
            checkPassword(newPass, confirmPass);
            Arrays.fill(confirmPass, (byte)0);
            return newPass;
        }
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
