package pay.tante.tz.configs.azampay;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment.provider.azampay")
public record AzamPayProperties(
  App app,
  Api api)
{
  public record App(String name)
  {
  }

  public record Api(String key, Url base, Url auth, Url disbursement, Client client)
  {
  }

  public record Url(String url)
  {
  }

  public record Client(String id, String secret)
  {
  }
}
