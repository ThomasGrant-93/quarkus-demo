package org.example.app.auth.web;

import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.smallrye.mutiny.Uni;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.example.app.auth.dto.*;
import org.example.app.auth.app.AuthService;

@Path("/api/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    AuthService auth;

    @POST
    @Path("/register")
    @PermitAll
    @WithTransaction
    public Uni<MeResponse> register(@Valid RegisterRequest request) {
        return auth.register(request);
    }

    @POST
    @Path("/login")
    @PermitAll
    @WithSession
    public Uni<TokenResponse> login(@Valid LoginRequest request) {
        return auth.login(request);
    }

    @POST
    @Path("/refresh")
    @PermitAll
    @WithSession
    public Uni<TokenResponse> refresh(@Valid RefreshRequest request) {
        return auth.refresh(request);
    }
}
