package pay.tante.tz.enums;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum TransferType
{
  SWIFT("SWIFT"),
  SEPA("SEPA"),
  @JsonProperty("SendMoney")
  SEND_MONEY("SendMoney");

  private final String value;

  TransferType(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }
}
