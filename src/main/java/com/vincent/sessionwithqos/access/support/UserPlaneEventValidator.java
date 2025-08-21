

package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.constants.Constants.SLA_NAME_USER_PLANE_EVENT;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.USER_PLANE_SLA_EMPTY;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.USER_PLANE_SLA_VALIDATION_FAILED;

.ees.common.api.model.InvalidParam;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.common.support.TrafficProfileHelper;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.util.JsonUtil;
import com.vincent.sep.common.api.compatibility.code.ReasonCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.google.common.collect.Lists;
import java.util.Arrays;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserPlaneEventValidator {

  /**
   * validate UserPlaneEventTypes.
   */
  public SessionWithQosContext validate(SessionWithQosContext context) {

    SessionWithQoS request = context.getRequest();
    List<UserPlaneEvent> requestEvents = request.getEvents();
    validateEvent(context.getScId(), context.getSpId(), context.getAppId(), requestEvents);
    return context;
  }

  /**
   * validate UserPlaneEventTypes.
   */
  public SessionWithQosPatchContext validate(SessionWithQosPatchContext context) {

    JsonNode request = context.getRequest();
    JsonNode events = request.get(SessionWithQosPatchContext.EVENTS);

    List<UserPlaneEvent> requestEvents = null;
    if (events != null && !events.isNull()) {
      try {
        requestEvents
            = Arrays.asList(JsonUtil.fromJsonArray(events.toString(), UserPlaneEvent.class));
      } catch (JsonProcessingException e) {
        log.error("The following user plane events are invalid, Events:{}.", events);
        requestEvents = Lists.newArrayList(UserPlaneEvent.UNKNOWN);
      }
    }
    validateEvent(context.getScId(), context.getSpId(), context.getAppId(), requestEvents);
    return context;
  }
  
  protected void validateEvent(String scId, String spId, String appId,
      List<UserPlaneEvent> requestEvents) {
    String supportEventStr = TrafficProfileHelper.getProperty(scId, spId, appId,
        SLA_NAME_USER_PLANE_EVENT, null);
    List<String> reqEvents = Op.map(requestEvents, Enum::name);
    List<String> supportEvents = Lists.newArrayList();
    if (Op.empty(requestEvents)) {
      return;
    }
    if (Op.notEmpty(supportEventStr)) {
      supportEvents = Arrays.asList(supportEventStr.split(","));
    }
    if (!Op.hasAll(supportEvents, reqEvents)) {
      log.warn("The events are invalid, request events: {}, supported UserPlaneEvents SLA: {}",
          Op.str(reqEvents), supportEventStr);
      ReasonCode code = BusinessReasonCode.OPTIONAL_IE_INCORRECT;
      String errMsg = ErrorMsgConstants.OPTIONAL_IE_INCORRECT;
      String reason = USER_PLANE_SLA_EMPTY;
      if (Op.notEmpty(supportEvents)) {
        reason = String.format(USER_PLANE_SLA_VALIDATION_FAILED, supportEventStr);
      }
      throw new BusinessException(errMsg, code, List.of(new InvalidParam(Constants.EVENTS,
          reason)));
    }
  }
}
