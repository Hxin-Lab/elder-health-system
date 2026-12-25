package com.elder.health.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;

class CurrentUserTest {
    @AfterEach void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test void rejectsMissingAndAnonymousPrincipals() {
        assertThrows(AuthenticationCredentialsNotFoundException.class, CurrentUser::require);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("anonymousUser", null));
        assertThrows(AuthenticationCredentialsNotFoundException.class, CurrentUser::require);
    }

    @Test void returnsTheAuthenticatedUser() {
        UserPrincipal user = new UserPrincipal(3L, "19900000001", "FAMILY");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
        assertSame(user, CurrentUser.require());
    }
}
