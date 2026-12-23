package pay.tante.tz.models.dtos.providers.azampay;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record AzamPayTokenData(
  String accessToken,

  @JsonFormat(shape = JsonFormat.Shape.STRING)
  Instant expire
)
{
}