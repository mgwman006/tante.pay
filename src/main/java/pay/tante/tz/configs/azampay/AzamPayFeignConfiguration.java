package pay.tante.tz.configs.azampay;

import feign.Retryer;
import org.springframework.context.annotation.Bean;

public class AzamPayFeignConfiguration {

  @Bean
  public Retryer azamPayRetryer()
  {
    return Retryer.NEVER_RETRY;
  }
}
