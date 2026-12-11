package org.example;

import org.example.models.Mascota;
import org.example.models.Visita;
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
import java.util.Optional;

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
            System.out.println("=== H6 guardarMascotaConVisitas ===");
            Mascota toby = new Mascota();
            toby.setNombre("Toby");
            toby.setEspecie("Perro");
            toby.setFechaNacimiento(LocalDate.of(2024, 2, 10));
            toby.setNombreDueno("Lucía Pérez");
            toby.setTelefonoDueno("699112233");
            toby.setUltimaVisita(LocalDate.of(2026, 12, 1));
            toby.addVisita(nuevaVisita(LocalDate.of(2026, 6, 15), "Primera vacuna", "40.00"));
            toby.addVisita(nuevaVisita(LocalDate.of(2026, 12, 1), "Desparasitación", "25.50"));
            Integer idToby = hibernate.guardarMascotaConVisitas(toby);
            System.out.println("Mascota guardada con id " + idToby + " y " + toby.getVisitas().size() + " visitas");

            System.out.println("-- Caso límite: mascota null --");
            try {
                hibernate.guardarMascotaConVisitas(null);
            } catch (IllegalArgumentException e) {
                System.out.println("Error esperado: " + e.getMessage());
            }

            System.out.println("=== H7 buscarFichaCompleta ===");
            Optional<Mascota> ficha = hibernate.buscarFichaCompleta(idToby);
            if (ficha.isPresent()) {
                Mascota m = ficha.get();
                System.out.println(m.getNombre() + " (" + m.getEspecie() + "), nacida el " + m.getFechaNacimiento()
                        + ", dueño: " + m.getNombreDueno() + " - " + m.getTelefonoDueno()
                        + ", última visita: " + m.getUltimaVisita());
                for (Visita v : m.getVisitas()) {
                    System.out.println("  " + v.getFecha() + " - " + v.getMotivo() + " - " + v.getImporte() + " €");
                }
            }

            System.out.println("-- Caso límite: mascota inexistente --");
            System.out.println("Ficha de la mascota 9999 encontrada: " + hibernate.buscarFichaCompleta(9999).isPresent());

            System.out.println("=== H8 moverVisita ===");
            // Se mueve la primera visita de Toby a Luna (id 1, igual que en H4)
            Integer idVisita = hibernate.buscarFichaCompleta(idToby).orElseThrow().getVisitas().get(0).getId();
            System.out.println("Visita " + idVisita + " movida a la mascota 1: " + hibernate.moverVisita(idVisita, 1));
            System.out.println("Visitas de Toby ahora: " + hibernate.buscarFichaCompleta(idToby).orElseThrow().getVisitas().size());
            for (Visita v : hibernate.buscarFichaCompleta(1).orElseThrow().getVisitas()) {
                System.out.println("  Luna: " + v.getId() + " - " + v.getFecha() + " - " + v.getMotivo() + " - " + v.getImporte() + " €");
            }

            System.out.println("-- Casos límite: visita o mascota inexistentes --");
            System.out.println("Visita 9999 movida: " + hibernate.moverVisita(9999, 1));
            System.out.println("Visita " + idVisita + " movida a la mascota 9999: " + hibernate.moverVisita(idVisita, 9999));

            System.out.println("=== H9 visitasCaras ===");
            BigDecimal minimo = new BigDecimal("40.00");
            System.out.println("Visitas de más de " + minimo + " €:");
            for (Visita v : hibernate.visitasCaras(minimo)) {
                System.out.println("  " + v.getFecha() + " - " + v.getMotivo() + " - " + v.getImporte() + " € - "
                        + v.getMascota().getNombre() + " (dueño: " + v.getMascota().getNombreDueno() + ")");
            }

            System.out.println("-- Caso límite: ninguna visita supera el importe --");
            System.out.println("Visitas de más de 1000 €: " + hibernate.visitasCaras(new BigDecimal("1000")).size());
        }
    }

    private static Visita nuevaVisita(LocalDate fecha, String motivo, String importe) {
        Visita visita = new Visita();
        visita.setFecha(fecha);
        visita.setMotivo(motivo);
        visita.setImporte(new BigDecimal(importe));
        return visita;
    }
}
