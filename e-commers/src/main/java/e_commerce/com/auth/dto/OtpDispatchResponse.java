package e_commerce.com.auth.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OtpDispatchResponse {
    private String message;
    private String devPreviewOtp;
}
