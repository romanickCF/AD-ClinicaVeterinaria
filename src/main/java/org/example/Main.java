package org.example;

import org.example.records.MascotaJson;
import org.example.services.FicherosService;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class Main {

    private static final Path RUTA_JSON = Path.of("src/main/resources/mascotas.json");

    public static void main(String[] args) throws IOException {
        FicherosService ficheros = new FicherosService();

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
    }
}
