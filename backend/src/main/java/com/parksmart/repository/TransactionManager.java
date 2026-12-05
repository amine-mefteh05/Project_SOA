package com.parksmart.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;

import java.util.function.Supplier;

/**
 * Gestion explicite des transactions JPA (équivalent simplifié de {@code @Transactional} de Spring).
 * <p>
 * Chaque appel de service s'exécute dans {@link #inTransaction(Supplier)} : un EntityManager est
 * ouvert, associé au thread courant (ThreadLocal), puis la transaction est validée (commit) ou
 * annulée (rollback) en cas d'exception. Les repositories récupèrent cet EntityManager via {@link #em()}.
 */
public class TransactionManager {

    private final EntityManagerFactory emf;
    private final ThreadLocal<EntityManager> current = new ThreadLocal<>();

    public TransactionManager(EntityManagerFactory emf) {
        this.emf = emf;
    }

    public <T> T inTransaction(Supplier<T> work) {
        // Transaction déjà ouverte sur ce thread : on participe à la transaction existante.
        if (current.get() != null) {
            return work.get();
        }
        EntityManager em = emf.createEntityManager();
        EntityTransaction tx = em.getTransaction();
        current.set(em);
        try {
            tx.begin();
            T result = work.get();
            tx.commit();
            return result;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            current.remove();
            em.close();
        }
    }

    public void run(Runnable work) {
        inTransaction(() -> {
            work.run();
            return null;
        });
    }

    /** EntityManager de la transaction en cours sur ce thread. */
    public EntityManager em() {
        EntityManager em = current.get();
        if (em == null) {
            throw new IllegalStateException("Aucune transaction active : appelez le repository depuis TransactionManager.inTransaction()");
        }
        return em;
    }

    public EntityManagerFactory getEntityManagerFactory() {
        return emf;
    }
}
