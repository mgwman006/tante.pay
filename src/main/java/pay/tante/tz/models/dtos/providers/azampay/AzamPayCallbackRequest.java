package pay.tante.tz.models.dtos.providers.azampay;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

public record AzamPayCallbackRequest(

  String message,

  String user,

  String password,

  String clientId,

  String transactionstatus,

  @JsonProperty("operator")
  String operator,

  String reference,

  String externalreference,

  String utilityref,

  String amount,

  String transid,

  String msisdn,

  String mnoreference,

  String submerchantAcc,

  Map<String, Object> additionalProperties,

  String signature
) {}
