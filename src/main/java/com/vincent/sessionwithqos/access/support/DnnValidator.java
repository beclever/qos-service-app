
package com.vincent.sessionwithqos.access.support;

import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.common.support.TrafficProfileHelper;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DnnValidator {
  private static final String SLA_DNN_LIST = "DnnList";
  private static final String COMMA = ",";

  public SessionWithQosContext validate(SessionWithQosContext context) {
    // dnn in request body
    String dnn = context.getRequest().getDnn();
    // dnn list in SLA
    String dnnListStr =
        TrafficProfileHelper.getProperty(
            context.getScId(), context.getSpId(), context.getAppId(), SLA_DNN_LIST, null);
    if (!StringUtils.isEmpty(dnn) && !StringUtils.isEmpty(dnnListStr)) {
      String[] dnnList = dnnListStr.split(COMMA);
      for (String d : dnnList) {
        if (dnn.equalsIgnoreCase(d.trim())) {
          return context;
        }
      }
      log.warn("Dnn validation failed, dnn: {}, sla dnnList: {}", dnn, dnnListStr);
      throw new BusinessException(
          BusinessReasonCode.DNN_VALIDATION_FAILED, ErrorMsgConstants.DNN_VALIDATION_FAILED);
    }
    return context;
  }

  public boolean validateDnnInNotify(String dnnInNotify, QosSubscriptionBean bean) {
    if (StringUtils.isEmpty(dnnInNotify)) {
      log.debug("DNN in notification is empty.");
      return true;
    }

    // dnn list in SLA
    String dnnListStr =
        TrafficProfileHelper.getProperty(
            bean.getScId(), bean.getSpId(), bean.getEasId(), SLA_DNN_LIST, null);
    boolean dnnListFlag = StringUtils.isEmpty(dnnListStr);
    if (!dnnListFlag) {
      String[] dnnList = dnnListStr.split(COMMA);
      for (String d : dnnList) {
        if (dnnInNotify.equalsIgnoreCase(d.trim())) {
          dnnListFlag = true;
          break;
        }
      }
    }
    boolean dnnRequestFlag = StringUtils.isEmpty(bean.getDnn())
        || StringUtils.equalsIgnoreCase(bean.getDnn(), dnnInNotify);

    if (log.isDebugEnabled()) {
      log.debug("DNN list validate: {}, QoS request validate: {}", dnnListFlag, dnnRequestFlag);
    }

    return dnnListFlag && dnnRequestFlag;
  }
}
