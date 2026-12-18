package org.delcom.ifs25019springbootcashflow.usecase;

import org.delcom.ifs25019springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25019springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25019springbootcashflow.domain.entity.Role;
import org.delcom.ifs25019springbootcashflow.domain.entity.User;
import org.delcom.ifs25019springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserUseCaseTest {

    private UserUseCase userUseCase;
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        userUseCase = new UserUseCase(userRepository);
    }

    @Test
    void listGetUpdateProfileAndPhoto() throws Exception {
        User user = userRepository.saveNew("budi", PasswordHasher.hash("pass"), "Budi", Role.USER);

        assertEquals(1, userUseCase.listUsers().size());
        assertEquals("Budi", userUseCase.getUser(user.getId()).getFullName());

        User updated = userUseCase.updateProfile(user.getId(), "Budi Santoso", "baru123");
        assertEquals("Budi Santoso", updated.getFullName());
        // BCrypt menghasilkan salt baru setiap hash, jadi yang dibandingkan adalah verifikasi password.
        assertTrue(PasswordHasher.matches("baru123", updated.getPasswordHash()));

        User withPhoto = userUseCase.updatePhoto(user.getId(), "profiles/a.png");
        assertEquals("profiles/a.png", withPhoto.getPhotoPath());

        userUseCase.updateProfile(user.getId(), "Budi", "   ");
        assertTrue(PasswordHasher.matches("baru123", userUseCase.getUser(user.getId()).getPasswordHash()));

        userUseCase.updateProfile(user.getId(), "Budi", null);
        assertTrue(PasswordHasher.matches("baru123", userUseCase.getUser(user.getId()).getPasswordHash()));
        assertFalse(PasswordHasher.matches("pass", userUseCase.getUser(user.getId()).getPasswordHash()));
    }

    @Test
    void validationAndNotFound() {
        assertThrows(EntityNotFoundException.class, () -> userUseCase.getUser(99));
        assertThrows(EntityNotFoundException.class, () -> userUseCase.updateProfile(99, "A", null));
        assertThrows(EntityNotFoundException.class, () -> userUseCase.updatePhoto(99, "x.png"));

        User user = userRepository.saveNew("cita", PasswordHasher.hash("pass"), "Cita", Role.USER);
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(user.getId(), null, null));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(user.getId(), " ", null));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(user.getId(), "Nama", "ab"));
        assertThrows(ValidationException.class, () -> userUseCase.updatePhoto(user.getId(), " "));
        assertThrows(ValidationException.class, () -> userUseCase.updatePhoto(user.getId(), null));
    }
}
