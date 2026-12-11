# Clínica Veterinaria — Acceso a Datos

Aplicación Java (Maven) para gestionar las mascotas que atiende una clínica veterinaria y sus visitas.
Los datos de partida llegan en un fichero JSON: la aplicación los carga, genera la agenda de un día,
los guarda en una base de datos MySQL con JDBC y permite consultarlos y corregirlos con Hibernate.

Proyecto del examen práctico de Acceso a Datos (2º DAM, CESUR).

**Autor:** Romanick Raga Rodríguez

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 27 + Maven | Lenguaje y gestión del proyecto |
| Jackson (`jackson-databind` + `jackson-datatype-jsr310`) | Lectura de `mascotas.json` (fechas `LocalDate`) |
| JDBC (`mysql-connector-j`) | Importación, registro de visitas y facturación con SQL directo |
| Hibernate ORM 7 | Persistencia de entidades y consultas HQL |
| Lombok | Getters, setters, `toString`, `equals` y `hashCode` de las entidades |
| MySQL (Docker) | Base de datos `veterinaria` |

## Estructura

```
src/main/java/org/example/
├── Main.java                  ← prueba todas las historias en orden (H1 → H9)
├── models/                    ← entidades de Hibernate
│   ├── Mascota.java           ← lado 1 (@OneToMany)
│   └── Visita.java            ← lado N (@ManyToOne, tiene la FK mascota_id)
├── records/                   ← DTO inmutables con el formato del JSON
│   ├── MascotaJson.java
│   └── VisitaJson.java
└── services/
    ├── FicherosService.java   ← H1, H2
    ├── JdbcService.java       ← H3, H4, H5
    ├── HibernateService.java  ← H6, H7, H8, H9
    └── Transaccion.java       ← patrón de transacción de Hibernate (commit / rollback)
src/main/resources/
├── hibernate.cfg.xml          ← configuración de Hibernate
├── mascotas.json              ← datos de partida (Anexo B)
└── veterinaria.sql            ← esquema de la base de datos (Anexo A)
```

Cada servicio es independiente y gestiona su propia conexión: `JdbcService` con `DriverManager`
y `HibernateService` con su propia `SessionFactory`. Ambos apuntan a la misma base de datos
y no comparten transacción.

## Modelo de datos

```
mascota (1) ───────< (N) visita
  id, nombre, especie,          id, fecha, motivo,
  fecha_nacimiento,             importe DECIMAL(8,2),
  nombre_dueno, telefono_dueno, mascota_id (FK)
  ultima_visita
```

La relación `Mascota` ↔ `Visita` está mapeada en Hibernate como **bidireccional 1:N**:

- `Visita` es la dueña de la relación (`@ManyToOne` + `@JoinColumn(name = "mascota_id")`).
- `Mascota` tiene `@OneToMany(mappedBy = "mascota", fetch = LAZY, cascade = ALL)` y el helper
  `addVisita()`, que mantiene los dos lados.
- No se usa `orphanRemoval`, porque H8 mueve visitas entre mascotas y Hibernate las borraría.

## Historias de usuario

| Historia | Servicio | Método | Qué hace |
|---|---|---|---|
| H1 | Ficheros | `leerMascotas(Path)` | Carga `mascotas.json` en memoria como lista de records |
| H2 | Ficheros | `generarAgenda(List, LocalDate)` | Genera `agenda_yyyy-MM-dd.txt` con las visitas del día, ordenadas por nombre de mascota |
| H3 | JDBC | `importarMascotas(List)` | Inserta las mascotas (y sus visitas) que no existen (mismo nombre y dueño) en una única transacción |
| H4 | JDBC | `registrarVisita(int, LocalDate, String, BigDecimal)` | Inserta una visita y actualiza `ultima_visita`: las dos operaciones o ninguna |
| H5 | JDBC | `facturacionPorMascota()` | Importe total facturado por cada mascota (id → total), incluidas las que no tienen visitas |
| H6 | Hibernate | `guardarMascotaConVisitas(Mascota)` | Guarda una mascota nueva con sus visitas en un solo `persist` (cascade) |
| H7 | Hibernate | `buscarFichaCompleta(Integer)` | Ficha de una mascota con todas sus visitas (`left join fetch`); `Optional.empty()` si no existe |
| H8 | Hibernate | `moverVisita(Integer, Integer)` | Pasa una visita a otra mascota conservando fecha, motivo e importe |
| H9 | Hibernate | `visitasCaras(BigDecimal)` | Visitas con importe mayor que el indicado, de mayor a menor, con mascota y dueño |

