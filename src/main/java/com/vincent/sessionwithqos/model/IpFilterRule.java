
package com.vincent.sessionwithqos.model;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;

/**
 * Please refer to 29.558 -> 29.514 -> RFC6733 for definition of IPFilterRule. And Refer to clause
 * 5.3.8 of 29.214 for encoding. Option fields are not included.
 */
public class IpFilterRule {
  private static final String FORMAT = "%s %s %s from %s to %s";
  private String action;
  private String dir;
  private String proto;
  private Address src;
  private Address dst;

  public void setAction(String action) {
    this.action = action;
  }

  public String getDir() {
    return dir;
  }

  public void setDir(String dir) {
    this.dir = dir;
  }

  public void setProto(String proto) {
    this.proto = proto;
  }

  public Address getSrc() {
    return src;
  }

  public void setSrc(Address src) {
    this.src = src;
  }

  public Address getDst() {
    return dst;
  }

  public void setDst(Address dst) {
    this.dst = dst;
  }

  @Override
  public String toString() {
    return String.format(FORMAT, action, dir, proto, src, dst).trim();
  }

  public static class Address {
    private static final String ADDRESS_FORMAT = "%s %s";

    @Anonymization(type = AnonymizationEnum.REMOVE)
    private String host;

    @Anonymization(type = AnonymizationEnum.REMOVE)
    private String port;

    public Address(String host, String port) {
      this.host = host;
      this.port = port;
    }

    public void setHost(String host) {
      this.host = host;
    }

    public String getPort() {
      return port;
    }

    public void setPort(String port) {
      this.port = port;
    }

    @Override
    public String toString() {
      return String.format(ADDRESS_FORMAT, host, port).trim();
    }
  }
}
