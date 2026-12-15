package e_commerce.com.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SessionResponse {
    private Long id;
    private String deviceInfo;
    private String ipAddress;
    private Instant createdAt;
    private Instant expiryDate;
}
