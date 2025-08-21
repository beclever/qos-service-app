package com.vincent.sessionwithqos.common.filter;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.ADMINISTRATIVE_STATE;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.GEO_RED_ENABLED;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.OPERATIONAL_STATE;
import static com.vincent.sessionwithqos.util.ExceptionCapture.onException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.mock.web.server.MockServerWebExchange.from;

.ees.common.bl.model.AdminState;
.ees.common.bl.model.OperationalState;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@RunWith(MockitoJUnitRunner.class)
public class ServiceStateFilterTest {

    @Mock
    private WebFilterChain chain;


    @InjectMocks
    ServiceStateFilter serviceStateFilter;

    @Before
    public void setUp(){
        when(chain.filter(any())).thenReturn(Mono.empty());
    }

    @After
    public  void teardown() {
        mockLockState(AdminState.UNLOCKED);
        mockOperationState(OperationalState.ENABLED);
        mockGeoEnabled(true);
    }

    @Test
    public void filter_pathMatchOrNot(){
        mockLockState(AdminState.LOCKED);
        //path not match
        String accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions/xxx/xxx";
        serviceStateFilter.filter(from(MockServerHttpRequest.get(accessUrl)), chain);

        //path match
        accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions/xxx";
        verifyException(accessUrl, ErrorMsgConstants.ADMIN_STATE_LOCKED);

        //path match
        accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions";
        verifyException(accessUrl, ErrorMsgConstants.ADMIN_STATE_LOCKED);

        //path match
        accessUrl = "http://localhost:8080/sessionwithqos/callback/v1/nef-qos/easId1/eesQoSSubId1";
        verifyException(accessUrl, ErrorMsgConstants.ADMIN_STATE_LOCKED);

        //path match
        accessUrl = "http://localhost:8080/sessionwithqos/callback/v1/nef-monte/easId1/eesQoSSubId1";
        verifyException(accessUrl, ErrorMsgConstants.ADMIN_STATE_LOCKED);
    }

    private void verifyException(String accessUrl, String errorMessage) {
        MockServerWebExchange exchange = from(MockServerHttpRequest.get(accessUrl));
        onException(()-> serviceStateFilter.filter(exchange, chain))
            .expect(BusinessException.class, errorMessage);
    }

    @Test
    public void filter_AdminState(){

        String accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions";
        MockServerWebExchange serverWebExchange = from(MockServerHttpRequest.post(accessUrl));
        //unlock

        mockLockState(AdminState.UNLOCKED);
        mockOperationState(OperationalState.ENABLED);
        serviceStateFilter.filter(serverWebExchange, chain);
        //lock
        mockLockState(AdminState.LOCKED);
        onException(()-> serviceStateFilter.filter(serverWebExchange, chain))
            .expect(BusinessException.class, ErrorMsgConstants.ADMIN_STATE_LOCKED);

    }

    @Test
    public void filter_OperationalState(){
        String accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions";
        MockServerWebExchange serverWebExchange = from(MockServerHttpRequest.post(accessUrl));
        mockLockState(AdminState.UNLOCKED);


        //enable
        mockOperationState(OperationalState.ENABLED);

        serviceStateFilter.filter(serverWebExchange, chain);
        //no handling,condition 1
        mockGeoEnabled(false);
        mockOperationState(OperationalState.DISABLED);

        serviceStateFilter.filter(serverWebExchange, chain);
        //no handling,condition 2
        mockGeoEnabled(true);
        mockOperationState(OperationalState.ENABLED);
        serviceStateFilter.filter(serverWebExchange, chain);

        //disable and reject

        mockGeoEnabled(true);
        mockOperationState(OperationalState.DISABLED);
        onException(()-> serviceStateFilter.filter(serverWebExchange, chain))
            .expect(BusinessException.class, ErrorMsgConstants.OPERATION_STATE_DISABLED);

    }

    private void mockGeoEnabled(boolean enabled) {
        CmConfigurationBuilder.update(GEO_RED_ENABLED, "" + enabled);
    }

    private void mockOperationState(OperationalState state) {
        CmConfigurationBuilder.update(OPERATIONAL_STATE, state.getName());
    }

    private void mockLockState(AdminState adminState) {
        CmConfigurationBuilder.update(ADMINISTRATIVE_STATE, adminState.getName());
    }
}