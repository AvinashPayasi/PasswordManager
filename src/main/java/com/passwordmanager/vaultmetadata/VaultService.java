package com.passwordmanager.vaultmetadata;

import com.passwordmanager.*;
import com.passwordmanager.cryptography.CryptoService;
import com.passwordmanager.exceptions.*;
import com.passwordmanager.exceptions.translator.SQLExceptionTranslator;
import java.security.MessageDigest;
import java.sql.*;
import java.time.Instant;
import java.util.Arrays;

public class VaultService {
    private final VaultRepo vaultRepo;
    private final CryptoService cryptoService;
    private final Context context;
    private final SQLExceptionTranslator handler;
    private final BruteForceAttackProtector bruteForceAttackProtector= new BruteForceAttackProtector();

    public VaultService(VaultRepo vaultRepo, CryptoService cryptoService, Context context, SQLExceptionTranslator handler){
        this.vaultRepo = vaultRepo;
        this.cryptoService= cryptoService;
        this.context=context;
        this.handler=handler;
    }

    public String registerUser(byte[] masterPassword){
        try(Connection connection = DatabaseConfig.getConnection()){
            byte[] recoveryKey=cryptoService.genDataKey();
            byte[] dataKey=cryptoService.genDataKey();
            RegistrationDetails registrationDetails = cryptoService.createVaultMetaData(masterPassword, dataKey ,recoveryKey);
            Arrays.fill(masterPassword, (byte)0);
            saveVaultMetaData(connection, registrationDetails);
            return formatRecoveryKey(recoveryKey);
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }

    public void saveVaultMetaData(Connection connection, RegistrationDetails registrationDetails) throws SQLException{
        vaultRepo.saveUser(connection, registrationDetails);
        connection.commit();
    }

    public void logInUser(byte[] masterPassword){
        try (Connection connection = DatabaseConfig.getConnection()) {
            LogInVerificationDetails logInVerificationDetails = vaultRepo.fetchLogInVerificationDetails(connection);
            if (logInVerificationDetails == null) {
                throw new InternalServerError("Something went wrong");
            }
            boolean isUserVerified = verifyLogInCredentials(connection, logInVerificationDetails, masterPassword);
            connection.commit();
            if (!isUserVerified) {
                throw new InvalidCredentialsException("Invalid master password, try again");
            }
            loadDataKey(masterPassword, connection);
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }

    private boolean verifyLogInCredentials(Connection connection, LogInVerificationDetails logInVerificationDetails, byte[] password) throws SQLException {
        Instant lockedUntil = logInVerificationDetails.getLockedUntil();
        if (lockedUntil != null && lockedUntil.isAfter(Instant.now())) {
            throw new UserAccountLockedException("Account is locked. Try again later");
        } else {
            boolean isVerified = verifyPassword(logInVerificationDetails.getVerificationSecretKey(), logInVerificationDetails.getVerificationSalt(), password);
            logInVerificationDetails.overwriteSensitiveInfo();
            if (!isVerified) {
                logInVerificationDetails = bruteForceAttackProtector.manageFailedLogInAttempt(logInVerificationDetails);
                vaultRepo.updateLoginAttempts(connection, logInVerificationDetails);
                return false;
            }else{
                logInVerificationDetails.setFailedLogInAttempts(0);
                logInVerificationDetails.setLockedUntil(null);
                vaultRepo.updateLoginAttempts(connection, logInVerificationDetails);
                return true;
            }
        }
    }

    private boolean verifyPassword(byte[] verificationSecretKey, byte[] verificationSalt, byte[] password){
        byte[] tempSecretKey=cryptoService.deriveSecretKey(password, verificationSalt);
        if(MessageDigest.isEqual(verificationSecretKey, tempSecretKey)){
            return true;
        }
        return false;
    }

    private void loadDataKey(byte[] password, Connection connection) throws SQLException{
        CurrentUserDetails currentUserDetails=vaultRepo.fetchDataKey(connection);
        byte[] dataKey= cryptoService.getDataKey(password, currentUserDetails);
        context.setCurrentUser(new Session(dataKey));
    }

    public String formatRecoveryKey(byte[] recoveryKey){
        String formattedRecoveryKey= RecoveryKeyFormatter.formatRecoveryKey(recoveryKey);
        Arrays.fill(recoveryKey, (byte)0);
        return formattedRecoveryKey;
    }

    public void recoverDataKey(String displayKey) {
        byte[] recoveryKey=RecoveryKeyFormatter.parseRecoveryKey(displayKey);
        try(Connection connection = DatabaseConfig.getConnection()) {
            CipherDataBlock recoveryData=vaultRepo.fetchDataBlock(connection);
            verifyRecoveryKey(recoveryKey, recoveryData);
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }

    private void verifyRecoveryKey(byte[] recoveryKey, CipherDataBlock recoveryData){
        byte[] dataKey=cryptoService.decryptData(recoveryKey, recoveryData);
        context.getForgetPasswordSession().setDataKey(dataKey);
    }

    public String setupNewPassword(byte[] password) {
        byte[] recoveryKey=cryptoService.genDataKey();
        RegistrationDetails registrationDetails=cryptoService.createVaultMetaData(password, context.getForgetPasswordSession().getDataKey(), recoveryKey);
        try(Connection connection=DatabaseConfig.getConnection()){
            vaultRepo.updateUser(connection, registrationDetails);
            connection.commit();
            context.getForgetPasswordSession().destroy();
            return formatRecoveryKey(recoveryKey);
        }catch (SQLException sqlException){
            throw handler.translate(sqlException);
        }
    }
}