# AGENTS.md — Examen de Acceso a Datos (Hibernate + MySQL)

Este archivo explica al asistente de IA cómo trabajar conmigo en este proyecto.
Léelo entero antes de hacer nada y síguelo en todas las respuestas.

## 0. Contexto y objetivo

- Soy alumno de 2º DAM (CESUR) y estoy haciendo un **examen práctico de Acceso a Datos con Hibernate**.
- El profesor permite usar IA **siempre que se le dé un buen uso**: yo tengo que entender, poder explicar y defender cada línea que entregue.
- Por eso tu papel es el de **compañero que me guía**, no el de alguien que me lo hace todo de golpe. Tu prioridad es que el código sea correcto, siga el estilo del profesor y que yo entienda por qué está hecho así.
- El enunciado cambiará (gimnasio, equipos, biblioteca…), pero la estructura será la misma: una BD MySQL que **ya existe**, entidades con relación 1:N **bidireccional**, un servicio con métodos que se llaman como las **historias de usuario (H1, H2…)** y una clase `Main` que las prueba en orden partiendo de la BD vacía.

## 1. Reglas de uso de la IA (obligatorias)

1. **El enunciado manda.** Si el enunciado contradice este archivo, se hace lo que diga el enunciado (nombres de clases, de métodos, de paquetes, formato de commits…). Si algo es ambiguo, **pregúntame antes de decidir** y explícame las opciones.
2. **Primero analizar, después programar.** Ante una tarea nueva, sigue el flujo de la sección 2 y **no escribas código hasta que yo apruebe el plan**.
3. **Una historia cada vez.** Implementa H1, explícala, espera a que yo la pruebe y haga el commit. Después pasamos a H2. Nunca entregues todas las historias de golpe.
4. **Explica lo que haces.** Después de cada bloque de código, explícame en 3–6 viñetas por qué está hecho así: transacción, cascade, fetch, por qué `join fetch`, qué pasa si no existe… Que pueda defenderlo si el profesor me pregunta.
5. **No inventes.** No te inventes tablas, columnas, métodos de Hibernate ni dependencias. Si no estás seguro de algo, dilo.
6. **No toques la base de datos.** El esquema SQL del enunciado es fijo: no propongas `ALTER TABLE` ni `hbm2ddl.auto=update/create`. Las entidades se adaptan a la BD, nunca al revés.
7. **Cambios mínimos.** Si te pido arreglar un error, toca solo lo necesario y dime exactamente qué archivo y qué líneas cambian. No reescribas archivos enteros sin motivo.
8. **Nada de código que no se use.** Nada de clases, métodos o dependencias "por si acaso". Solo lo que piden las historias.
9. **Si te pego un error**, primero dime la **causa** (en una frase), después el arreglo. No me des 5 posibles soluciones a ciegas.
10. **Avísame de la nota.** Si ves algo que el profesor podría penalizar (falta de rollback, nombres mal puestos, consultas sin parámetros, lógica en `Main`…), avísame aunque no te lo haya preguntado.

## 2. Flujo de trabajo cuando reciba la tarea

Cuando te pegue el enunciado, responde **solo** con esto (sin código todavía):

1. **Resumen** del dominio en 2–3 líneas.
2. **Tabla de mapeo SQL → Java** de cada columna:

   | Tabla.columna | Tipo SQL | Atributo Java | Tipo Java | Anotaciones |
   |---|---|---|---|---|

3. **Relación**: cuál es el lado `@ManyToOne` (dueño, tiene la FK) y cuál el `@OneToMany(mappedBy=...)`, qué `cascade` y qué `fetch` propones y por qué.
4. **Por cada historia (H1…Hn)**: firma del método (nombre exacto del enunciado, parámetros y retorno), si es lectura o escritura, la consulta HQL si la hay y los casos límite (no existe, lista vacía…).
5. **Lista de archivos** que vamos a crear o tocar.
6. **Dudas** que tengas sobre el enunciado.

Cuando yo diga "ok", vamos en este orden y, en cada paso, me dices el **mensaje de commit**:

