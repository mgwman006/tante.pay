package pay.tante.tz.configs.azampay;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;
import pay.tante.tz.clients.gateways.azampay.AzamPayAuthenticationFeignClient;
import pay.tante.tz.clients.gateways.azampay.AzamPayCheckoutFeignClient;
import pay.tante.tz.clients.gateways.azampay.AzamPayDisbursementFeignClient;

@Configuration
@EnableConfigurationProperties(AzamPayProperties.class)
@EnableFeignClients(clients = {
  AzamPayAuthenticationFeignClient.class,
  AzamPayCheckoutFeignClient.class,
  AzamPayDisbursementFeignClient.class
})
public class AzamPayConfiguration {
}
