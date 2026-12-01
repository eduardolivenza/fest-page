package com.festdescans.api.application.service;

import static com.festdescans.api.application.fakes.Fixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.festdescans.api.application.fakes.DirectTransactionRunner;
import com.festdescans.api.application.fakes.InMemoryDatabase;
import com.festdescans.api.application.fakes.MutableClock;
import com.festdescans.api.application.fakes.PrefixPasswordHasher;
import com.festdescans.api.application.fakes.SequentialIdGenerator;
import com.festdescans.api.application.fakes.SequentialPasswordGenerator;
import com.festdescans.api.application.port.in.AdminRoleRequiredException;
import com.festdescans.api.application.port.in.NotOnYourselfException;
import com.festdescans.api.domain.admin.AdminRole;
import com.festdescans.api.domain.admin.AdminUser;
import com.festdescans.api.domain.admin.EmailAlreadyUsedException;
import com.festdescans.api.domain.shared.InvalidDataException;
import com.festdescans.api.domain.shared.NotFoundException;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdminUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    private final InMemoryDatabase db = new InMemoryDatabase();
    private final AdminUserService service = new AdminUserService(db.adminUserRepository, new PrefixPasswordHasher(),
            new SequentialPasswordGenerator(), new SequentialIdGenerator(), new DirectTransactionRunner(),
            new MutableClock(NOW));

    @BeforeEach
    void seed() {
        db.admins.put("admin", new AdminUser("admin", "admin@festdescans.com", "hash:a", "Admin", T0, T0));
        db.admins.put("user", new AdminUser("user", "shop@festdescans.com", "hash:u", "Shop", T0.plusSeconds(1),
                T0, AdminRole.USER, null));
    }

    @Test
    void anAdminCreatesUsersWithATemporaryPassword() {
        var created = service.createUser("admin", " New@FestDescans.com ", "Nou", AdminRole.USER);

        assertThat(created.temporaryPassword()).isEqualTo("temp-password-1");
        assertThat(created.user().email()).isEqualTo("new@festdescans.com");
        assertThat(created.user().role()).isEqualTo(AdminRole.USER);
        assertThat(db.admins.get(created.user().id()).passwordHash()).isEqualTo("hash:temp-password-1");
        assertThat(service.createUser("admin", "boss@festdescans.com", "Boss", AdminRole.ADMIN).user().isAdmin())
                .isTrue();
        assertThat(service.listUsers("admin")).extracting(AdminUser::email)
                .containsExactly("admin@festdescans.com", "shop@festdescans.com", "new@festdescans.com",
                        "boss@festdescans.com");
    }

    @Test
    void rejectsDuplicateEmailsAndInvalidData() {
        assertThatThrownBy(() -> service.createUser("admin", "SHOP@festdescans.com", "Dup", AdminRole.USER))
                .isInstanceOf(EmailAlreadyUsedException.class);
        assertThatThrownBy(() -> service.createUser("admin", "nope", "X", AdminRole.USER))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> service.createUser("admin", "x@festdescans.com", " ", AdminRole.USER))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> service.updateUser("admin", "user", "admin@festdescans.com", null, null))
                .isInstanceOf(EmailAlreadyUsedException.class);
    }

    @Test
    void usersCannotManageUsers() {
        assertThatThrownBy(() -> service.listUsers("user")).isInstanceOf(AdminRoleRequiredException.class);
        assertThatThrownBy(() -> service.createUser("user", "x@festdescans.com", "X", AdminRole.ADMIN))
                .isInstanceOf(AdminRoleRequiredException.class);
        assertThatThrownBy(() -> service.updateUser("user", "user", null, null, AdminRole.ADMIN))
                .isInstanceOf(AdminRoleRequiredException.class);
        assertThatThrownBy(() -> service.resetPassword("user", "admin")).isInstanceOf(AdminRoleRequiredException.class);
        assertThatThrownBy(() -> service.deleteUser("user", "admin")).isInstanceOf(AdminRoleRequiredException.class);
        assertThatThrownBy(() -> service.listUsers("deleted")).isInstanceOf(AdminRoleRequiredException.class);
        assertThat(db.admins).hasSize(2);
    }

    @Test
    void anAdminEditsOtherUsersIncludingTheirRole() {
        AdminUser updated = service.updateUser("admin", "user", "botiga@festdescans.com", "Botiga", AdminRole.ADMIN);

        assertThat(updated.email()).isEqualTo("botiga@festdescans.com");
        assertThat(updated.role()).isEqualTo(AdminRole.ADMIN);
        assertThat(service.updateUser("admin", "admin", "me@festdescans.com", "Me", AdminRole.ADMIN).email())
                .as("own email and name, same role").isEqualTo("me@festdescans.com");
        assertThatThrownBy(() -> service.updateUser("admin", "nope", null, "X", null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void anAdminResetsOtherPasswordsAndEndsTheirSessions() {
        String temporary = service.resetPassword("admin", "user");

        assertThat(temporary).isEqualTo("temp-password-1");
        assertThat(db.admins.get("user").passwordHash()).isEqualTo("hash:temp-password-1");
        assertThat(db.admins.get("user").passwordChangedAt()).isEqualTo(NOW);
        assertThatThrownBy(() -> service.resetPassword("admin", "nope")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void anAdminDeletesOtherUsers() {
        service.deleteUser("admin", "user");

        assertThat(db.admins).containsOnlyKeys("admin");
        assertThatThrownBy(() -> service.deleteUser("admin", "user")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void anAdminCannotDeleteDemoteOrResetThemselves() {
        assertThatThrownBy(() -> service.deleteUser("admin", "admin"))
                .isInstanceOfSatisfying(NotOnYourselfException.class,
                        e -> assertThat(e.action()).isEqualTo(NotOnYourselfException.Action.DELETE));
        assertThatThrownBy(() -> service.updateUser("admin", "admin", null, null, AdminRole.USER))
                .isInstanceOfSatisfying(NotOnYourselfException.class,
                        e -> assertThat(e.action()).isEqualTo(NotOnYourselfException.Action.CHANGE_ROLE));
        assertThatThrownBy(() -> service.resetPassword("admin", "admin"))
                .isInstanceOf(NotOnYourselfException.class);
        assertThat(db.admins.get("admin").role()).isEqualTo(AdminRole.ADMIN);
    }
}
