
package com.vincent.sessionwithqos.oam.pm;

import com.vincent.sessionwithqos.oam.pm.label.Operation;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
import io.micrometer.core.instrument.Tag;

public interface MetricService {

  void countRequestsRecv(StreamFlow streamFlow, Iterable<Tag> tags);

  void countSuccResponseSent(StreamFlow streamFlow, Iterable<Tag> tags);

  void countUnsuccResponseSent(StreamFlow streamFlow, Iterable<Tag> tags);

  void countReqSent(StreamFlow streamFlow, Operation operation, Resource resource);

  void countSuccResponseRecv(StreamFlow streamFlow, Operation operation, Resource resource);

  void countUnsuccResponseRecv(StreamFlow streamFlow,
                               Operation operation,
                               Resource resource,
                               Integer statusCode,
                               String detailedInfo);

  void recordDurationForRequestRecv(long milliSec, StreamFlow streamFlow, Iterable<Tag> tags);

  void recordInternalDurationForRequestRecv(long milliSec,
                                            Operation operation,
                                            Resource resource,
                                            Integer statusCode);

  void recordInternalDurationForNotification(long milliSec, Operation operation, Resource resource);

  void recordClientRttDuration(long milliSec,
                               StreamFlow streamFlow,
                               Operation operation,
                               Resource resource,
                               Integer statusCode);

  void counter(String name, Iterable<Tag> tags);

  void timer(String fullName, long milliSec, Iterable<Tag> tags);

}