## Puesta en marcha

### 1. Base de datos

El proyecto usa MySQL en Docker en el **puerto 3310** con la base de datos `veterinaria`.
Antes de ejecutar, la base de datos tiene que estar **vacía**: ejecuta el esquema del Anexo A.

```sql
DROP DATABASE IF EXISTS veterinaria;
SOURCE src/main/resources/veterinaria.sql;
```

(O abre `veterinaria.sql` en tu cliente de MySQL y ejecútalo.)

### 2. Configuración

Los datos de conexión están en dos sitios y deben coincidir:

- `src/main/resources/hibernate.cfg.xml` → `hibernate.connection.url`, `username`, `password`
- `src/main/java/org/example/services/JdbcService.java` → constantes `URL`, `USUARIO`, `PASSWORD`

```
jdbc:mysql://localhost:3310/veterinaria   (usuario: root)
```

Hibernate usa `hbm2ddl.auto = validate`: no crea ni modifica tablas, solo comprueba que las
entidades coinciden con el esquema. Si no coinciden, la aplicación no arranca.

### 3. Ejecución

Desde IntelliJ, ejecuta `org.example.Main` con la raíz del proyecto como directorio de trabajo
(las rutas a `mascotas.json` y a las agendas son relativas).

`Main` prueba las historias en orden partiendo de la base de datos vacía, con un encabezado
`=== Hx nombre ===` por cada una, e incluye los casos límite (fichero inexistente, día sin visitas,
ids inexistentes, ningún resultado…). Para repetir la prueba, vuelve a vaciar la base de datos.

## Ficheros generados

Al ejecutar `Main` se generan en la raíz del proyecto:

- `agenda_2026-11-20.txt` — agenda de un día con visitas
- `agenda_2026-01-01.txt` — agenda de un día sin visitas

Ejemplo:

```
AGENDA DEL 2026-11-20
====================
Kiwi - Corte de uñas y revisión

Total de visitas: 1
```

## Uso de IA

El profesor permite usar IA siempre que se haga un buen uso y el alumno entienda y sepa defender
lo que entrega. En este proyecto se ha usado así:

- **Claude (Anthropic)** como asistente de programación, con acceso a la carpeta del proyecto
  para leer y editar el código.
- **`AGENTS.md`**: fichero de instrucciones propio que fija cómo debe trabajar la IA conmigo:
  - primero analizar el enunciado (tabla de mapeo SQL → Java, relación, firma de cada historia y dudas)
    y no escribir código hasta que yo apruebe el plan;
  - implementar **una historia cada vez**, explicando el porqué de cada decisión (transacciones,
    `cascade`, `join fetch`, casos límite…), para que pueda defenderlo;
  - seguir el estilo visto en clase (patrón de transacción, `SessionFactory` en el servicio,
    `hbm2ddl.auto = validate`) y no modificar el esquema de la base de datos;
  - si el enunciado contradice el `AGENTS.md`, manda el enunciado.

**Flujo de trabajo:** Claude propuso el plan y yo resolví las dudas del enunciado. Después, por cada
historia, Claude editó el código del servicio y la prueba en `Main`, y explicó las decisiones tomadas.
Yo revisé y ejecuté cada historia, comprobé los resultados en la base de datos e hice el commit
correspondiente, de modo que el historial refleja el desarrollo historia a historia.
