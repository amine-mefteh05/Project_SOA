package com.parksmart.security;

import com.parksmart.model.Role;

import java.security.Principal;

/** Utilisateur authentifié associé à la requête en cours. */
public record UserPrincipal(Long id, String email, String fullName, Role role) implements Principal {

    @Override
    public String getName() {
        return email;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
