package com.vti.ordertracking.security;

import com.vti.ordertracking.exception.BusinessException;
import com.vti.ordertracking.exception.ErrorCode;
import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<String> currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.ofNullable(authentication.getName());
    }

    public static String requireCurrentUserId() {
        return currentUserId().orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED));
    }
}
