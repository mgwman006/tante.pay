package pay.tante.tz.providers.azampay;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import feign.RetryableException;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import pay.tante.tz.configs.azampay.AzamPayConfiguration;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayCheckoutResponse;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayPaymentPartner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = AzamPayFeignIntegrationTests.TestConfiguration.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AzamPayFeignIntegrationTests {

  private static final ConcurrentLinkedQueue<ReceivedRequest> AUTH_REQUESTS = new ConcurrentLinkedQueue<>();
  private static final ConcurrentLinkedQueue<ReceivedRequest> CHECKOUT_REQUESTS = new ConcurrentLinkedQueue<>();
  private static final AtomicReference<StubResponse> AUTH_RESPONSE = new AtomicReference<>();
  private static final AtomicReference<StubResponse> CHECKOUT_RESPONSE = new AtomicReference<>();
  private static final HttpServer AUTH_SERVER = startServer(AUTH_REQUESTS, AUTH_RESPONSE);
  private static final HttpServer CHECKOUT_SERVER = startServer(CHECKOUT_REQUESTS, CHECKOUT_RESPONSE);
  private static final ObjectMapper JSON = new ObjectMapper();

  private final AzamPayCheckoutClient checkoutClient;

  @Autowired
  AzamPayFeignIntegrationTests(AzamPayCheckoutClient checkoutClient) {
    this.checkoutClient = checkoutClient;
  }

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("payment.provider.azampay.api.auth.url", () -> url(AUTH_SERVER));
    registry.add("payment.provider.azampay.api.base.url", () -> url(CHECKOUT_SERVER));
    registry.add("payment.provider.azampay.app.name", () -> "test-app");
    registry.add("payment.provider.azampay.api.key", () -> "test-api-key");
    registry.add("payment.provider.azampay.api.client.id", () -> "test-client");
    registry.add("payment.provider.azampay.api.client.secret", () -> "test-secret");
  }

  @BeforeEach
  void resetStubs() {
    AUTH_REQUESTS.clear();
    CHECKOUT_REQUESTS.clear();
    AUTH_RESPONSE.set(tokenResponse("test-token", Instant.now().plusSeconds(3600)));
    CHECKOUT_RESPONSE.set(new StubResponse(200, """
      {"transactionId":"transaction-1","message":"accepted","success":true}
      """));
  }

  @AfterAll
  static void stopServers() {
    AUTH_SERVER.stop(0);
    CHECKOUT_SERVER.stop(0);
  }

  @Test
  void sendsConfiguredRequestsAndReusesToken() throws Exception {
    AzamPayCheckoutResponse response = checkoutClient.checkout(request());
    checkoutClient.checkout(request());

    assertThat(response.transactionId()).isEqualTo("transaction-1");
    assertThat(response.success()).isTrue();
    assertThat(AUTH_REQUESTS).hasSize(1);
    ReceivedRequest auth = AUTH_REQUESTS.remove();
    assertThat(auth.method()).isEqualTo("POST");
    assertThat(auth.path()).isEqualTo("/AppRegistration/GenerateToken");
    assertThat(auth.contentType()).startsWith("application/json");
    assertThat(JSON.readTree(auth.body())).isEqualTo(JSON.readTree("""
      {"appName":"test-app","clientId":"test-client","clientSecret":"test-secret"}
      """));

    assertThat(CHECKOUT_REQUESTS).hasSize(2);
    ReceivedRequest checkout = CHECKOUT_REQUESTS.remove();
    assertThat(checkout.method()).isEqualTo("POST");
    assertThat(checkout.path()).isEqualTo("/azampay/mno/checkout");
    assertThat(checkout.contentType()).startsWith("application/json");
    assertThat(checkout.authorization()).isEqualTo("Bearer test-token");
    assertThat(checkout.apiKey()).isEqualTo("test-api-key");
    JsonNode body = JSON.readTree(checkout.body());
    assertThat(body.get("accountNumber").asText()).isEqualTo("255700000000");
    assertThat(body.get("amount").decimalValue()).isEqualByComparingTo("100.50");
    assertThat(body.get("currency").asText()).isEqualTo("TZS");
    assertThat(body.get("externalId").asText()).isEqualTo("reference-1");
    assertThat(body.get("provider").asText()).isEqualTo("Airtel");
    assertThat(body.get("additionalProperties").get("note").asText()).isEqualTo("test");
  }

  @Test
  void refreshesTokensWithinTheFiveMinuteBuffer() {
    AUTH_RESPONSE.set(tokenResponse("short-lived", Instant.now().plusSeconds(240)));
    checkoutClient.checkout(request());

    AUTH_RESPONSE.set(tokenResponse("refreshed", Instant.now().plusSeconds(3600)));
    checkoutClient.checkout(request());

    assertThat(AUTH_REQUESTS).hasSize(2);
    assertThat(CHECKOUT_REQUESTS.remove().authorization()).isEqualTo("Bearer short-lived");
    assertThat(CHECKOUT_REQUESTS.remove().authorization()).isEqualTo("Bearer refreshed");
  }

  @Test
  void rejectsUnsuccessfulTokenResponses() {
    AUTH_RESPONSE.set(new StubResponse(200, """
      {"data":null,"message":"failed","success":false}
      """));

    assertThatThrownBy(() -> checkoutClient.checkout(request()))
      .isInstanceOf(IllegalStateException.class)
      .hasMessage("Unable to generate AzamPay access token");
    assertThat(AUTH_REQUESTS).hasSize(1);
    assertThat(CHECKOUT_REQUESTS).isEmpty();
  }

  @Test
  void exposesAuthenticationHttpErrorsWithoutRetry() {
    AUTH_RESPONSE.set(new StubResponse(503, "{}"));

    assertThatThrownBy(() -> checkoutClient.checkout(request()))
      .isInstanceOfSatisfying(RetryableException.class,
        exception -> assertThat(exception.status()).isEqualTo(503));
    assertThat(AUTH_REQUESTS).hasSize(1);
    assertThat(CHECKOUT_REQUESTS).isEmpty();
  }

  @Test
  void exposesCheckoutHttpErrorsWithoutRetry() {
    CHECKOUT_RESPONSE.set(new StubResponse(503, "{}"));

    assertThatThrownBy(() -> checkoutClient.checkout(request()))
      .isInstanceOfSatisfying(RetryableException.class,
        exception -> assertThat(exception.status()).isEqualTo(503));
    assertThat(AUTH_REQUESTS).hasSize(1);
    assertThat(CHECKOUT_REQUESTS).hasSize(1);
  }

  @Test
  void fetchesAndDecodesPartnersWithConfiguredAuthentication() throws Exception {
    String partners = """
      [{"id":"6ebafc56-6d4d-4265-a8d4-c0e1e7806c19","logoUrl":"https://example.com/logo",
        "partnerName":"Azampesa","provider":5,"vendorName":"Vendor",
        "paymentVendorId":"11aa305f-2da9-4b37-8cf4-479308aa6dbd",
        "paymentPartnerId":"08d997ae-1961-4c32-8b2f-e00f53003b00",
        "paymentAcknowledgmentRoute":"","currency":"TZS","status":"1",
        "vendorType":"seller","partnerType":"mno"}]
      """;
    CHECKOUT_RESPONSE.set(new StubResponse(200, partners));

    List<AzamPayPaymentPartner> response = checkoutClient.getPaymentPartners();
    assertThat(response).containsExactly(new AzamPayPaymentPartner(
      "6ebafc56-6d4d-4265-a8d4-c0e1e7806c19", "https://example.com/logo", "Azampesa", 5,
      "Vendor", "11aa305f-2da9-4b37-8cf4-479308aa6dbd",
      "08d997ae-1961-4c32-8b2f-e00f53003b00", "", "TZS", "1", "seller", "mno"
    ));
    JsonNode decoded = JSON.valueToTree(response);
    assertThat(decoded).isEqualTo(JSON.readTree(partners));

    ReceivedRequest request = CHECKOUT_REQUESTS.remove();
    assertThat(request.method()).isEqualTo("GET");
    assertThat(request.path()).isEqualTo("/api/v1/Partner/GetPaymentPartners");
    assertThat(request.authorization()).isEqualTo("Bearer " + "test-token");
    assertThat(request.apiKey()).isEqualTo("test-api-key");
    assertThat(request.body()).isEmpty();
    assertThat(AUTH_REQUESTS).hasSize(1);

    CHECKOUT_RESPONSE.set(new StubResponse(200, """
      {"transactionId":"transaction-1","message":"accepted","success":true}
      """));
    checkoutClient.checkout(request());
    assertThat(AUTH_REQUESTS).hasSize(1);
  }

  @Test
  void ignoresAdditionalPartnerFields() {
    CHECKOUT_RESPONSE.set(new StubResponse(200, """
      [{"id":"partner-id","partnerName":"Partner","provider":5,"additionalField":"value"}]
      """));

    assertThat(checkoutClient.getPaymentPartners()).singleElement()
      .satisfies(partner -> {
        assertThat(partner.id()).isEqualTo("partner-id");
        assertThat(partner.partnerName()).isEqualTo("Partner");
        assertThat(partner.provider()).isEqualTo(5);
      });
  }

  @Test
  void exposesPartnerHttpErrorsWithoutRetry() {
    CHECKOUT_RESPONSE.set(new StubResponse(503, "{}"));

    assertThatThrownBy(() -> checkoutClient.getPaymentPartners())
      .isInstanceOfSatisfying(RetryableException.class,
        exception -> assertThat(exception.status()).isEqualTo(503));
    assertThat(AUTH_REQUESTS).hasSize(1);
    assertThat(CHECKOUT_REQUESTS).hasSize(1);
  }

  @Test
  void rejectsMalformedPartnerResponses() {
    CHECKOUT_RESPONSE.set(new StubResponse(200, "{\"unexpected\":\"object\"}"));

    assertThatThrownBy(() -> checkoutClient.getPaymentPartners())
      .isInstanceOf(feign.FeignException.class);
  }

  private static AzamPayCheckoutRequest request() {
    return new AzamPayCheckoutRequest(
      "255700000000", new BigDecimal("100.50"), "TZS", "reference-1", "Airtel", Map.of("note", "test")
    );
  }

  private static StubResponse tokenResponse(String token, Instant expiresAt) {
    return new StubResponse(200, """
      {"data":{"accessToken":"%s","expire":"%s"},"success":true}
      """.formatted(token, expiresAt));
  }

  private static HttpServer startServer(
    ConcurrentLinkedQueue<ReceivedRequest> requests, AtomicReference<StubResponse> response
  ) {
    try {
      HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      server.createContext("/", exchange -> handle(exchange, requests, response.get()));
      server.start();
      return server;
    } catch (IOException exception) {
      throw new ExceptionInInitializerError(exception);
    }
  }

  private static void handle(
    HttpExchange exchange, ConcurrentLinkedQueue<ReceivedRequest> requests, StubResponse response
  ) throws IOException {
    try (exchange) {
      requests.add(new ReceivedRequest(
        exchange.getRequestMethod(),
        exchange.getRequestURI().getPath(),
        exchange.getRequestHeaders().getFirst("Content-Type"),
        exchange.getRequestHeaders().getFirst("Authorization"),
        exchange.getRequestHeaders().getFirst("X-API-Key"),
        new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
      ));
      byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "application/json");
      exchange.getResponseHeaders().set("Retry-After", "1");
      exchange.sendResponseHeaders(response.status(), body.length);
      exchange.getResponseBody().write(body);
    }
  }

  private static String url(HttpServer server) {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  private record StubResponse(int status, String body) {
  }

  private record ReceivedRequest(
    String method, String path, String contentType, String authorization, String apiKey, String body
  ) {
  }

  @Configuration(proxyBeanMethods = false)
  @EnableAutoConfiguration
  @Import({AzamPayConfiguration.class, AzamPayAuthenticationClient.class,
    AzamPayTokenManager.class, AzamPayCheckoutClient.class})
  static class TestConfiguration {
  }
}
