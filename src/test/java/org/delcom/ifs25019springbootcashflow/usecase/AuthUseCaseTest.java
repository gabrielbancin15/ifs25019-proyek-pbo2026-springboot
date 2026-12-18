package org.delcom.ifs25019springbootcashflow.usecase;

import org.delcom.ifs25019springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25019springbootcashflow.domain.entity.Role;
import org.delcom.ifs25019springbootcashflow.domain.entity.User;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthUseCaseTest {

    private AuthUseCase authUseCase;

    @BeforeEach
    void setUp() {
        authUseCase = new AuthUseCase(new UserRepository());
    }

    @Test
    void registerLoginAndRejectDuplicates() throws Exception {
        User user = authUseCase.register("andi", "secret123", "Andi");
        assertEquals(Role.USER, user.getRole());

        User loggedIn = authUseCase.login("andi", "secret123");
        assertEquals(user.getId(), loggedIn.getId());

        assertThrows(ValidationException.class, () -> authUseCase.register("andi", "secret123", "Andi"));
        assertThrows(ValidationException.class, () -> authUseCase.login("andi", "salah123"));
        assertThrows(ValidationException.class, () -> authUseCase.login("tidakada", "secret123"));
    }

    @Test
    void registerValidation() {
        assertThrows(ValidationException.class, () -> authUseCase.register(null, "secret123", "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register(" ", "secret123", "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", null, "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", "abc", "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", "secret123", null));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", "secret123", " "));
    }

    @Test
    void loginValidation() {
        assertThrows(ValidationException.class, () -> authUseCase.login(null, "x"));
        assertThrows(ValidationException.class, () -> authUseCase.login(" ", "x"));
        assertThrows(ValidationException.class, () -> authUseCase.login("user", null));
        assertThrows(ValidationException.class, () -> authUseCase.login("user", ""));
    }

    @Test
    void ensureRootAdminCreatesOnce() throws Exception {
        User root = authUseCase.ensureRootAdmin("admin", "admin123");
        assertEquals(Role.ADMIN, root.getRole());
        assertTrue(root.isAdmin());

        User again = authUseCase.ensureRootAdmin("admin", "admin123");
        assertEquals(root.getId(), again.getId());

        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin(null, "x"));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin(" ", "x"));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin("admin", null));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin("admin", ""));
    }

    @Test
    void ensureRootAdminUpdatesPasswordAndRejectsNonAdminUsername() throws Exception {
        authUseCase.ensureRootAdmin("admin", "admin123");
        User updated = authUseCase.ensureRootAdmin("admin", "rahasia123");
        assertTrue(updated.isAdmin());
        assertEquals(updated.getId(), authUseCase.login("admin", "rahasia123").getId());
        assertThrows(ValidationException.class, () -> authUseCase.login("admin", "admin123"));

        authUseCase.register("biasa", "secret123", "Biasa");
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin("biasa", "admin123"));
    }
}
