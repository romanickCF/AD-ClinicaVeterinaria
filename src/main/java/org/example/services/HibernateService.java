package org.example.services;

import org.example.models.Mascota;
import org.example.models.Visita;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Servicio Hibernate: trabaja con las entidades Mascota y Visita.
 * Gestiona su propia conexión mediante una SessionFactory creada una sola vez
 * a partir de hibernate.cfg.xml.
 */
public class HibernateService implements AutoCloseable {

    private final SessionFactory sf;

    /**
     * Crea la SessionFactory leyendo hibernate.cfg.xml.
     * Con hbm2ddl.auto=validate, falla si las entidades no coinciden con las tablas.
     */
    public HibernateService() {
        sf = new Configuration().configure().buildSessionFactory();
    }

    /**
     * H6. Guarda una mascota nueva junto con sus visitas en una sola operación.
     * Las visitas deben haberse añadido con mascota.addVisita(...): el cascade las guarda
     * con el mismo persist.
     *
     * @param mascota mascota nueva (sin id) con sus visitas
     * @return id generado para la mascota
     * @throws IllegalArgumentException si la mascota es null, ya tiene id o le faltan datos obligatorios
     */
    public Integer guardarMascotaConVisitas(Mascota mascota) {
        if (mascota == null) {
            throw new IllegalArgumentException("La mascota no puede ser null");
        }
        if (mascota.getId() != null) {
            throw new IllegalArgumentException("La mascota debe ser nueva (sin id)");
        }
        if (mascota.getNombre() == null || mascota.getNombre().isBlank()
                || mascota.getEspecie() == null || mascota.getEspecie().isBlank()
                || mascota.getNombreDueno() == null || mascota.getNombreDueno().isBlank()) {
            throw new IllegalArgumentException("Nombre, especie y nombre del dueño son obligatorios");
        }

        Session session = sf.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            session.persist(mascota);
            tx.commit();
            return mascota.getId();
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        }
    }

    /**
     * H7. Busca la ficha completa de una mascota con todas sus visitas.
     * La lista de visitas es LAZY, así que se carga con left join fetch dentro de la transacción
     * para poder usarla después de cerrar la sesión.
     *
     * @param id id de la mascota
     * @return la mascota con sus visitas, u Optional.empty() si no existe
     * @throws IllegalArgumentException si el id es null
     */
    public Optional<Mascota> buscarFichaCompleta(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("El id no puede ser null");
        }

        Session session = sf.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            Optional<Mascota> mascota = session.createQuery(
                            "select m from Mascota m left join fetch m.visitas where m.id = :id", Mascota.class)
                    .setParameter("id", id)
                    .uniqueResultOptional();
            tx.commit();
            return mascota;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        }
    }

    /**
     * H8. Mueve una visita registrada en la mascota equivocada a otra mascota.
     * La visita deja de pertenecer a la mascota original y pasa a la de destino,
     * conservando su fecha, motivo e importe.
     *
     * @param visitaId         id de la visita a mover
     * @param mascotaDestinoId id de la mascota de destino
     * @return true si se ha movido; false si la visita o la mascota no existen,
     *         o si la visita ya pertenece a esa mascota (no se cambia nada)
     * @throws IllegalArgumentException si algún id es null
     */
    public boolean moverVisita(Integer visitaId, Integer mascotaDestinoId) {
        if (visitaId == null || mascotaDestinoId == null) {
            throw new IllegalArgumentException("El id de la visita y el de la mascota de destino son obligatorios");
        }

        Session session = sf.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            Visita visita = session.find(Visita.class, visitaId);
            Mascota destino = session.find(Mascota.class, mascotaDestinoId);
            if (visita == null || destino == null || visita.getMascota().getId().equals(destino.getId())) {
                tx.rollback();
                return false;
            }

            Mascota origen = visita.getMascota();
            origen.getVisitas().remove(visita);
            destino.addVisita(visita);

            tx.commit();
            return true;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        }
    }

    /**
     * H9. Lista las visitas cuyo importe supera un importe mínimo, de mayor a menor importe.
     * Cada visita se carga con su mascota (join fetch) para poder mostrar el nombre
     * de la mascota y el de su dueño.
     *
     * @param importeMinimo importe que deben superar las visitas
     * @return visitas con importe mayor que el mínimo, ordenadas de mayor a menor importe
     *         (lista vacía si no hay ninguna)
     * @throws IllegalArgumentException si el importe es null o negativo
     */
    public List<Visita> visitasCaras(BigDecimal importeMinimo) {
        if (importeMinimo == null || importeMinimo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El importe mínimo no puede ser null ni negativo");
        }

        Session session = sf.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            List<Visita> visitas = session.createQuery(
                            "select v from Visita v join fetch v.mascota "
                                    + "where v.importe > :minimo order by v.importe desc", Visita.class)
                    .setParameter("minimo", importeMinimo)
                    .getResultList();
            tx.commit();
            return visitas;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        }
    }

    /**
     * Cierra la SessionFactory y libera sus conexiones.
     */
    @Override
    public void close() {
        sf.close();
    }
}
