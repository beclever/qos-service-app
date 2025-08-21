
package com.vincent.sessionwithqos.common.exception;

.ees.common.api.model.InvalidParam;
.ees.common.api.model.ProblemDetails;
.ees.common.util.GsonUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.model.HttpErrorResponse;
import com.vincent.sep.common.api.compatibility.code.internal.InternalCode;
import com.vincent.sep.common.api.compatibility.code.internal.InternalCodeUtil;
import com.vincent.sep.common.api.compatibility.code.status.HttpStatusUtil;
import com.vincent.sep.common.api.compatibility.code.status.StatusCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class HttpErrorResponseBuilder {

  private static final String DEFAULT_PROBLEM_TYPE = "about:blank";
  private static final String REASONCODE_LOCAL_CONDITION = "qos";

  public HttpErrorResponse build(BusinessException exception) {
    log.debug("Build problemDetails response, reasonCode: {}, error: {}.",
        exception.getReasonCodeValue(), exception.getMessage());

    HttpErrorResponse response = new HttpErrorResponse();
    InternalCode internalCode = getInternalCode(exception);
    StatusCode statusCode = this.getStatusCode(exception);
    HttpStatus configuredHttpStatus = statusCode.getHttpStatus();
    if (configuredHttpStatus == null) {
      configuredHttpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    response.setHttpStatus(configuredHttpStatus);
    ProblemDetails problemDetails =
        this.buildProblemDetails(internalCode, exception, statusCode, configuredHttpStatus);

    if (log.isDebugEnabled()) {
      log.debug("ProblemDetails: {}", GsonUtil.toString(problemDetails));
    }
    response.setProblemDetails(problemDetails);

    return response;
  }

  public static InternalCode getInternalCode(BusinessException exception) {
    return InternalCodeUtil.getInternalCodeSpecific(null, exception.getReasonCode(),
            REASONCODE_LOCAL_CONDITION);
  }

  private StatusCode getStatusCode(BusinessException exception) {
    return HttpStatusUtil.getStatusCodeSpecific(exception.getReasonCode(),
            REASONCODE_LOCAL_CONDITION);
  }

  private ProblemDetails buildProblemDetails(
      InternalCode internalCode,
      BusinessException exception,
      StatusCode statusCode,
      HttpStatus configuredHttpStatus) {
    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setStatus(configuredHttpStatus.value());
    problemDetails.setCause(statusCode.getCause());
    problemDetails.setType(DEFAULT_PROBLEM_TYPE);
    problemDetails.setTitle(Op.of(internalCode.getTitle(), exception.getMessage()));
    problemDetails.setDetail(exception.getMessage());

    if (Op.notEmpty(exception.getInvalidParams())) {
      problemDetails.setInvalidParams(exception.getInvalidParams().toArray(new InvalidParam[0]));
    }
    return problemDetails;
  }
}
