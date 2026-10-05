package com.unimanager.ejb.dao;

import com.unimanager.ejb.entity.BaseEntity;
import com.unimanager.ejb.exception.BusinessException;
import jakarta.annotation.security.PermitAll;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

/** DAO internes : @PermitAll (les contrôles d'accès sont portés par les services appelants). */
@PermitAll
public abstract class AbstractDao<T extends BaseEntity> {

    @PersistenceContext(unitName = "UniManagerPU")
    protected EntityManager em;

    private final Class<T> type;

    protected AbstractDao(Class<T> type) {
        this.type = type;
    }

    public Optional<T> find(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(em.find(type, id));
    }

    public T require(Long id) {
        return find(id).orElseThrow(() -> new BusinessException(type.getSimpleName() + " introuvable (id=" + id + ")"));
    }

    public List<T> findAll() {
        return em.createQuery("SELECT e FROM " + type.getSimpleName() + " e ORDER BY e.id", type).getResultList();
    }

    public T save(T entity) {
        if (entity.getId() == null) {
            em.persist(entity);
            return entity;
        }
        return em.merge(entity);
    }

    public void remove(T entity) {
        em.remove(em.contains(entity) ? entity : em.merge(entity));
    }

    public long count() {
        return em.createQuery("SELECT COUNT(e) FROM " + type.getSimpleName() + " e", Long.class).getSingleResult();
    }

    protected <R> Optional<R> first(List<R> list) {
        return list.stream().findFirst();
    }
}
