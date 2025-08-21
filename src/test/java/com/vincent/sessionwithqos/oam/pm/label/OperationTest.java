package com.vincent.sessionwithqos.oam.pm.label;

import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import org.springframework.http.HttpMethod;
import org.junit.Assert;
import org.junit.Test;

public class OperationTest {

    @Test
    public void of(){
        ClientRequest<String> clientRequest = new ClientRequest<>();
        Assert.assertNull(Operation.of(null));
        Assert.assertNull(Operation.of(clientRequest));

        clientRequest.setHttpMethod(HttpMethod.POST);
        Assert.assertEquals(Operation.POST, Operation.of(clientRequest));
    }
}
