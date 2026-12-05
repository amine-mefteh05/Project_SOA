package com.parksmart.rest;

import com.parksmart.dto.LoginRequest;
import com.parksmart.dto.LoginResponse;
import com.parksmart.dto.RegisterRequest;
import com.parksmart.dto.UserDto;
import com.parksmart.security.Secured;
import com.parksmart.service.AuthService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

/** Authentification : /api/auth/login, /register, /me, /logout. */
@Path("auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    private AuthService authService;

    /** 200 + jeton si les identifiants sont corrects, 401 sinon. */
    @POST
    @Path("login")
    public LoginResponse login(LoginRequest request) {
        return authService.login(request);
    }

    /** Inscription d'un conducteur : 201 Created. */
    @POST
    @Path("register")
    public Response register(RegisterRequest request) {
        return Response.status(Response.Status.CREATED).entity(authService.register(request)).build();
    }

    @GET
    @Path("me")
    @Secured
    public UserDto me(@Context SecurityContext sc) {
        return authService.me(RestSupport.principal(sc));
    }

    @POST
    @Path("logout")
    @Secured
    public Response logout(@HeaderParam(HttpHeaders.AUTHORIZATION) String authorization) {
        authService.logout(authorization.substring(7).trim());
        return Response.noContent().build();
    }
}
