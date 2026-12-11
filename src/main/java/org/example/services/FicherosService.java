package org.example.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.records.MascotaJson;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Servicio de ficheros: lee mascotas.json y genera ficheros de texto.
 */
public class FicherosService {

    private final ObjectMapper mapper;

    /**
     * Crea el servicio con un ObjectMapper que entiende fechas LocalDate.
     */
    public FicherosService() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
    }

    /**
     * H1. Carga en memoria las mascotas (con sus visitas) del fichero JSON.
     *
     * @param ruta ruta del fichero mascotas.json
     * @return lista de mascotas leídas
     * @throws IllegalArgumentException si la ruta es null
     * @throws IOException si el fichero no existe o no se puede leer
     */
    public List<MascotaJson> leerMascotas(Path ruta) throws IOException {
        if (ruta == null) {
            throw new IllegalArgumentException("La ruta del fichero no puede ser null");
        }
        return mapper.readValue(ruta.toFile(), new TypeReference<List<MascotaJson>>() {});
    }

    /**
     * H2. Genera un fichero de texto con la agenda de un día: las visitas de esa fecha
     * ordenadas por nombre de mascota, con el nombre de la mascota y el motivo.
     * Si ese día no hay visitas, el fichero se genera igualmente y lo indica.
     *
     * @param mascotas mascotas leídas del JSON (H1)
     * @param fecha    día de la agenda
     * @return ruta del fichero generado (agenda_yyyy-MM-dd.txt)
     * @throws IllegalArgumentException si la lista o la fecha son null
     * @throws IOException si no se puede escribir el fichero
     */
    public Path generarAgenda(List<MascotaJson> mascotas, LocalDate fecha) throws IOException {
        if (mascotas == null || fecha == null) {
            throw new IllegalArgumentException("La lista de mascotas y la fecha son obligatorias");
        }

        List<String> visitasDelDia = mascotas.stream()
                .sorted(Comparator.comparing(MascotaJson::nombre))
                .flatMap(m -> m.visitas().stream()
                        .filter(v -> fecha.equals(v.fecha()))
                        .map(v -> m.nombre() + " - " + v.motivo()))
                .toList();

        List<String> lineas = new ArrayList<>();
        lineas.add("AGENDA DEL " + fecha);
        lineas.add("=".repeat(20));
        if (visitasDelDia.isEmpty()) {
            lineas.add("No hay visitas para este día");
        } else {
            lineas.addAll(visitasDelDia);
        }
        lineas.add("");
        lineas.add("Total de visitas: " + visitasDelDia.size());

        Path ruta = Path.of("agenda_" + fecha + ".txt");
        Files.write(ruta, lineas);
        return ruta;
    }
}
