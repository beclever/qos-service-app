
package com.vincent.sessionwithqos.common.model;

import static com.vincent.sessionwithqos.common.constants.Constants.DEFAULT_MONTE_EXPIRE_TIME_FORMAT;

.ees.common.util.lang.Op;
import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import com.google.gson.annotations.SerializedName;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Setter;

@Data
public class NefConfigurations {

  /** List of NBI URI. */
  @SerializedName("api-root-list")
  private List<String> apiRootList;
  /** The APP information of QoS. */
  @SerializedName("af-session-with-qos")
  private ConsumerInfo qos;
  /** The APP information of Monte. */
  @SerializedName("event-exposure")
  private ConsumerInfo monte;

  // bool to mark the configuration is already validated.
  private boolean available;

  public String getQosConsumerId() {
    return qos != null ? qos.consumerId : null;
  }

  @Anonymization(type = AnonymizationEnum.REMOVE)
  public String getQosConsumerPwd() {
    return qos != null ? qos.consumerPassword : null;
  }

  public String getMonteConsumerId() {
    return monte != null ? monte.consumerId : null;
  }

  @Anonymization(type = AnonymizationEnum.REMOVE)
  public String getMonteConsumerPwd() {
    return monte != null ? monte.consumerPassword : null;
  }

  @Data
  public class ConsumerInfo {

    @SerializedName("consumer-id")
    private String consumerId;

    @SerializedName("consumer-password")
    @Anonymization(type = AnonymizationEnum.REMOVE)
    private String consumerPassword;
    /** Monte expire time format. */
    @SerializedName("expireTimeFormat")
    private String expireTimeFormat = DEFAULT_MONTE_EXPIRE_TIME_FORMAT;

    @Setter(AccessLevel.NONE)
    @Anonymization(type = AnonymizationEnum.REMOVE)
    private DateTimeFormatter dateTimeFormatter;
    /** Monte expire time prolong days. */
    @SerializedName("monteExpireTimeProlongDays")
    private int monteExpireTimeProlongDays = 3650;

    public int getMonteExpireTimeProlongDays() {
      return monteExpireTimeProlongDays <= 0 ? 3650 : monteExpireTimeProlongDays;
    }

    public void setExpireTimeFormat(String expireTimeFormat) {
      this.expireTimeFormat = expireTimeFormat;
      dateTimeFormatter = DateTimeFormatter.ofPattern(this.getExpireTimeFormat());
    }

    public DateTimeFormatter getDateTimeFormatter() {
      if (dateTimeFormatter == null) {
        dateTimeFormatter = DateTimeFormatter.ofPattern(this.getExpireTimeFormat());
      }
      return dateTimeFormatter;
    }

    protected String getExpireTimeFormat() {
      return Op.of(this.expireTimeFormat, DEFAULT_MONTE_EXPIRE_TIME_FORMAT);
    }

    public String getMonteExpireTime() {
      ZonedDateTime expireDate = ZonedDateTime.now().plusDays(getMonteExpireTimeProlongDays());
      return expireDate.format(getDateTimeFormatter());
    }

    public boolean withEmptyIdentityInfo() {
      return Op.empty(consumerId);
    }
  }

}
