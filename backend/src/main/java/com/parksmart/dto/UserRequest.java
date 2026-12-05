package com.parksmart.dto;

/** Création / modification d'un utilisateur par l'administrateur (password facultatif en modification). */
public record UserRequest(String fullName, String email, String phone, String password, String role, Boolean active) {
}
