package com.vincent.sessionwithqos.common.util;

import com.vincent.ece.common.svcfinder.ServiceFinderFactory;
import org.mockito.Mockito;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;

public class TrafficProfileMockUtils {

  static {
    ServiceFinderFactory.getMocks().put(PropertyProfileFactory.class, Mockito.mock(PropertyProfileFactory.class));
  }

  /**
   * use the same mock object in different cases to avoid sharing issue cause case fail at chance.
   */
  public static PropertyProfileFactory getPropertyProfileFactory() {
    return (PropertyProfileFactory)  ServiceFinderFactory.getMocks().get(PropertyProfileFactory.class);
  }

}
