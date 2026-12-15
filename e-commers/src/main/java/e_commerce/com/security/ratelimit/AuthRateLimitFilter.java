package e_commerce.com.security.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import e_commerce.com.common.response.ApiResponse;
import e_commerce.com.common.util.ClientRequestUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final Set<String> RATE_LIMITED_AUTH_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            "/api/auth/verify-email",
            "/api/auth/resend-verification",
            "/api/auth/oauth2/exchange"
    );

    private final ObjectMapper objectMapper;
    private final Map<String, WindowBucket> buckets = new ConcurrentHashMap<>();

    @Value("${app.rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${app.rate-limit.auth-requests-per-minute:30}")
    private int maxRequestsPerMinute;

    @Value("${app.security.trust-forward-headers:false}")
    private boolean trustForwardHeaders;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!rateLimitEnabled || !"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        return !RATE_LIMITED_AUTH_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String clientKey = ClientRequestUtils.extractClientIp(request, trustForwardHeaders)
                + ":" + request.getRequestURI();
        long now = System.currentTimeMillis();

        WindowBucket bucket = buckets.compute(clientKey, (key, existing) -> {
            if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
                return new WindowBucket(now);
            }
            return existing;
        });

        if (bucket.count.incrementAndGet() > maxRequestsPerMinute) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(
                    response.getWriter(),
                    new ApiResponse<>(false, "Too many authentication attempts. Please try again later.", null)
            );
            return;
        }

        // Opportunistic cleanup to keep map bounded
        if (buckets.size() > 10_000) {
            buckets.entrySet().removeIf(entry -> now - entry.getValue().windowStartMs >= WINDOW_MS);
        }

        filterChain.doFilter(request, response);
    }

    private static final class WindowBucket {
        final long windowStartMs;
        final AtomicInteger count = new AtomicInteger(0);

        WindowBucket(long windowStartMs) {
            this.windowStartMs = windowStartMs;
        }
    }
}
