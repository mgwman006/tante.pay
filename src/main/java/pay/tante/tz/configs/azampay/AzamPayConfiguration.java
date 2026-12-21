package pay.tante.tz.configs.azampay;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AzamPayProperties.class)
public class AzamPayConfiguration {
}
