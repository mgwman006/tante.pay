package pay.tante.tz.models.dtos.providers.azampay;

import java.math.BigDecimal;
import java.util.Map;
import pay.tante.tz.enums.TransferType;

public record AzamPayDisbursementRequest(
  Account source,
  Account destination,
  TransferDetails transferDetails,
  String externalReferenceId,
  Map<String, Object> additionalProperties,
  String checksum,
  String remarks
) {
  public record Account(
    String countryCode,
    String fullName,
    String bankName,
    String accountNumber,
    String currency
  ) {
  }

  public record TransferDetails(
    TransferType type,
    BigDecimal amount,
    long dateInEpoch
  ) {
  }
}
