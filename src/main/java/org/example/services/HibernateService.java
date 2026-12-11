package org.example.services;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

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
     * Cierra la SessionFactory y libera sus conexiones.
     */
    @Override
    public void close() {
        sf.close();
    }
}
