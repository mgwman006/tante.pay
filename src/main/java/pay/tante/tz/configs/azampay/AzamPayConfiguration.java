package pay.tante.tz.configs.azampay;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;
import pay.tante.tz.providers.azampay.AzamPayAuthenticationFeignClient;
import pay.tante.tz.providers.azampay.AzamPayCheckoutFeignClient;

@Configuration
@EnableConfigurationProperties(AzamPayProperties.class)
@EnableFeignClients(clients = {AzamPayAuthenticationFeignClient.class, AzamPayCheckoutFeignClient.class})
public class AzamPayConfiguration {
}
