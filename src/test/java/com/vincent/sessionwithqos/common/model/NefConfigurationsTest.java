package com.vincent.sessionwithqos.common.model;

import com.vincent.sessionwithqos.common.model.NefConfigurations.ConsumerInfo;
import com.google.gson.Gson;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.junit.Assert;
import org.junit.Test;

public class NefConfigurationsTest {

  @Test
  public void getMonteExpireTime() {
    ConsumerInfo monteConfig = generateNefConfiguration().getMonte();
    LocalDateTime checkDate = LocalDateTime.now()
          .plusDays(monteConfig.getMonteExpireTimeProlongDays());

    LocalDateTime expireDate = LocalDateTime.parse(monteConfig.getMonteExpireTime(), monteConfig.getDateTimeFormatter());

    assertTime(checkDate, expireDate);

    monteConfig.setExpireTimeFormat("yyyy-MM-dd'T'HH:mm:ss");
    expireDate = LocalDateTime.parse(monteConfig.getMonteExpireTime(), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
    assertTime(checkDate, expireDate);
  }

  private void assertTime(LocalDateTime checkDate, LocalDateTime expireDate) {
    Assert.assertTrue("expiredDate : " + expireDate + " should >= " + checkDate ,
        checkDate.atZone(ZoneOffset.UTC).toEpochSecond() <= expireDate.atZone(ZoneOffset.UTC).toEpochSecond());
  }

  private NefConfigurations generateNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-id\": \"111\",\n"
                    + "    \"consumer-password\": \"111\"\n"
                    + "  },\n"
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-id\": \"222\",\n"
                    + "    \"consumer-password\": \"222\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    return nefConfigurations;
  }
}