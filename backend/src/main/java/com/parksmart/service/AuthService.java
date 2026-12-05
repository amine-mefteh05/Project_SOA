package com.parksmart.service;

import com.parksmart.dto.LoginRequest;
import com.parksmart.dto.LoginResponse;
import com.parksmart.dto.RegisterRequest;
import com.parksmart.dto.UserDto;
import com.parksmart.exception.AuthenticationException;
import com.parksmart.exception.BusinessValidationException;
import com.parksmart.exception.ConflictException;
import com.parksmart.exception.ResourceNotFoundException;
import com.parksmart.model.Role;
import com.parksmart.model.User;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TransactionManager;
import com.parksmart.repository.UserRepository;
import com.parksmart.security.PasswordHasher;
import com.parksmart.security.TokenService;
import com.parksmart.security.UserPrincipal;

import java.util.ArrayList;
import java.util.List;

/** Authentification : connexion, inscription (rôle DRIVER), profil courant, déconnexion. */
public class AuthService {

    private final TransactionManager tm;
    private final UserRepository users;
    private final ReservationRepository reservations;
    private final TokenService tokens;

    public AuthService(TransactionManager tm, UserRepository users, ReservationRepository reservations,
                       TokenService tokens) {
        this.tm = tm;
        this.users = users;
        this.reservations = reservations;
        this.tokens = tokens;
    }

    public LoginResponse login(LoginRequest req) {
        if (req == null || isBlank(req.email()) || isBlank(req.password())) {
            throw new BusinessValidationException("L'e-mail et le mot de passe sont obligatoires.");
        }
        return tm.inTransaction(() -> {
            User user = users.findByEmail(req.email())
                    .filter(u -> PasswordHasher.matches(req.password(), u.getPasswordHash()))
                    .orElseThrow(() -> new AuthenticationException("E-mail ou mot de passe incorrect."));
            if (!user.isActive()) {
                throw new AuthenticationException("Ce compte est désactivé. Contactez l'administrateur.");
            }
            String token = tokens.issue(user);
            return new LoginResponse(token, tokens.expirationOf(token),
                    DtoMapper.toDto(user, reservations.countByUser(user.getId())));
        });
    }

    public LoginResponse register(RegisterRequest req) {
        if (req == null) throw new BusinessValidationException("Corps de requête manquant.");
        List<String> errors = new ArrayList<>();
        UserValidation.validateIdentity(req.fullName(), req.email(), req.phone(), errors);
        UserValidation.validatePassword(req.password(), errors);
        if (!errors.isEmpty()) throw new BusinessValidationException(errors);

        tm.run(() -> {
            if (users.findByEmail(req.email()).isPresent()) {
                throw new ConflictException("EMAIL_ALREADY_USED", "Un compte existe déjà avec l'e-mail " + req.email());
            }
            User user = new User(req.fullName().trim(), req.email().trim().toLowerCase(),
                    PasswordHasher.hash(req.password()), blankToNull(req.phone()), Role.DRIVER);
            users.save(user);
        });
        return login(new LoginRequest(req.email(), req.password()));
    }

    public UserDto me(UserPrincipal principal) {
        return tm.inTransaction(() -> {
            User u = users.findById(principal.id())
                    .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", principal.id()));
            return DtoMapper.toDto(u, reservations.countByUser(u.getId()));
        });
    }

    public void logout(String token) {
        tokens.revoke(token);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String blankToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
