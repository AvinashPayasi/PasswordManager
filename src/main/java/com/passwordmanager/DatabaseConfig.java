package com.passwordmanager;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConfig {

    private DatabaseConfig(){}

    public static Connection getConnection() throws SQLException {

        String url= "jdbc:sqlite:"+System.getProperty("user.home")+"/.password_manager/password_manager.db";

        Connection connection= DriverManager.getConnection(url);
        connection.setAutoCommit(false);
        return connection;
    }

}
