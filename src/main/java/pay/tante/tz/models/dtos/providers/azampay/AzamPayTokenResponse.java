package pay.tante.tz.models.dtos.providers.azampay;


import com.fasterxml.jackson.databind.JsonNode;

public record AzamPayTokenResponse(
  JsonNode data,
  String message,
  boolean success,
  Integer statusCode
) {
}
