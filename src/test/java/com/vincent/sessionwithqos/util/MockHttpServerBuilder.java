package com.vincent.sessionwithqos.util;

import ch.qos.logback.classic.Logger;
import io.vertx.core.Handler;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.http.HttpVersion;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.LoggerFactory;

public class MockHttpServerBuilder {
  private static Logger logger = (Logger) LoggerFactory.getLogger(MockHttpServerBuilder.class);

  static final String EAS_ADDR = "localhost";

  public static  HttpServer startMockHttpServer(int port, Handler<HttpServerRequest> requestHandler) {
    HttpServerOptions serverOptions =
        new HttpServerOptions()
            .setHost(EAS_ADDR)
            .setPort(port)
            .setUseAlpn(true)
            .setAlpnVersions(List.of(HttpVersion.HTTP_2, HttpVersion.HTTP_1_1))
            .setSsl(false);

    HttpServer httpServer =
        Vertx.vertx()
            .createHttpServer(serverOptions)
            .requestHandler(requestHandler)
            .listen(port, r -> {
              if (r.succeeded()) {
                logger.debug("fetch_normal: start http2 server success");
              }
              if (r.failed()) {
                logger.warn("fetch_normal: start http2 server fail");
              }
            });
    try {
      TimeUnit.MILLISECONDS.sleep(100);
    } catch (InterruptedException e) {
      throw new RuntimeException(e);
    }
    return httpServer;
  }

}
