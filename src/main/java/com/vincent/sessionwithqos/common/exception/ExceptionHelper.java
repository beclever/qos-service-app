
package com.vincent.sessionwithqos.common.exception;

import com.datastax.oss.driver.api.core.AllNodesFailedException;
import com.datastax.oss.driver.api.core.DriverExecutionException;
import com.datastax.oss.driver.api.core.DriverTimeoutException;
import com.datastax.oss.driver.api.core.InvalidKeyspaceException;
import com.datastax.oss.driver.api.core.connection.BusyConnectionException;
import com.datastax.oss.driver.api.core.connection.ConnectionInitException;
import com.datastax.oss.driver.api.core.servererrors.QueryExecutionException;
import com.datastax.oss.driver.api.core.servererrors.QueryValidationException;
import com.vincent.nef.http.Http2FrameException;
import com.vincent.nef.http.HttpClientException;
import com.vincent.nef.http.HttpTimeoutException;
import io.netty.handler.timeout.ReadTimeoutException;
import io.netty.handler.timeout.WriteTimeoutException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import org.springframework.data.cassandra.CassandraAuthenticationException;
import org.springframework.data.cassandra.CassandraConnectionFailureException;
import org.springframework.data.cassandra.CassandraReadTimeoutException;
import org.springframework.data.cassandra.CassandraWriteTimeoutException;
import org.springframework.util.StringUtils;

public class ExceptionHelper {
  private ExceptionHelper() {}

  public static boolean isHttpConnectException(Throwable throwable) {
    if (throwable instanceof HttpClientException) {
      Throwable rootCause = throwable.getCause();
      if (isConnectException(rootCause)) {
        return true;
      }
    }
    if (StringUtils.hasLength(throwable.getMessage())
        && throwable.getMessage().contains("Connection refused")) {
      return true;
    }
    return isConnectException(throwable);
  }

  private static boolean isConnectException(Throwable throwable) {
    return throwable instanceof ReadTimeoutException
        || throwable instanceof WriteTimeoutException
        || throwable instanceof ConnectException
        || throwable instanceof UnknownHostException
        || throwable instanceof HttpTimeoutException
        || throwable instanceof Http2FrameException;
  }

  public static boolean isCassandraAccessError(Throwable throwable) {
    return (throwable instanceof CassandraAuthenticationException
        || throwable instanceof CassandraConnectionFailureException
        || throwable instanceof CassandraReadTimeoutException
        || throwable instanceof CassandraWriteTimeoutException
        || throwable instanceof DriverTimeoutException
        || throwable instanceof DriverExecutionException
        || throwable instanceof ConnectionInitException
        || throwable instanceof AllNodesFailedException
        || throwable instanceof BusyConnectionException
        || throwable instanceof InvalidKeyspaceException
        || throwable instanceof QueryExecutionException
        || throwable instanceof QueryValidationException);
  }
}
