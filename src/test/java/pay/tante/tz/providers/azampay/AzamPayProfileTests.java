package pay.tante.tz.providers.azampay;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import pay.tante.tz.configs.azampay.AzamPayProperties;

import static org.assertj.core.api.Assertions.assertThat;

class AzamPayProfileTests {

  @ParameterizedTest
  @CsvSource({"dev, Tante", "prod, Tante"})
  void bindsBundledProfile(String profile, String appName) {
    try (ConfigurableApplicationContext context = new SpringApplicationBuilder(TestConfiguration.class)
      .web(WebApplicationType.NONE)
      .run(
        "--spring.config.location=classpath:/",
        "--spring.profiles.active=" + profile,
        "--AZAM_PAY_ACCESS_KEY=test-api-key",
        "--AZAM_PAY_CLIENT_ID=test-client",
        "--AZAM_PAY_CLIENT_SECRET=test-secret"
      )) {
      AzamPayProperties properties = context.getBean(AzamPayProperties.class);
      assertThat(properties.app().name()).isEqualTo(appName);
      assertThat(properties.api().key()).isEqualTo("test-api-key");
      assertThat(properties.api().client().id()).isEqualTo("test-client");
      assertThat(properties.api().client().secret()).isEqualTo("test-secret");
      assertThat(properties.api().base().url()).isEqualTo("https://sandbox.azampay.co.tz");
      assertThat(properties.api().auth().url()).isEqualTo("https://authenticator-sandbox.azampay.co.tz");
      assertThat(properties.api().disbursement().url())
        .isEqualTo("https://api-disbursement-sandbox.azampay.co.tz");
    }
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(AzamPayProperties.class)
  static class TestConfiguration {
  }
}
