package com.aarah.backend.security;

/**
 * Converts DB role names (e.g. {@code ADMIN}, {@code USER}) into Spring Security authorities.
 * <p>
 * Compatible with:
 * <ul>
 *     <li>{@code hasRole("ADMIN")} — checks for authority {@code ROLE_ADMIN}</li>
 *     <li>{@code hasAuthority("ROLE_ADMIN")} — exact match</li>
 * </ul>
 */
public final class RoleAuthorityMapper {

    private static final String ROLE_PREFIX = "ROLE_";

    private RoleAuthorityMapper() {
    }

    /**
     * @param roleName stored role (e.g. {@code ADMIN}, {@code USER}, {@code ROLE_ADMIN}, {@code admin}); null/blank → {@code ROLE_USER}
     * @return a single authority string, always {@code ROLE_*} with no duplicate prefix
     */
    public static String mapToAuthority(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return ROLE_PREFIX + "USER";
        }
        String r = roleName.trim();
        String body;
        if (r.length() >= ROLE_PREFIX.length()
                && r.regionMatches(true, 0, ROLE_PREFIX, 0, ROLE_PREFIX.length())) {
            body = r.substring(ROLE_PREFIX.length()).trim();
        } else {
            body = r;
        }
        if (body.isEmpty()) {
            return ROLE_PREFIX + "USER";
        }
        return ROLE_PREFIX + body.toUpperCase();
    }
}
