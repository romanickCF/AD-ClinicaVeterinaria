package org.example.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.records.MascotaJson;

import java.io.IOException;
import java.nio.file.Path;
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
}
