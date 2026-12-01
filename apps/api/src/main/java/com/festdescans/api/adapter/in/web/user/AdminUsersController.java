package com.festdescans.api.adapter.in.web.user;

import com.festdescans.api.adapter.in.web.common.Validation;
import com.festdescans.api.application.port.in.ManageAdminUsersUseCase;
import com.festdescans.api.domain.admin.AdminRole;
import com.festdescans.api.domain.admin.AdminUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Back-office users. Every endpoint needs role ADMIN (checked by the use case against the database: 403). */
@RestController
@RequestMapping("/api/admin/users")
class AdminUsersController {

    private final ManageAdminUsersUseCase users;

    AdminUsersController(ManageAdminUsersUseCase users) {
        this.users = users;
    }

    record UserResponse(String id, String email, String name, AdminRole role, Instant createdAt) {

        static UserResponse from(AdminUser a) {
            return new UserResponse(a.id(), a.email(), a.name(), a.role(), a.createdAt());
        }
    }

    record CreateUserRequest(
            @NotNull @Pattern(regexp = Validation.EMAIL) String email,
            @NotNull @Size(min = 1, max = AdminUser.MAX_NAME_LENGTH) String name,
            @NotNull AdminRole role) {
    }

    record UpdateUserRequest(
            @Pattern(regexp = Validation.EMAIL) String email,
            @Size(min = 1, max = AdminUser.MAX_NAME_LENGTH) String name,
            AdminRole role) {
    }

    /** The temporary password is only ever returned here and by reset-password: show it once. */
    record CreatedUserResponse(UserResponse user, String temporaryPassword) {
    }

    record TemporaryPasswordResponse(String temporaryPassword) {
    }

    @GetMapping
    List<UserResponse> list(@AuthenticationPrincipal Jwt token) {
        return users.listUsers(token.getSubject()).stream().map(UserResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedUserResponse create(@AuthenticationPrincipal Jwt token, @RequestBody @Valid CreateUserRequest body) {
        var created = users.createUser(token.getSubject(), body.email(), body.name(), body.role());
        return new CreatedUserResponse(UserResponse.from(created.user()), created.temporaryPassword());
    }

    /** Partial: omitted fields are kept. An admin can't change their own role. */
    @PutMapping("/{id}")
    UserResponse update(@AuthenticationPrincipal Jwt token, @PathVariable String id,
            @RequestBody @Valid UpdateUserRequest body) {
        return UserResponse.from(users.updateUser(token.getSubject(), id, body.email(), body.name(), body.role()));
    }

    /** Generates a temporary password and ends the user's sessions. Not for yourself (use Mi cuenta). */
    @PostMapping("/{id}/reset-password")
    TemporaryPasswordResponse resetPassword(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        return new TemporaryPasswordResponse(users.resetPassword(token.getSubject(), id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt token, @PathVariable String id) {
        users.deleteUser(token.getSubject(), id);
    }
}
