package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.common.constants.Constants.REQUEST_ID;
import static com.vincent.sessionwithqos.oam.pm.StreamFlow.NNEFMONTEBOUND;
import static com.vincent.sessionwithqos.oam.pm.label.Resource.NEF_MONTE_SUB;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

.ees.common.api.model.ProblemDetails;
.ees.common.oam.overload.OverloadManager;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.oam.pm.MetricService;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import java.util.concurrent.TimeUnit;
import javax.ws.rs.BadRequestException;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

@RunWith(MockitoJUnitRunner.class)
public class WebClientMetricRecorderTest {

    private WebClientMetricRecorder webClientMetricRecorder;

    @Mock
    MetricService metricService;

    @Mock
    OverloadManager overloadManager;

    LatencyCache latencyCache;

    @Before
    public void setUp() {
        latencyCache = new LatencyCache();
        latencyCache.init();
        webClientMetricRecorder = new WebClientMetricRecorder(metricService, latencyCache, NNEFMONTEBOUND, NEF_MONTE_SUB, overloadManager);
    }

    @Test
    public void calculateSuccessLatency() throws InterruptedException {
        ClientRequest<?> clientRequest = new ClientRequest<>();
        MDC.put(REQUEST_ID, "test-trace-id");
        clientRequest.setHttpMethod(HttpMethod.POST);
        Mockito.doNothing().when(metricService).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        webClientMetricRecorder.onSentRequest(clientRequest);

        ClientResponse<?> clientResponse = new ClientResponse<>();
        clientResponse.setClientRequest(clientRequest);
        clientResponse.setHttpStatus(HttpStatus.CREATED);
        Mockito.doNothing().when(metricService).countSuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        Mockito.doNothing().when(metricService).recordClientRttDuration( anyLong(), eq(NNEFMONTEBOUND), eq(Operation.POST), eq(NEF_MONTE_SUB), eq(201));
        TimeUnit.MILLISECONDS.sleep(200);
        webClientMetricRecorder.onReceivedResponse(clientResponse);

        long latency = latencyCache.getTotalExternalLatency("test-trace-id");

        verify(metricService, times(1)).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        verify(metricService, times(1)).countSuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        verify(metricService, times(1)).recordClientRttDuration(latency, NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 201);
        verify(overloadManager, times(1)).recordOutgoingRequestSent();
        verify(overloadManager, times(1)).recordOutgoingRequestFinished();
        Assert.assertTrue(latency > 200);
    }

    @Test
    public void calculateUnSuccessLatency(){
        ClientRequest<?> clientRequest = new ClientRequest<>();
        MDC.put(REQUEST_ID, "test-unsuccess-trace-id");
        clientRequest.setHttpMethod(HttpMethod.POST);
        Mockito.doNothing().when(metricService).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        webClientMetricRecorder.onSentRequest(clientRequest);

        ClientResponse<?> clientResponse = new ClientResponse<>();
        clientResponse.setClientRequest(clientRequest);
        clientResponse.setHttpStatus(HttpStatus.BAD_REQUEST);
        ProblemDetails problemDetails = new ProblemDetails();
        problemDetails.setDetail("NF_FAILOVER");
        problemDetails.setCause("invalid parameter");
        clientResponse.setProblemDetails(problemDetails);
        Mockito.doNothing().when(metricService).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 400, null);
        Mockito.doNothing().when(metricService).recordClientRttDuration( anyLong(), eq(NNEFMONTEBOUND), eq(Operation.POST), eq(NEF_MONTE_SUB), eq(400));
        webClientMetricRecorder.onReceivedResponse(clientResponse);

        long latency = latencyCache.getTotalExternalLatency("test-unsuccess-trace-id");

