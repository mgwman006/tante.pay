package pay.tante.tz.models.dtos.providers.azampay;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AzamPayPaymentPartner(
  String id,
  String logoUrl,
  String partnerName,
  Integer provider,
  String vendorName,
  String paymentVendorId,
  String paymentPartnerId,
  String paymentAcknowledgmentRoute,
  String currency,
  String status,
  String vendorType,
  String partnerType
) {
}
