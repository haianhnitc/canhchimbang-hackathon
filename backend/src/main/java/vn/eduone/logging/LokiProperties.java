package vn.eduone.logging;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "loki")
public class LokiProperties {

    private boolean enabled = false;
    private String url;
    private String pushPath = "/loki/api/v1/push";
    private String tenantId;
    private String environment = "local";
}
