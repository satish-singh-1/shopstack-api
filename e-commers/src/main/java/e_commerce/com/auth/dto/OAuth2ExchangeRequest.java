package e_commerce.com.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OAuth2ExchangeRequest {

    @NotBlank(message = "Authorization exchange code is required")
    private String code;
}
