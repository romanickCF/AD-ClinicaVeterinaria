package org.example;

import org.example.records.MascotaJson;
import org.example.services.FicherosService;
import org.example.services.HibernateService;
import org.example.services.JdbcService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class Main {

    private static final Path RUTA_JSON = Path.of("src/main/resources/mascotas.json");

    public static void main(String[] args) throws IOException, SQLException {
        FicherosService ficheros = new FicherosService();
        JdbcService jdbc = new JdbcService();

        System.out.println("=== H1 leerMascotas ===");
        List<MascotaJson> mascotas = ficheros.leerMascotas(RUTA_JSON);
        System.out.println("Mascotas leídas: " + mascotas.size());
        for (MascotaJson m : mascotas) {
            System.out.println(m.nombre() + " (" + m.especie() + "), dueño: " + m.nombreDueno()
                    + ", visitas: " + m.visitas().size());
        }

        System.out.println("-- Caso límite: fichero inexistente --");
        try {
            ficheros.leerMascotas(Path.of("no_existe.json"));
        } catch (IOException e) {
            System.out.println("Error esperado: " + e.getMessage());
        }

        System.out.println("=== H2 generarAgenda ===");
        Path agenda = ficheros.generarAgenda(mascotas, LocalDate.of(2026, 11, 20));
        System.out.println("Fichero generado: " + agenda);
        System.out.println(Files.readString(agenda));

        System.out.println("-- Caso límite: día sin visitas --");
        Path agendaVacia = ficheros.generarAgenda(mascotas, LocalDate.of(2026, 1, 1));
        System.out.println("Fichero generado: " + agendaVacia);
        System.out.println(Files.readString(agendaVacia));

        System.out.println("=== H3 importarMascotas ===");
        System.out.println("Primera importación, mascotas insertadas: " + jdbc.importarMascotas(mascotas));
        System.out.println("Segunda importación, mascotas insertadas: " + jdbc.importarMascotas(mascotas));

        System.out.println("=== H4 registrarVisita ===");
        // Partiendo de la BD vacía, H3 inserta las mascotas en el orden del JSON: Luna tiene el id 1
        boolean registrada = jdbc.registrarVisita(1, LocalDate.of(2026, 12, 11), "Revisión general",
                new BigDecimal("30.00"));
        System.out.println("Visita registrada para la mascota 1: " + registrada);

        System.out.println("-- Caso límite: mascota inexistente --");
        boolean noRegistrada = jdbc.registrarVisita(9999, LocalDate.of(2026, 12, 11), "Revisión",
                new BigDecimal("20.00"));
        System.out.println("Visita registrada para la mascota 9999: " + noRegistrada);

        System.out.println("=== H5 facturacionPorMascota ===");
        Map<Integer, BigDecimal> facturacion = jdbc.facturacionPorMascota();
        for (Map.Entry<Integer, BigDecimal> e : facturacion.entrySet()) {
            System.out.println("Mascota " + e.getKey() + ": " + e.getValue() + " €");
        }

        try (HibernateService hibernate = new HibernateService()) {
            System.out.println("=== Hibernate: SessionFactory creada (validate OK) ===");
        }
    }
}
