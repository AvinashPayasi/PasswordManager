package com.passwordmanager;

import java.io.IOException;
import java.nio.file.NotDirectoryException;
import java.sql.SQLException;

import com.passwordmanager.cryptography.CryptoService;
import com.passwordmanager.cryptography.CryptoUtil;
import com.passwordmanager.exceptions.translator.SQLExceptionTranslator;
import com.passwordmanager.state.StateFactory;
import com.passwordmanager.usercredentials.UserCredentialsRepo;
import com.passwordmanager.usercredentials.UserCredentialsService;
import com.passwordmanager.vaultmetadata.VaultRepo;
import com.passwordmanager.vaultmetadata.VaultService;

public class Main {
    public static void main(String[] args) throws SQLException {

        Context context = new Context();
        VaultRepo vaultRepo = new VaultRepo();
        UserCredentialsRepo userCredentialsRepo = new UserCredentialsRepo();
        CryptoService cryptoService = new CryptoService(new CryptoUtil());
        SQLExceptionTranslator handler = new SQLExceptionTranslator();
        VaultService vaultService = new VaultService(vaultRepo, cryptoService, context, handler);
        UserCredentialsService userCredentialsService = new UserCredentialsService(userCredentialsRepo, cryptoService,
                context, handler);
        CredentialExplorer credentialExplorer = new CredentialExplorer(userCredentialsService, context);
        StateFactory stateFactory = new StateFactory(context, vaultService, userCredentialsService, credentialExplorer);
        PasswordManagerApp app = new PasswordManagerApp(stateFactory, context);

        if (Terminal.isTerminal()) {
            Initializer initializer=new Initializer();
            try {
                if (initializer.initialize()) {
                    System.out.println("WELCOME SIR");
                }
            } catch (NotDirectoryException e) {
                String errMsg=String.format("""
                    Cannot start: a file is blocking the vault folder.
                    Location: %s
                    Rename or move that file, then run the program again.
                    """,System.getProperty("user.home")+"/.password_manager");
                System.out.println(errMsg);
                System.exit(0);
            } catch (IOException e) {
                e.printStackTrace();
            }
            app.start(stateFactory.getWelcomeState());
        } else {
            System.out.println(Style.BOLD_RED + "Switch to terminal for better Security" + Style.RESET);
        }
    }
}
