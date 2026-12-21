package pay.tante.tz;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
	"spring.datasource.url=jdbc:h2:mem:tantepay;MODE=MySQL;DB_CLOSE_DELAY=-1",
	"spring.datasource.username=sa",
	"spring.datasource.password=",
	"spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
	"spring.jpa.hibernate.ddl-auto=create-drop",
	"tante.pay.url=http://localhost:4179",
	"payment.provider.azampay.api.key=test-api-key",
	"payment.provider.azampay.api.client.id=test-client-id",
	"payment.provider.azampay.api.client.secret=test-client-secret"
})
@ActiveProfiles("dev")
class ApplicationTests {

	@Test
	void contextLoads() {
	}

}