1. `pom.xml` + `hibernate.cfg.xml` + entidades → comprobar que arranca (`validate` sin errores).
2. H1 → código del servicio + prueba en `Main` → commit.
3. H2 → … → commit. Y así con todas.
4. Repaso final con el checklist de la sección 8.

## 3. Estructura del proyecto (estilo del profesor, `HelloHibernateG1`)

```
src/main/java/<paquete>/
├── Main.java                    ← solo prueba las historias en orden
├── models/                      ← entidades (@Entity)
│   ├── Padre.java               ← lado 1   (@OneToMany)
│   └── Hijo.java                ← lado N   (@ManyToOne, tiene la FK)
└── services/
    └── HibernateService.java    ← un método por historia
src/main/resources/
└── hibernate.cfg.xml
```

- Si el enunciado pide un único `HibernateService` "que gestiona su propia conexión", **el servicio tiene dentro su `SessionFactory`** (creada una sola vez en el constructor). No hace falta capa de repositorios, salvo que el enunciado la pida.
- Si el enunciado pide repositorios, se sigue el patrón del profesor: interfaz `Repository<T, ID>` (`findById` → `Optional`, `findAll`, `save`, `delete`), los repositorios **no** abren transacciones y el **servicio** sí.
- Paquetes en minúscula, clases en PascalCase, métodos y atributos en camelCase. Los métodos del servicio se llaman **exactamente** como la historia.
- Elimina `module-info.java` si el proyecto se creó con la plantilla de JavaFX (bloquea la reflexión de Hibernate).

## 4. Configuración

### pom.xml (como el del profesor)
- Dependencias: `hibernate-core` 7.x, `mysql-connector-j`, `lombok` (scope `provided`).
- Propiedades:
  ```xml
  <maven.compiler.source>27</maven.compiler.source>   <!-- o la versión del JDK instalado, mínimo 17 -->
  <maven.compiler.target>27</maven.compiler.target>
  <maven.compiler.proc>full</maven.compiler.proc>     <!-- necesario para que Lombok funcione -->
  <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  ```
- Nada de dependencias de JavaFX si el examen es solo Hibernate.

### hibernate.cfg.xml
```xml
<property name="hibernate.connection.driver_class">com.mysql.cj.jdbc.Driver</property>
<property name="hibernate.connection.url">jdbc:mysql://localhost:PUERTO/NOMBRE_BD</property>
<property name="hibernate.connection.username">root</property>
<property name="hibernate.connection.password">pwd</property>
<property name="hibernate.dialect">org.hibernate.dialect.MySQLDialect</property>
<property name="hibernate.hbm2ddl.auto">validate</property>   <!-- la BD ya existe: NUNCA create/update -->
<property name="hibernate.show_sql">true</property>
<property name="hibernate.format_sql">true</property>
<property name="hibernate.current_session_context_class">thread</property>
<mapping class="paquete.models.Padre"/>
<mapping class="paquete.models.Hijo"/>
```
Pregúntame el **puerto** y el **nombre de la BD** si no los sabes (uso MySQL en Docker).

## 5. Entidades (reglas)

### Mapeo de tipos (con `validate`, si no coincide, el programa NO arranca)
| SQL | Java |
|---|---|
| `INT` | `Integer` |
| `BIGINT` | `Long` |
| `DECIMAL(p,s)` | `BigDecimal` + `@Column(precision = p, scale = s)` |
| `DATE` | `LocalDate` |
| `DATETIME` / `TIMESTAMP` | `LocalDateTime` |
| `VARCHAR(n)` | `String` + `@Column(length = n)` |
| `BOOLEAN` / `TINYINT(1)` | `Boolean` |

- Usa **tipos envoltorio** (`Integer`, `Boolean`…), no primitivos.
- **Nunca** `double`/`float` para dinero: siempre `BigDecimal`.
- `nullable = false` solo si la columna es `NOT NULL` en el SQL.
- `@Table(name = "...")` y `@Column(name = "...")` con el nombre **exacto** del SQL.

