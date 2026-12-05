package com.parksmart.security;

import com.parksmart.model.Role;
import jakarta.ws.rs.NameBinding;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marque une ressource / méthode REST comme protégée.
 * Sans rôle précisé : tout utilisateur connecté. Avec rôles : seuls ces rôles sont autorisés.
 * <pre>{@code @Secured(Role.ADMIN)}</pre>
 */
@NameBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Secured {
    Role[] value() default {};
}
