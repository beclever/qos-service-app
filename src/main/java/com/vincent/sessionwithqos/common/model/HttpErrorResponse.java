
package com.vincent.sessionwithqos.common.model;


import com.vincent.ees.common.api.model.ProblemDetails;
import org.springframework.http.HttpStatus;

public class HttpErrorResponse {
  private HttpStatus httpStatus;
  private ProblemDetails problemDetails;

  public HttpStatus getHttpStatus() {
    return httpStatus;
  }

  public void setHttpStatus(HttpStatus httpStatus) {
    this.httpStatus = httpStatus;
  }

  public ProblemDetails getProblemDetails() {
    return problemDetails;
  }

  public void setProblemDetails(ProblemDetails problemDetails) {
    this.problemDetails = problemDetails;
  }
}