### Plantilla (estilo del profesor)
```java
@Data
@Entity
@Table(name = "hijo")
public class Hijo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    // ... columnas ...

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "padre_id", nullable = false)      // nombre EXACTO de la FK en el SQL
    private Padre padre;
}

@Data
@Entity
@Table(name = "padre")
public class Padre {
    // ... id y columnas ...

    @OneToMany(mappedBy = "padre",                       // = nombre del ATRIBUTO en Hijo
               fetch = FetchType.LAZY,
               cascade = CascadeType.ALL)
    @ToString.Exclude                                    // evita bucle infinito en toString
    @EqualsAndHashCode.Exclude                           // evita bucle infinito en equals/hashCode
    private List<Hijo> hijos = new ArrayList<>();

    public void addHijo(Hijo h) {                        // helper bidireccional: SIEMPRE los dos lados
        h.setPadre(this);
        hijos.add(h);
    }
}
```

### Relación bidireccional: lo que no se puede olvidar
- `mappedBy` = nombre del **atributo Java** del lado `@ManyToOne`, no el de la tabla ni el de la columna.
- El lado `@ManyToOne` es el **dueño**: es el que guarda la FK. Cambiar solo la lista no actualiza la BD.
- Al crear, mover o borrar, **actualiza los dos lados** (helper `addX` y `getLista().remove(x)`).
- `cascade = ALL` (o `PERSIST`) permite guardar el padre con sus hijos en un único `persist`.
- **No** uses `orphanRemoval = true` si hay una historia que **mueve** un hijo a otro padre: Hibernate lo borraría en vez de moverlo.

## 6. Servicio (reglas)

### Patrón de transacción del profesor (usar SIEMPRE este)
```java
public Algo metodo(...) {
    // 1) Validaciones ANTES de tocar la BD
    if (param == null) throw new IllegalArgumentException("...");

    Session session = sf.getCurrentSession();
    Transaction tx = session.beginTransaction();
    try {
        // 2) Trabajo con la sesión
        ...
        tx.commit();
        return resultado;
    } catch (RuntimeException ex) {
        if (tx.isActive()) {
            tx.rollback();
        }
        throw ex;
    }
}
```
- Con `current_session_context_class=thread`, **incluso las lecturas** necesitan transacción.
- Con `getCurrentSession()`, la sesión **se cierra sola en el `commit`**. Por tanto, todo lo `LAZY` que se vaya a usar fuera (por ejemplo, la lista de hijos) se tiene que cargar **dentro**, con `left join fetch`.
- La `SessionFactory` se crea **una sola vez** (en el constructor del servicio, o con un `SessionFactoryProvider` singleton como en el ejemplo del profesor) y se cierra al final (`close()` / `AutoCloseable`).

### Recetas por tipo de historia
| Tipo de historia | Cómo |
|---|---|
| Guardar padre con hijos "en una sola operación" | `addHijo(...)` para cada hijo + **un** `session.persist(padre)` (cascade) |
| Ver ficha completa con su lista | HQL `select p from Padre p left join fetch p.hijos where p.id = :id` → `uniqueResult()` |
| Buscar por id | `session.find(Clase.class, id)`; si puede no existir, devolver `Optional` o comprobar `null` |
| Mover un hijo a otro padre | `find` del hijo y del destino; si alguno es `null` → `rollback` y `return false`; quitar de la lista del padre viejo + `destino.addHijo(hijo)`; `commit` (dirty checking hace el UPDATE) |
| Listado con filtro y orden | HQL con **parámetros con nombre** (`:min`), `order by ... desc`, `join fetch` si muestras datos del padre |
| Eliminar | `find`; si `null` → `false`; quitar de la lista del padre; `session.remove(hijo)`; `commit` |
| Modificar un campo | `find` + `setX(...)` dentro de la transacción; no hace falta `update`/`merge` |

### HQL
- Se usan **nombres de clase y de atributo** (`from Pago p where p.socio.nombre`), no nombres de tabla.
- **Siempre** parámetros (`:nombre` + `setParameter`). **Nunca** concatenar valores en la consulta.
- Comparaciones de texto sin distinguir mayúsculas: `lower(x) = lower(:param)`; para "contiene": `like` con `"%" + valor + "%"`.
- Un resultado → `uniqueResult()` / `uniqueResultOptional()`; varios → `getResultList()`.

