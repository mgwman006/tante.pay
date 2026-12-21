package pay.tante.tz.configs.azampay;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class AzamPayHttpConfiguration {

  @Bean
  public RestClient azamPayAuthClient(
    RestClient.Builder builder,
    AzamPayProperties properties
  ) {
    return builder
      .baseUrl(properties.authUrl())
      .build();
  }

  @Bean
  public RestClient azamPayClient(
    RestClient.Builder builder,
    AzamPayProperties properties
  ) {
    return builder
      .baseUrl(properties.baseUrl())
      .build();
  }
}
