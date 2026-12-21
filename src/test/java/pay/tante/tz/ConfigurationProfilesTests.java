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
	void devProfileRetainsEnvironmentOverrides() {
		try (ConfigurableApplicationContext context = run(
				"--spring.profiles.active=dev",
				"--DB_URL=jdbc:mysql://example/dev",
				"--TANTE_PAY_URL=https://dev.example")) {
			assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
					.isEqualTo("jdbc:mysql://example/dev");
			assertThat(context.getEnvironment().getProperty("tante.pay.url"))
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
			assertThat(context.getEnvironment().getProperty("tante.pay.url"))
					.isEqualTo("https://production.example");
			assertThat(context.getEnvironment().getProperty("payment.provider.tigo_pesa.url"))
					.isEqualTo("https://tigo-pesa.example.invalid");
		}
	}

	@Test
	void productionUsesBundledSettingsAndCredentialOverrides() {
		try (ConfigurableApplicationContext context = run(
				"--spring.config.location=classpath:/",
				"--ENVIRONMENT=prod",
				"--DB_USERNAME=test-user",
				"--DB_PASSWORD=test-password",
				"--TIGO_PESA_USERNAME=provider-user",
				"--TIGO_PESA_PASSWORD=provider-password")) {
			assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
					.isEqualTo("jdbc:mysql://database.example.invalid:3306/tante_pay");
			assertThat(context.getEnvironment().getProperty("spring.datasource.username"))
					.isEqualTo("test-user");
			assertThat(context.getEnvironment().getProperty("spring.datasource.password"))
					.isEqualTo("test-password");
			assertThat(context.getEnvironment().getProperty("tante.pay.url"))
					.isEqualTo("https://tante-pay.example.invalid");
			assertThat(context.getEnvironment().getProperty("payment.provider.tigo_pesa.username"))
					.isEqualTo("provider-user");
			assertThat(context.getEnvironment().getProperty("payment.provider.tigo_pesa.password"))
					.isEqualTo("provider-password");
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
