
package com.vincent.sessionwithqos.common.support.model;

.ees.common.api.model.ProblemDetails;
.ees.common.util.lang.Op;
import com.google.common.base.MoreObjects;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

public class ClientResponse<S> {
  private HttpStatus httpStatus;
  private S body;
  private HttpHeaders headers;
  private ProblemDetails problemDetails;
  private ClientRequest<?> clientRequest;

  public HttpStatus getHttpStatus() {
    return httpStatus;
  }

  public void setHttpStatus(HttpStatus httpStatus) {
    this.httpStatus = httpStatus;
  }

  public S getBody() {
    return body;
  }

  public void setBody(S body) {
    this.body = body;
  }

  public HttpHeaders getHeaders() {
    return headers;
  }

  public void setHeaders(HttpHeaders headers) {
    this.headers = headers;
  }

  public ProblemDetails getProblemDetails() {
    return problemDetails;
  }

  public boolean withValidProblemDetails() {
    return problemDetails != null
        && (Op.notEmpty(problemDetails.getDetail()) || Op.notEmpty(problemDetails.getCause()));
  }

  public void setProblemDetails(ProblemDetails problemDetails) {
    this.problemDetails = problemDetails;
  }

  public ClientRequest<?> getClientRequest() {
    return clientRequest;
  }

  public void setClientRequest(ClientRequest<?> clientRequest) {
    this.clientRequest = clientRequest;
  }

  public String getProblemCause() {
    return problemDetails == null ? null : problemDetails.getCause();
  }

  @Override
  public String toString() {
    return MoreObjects.toStringHelper(this)
        .add("httpStatus", httpStatus)
        .add("body", body != null ? body.toString() : "")
        .add("headers", headers)
        .add("problemDetails", problemDetails)
        .toString();
  }
}
