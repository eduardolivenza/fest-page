package com.festdescans.api.application.service;

import static com.festdescans.api.application.fakes.Fixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.festdescans.api.application.fakes.InMemoryDatabase;
import com.festdescans.api.application.fakes.MutableClock;
import com.festdescans.api.application.fakes.PrefixPasswordHasher;
import com.festdescans.api.application.port.in.InvalidCredentialsException;
import com.festdescans.api.application.port.in.WrongPasswordException;
import com.festdescans.api.domain.admin.AdminUser;
import com.festdescans.api.domain.shared.InvalidDataException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AdminAuthServiceTest {

    private final InMemoryDatabase db = new InMemoryDatabase();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:00.123456Z"));
    // A trivial hasher: the real Argon2 one is tested in Argon2PasswordHasherTest.
    private final AdminAuthService service =
            new AdminAuthService(db.adminUserRepository, new PrefixPasswordHasher(), clock);

    @Test
    void authenticatesWithTheRightPassword() {
        db.admins.put("a1", new AdminUser("a1", "admin@festdescans.com", "hash:right", "Admin", T0, T0));

        assertThat(service.authenticate("admin@festdescans.com", "right").id()).isEqualTo("a1");
        assertThatThrownBy(() -> service.authenticate("admin@festdescans.com", "wrong"))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThatThrownBy(() -> service.authenticate("unknown@festdescans.com", "right"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void neverPrintsThePasswordHash() {
        AdminUser admin = new AdminUser("a1", "admin@festdescans.com", "hash:secret", "Admin", T0, T0);
        assertThat(admin.toString()).doesNotContain("secret");
    }

    @Test
    void changesThePasswordWhenTheCurrentOneIsRight() {
        db.admins.put("a1", new AdminUser("a1", "admin@festdescans.com", "hash:admin123!", "Admin", T0, T0));

        service.changePassword("a1", "admin123!", "a much better passphrase");

        assertThat(db.admins.get("a1").passwordHash()).isEqualTo("hash:a much better passphrase");
        assertThat(db.admins.get("a1").updatedAt()).isEqualTo(Instant.parse("2026-12-01T10:00:00.123Z"));
        assertThat(db.admins.get("a1").passwordChangedAt()).isEqualTo(Instant.parse("2026-12-01T10:00:00.123Z"));
        assertThat(service.authenticate("admin@festdescans.com", "a much better passphrase").id()).isEqualTo("a1");
        assertThatThrownBy(() -> service.authenticate("admin@festdescans.com", "admin123!"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void refusesAWrongCurrentPasswordOrAWeakNewOne() {
        db.admins.put("a1", new AdminUser("a1", "admin@festdescans.com", "hash:admin123!", "Admin", T0, T0));

        assertThatThrownBy(() -> service.changePassword("a1", "wrong", "a much better passphrase"))
                .isInstanceOf(WrongPasswordException.class);
        assertThatThrownBy(() -> service.changePassword("a1", "admin123!", "short"))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> service.changePassword("a1", "admin123!", "x".repeat(129)))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> service.changePassword("gone", "admin123!", "a much better passphrase"))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(db.admins.get("a1").passwordHash()).isEqualTo("hash:admin123!");
    }

    @Test
    void refusesTheSamePasswordAgain() {
        db.admins.put("a1", new AdminUser("a1", "admin@festdescans.com", "hash:same long password", "Admin", T0, T0));

        assertThatThrownBy(() -> service.changePassword("a1", "same long password", "same long password"))
                .isInstanceOf(InvalidDataException.class);
    }

    @Test
    void logsInWithTheEmailInAnyCase() {
        db.admins.put("a1", new AdminUser("a1", "admin@festdescans.com", "hash:right", "Admin", T0, T0));

        assertThat(service.authenticate(" Admin@FestDescans.com ", "right").id()).isEqualTo("a1");
    }

    @Test
    void updatesTheOwnEmailAndNameWithTheCurrentPassword() {
        db.admins.put("a1", new AdminUser("a1", "admin@festpage.com", "hash:secret", "Admin", T0, T0));
        db.admins.put("a2", new AdminUser("a2", "taken@festdescans.com", "hash:x", "Other", T0, T0));

        AdminUser updated = service.updateProfile("a1", "secret", " Edu@FestDescans.com ", "Edu");

        assertThat(updated.email()).isEqualTo("edu@festdescans.com");
        assertThat(updated.name()).isEqualTo("Edu");
        assertThat(db.admins.get("a1").email()).isEqualTo("edu@festdescans.com");
        assertThat(db.admins.get("a1").passwordChangedAt()).as("not a password change").isNull();
        assertThatThrownBy(() -> service.updateProfile("a1", "wrong", "x@festdescans.com", null))
                .isInstanceOf(WrongPasswordException.class);
        assertThatThrownBy(() -> service.updateProfile("a1", "secret", "taken@festdescans.com", null))
                .isInstanceOf(com.festdescans.api.domain.admin.EmailAlreadyUsedException.class);
        assertThatThrownBy(() -> service.updateProfile("a1", "secret", "not-an-email", null))
                .isInstanceOf(InvalidDataException.class);
        assertThat(service.updateProfile("a1", "secret", "edu@festdescans.com", null).email())
                .as("keeping the own email is fine").isEqualTo("edu@festdescans.com");
    }
}
