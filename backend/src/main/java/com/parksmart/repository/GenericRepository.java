package com.parksmart.repository;

import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/**
 * Opérations CRUD communes à toutes les entités (Create, Read, Update, Delete).
 *
 * @param <T> type de l'entité JPA
 */
public abstract class GenericRepository<T> {

    protected final TransactionManager tm;
    private final Class<T> entityClass;

    protected GenericRepository(TransactionManager tm, Class<T> entityClass) {
        this.tm = tm;
        this.entityClass = entityClass;
    }

    protected EntityManager em() {
        return tm.em();
    }

    public Optional<T> findById(Long id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(em().find(entityClass, id));
    }

    public List<T> findAll() {
        return em().createQuery("SELECT e FROM " + entityClass.getSimpleName() + " e ORDER BY e.id", entityClass)
                .getResultList();
    }

    /** Create : rend l'entité managée et lui attribue son identifiant. */
    public T save(T entity) {
        em().persist(entity);
        return entity;
    }

    /** Update : les entités managées sont synchronisées automatiquement au commit (dirty checking). */
    public T update(T entity) {
        return em().merge(entity);
    }

    public void delete(T entity) {
        em().remove(entity);
    }

    public long count() {
        return em().createQuery("SELECT COUNT(e) FROM " + entityClass.getSimpleName() + " e", Long.class)
                .getSingleResult();
    }

    public void flush() {
        em().flush();
    }
}
