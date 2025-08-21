package com.vincent.sessionwithqos.common.exception;

import com.datastax.oss.driver.api.core.AllNodesFailedException;
import com.datastax.oss.driver.api.core.DriverExecutionException;
import com.datastax.oss.driver.api.core.DriverTimeoutException;
import com.datastax.oss.driver.api.core.InvalidKeyspaceException;
import com.datastax.oss.driver.api.core.connection.BusyConnectionException;
import com.datastax.oss.driver.api.core.connection.ConnectionInitException;
import com.datastax.oss.driver.internal.core.metadata.DefaultEndPoint;
import com.vincent.nef.http.HttpTimeoutException;
import io.netty.handler.timeout.WriteTimeoutException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.HashMap;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.data.cassandra.CassandraAuthenticationException;
import org.springframework.data.cassandra.CassandraConnectionFailureException;
import org.springframework.data.cassandra.CassandraReadTimeoutException;
import org.springframework.data.cassandra.CassandraWriteTimeoutException;

@RunWith(MockitoJUnitRunner.class)
public class ExceptionHelperTest {

  String msg="error";
  RuntimeException runtimeException = new RuntimeException();

  @Test
  public void isHttpConnectExceptionTest() {
    Assert.assertTrue(ExceptionHelper.isHttpConnectException(new HttpTimeoutException(msg)));
    Assert.assertTrue(ExceptionHelper.isHttpConnectException(new WriteTimeoutException()));
    Assert.assertTrue(ExceptionHelper.isHttpConnectException(new ConnectException(msg)));
    Assert.assertTrue(ExceptionHelper.isHttpConnectException(new UnknownHostException(msg)));
    Assert.assertTrue(ExceptionHelper.isHttpConnectException(new HttpTimeoutException(msg)));
    Assert.assertFalse(ExceptionHelper.isHttpConnectException(runtimeException));
  }

  @Test
  public void isCassandraAccessErrorTest() {
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new CassandraAuthenticationException(new DefaultEndPoint(new InetSocketAddress(1024)), msg, runtimeException)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new CassandraConnectionFailureException(new HashMap<>(), msg, runtimeException)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new CassandraReadTimeoutException(false, msg, runtimeException)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new CassandraWriteTimeoutException(null, msg, runtimeException)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new DriverTimeoutException(msg)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new DriverExecutionException(null)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new ConnectionInitException(msg, null)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(AllNodesFailedException.fromErrors(new ArrayList<>())));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new BusyConnectionException(msg)));
    Assert.assertTrue(ExceptionHelper.isCassandraAccessError(new InvalidKeyspaceException(msg)));
    Assert.assertFalse(ExceptionHelper.isCassandraAccessError(runtimeException));
  }
}
