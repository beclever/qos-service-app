
package com.vincent.sessionwithqos.model.monte;

/** Operation when ees qos receive nef monte notify:
 * OPERATION_NULL: receive pdn create connect but DB nefQosSubId exist
 *                 no operation need to do.
 * OPERATION_CREATE: receive pdn create connect but DB nefQosSubId absent
 *                   need create Qos Subscription and update DB.
 * OPERATION_RELEASE: receive pdn release connect
 *                    need update DB to remove pdnInfo.
 */
public enum MonitoringEventReportOperation {
  OPERATION_NULL,
  OPERATION_CREATE,
  OPERATION_RELEASE
}
