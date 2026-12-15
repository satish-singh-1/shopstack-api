package e_commerce.com.common.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Shared helpers for extracting client metadata without blindly trusting spoofable proxy headers.
 */
public final class ClientRequestUtils {

    private ClientRequestUtils() {
    }

    public static String extractClientIp(HttpServletRequest request, boolean trustForwardHeaders) {
        if (trustForwardHeaders) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }

    public static String extractUserAgent(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        return (ua != null && !ua.isBlank()) ? ua : "Web Browser";
    }
}