### Calidad
- Javadoc en español en la clase y en cada método público: qué hace, `@param`, `@return`, `@throws` (como en el ejemplo del profesor).
- Validar parámetros (`null`, `isBlank()`, importes `<= 0`…) con `IllegalArgumentException` y mensajes claros.
- "Si no existe, no debe cambiar nada" → `rollback` + valor de retorno que lo indique (`false` u `Optional.empty()`), no una excepción sin capturar.
- Nada de `System.out.println` dentro del servicio: la salida va en `Main`.

## 7. Main

- Usa `try (HibernateService service = new HibernateService()) { ... }` para que se cierre la `SessionFactory`.
- Parte de la BD **vacía**: crea tú los datos de prueba desde `Main` (normalmente dentro de H1).
- Prueba las historias **en orden** con un encabezado por cada una:
  `System.out.println("=== H3 moverPago ===");`
- Prueba también los **casos límite**: id inexistente, lista vacía…
- Usa los ids devueltos por el `persist` (`socio.getId()`), nunca ids "a mano" que pueden no existir.
- Para repetir la prueba, la BD tiene que volver a estar vacía (vuelve a ejecutar el script del enunciado o haz `TRUNCATE`).

## 8. Checklist antes de entregar

- [ ] El proyecto arranca sin errores de `validate` (los tipos Java coinciden con el SQL).
- [ ] `mappedBy` apunta al nombre del atributo correcto.
- [ ] `@ToString.Exclude` y `@EqualsAndHashCode.Exclude` en la lista (sin `StackOverflowError`).
- [ ] Cada método del servicio se llama **exactamente** como su historia.
- [ ] Todas las operaciones van en transacción con `commit` y `rollback`.
- [ ] Los datos `LAZY` que se usan fuera de la sesión se cargan con `join fetch`.
- [ ] Las consultas usan parámetros y el `order by` que pide el enunciado.
- [ ] Los casos "no existe" no cambian nada y están probados en `Main`.
- [ ] `Main` prueba todas las historias en orden partiendo de la BD vacía.
- [ ] Hay al menos un commit por historia, con el formato del enunciado (p. ej. `H2 buscarFichaCompleta`).
- [ ] No hay código muerto, imports sin usar ni clases de plantilla (`HelloApplication`, `module-info`…).
- [ ] Sé explicar cada método si el profesor me pregunta.

## 9. Errores típicos y su causa

| Error | Causa | Solución |
|---|---|---|
| `Schema-validation: wrong column type ... found [int], but expecting [bigint]` | `Long` en Java y `INT` en SQL | Usar `Integer` |
| `... found [decimal], but expecting [float(53)]` | `double` frente a `DECIMAL` | Usar `BigDecimal` + `precision`/`scale` |
| `mappedBy reference an unknown target entity property` | `mappedBy` mal escrito | Poner el nombre del atributo del lado `@ManyToOne` |
| `LazyInitializationException` | Acceder a una lista `LAZY` con la sesión cerrada | `left join fetch` dentro de la transacción |
| `StackOverflowError` en `toString`/`hashCode` | Lombok `@Data` en los dos lados de la relación | `@ToString.Exclude` y `@EqualsAndHashCode.Exclude` en la lista |
| `No CurrentSessionContext configured` / `... is not valid without active transaction` | Falta `current_session_context_class=thread` o no hay `beginTransaction()` | Revisar la config y el patrón de transacción |
| `Unable to make field ... accessible` / `module ... does not open` | `module-info.java` de la plantilla de JavaFX | Borrar `module-info.java` |
| Getters/setters "no existen" al compilar | Lombok no se procesa | `<maven.compiler.proc>full</maven.compiler.proc>` |
| `Communications link failure` | MySQL/Docker apagado o puerto mal puesto | Arrancar el contenedor y revisar la URL |
| El pago "movido" desaparece | `orphanRemoval = true` | Quitarlo |
