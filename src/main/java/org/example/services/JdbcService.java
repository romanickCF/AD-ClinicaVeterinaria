package org.example.services;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Servicio JDBC: trabaja con la base de datos veterinaria mediante SQL directo.
 * Gestiona su propia conexión con DriverManager (no comparte transacción con Hibernate).
 */
public class JdbcService {

    private static final String URL = "jdbc:mysql://localhost:3310/veterinaria";
    private static final String USUARIO = "root";
    private static final String PASSWORD = "pwd";

    /**
     * Abre una conexión nueva con la base de datos.
     * Quien la usa debe cerrarla (try-with-resources).
     *
     * @return conexión abierta
     * @throws SQLException si no se puede conectar
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, PASSWORD);
    }
}
