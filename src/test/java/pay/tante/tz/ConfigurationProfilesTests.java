package pay.tante.tz;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.StandardEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigurationProfilesTests {

	@TempDir
	Path configDirectory;

	@Test
	void devIsTheDefaultProfile() {
		StandardEnvironment environment = new StandardEnvironment();
		environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
		try (ConfigurableApplicationContext context = new SpringApplicationBuilder(ConfigOnly.class)
				.environment(environment)
				.web(WebApplicationType.NONE)
				.run(
				"--spring.config.location=classpath:/",
				"--DB_URL=jdbc:mysql://example/default")) {
			assertThat(context.getEnvironment().getActiveProfiles()).containsExactly("dev");
			assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
					.isEqualTo("jdbc:mysql://example/default");
		}
	}

	@Test
	void devProfileRetainsConfigurationOverrides() {
		try (ConfigurableApplicationContext context = run(
				"--spring.profiles.active=dev",
				"--DB_URL=jdbc:mysql://example/dev",
				"--tante.pay.ui.base.url=https://dev.example")) {
			assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
					.isEqualTo("jdbc:mysql://example/dev");
			assertThat(context.getEnvironment().getProperty("tante.pay.ui.base.url"))
					.isEqualTo("https://dev.example");
		}
	}

	@Test
	void productionProfileLoadsExternalConfigurationWithoutDevDefaults() throws IOException {
		Files.writeString(configDirectory.resolve("application-prod.yml"), """
				spring:
				  datasource:
				    url: jdbc:mysql://production.example/tante_pay
				    username: production-user
				    password: production-password
				tante:
				  pay:
				    ui:
				      base:
				        url: https://production.example
				""");

		try (ConfigurableApplicationContext context = run(
				"--ENVIRONMENT=prod",
				"--spring.config.additional-location=" + configDirectory.toUri())) {
			assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
					.isEqualTo("jdbc:mysql://production.example/tante_pay");
			assertThat(context.getEnvironment().getProperty("spring.datasource.username"))
					.isEqualTo("production-user");
			assertThat(context.getEnvironment().getProperty("spring.datasource.password"))
					.isEqualTo("production-password");
			assertThat(context.getEnvironment().getActiveProfiles()).containsExactly("prod");
			assertThat(context.getEnvironment().getProperty("tante.pay.ui.base.url"))
					.isEqualTo("https://production.example");
			assertThat(context.getEnvironment().getProperty("payment.provider.azampay.api.base.url"))
					.isEqualTo("https://sandbox.azampay.co.tz");
		}
	}

	@Test
	void productionUsesBundledSettingsAndCredentialOverrides() {
		try (ConfigurableApplicationContext context = run(
				"--spring.config.location=classpath:/",
				"--ENVIRONMENT=prod",
				"--DB_URL=jdbc:mysql://production.example/tante_pay",
				"--DB_USERNAME=test-user",
				"--DB_PASSWORD=test-password",
				"--TANTE_PAY_UI_BASE_URL=https://production.example",
				"--AZAM_PAY_ACCESS_KEY=test-api-key",
				"--AZAM_PAY_CLIENT_ID=test-client-id",
				"--AZAM_PAY_CLIENT_SECRET=test-client-secret")) {
			assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
					.isEqualTo("jdbc:mysql://production.example/tante_pay");
			assertThat(context.getEnvironment().getProperty("spring.datasource.username"))
					.isEqualTo("test-user");
			assertThat(context.getEnvironment().getProperty("spring.datasource.password"))
					.isEqualTo("test-password");
			assertThat(context.getEnvironment().getProperty("tante.pay.ui.base.url"))
					.isEqualTo("https://production.example");
			assertThat(context.getEnvironment().getProperty("payment.provider.azampay.api.key"))
					.isEqualTo("test-api-key");
			assertThat(context.getEnvironment().getProperty("payment.provider.azampay.api.client.id"))
					.isEqualTo("test-client-id");
			assertThat(context.getEnvironment().getProperty("payment.provider.azampay.api.client.secret"))
					.isEqualTo("test-client-secret");
		}
	}

	private ConfigurableApplicationContext run(String... args) {
		return new SpringApplicationBuilder(ConfigOnly.class)
				.web(WebApplicationType.NONE)
				.run(args);
	}

	@Configuration(proxyBeanMethods = false)
	static class ConfigOnly {
	}
}
