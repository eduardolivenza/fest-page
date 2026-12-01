package com.festdescans.api.adapter.in.web.auth;

import com.festdescans.api.adapter.in.web.common.Validation;
import com.festdescans.api.adapter.in.web.error.ErrorResponse;
import com.festdescans.api.adapter.in.web.security.AdminTokens;
import com.festdescans.api.application.port.in.AuthenticateAdminUseCase;
import com.festdescans.api.application.port.in.ManageOwnAccountUseCase;
import com.festdescans.api.domain.admin.AdminPassword;
import com.festdescans.api.domain.admin.AdminRole;
import com.festdescans.api.domain.admin.AdminUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login and the logged-in user's own account (any role). */
@RestController
@RequestMapping("/api/admin/auth")
class AdminAuthController {

    private final AuthenticateAdminUseCase auth;
    private final ManageOwnAccountUseCase account;
    private final AdminTokens tokens;

    AdminAuthController(AuthenticateAdminUseCase auth, ManageOwnAccountUseCase account, AdminTokens tokens) {
        this.auth = auth;
        this.account = account;
        this.tokens = tokens;
    }

    record LoginRequest(@NotNull @Pattern(regexp = Validation.EMAIL) String email, @NotEmpty String password) {
    }

    /** Also the answer to a password or profile change: the new token replaces the old one. */
    record LoginResponse(String token, UserResponse user) {
    }

    record UserResponse(String id, String email, String name, AdminRole role) {

        static UserResponse from(AdminUser a) {
            return new UserResponse(a.id(), a.email(), a.name(), a.role());
        }
    }

    record MeResponse(String id, String email, String name, AdminRole role, Instant createdAt) {
    }

    record ChangePasswordRequest(
            @NotEmpty String currentPassword,
            @NotNull @Size(min = AdminPassword.MIN_LENGTH, max = AdminPassword.MAX_LENGTH) String newPassword) {
    }

    record UpdateProfileRequest(
            @NotEmpty String currentPassword,
            @Pattern(regexp = Validation.EMAIL) String email,
            @Size(min = 1, max = AdminUser.MAX_NAME_LENGTH) String name) {
    }

    /** Never says whether the email exists: invalid input, unknown user and wrong password look alike. */
    @PostMapping("/login")
    ResponseEntity<?> login(@RequestBody @Valid LoginRequest body, BindingResult validation) {
        if (validation.hasErrors()) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Invalid credentials"));
        }
        return ResponseEntity.ok(session(auth.authenticate(body.email(), body.password())));
    }

    @GetMapping("/me")
    ResponseEntity<?> me(@AuthenticationPrincipal Jwt token) {
        return auth.findAdmin(token.getSubject())
                .<ResponseEntity<?>>map(a -> ResponseEntity.ok(
                        new MeResponse(a.id(), a.email(), a.name(), a.role(), a.createdAt())))
                // The token outlived its user: make the admin app log in again.
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse("Unauthorized")));
    }

    /**
     * A wrong current password is a 400, not a 401: the admin app logs out on any 401. Ends the user's other
     * sessions; the response carries the new token for this one.
     */
    @PostMapping("/password")
    LoginResponse changePassword(@AuthenticationPrincipal Jwt token, @RequestBody @Valid ChangePasswordRequest body) {
        return session(account.changePassword(token.getSubject(), body.currentPassword(), body.newPassword()));
    }

    /** Own email and/or name; needs the current password. */
    @PutMapping("/me")
    LoginResponse updateProfile(@AuthenticationPrincipal Jwt token, @RequestBody @Valid UpdateProfileRequest body) {
        return session(account.updateProfile(token.getSubject(), body.currentPassword(), body.email(), body.name()));
    }

    private LoginResponse session(AdminUser user) {
        return new LoginResponse(tokens.issue(user), UserResponse.from(user));
    }
}
