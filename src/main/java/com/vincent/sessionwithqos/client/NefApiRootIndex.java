
package com.vincent.sessionwithqos.client;

public enum NefApiRootIndex {

  FIRST(0), SECOND(1);

  private final int index;

  NefApiRootIndex(int index) {
    this.index = index;
  }


  public int getIndex() {
    return this.index;
  }


}
