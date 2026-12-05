package com.parksmart.service;

import com.parksmart.dto.UserDto;
import com.parksmart.dto.UserRequest;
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

/** Gestion des utilisateurs par l'administrateur (CRUD). */
public class UserService {

    private final TransactionManager tm;
    private final UserRepository users;
    private final ReservationRepository reservations;
    private final TokenService tokens;

    public UserService(TransactionManager tm, UserRepository users, ReservationRepository reservations,
                       TokenService tokens) {
        this.tm = tm;
        this.users = users;
        this.reservations = reservations;
        this.tokens = tokens;
    }

    public List<UserDto> list(String search, String role) {
        Role r = EnumParser.parse(Role.class, role, "role");
        return tm.inTransaction(() -> users.search(search, r).stream()
                .map(u -> DtoMapper.toDto(u, reservations.countByUser(u.getId())))
                .toList());
    }

    public UserDto get(Long id) {
        return tm.inTransaction(() -> {
            User u = find(id);
            return DtoMapper.toDto(u, reservations.countByUser(id));
        });
    }

    public UserDto create(UserRequest req) {
        if (req == null) throw new BusinessValidationException("Corps de requête manquant.");
        List<String> errors = new ArrayList<>();
        UserValidation.validateIdentity(req.fullName(), req.email(), req.phone(), errors);
        UserValidation.validatePassword(req.password(), errors);
        Role role = req.role() == null ? Role.DRIVER : EnumParser.parse(Role.class, req.role(), "role");
        if (!errors.isEmpty()) throw new BusinessValidationException(errors);

        return tm.inTransaction(() -> {
            if (users.findByEmail(req.email()).isPresent()) {
                throw new ConflictException("EMAIL_ALREADY_USED", "Un compte existe déjà avec l'e-mail " + req.email());
            }
            User u = new User(req.fullName().trim(), req.email().trim().toLowerCase(),
                    PasswordHasher.hash(req.password()), blankToNull(req.phone()), role);
            u.setActive(req.active() == null || req.active());
            users.save(u);
            return DtoMapper.toDto(u, 0);
        });
    }

    public UserDto update(Long id, UserRequest req, UserPrincipal current) {
        if (req == null) throw new BusinessValidationException("Corps de requête manquant.");
        List<String> errors = new ArrayList<>();
        UserValidation.validateIdentity(req.fullName(), req.email(), req.phone(), errors);
        if (req.password() != null && !req.password().isBlank()) {
            UserValidation.validatePassword(req.password(), errors);
        }
        Role role = EnumParser.parse(Role.class, req.role(), "role");
        if (!errors.isEmpty()) throw new BusinessValidationException(errors);

        return tm.inTransaction(() -> {
            User u = find(id);
            users.findByEmail(req.email()).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
                throw new ConflictException("EMAIL_ALREADY_USED", "Un autre compte utilise déjà l'e-mail " + req.email());
            });
            boolean self = current != null && current.id().equals(id);
            if (self && ((role != null && role != Role.ADMIN) || Boolean.FALSE.equals(req.active()))) {
                throw new ConflictException("SELF_MODIFICATION",
                        "Vous ne pouvez pas retirer votre propre rôle ADMIN ni désactiver votre propre compte.");
            }
            u.setFullName(req.fullName().trim());
            u.setEmail(req.email().trim().toLowerCase());
            u.setPhone(blankToNull(req.phone()));
            if (role != null) u.setRole(role);
            if (req.active() != null) u.setActive(req.active());
            if (req.password() != null && !req.password().isBlank()) {
                u.setPasswordHash(PasswordHasher.hash(req.password()));
            }
            if (!u.isActive() || role != null) tokens.revokeUser(u.getId());
            return DtoMapper.toDto(u, reservations.countByUser(id));
        });
    }

    public void delete(Long id, UserPrincipal current) {
        tm.run(() -> {
            User u = find(id);
            if (current != null && current.id().equals(id)) {
                throw new ConflictException("SELF_DELETE", "Vous ne pouvez pas supprimer votre propre compte.");
            }
            if (reservations.countByUser(id) > 0) {
                throw new ConflictException("USER_HAS_RESERVATIONS",
                        "Cet utilisateur possède un historique de réservations : désactivez-le plutôt que de le supprimer.");
            }
            users.delete(u);
            tokens.revokeUser(id);
        });
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Utilisateur", id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
