package com.passwordmanager;

import com.passwordmanager.state.ExitState;
import com.passwordmanager.state.State;
import com.passwordmanager.exceptions.*;
import com.passwordmanager.state.StateFactory;
import java.io.IOException;
import java.nio.file.NotDirectoryException;
import java.sql.SQLException;

public class PasswordManagerApp {

    private State currentState;
    private State previousState;
    private final StateFactory stateFactory;
    private final Context context;

    public PasswordManagerApp(StateFactory stateFactory, Context context){
        this.stateFactory=stateFactory;
        this.context=context;
    }

    public void start() {
        System.out.println("----------------------< Password Manager >----------------------");
        Initializer initializer = new Initializer();
        try {
            if (initializer.initialize()) {
                currentState = stateFactory.getRegisterState();
                previousState = currentState;
            } else {
                currentState = stateFactory.getLogInState();
                previousState = currentState;
            }
        } catch (NotDirectoryException notDirectoryException) {
            String errMsg = String.format("""
                    Cannot start: a file is blocking the vault folder.
                    Location: %s
                    Rename or move that file, then run the program again.
                    """, System.getProperty("user.home") + "/.password_manager");
            System.out.println(errMsg);
            System.exit(0);
        }catch (IOException ioException) {
            ioException.printStackTrace();
        }catch (SQLException sqlException){
            sqlException.printStackTrace();
        }

        while (true) {
            try {
                if (currentState.getClass().equals(ExitState.class)) {
                    currentState.execute();
                    break;
                }
                switch (currentState.execute()) {
                    case REGISTER -> {
                        previousState = stateFactory.getRegisterState();
                        currentState = stateFactory.getRegisterState();
                    }
                    case FORGET -> {
                        previousState = stateFactory.getLogInState();
                        currentState = stateFactory.getForgetPassState();
                    }
                    case LOGIN -> {
                        previousState = stateFactory.getLogInState();
                        currentState = stateFactory.getLogInState();
                    }
                    case HOME -> {
                        previousState = stateFactory.getHomeState();
                        currentState = stateFactory.getHomeState();
                    }
                    case ADD_CREDENTIAL -> {
                        previousState = stateFactory.getHomeState();
                        currentState = stateFactory.getAddCredentialState();
                    }
                    case SEARCH_CREDENTIAL -> {
                        previousState = stateFactory.getHomeState();
                        currentState = stateFactory.getSearchCredentialState();
                    }
                    case SHOW_ALL_CREDENTIALS -> {
                        previousState = stateFactory.getHomeState();
                        currentState = stateFactory.getShowAllCredentialsState();
                    }
                    case EXIT -> {
                        throw new ExitCommandException();
                    }
                }
            } catch (PasswordMismatchException passwordMismatchException) {
                System.out.println(passwordMismatchException.getMessage());
            } catch (UserAlreadyExistsException userAlreadyExistsException) {
                currentState = previousState;
                System.out.println(userAlreadyExistsException.getMessage());
            } catch (InvalidEmailException invalidEmailException) {
                System.out.println(invalidEmailException.getMessage());
            } catch (UserAccountLockedException userAccountLockedException) {
                System.out.println(userAccountLockedException.getMessage());
                currentState = stateFactory.getExitState();
            } catch (InvalidCredentialsException invalidCredentialsException) {
                System.out.println(invalidCredentialsException.getMessage());
            } catch (NumberFormatException numberFormatException) {
                System.out.println("Enter correct value");
            } catch (SessionExpiredException credentialsExpiredException) {
                context.logOut();
                previousState = stateFactory.getLogInState();
                currentState = stateFactory.getLogInState();
                System.out.println(credentialsExpiredException.getMessage());
            } catch (BackCommandException backCommandException) {
                currentState = previousState;
            }catch (LogOutCommandException logOutCommandException){
                context.logOut();
                previousState=stateFactory.getLogInState();
                currentState=stateFactory.getLogInState();
            }catch(ExitCommandException exitCommandException){
                context.logOut();
                currentState=new ExitState();
            }catch(IllegalStateException illegalStateException){
                System.out.println(illegalStateException.getMessage());
                currentState=new ExitState();
            }catch (InternalServerError internalServerError) {
                currentState = previousState;
                System.out.println(internalServerError.getMessage());
            } catch (DatabaseConfigurationException databaseConfigurationException){
                currentState=new ExitState();
                System.out.println(databaseConfigurationException.getMessage());
            } catch (DuplicateCredentialException duplicateCredentialException){
                previousState = stateFactory.getHomeState();
                currentState = stateFactory.getHomeState();
                System.out.println(duplicateCredentialException.getMessage());
            } catch (CredentialNotFoundException credentialNotFoundException){
                previousState=stateFactory.getHomeState();
                currentState=stateFactory.getHomeState();
                System.out.println(credentialNotFoundException.getMessage());
            } catch (InvalidRecoveryKeyException invalidRecoveryKeyException){
                previousState=stateFactory.getLogInState();
                currentState=stateFactory.getLogInState();
                context.deleteForgetPasswordSession();
                System.out.println(invalidRecoveryKeyException.getMessage());
            }  catch (RecoverAccountException recoverAccountException){
                if(currentState.equals(stateFactory.getLogInState())){
                    currentState = stateFactory.getForgetPassState();
                    previousState = stateFactory.getLogInState();
                }else{
                    System.out.println(":recover command is not valid here");
                }
            } catch (InvalidCommandException invalidCommandException) {
                System.out.println(invalidCommandException.getMessage());
            }
        }
    }
}
