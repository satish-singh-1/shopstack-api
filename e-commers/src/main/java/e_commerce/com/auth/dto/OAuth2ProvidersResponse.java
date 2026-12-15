package e_commerce.com.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class OAuth2ProvidersResponse {
    private boolean google;
    private boolean github;
}
