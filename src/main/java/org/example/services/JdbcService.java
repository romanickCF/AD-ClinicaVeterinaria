package org.example.services;

import org.example.records.MascotaJson;
import org.example.records.VisitaJson;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    /**
     * H3. Importa a la base de datos las mascotas del JSON (con sus visitas),
     * insertando solo las que no existan (mismo nombre y mismo dueño).
     * Todo se hace en una única transacción: o se importa todo o nada.
     *
     * @param mascotas mascotas leídas del JSON (H1)
     * @return número de mascotas insertadas (0 si ya existían todas)
     * @throws IllegalArgumentException si la lista es null
     * @throws SQLException si falla la base de datos (se hace rollback)
     */
    public int importarMascotas(List<MascotaJson> mascotas) throws SQLException {
        if (mascotas == null) {
            throw new IllegalArgumentException("La lista de mascotas no puede ser null");
        }

        String sqlExiste = "SELECT COUNT(*) FROM mascota WHERE nombre = ? AND nombre_dueno = ?";
        String sqlMascota = "INSERT INTO mascota (nombre, especie, fecha_nacimiento, nombre_dueno, "
                + "telefono_dueno, ultima_visita) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlVisita = "INSERT INTO visita (fecha, motivo, importe, mascota_id) VALUES (?, ?, ?, ?)";

        try (Connection con = getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement psExiste = con.prepareStatement(sqlExiste);
                 PreparedStatement psMascota = con.prepareStatement(sqlMascota, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psVisita = con.prepareStatement(sqlVisita)) {

                int insertadas = 0;
                for (MascotaJson m : mascotas) {
                    psExiste.setString(1, m.nombre());
                    psExiste.setString(2, m.nombreDueno());
                    try (ResultSet rs = psExiste.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) {
                            continue;
                        }
                    }

                    psMascota.setString(1, m.nombre());
                    psMascota.setString(2, m.especie());
                    psMascota.setObject(3, m.fechaNacimiento());
                    psMascota.setString(4, m.nombreDueno());
                    psMascota.setString(5, m.telefonoDueno());
                    psMascota.setObject(6, m.ultimaVisita());
                    psMascota.executeUpdate();

                    int idMascota;
                    try (ResultSet claves = psMascota.getGeneratedKeys()) {
                        claves.next();
                        idMascota = claves.getInt(1);
                    }


                    for (VisitaJson v : m.visitas()) {
                        psVisita.setObject(1, v.fecha());
                        psVisita.setString(2, v.motivo());
                        psVisita.setBigDecimal(3, v.importe());
                        psVisita.setInt(4, idMascota);
                        psVisita.addBatch();
                    }
                    psVisita.executeBatch();

                    insertadas++;
                }

                con.commit();
                return insertadas;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * H4. Registra una visita para una mascota existente y actualiza su ultima_visita.
     * Las dos operaciones van en la misma transacción: se hacen las dos o ninguna.
     *
     * @param mascotaId id de la mascota
     * @param fecha     fecha de la visita
     * @param motivo    motivo de la visita (puede ser null)
     * @param importe   importe de la visita (mayor que 0)
     * @return true si se ha registrado; false si la mascota no existe (no se cambia nada)
     * @throws IllegalArgumentException si la fecha es null o el importe es null o no positivo
     * @throws SQLException si falla la base de datos (se hace rollback)
     */
    public boolean registrarVisita(int mascotaId, LocalDate fecha, String motivo, BigDecimal importe)
            throws SQLException {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        if (importe == null || importe.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que 0");
        }

        String sqlActualizar = "UPDATE mascota SET ultima_visita = ? WHERE id = ?";
        String sqlVisita = "INSERT INTO visita (fecha, motivo, importe, mascota_id) VALUES (?, ?, ?, ?)";

        try (Connection con = getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement psActualizar = con.prepareStatement(sqlActualizar);
                 PreparedStatement psVisita = con.prepareStatement(sqlVisita)) {

                psActualizar.setObject(1, fecha);
                psActualizar.setInt(2, mascotaId);
                if (psActualizar.executeUpdate() == 0) {
                    con.rollback();
                    return false;
                }

                psVisita.setObject(1, fecha);
                psVisita.setString(2, motivo);
                psVisita.setBigDecimal(3, importe);
                psVisita.setInt(4, mascotaId);
                psVisita.executeUpdate();

                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * H5. Calcula el importe total facturado por cada mascota, identificada por su id.
     * Las mascotas sin visitas aparecen con 0.
     *
     * @return mapa id de mascota → importe total, ordenado por id
     * @throws SQLException si falla la base de datos
     */
    public Map<Integer, BigDecimal> facturacionPorMascota() throws SQLException {
        String sql = "SELECT m.id, COALESCE(SUM(v.importe), 0) AS total "
                + "FROM mascota m LEFT JOIN visita v ON v.mascota_id = m.id "
                + "GROUP BY m.id ORDER BY m.id";

        Map<Integer, BigDecimal> facturacion = new LinkedHashMap<>();
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                facturacion.put(rs.getInt("id"), rs.getBigDecimal("total"));
            }
        }
        return facturacion;
    }
}
