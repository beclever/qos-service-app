package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_INCORRECT_CONFIG;
import static com.vincent.sep.common.api.compatibility.code.CommonReasonCode.BACKEND_SERVICE_ERROR;

.ees.common.oam.log.LogFloodPreventionHelper;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.configuration.NefConfiguration;
import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NefConfigValidator {

  private static final String LOG_INCORRECT_NEF_API_ROOTS =
      "incorrect NEF api roots of configuration";

  public void validateNefApiRoots(List<String> apiRoots) {
    if (Op.empty(apiRoots)) {
      warnLogIfPossible(LOG_INCORRECT_NEF_API_ROOTS);
      throw constructNefUnavailableException();
    }
  }

  public void validateNefConsumerId(String consumerId, String consumerIdErrMsg) {
    if (Op.empty(consumerId)) {
      warnLogIfPossible(consumerIdErrMsg);
      throw constructNefUnavailableException();
    }
  }

  public <T> T validateNefConfigurationApiRootsAvailable(T request) {
    if (!NefConfiguration.isNefConfigurationApiRootsAvailable()) {
      warnLogIfPossible(LOG_INCORRECT_NEF_API_ROOTS);
      throw constructNefUnavailableException();
    }
    return request;
  }

  private void warnLogIfPossible(String logErrMsg) {
    LogFloodPreventionHelper.printLogIfPossible(
        Constants.KEY_LOG_NEF_CONFIG, () -> log.warn(logErrMsg));
  }

  private BusinessException constructNefUnavailableException() {
    throw new BusinessException(BACKEND_SERVICE_ERROR, NEF_INCORRECT_CONFIG);
  }
}
