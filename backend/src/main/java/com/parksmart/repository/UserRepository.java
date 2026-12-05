package com.parksmart.repository;

import com.parksmart.model.Role;
import com.parksmart.model.User;

import java.util.List;
import java.util.Optional;

public class UserRepository extends GenericRepository<User> {

    public UserRepository(TransactionManager tm) {
        super(tm, User.class);
    }

    public Optional<User> findByEmail(String email) {
        return em().createQuery("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)", User.class)
                .setParameter("email", email == null ? "" : email.trim())
                .getResultStream().findFirst();
    }

    public List<User> search(String text, Role role) {
        String pattern = text == null || text.isBlank() ? null : "%" + text.trim().toLowerCase() + "%";
        return em().createQuery("""
                        SELECT u FROM User u
                        WHERE (:pattern IS NULL OR LOWER(u.fullName) LIKE :pattern OR LOWER(u.email) LIKE :pattern)
                          AND (:role IS NULL OR u.role = :role)
                        ORDER BY u.fullName""", User.class)
                .setParameter("pattern", pattern)
                .setParameter("role", role)
                .getResultList();
    }

    public long countByRole(Role role) {
        return em().createQuery("SELECT COUNT(u) FROM User u WHERE u.role = :role", Long.class)
                .setParameter("role", role).getSingleResult();
    }
}
