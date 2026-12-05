package com.parksmart.security;

import com.parksmart.exception.AccessDeniedException;
import com.parksmart.exception.AuthenticationException;
import com.parksmart.model.Role;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.lang.reflect.Method;
import java.security.Principal;
import java.util.Arrays;

/**
 * Filtre exécuté AVANT chaque méthode annotée {@link Secured}.
 * <ol>
 *   <li>lit l'en-tête {@code Authorization: Bearer <token>} → 401 si absent ou invalide ;</li>
 *   <li>vérifie le rôle exigé → 403 si l'utilisateur n'a pas le bon rôle ;</li>
 *   <li>place l'utilisateur dans le {@link SecurityContext} pour les ressources.</li>
 * </ol>
 * La sécurité est donc vérifiée côté serveur, indépendamment de l'interface JavaFX.
 */
@Secured
@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthenticationFilter implements ContainerRequestFilter {

    @Inject
    private TokenService tokenService;

    @Context
    private ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext ctx) {
        String header = ctx.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new AuthenticationException("Authentification requise (en-tête Authorization: Bearer <token>).");
        }
        String token = header.substring(7).trim();
        UserPrincipal user = tokenService.validate(token)
                .orElseThrow(() -> new AuthenticationException("Jeton invalide ou expiré : reconnectez-vous."));

        Role[] required = requiredRoles();
        if (required.length > 0 && Arrays.stream(required).noneMatch(r -> r == user.role())) {
            throw new AccessDeniedException("Accès refusé : rôle " + Arrays.toString(required) + " requis.");
        }

        boolean secure = ctx.getSecurityContext().isSecure();
        ctx.setSecurityContext(new SecurityContext() {
            @Override public Principal getUserPrincipal() { return user; }
            @Override public boolean isUserInRole(String role) { return user.role().name().equals(role); }
            @Override public boolean isSecure() { return secure; }
            @Override public String getAuthenticationScheme() { return "Bearer"; }
        });
    }

    /** Les rôles de la méthode sont prioritaires sur ceux de la classe. */
    private Role[] requiredRoles() {
        Method method = resourceInfo.getResourceMethod();
        if (method != null && method.isAnnotationPresent(Secured.class)) {
            Role[] roles = method.getAnnotation(Secured.class).value();
            if (roles.length > 0) return roles;
        }
        Class<?> clazz = resourceInfo.getResourceClass();
        if (clazz != null && clazz.isAnnotationPresent(Secured.class)) {
            return clazz.getAnnotation(Secured.class).value();
        }
        return new Role[0];
    }
}
