package pay.tante.tz.enums;

public enum Currency {
  TZS("Tanzanian Shilling"),
  USD("United States Dollar");

  private final String displayName;

  Currency(String displayName)
  {
    this.displayName = displayName;
  }

  public String getDisplayName()
  {
    return displayName;
  }
}