        verify(metricService, times(1)).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        verify(metricService, times(1)).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 400, null);
        verify(metricService, times(1)).recordClientRttDuration(latency, NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 400);
    }

    @Test
    public void calculateUnSuccessLatency_failOver(){
        ClientRequest<?> clientRequest = new ClientRequest<>();
        MDC.put(REQUEST_ID, "test-failover-trace-id");
        clientRequest.setHttpMethod(HttpMethod.POST);
        Mockito.doNothing().when(metricService).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        webClientMetricRecorder.onSentRequest(clientRequest);

        ClientResponse<?> clientResponse = new ClientResponse<>();
        clientResponse.setClientRequest(clientRequest);
        clientResponse.setHttpStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        ProblemDetails problemDetails = new ProblemDetails();
        problemDetails.setDetail("NF FAILOVER");
        problemDetails.setCause("NF_FAILOVER");
        clientResponse.setProblemDetails(problemDetails);
        Mockito.doNothing().when(metricService).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500, "NF_FAILOVER");
        Mockito.doNothing().when(metricService).recordClientRttDuration( anyLong(), eq(NNEFMONTEBOUND), eq(Operation.POST), eq(NEF_MONTE_SUB), eq(500));
        webClientMetricRecorder.onReceivedResponse(clientResponse);

        long latency = latencyCache.getTotalExternalLatency("test-failover-trace-id");

        verify(metricService, times(1)).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        verify(metricService, times(1)).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500, "NF_FAILOVER");
        verify(metricService, times(1)).recordClientRttDuration(latency, NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500);
    }

    @Test
    public void calculateUnSuccessLatency_nfCongestion(){
        ClientRequest<?> clientRequest = new ClientRequest<>();
        MDC.put(REQUEST_ID, "test-congestion-trace-id");
        clientRequest.setHttpMethod(HttpMethod.POST);
        Mockito.doNothing().when(metricService).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        webClientMetricRecorder.onSentRequest(clientRequest);

        ClientResponse<?> clientResponse = new ClientResponse<>();
        clientResponse.setClientRequest(clientRequest);
        clientResponse.setHttpStatus(HttpStatus.SERVICE_UNAVAILABLE);
        ProblemDetails problemDetails = new ProblemDetails();
        problemDetails.setDetail("NF CONGESTION");
        problemDetails.setCause("NF_CONGESTION");
        clientResponse.setProblemDetails(problemDetails);
        Mockito.doNothing().when(metricService).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 503, "NF_CONGESTION");
        Mockito.doNothing().when(metricService).recordClientRttDuration( anyLong(), eq(NNEFMONTEBOUND), eq(Operation.POST), eq(NEF_MONTE_SUB), eq(503));
        webClientMetricRecorder.onReceivedResponse(clientResponse);

        long latency = latencyCache.getTotalExternalLatency("test-congestion-trace-id");

        verify(metricService, times(1)).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        verify(metricService, times(1)).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 503, "NF_CONGESTION");
        verify(metricService, times(1)).recordClientRttDuration(latency, NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 503);
    }

    @Test
    public void calculateUnSuccessLatency_systemFailure(){
        ClientRequest<?> clientRequest = new ClientRequest<>();
        MDC.put(REQUEST_ID, "test-system-failure-trace-id");
        clientRequest.setHttpMethod(HttpMethod.POST);
        Mockito.doNothing().when(metricService).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        webClientMetricRecorder.onSentRequest(clientRequest);

        ClientResponse<?> clientResponse = new ClientResponse<>();
        clientResponse.setClientRequest(clientRequest);
        clientResponse.setHttpStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        ProblemDetails problemDetails = new ProblemDetails();
        problemDetails.setDetail("system failure");
        problemDetails.setCause("SYSTEM_FAILURE");
        clientResponse.setProblemDetails(problemDetails);
        Mockito.doNothing().when(metricService).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500, "SYSTEM_FAILURE");
        Mockito.doNothing().when(metricService).recordClientRttDuration( anyLong(), eq(NNEFMONTEBOUND), eq(Operation.POST), eq(NEF_MONTE_SUB), eq(500));
        webClientMetricRecorder.onReceivedResponse(clientResponse);

        long latency = latencyCache.getTotalExternalLatency("test-system-failure-trace-id");

        verify(metricService, times(1)).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        verify(metricService, times(1)).countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500, "SYSTEM_FAILURE");
        verify(metricService, times(1)).recordClientRttDuration(latency, NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500);
    }

    @Test
    public void traceIdLoss(){
        ClientRequest<?> clientRequest = new ClientRequest<>();
        clientRequest.setHttpMethod(HttpMethod.POST);
        Mockito.doNothing().when(metricService).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
        webClientMetricRecorder.onSentRequest(clientRequest);

        ClientResponse<?> clientResponse = new ClientResponse<>();
        clientResponse.setClientRequest(clientRequest);
        clientResponse.setHttpStatus(HttpStatus.OK);
        try {
            webClientMetricRecorder.onReceivedResponse(clientResponse);
        }catch (Exception e){
            fail();
        }
    }

  @Test
  public void onError() {
    ClientRequest<?> clientRequest = new ClientRequest<>();
    MDC.put(REQUEST_ID, "error-request-id");
    clientRequest.setHttpMethod(HttpMethod.POST);
    Mockito.doNothing()
        .when(metricService)
        .countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
    webClientMetricRecorder.onSentRequest(clientRequest);

    webClientMetricRecorder.onError(clientRequest, new BadRequestException("bat request"));

    long latency = latencyCache.getTotalExternalLatency("error-request-id");
    verify(metricService, times(1)).countReqSent(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB);
    verify(metricService, times(1))
        .countUnsuccResponseRecv(NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500, null);
    verify(metricService, times(1))
        .recordClientRttDuration(latency, NNEFMONTEBOUND, Operation.POST, NEF_MONTE_SUB, 500);
    verify(overloadManager, times(1)).recordOutgoingRequestSent();
    verify(overloadManager, times(1)).recordOutgoingRequestFinished();
  }
}
