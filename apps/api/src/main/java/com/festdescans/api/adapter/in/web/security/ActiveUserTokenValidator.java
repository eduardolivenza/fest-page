package com.festdescans.api.adapter.in.web.security;

import com.festdescans.api.application.port.in.AuthenticateAdminUseCase;
import com.festdescans.api.domain.admin.AdminUser;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Tokens are only valid while their user exists and carry the user's current {@code passwordChangedAt}
 * (claim {@code pwc}, epoch ms; absent while it is null, as in tokens issued before V4): deleting a user or
 * changing/resetting a password ends their sessions at once, not when the 8h token expires. Exact, so it doesn't
 * depend on {@code iat} having whole seconds. One primary-key lookup per back-office request.
 */
final class ActiveUserTokenValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error REVOKED =
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "The user no longer exists or changed password", null);

    private final AuthenticateAdminUseCase users;

    ActiveUserTokenValidator(AuthenticateAdminUseCase users) {
        this.users = users;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Optional<AdminUser> user = users.findAdmin(token.getSubject());
        if (user.isEmpty() || !Objects.equals(tokenPasswordChangedAt(token), millis(user.get().passwordChangedAt()))) {
            return OAuth2TokenValidatorResult.failure(REVOKED);
        }
        return OAuth2TokenValidatorResult.success();
    }

    private static Long tokenPasswordChangedAt(Jwt token) {
        Object claim = token.getClaims().get(AdminTokens.PASSWORD_CHANGED_AT);
        return claim instanceof Number n ? n.longValue() : null;
    }

    private static Long millis(Instant instant) {
        return instant == null ? null : instant.toEpochMilli();
    }
}
