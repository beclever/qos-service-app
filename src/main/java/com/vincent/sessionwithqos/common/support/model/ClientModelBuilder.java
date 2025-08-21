
package com.vincent.sessionwithqos.common.support.model;

.ees.common.util.lang.Op;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.MediaType;

public class ClientModelBuilder {
  private ClientModelBuilder() {
  }

  private static final String CONTENT_TYPE = "Content-Type";

  public static <T> ClientRequest<T> buildClientRequest(
      String mediaType, String url, T body, Map<String, String> headerMap) {
    if (Op.empty(url)) {
      return null;
    }
    ClientRequest<T> clientRequest = new ClientRequest<>(url);
    setHeader(mediaType, headerMap, clientRequest);
    clientRequest.setBody(body);

    return clientRequest;
  }

  public static <T> ClientRequest<T> buildClientRequest(
      MediaType mediaType, String url, T body, Map<String, String> headerMap) {
    return buildClientRequest(mediaType.toString(), url, body, headerMap);
  }

  public static ClientRequest<String> buildNoBodyClientRequest(
      MediaType mediaType, String url, Map<String, String> headerMap) {
    if (Op.empty(url)) {
      return null;
    }
    ClientRequest<String> clientRequest = new ClientRequest<>(url);
    setHeader(mediaType, headerMap, clientRequest);
    return clientRequest;
  }

  private static <T>  void setHeader(MediaType mediaType, Map<String, String> headerMap,
      ClientRequest<T> clientRequest) {
    setHeader(mediaType.toString(), headerMap, clientRequest);
  }

  private static <T> void setHeader(String mediaType, Map<String, String> headerMap,
      ClientRequest<T> clientRequest) {
    Map<String, String> actualHeaderMap = Op.of(headerMap, HashMap::new);
    actualHeaderMap.put(CONTENT_TYPE, mediaType);
    clientRequest.setHeaders(actualHeaderMap);
  }
}
