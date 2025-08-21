
package com.vincent.sessionwithqos.common.support.model;

import static org.springframework.http.HttpHeaders.CONTENT_TYPE;

.ees.common.util.lang.Op;
import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import com.google.common.base.MoreObjects;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpMethod;

public class ClientRequest<R> {
  private String apiRoot;
  private String path;
  private String url;
  private R body;
  private long startTime;

  private long endTime;

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private Map<String, String> headers;
  private HttpMethod httpMethod;

  private boolean enableRedirect;

  public ClientRequest() {
    setUrl(null);
  }

  public ClientRequest(String url) {
    setUrl(url);
  }

  public String getApiRoot() {
    return apiRoot;
  }

  public void setApiRoot(String apiRoot) {
    this.apiRoot = apiRoot;
  }

  public String getPath() {
    return path;
  }

  public void setPath(String path) {
    this.path = path;
  }

  public String getUrl() {
    return url;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  public R getBody() {
    return body;
  }

  public void setBody(R body) {
    this.body = body;
  }

  public Map<String, String> getHeaders() {
    return headers;
  }

  public void setHeaders(Map<String, String> headers) {
    this.headers = headers;
  }

  public void addHeader(String key, String value) {
    headers = Op.of(headers, HashMap::new);
    this.headers.put(key, value);
  }

  public HttpMethod getHttpMethod() {
    return httpMethod;
  }

  public void setHttpMethod(HttpMethod httpMethod) {
    this.httpMethod = httpMethod;
  }

  public String getHeader(String key) {
    return headers == null ? null : headers.get(key);
  }

  public void setStartTime(long startTime) {
    this.startTime = startTime;
  }

  public void setEndTime(long endTime) {
    this.endTime = endTime;
  }

  public long getLatency() {
    return endTime - startTime;
  }

  public boolean isEnableRedirect() {
    return enableRedirect;
  }

  public void setEnableRedirect(boolean enableRedirect) {
    this.enableRedirect = enableRedirect;
  }

  @Getter
  public static class Builder<R> {

    private List<String> apiRootList;
    private String path;
    private R body;

    @Anonymization(type = AnonymizationEnum.REMOVE)
    private Map<String, String> headers;
    private String mediaType;
    private HttpMethod httpMethod;

    public Builder path(String path) {
      this.path = path;
      return this;
    }

    public Builder apiRootList(List<String> apiRootList) {
      this.apiRootList = new ArrayList<>(apiRootList);
      return this;
    }

    public Builder body(R body) {
      this.body = body;
      return this;
    }

    public Builder mediaType(String mediaType) {
      this.mediaType = mediaType;
      return this;
    }

    public Builder headers(Map<String, String> headers) {
      this.headers = headers;
      return this;
    }

    public Builder httpMethod(HttpMethod httpMethod) {
      this.httpMethod = httpMethod;
      return this;
    }

    public ClientRequest<R> build() {
      if (Op.empty(apiRootList)) {
        return null;
      }
      ClientRequest request = new ClientRequest();
      request.httpMethod = httpMethod;
      request.body = body;
      request.apiRoot = apiRootList.remove(0);
      request.url  = request.apiRoot + Op.of(path, "");
      request.path = Op.of(path, "/");

      if (headers == null) {
        headers = new HashMap<>();
      }
      if (Op.notEmpty(mediaType)) {
        headers.put(CONTENT_TYPE, mediaType);
      }
      request.headers = headers;

      return request;
    }
  }

  @Override
  public String toString() {
    return MoreObjects.toStringHelper(this)
        .add("url", url)
        .add("body", body == null ? "" : body.toString())
        .add("headers", headers)
        .add("httpMethod", httpMethod)
        .toString();
  }
}
