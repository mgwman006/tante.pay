package pay.tante.tz.services.gateways;

import org.springframework.stereotype.Component;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenData;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayTokenResponse;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class AzamPayTokenManager {

  private final AzamPayAuthenticationService authenticationClient;

  private String accessToken;
  private Instant expiresAt;

  private static final long REFRESH_BUFFER_MINUTES = 5;

  public AzamPayTokenManager(AzamPayAuthenticationService authenticationClient)
  {
    this.authenticationClient = authenticationClient;
  }

  public synchronized String getAccessToken()
  {
    if (isTokenValid())
    {
      return accessToken;
    }

    AzamPayTokenResponse response = authenticationClient.generateToken();

    if (response == null
      || !response.success()
      || response.data() == null
      || response.data().accessToken() == null
      || response.data().expire() == null)
    {
      throw new IllegalStateException(
        "Unable to generate AzamPay access token"
      );
    }

    AzamPayTokenData tokenData = response.data();

    this.accessToken = tokenData.accessToken();
    this.expiresAt = tokenData.expire();

    return this.accessToken;
  }

  private boolean isTokenValid()
  {
    return accessToken != null
      && expiresAt != null
      && Instant.now().isBefore(
      expiresAt.minus(
        REFRESH_BUFFER_MINUTES,
        ChronoUnit.MINUTES
      )
    );
  }
}
