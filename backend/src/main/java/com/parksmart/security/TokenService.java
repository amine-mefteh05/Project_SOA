package com.parksmart.security;

import com.parksmart.model.User;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestion des jetons de session (Bearer token).
 * <p>
 * À la connexion, un jeton aléatoire de 256 bits est généré et associé à l'utilisateur.
 * Les jetons sont conservés en mémoire avec une date d'expiration (simple et suffisant pour le projet ;
 * en production on utiliserait JWT signé ou un stockage partagé type Redis).
 */
public class TokenService {

    private record Session(UserPrincipal principal, LocalDateTime expiresAt) {
    }

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final int ttlMinutes;

    public TokenService(int ttlMinutes) {
        this.ttlMinutes = ttlMinutes;
    }

    public String issue(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        UserPrincipal principal = new UserPrincipal(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
        sessions.put(token, new Session(principal, LocalDateTime.now().plusMinutes(ttlMinutes)));
        return token;
    }

    public LocalDateTime expirationOf(String token) {
        Session s = sessions.get(token);
        return s == null ? null : s.expiresAt();
    }

    public Optional<UserPrincipal> validate(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        Session s = sessions.get(token);
        if (s == null) return Optional.empty();
        if (s.expiresAt().isBefore(LocalDateTime.now())) {
            sessions.remove(token);
            return Optional.empty();
        }
        return Optional.of(s.principal());
    }

    public void revoke(String token) {
        if (token != null) sessions.remove(token);
    }

    /** Invalide toutes les sessions d'un utilisateur (compte désactivé ou supprimé). */
    public void revokeUser(Long userId) {
        sessions.values().removeIf(s -> s.principal().id().equals(userId));
    }
}
