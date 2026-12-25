package pay.tante.tz.services.gateways;

import org.springframework.stereotype.Service;
import pay.tante.tz.clients.gateways.azampay.AzamPayDisbursementFeignClient;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayDisbursementRequest;
import pay.tante.tz.models.dtos.providers.azampay.AzamPayDisbursementResponse;

@Service
public class AzamPayDisbursementService
{
  private final AzamPayDisbursementFeignClient client;
  private final AzamPayTokenManager tokenManager;

  public AzamPayDisbursementService(
    AzamPayDisbursementFeignClient client,
    AzamPayTokenManager tokenManager)
  {
    this.client = client;
    this.tokenManager = tokenManager;
  }

  public AzamPayDisbursementResponse disburse(AzamPayDisbursementRequest request)
  {
    return client.disburse("Bearer " + tokenManager.getAccessToken(), request);
  }

  public AzamPayDisbursementResponse getTransactionStatus(String pgReferenceId, String bankName)
  {
    return client.getTransactionStatus("Bearer " + tokenManager.getAccessToken(), pgReferenceId, bankName);
  }
}
