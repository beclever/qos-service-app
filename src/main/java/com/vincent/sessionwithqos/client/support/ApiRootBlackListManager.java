
package com.vincent.sessionwithqos.client.support;

.common.fqdnblacklist.FailureType.from;
import static com.vincent.sessionwithqos.util.LogHelper.debug;
import static com.vincent.sessionwithqos.util.LogHelper.deduplicateDebug;

.common.fqdnblacklist.BlacklistService;
.common.fqdnblacklist.FailureType;
import com.vincent.sessionwithqos.common.exception.ExceptionHelper;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import java.util.List;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class ApiRootBlackListManager {

  public static final String LOG_KEY_FQDN = "ApiRootBlackListManager.getAvailableApiRoot";
  public static final String LOG_KEY_BOOK = "ApiRootBlackListManager.book";
  @Autowired private BlacklistService blacklistService;

  /**
   * Get available fqdn list from BlacklistService by the input roots.
   */
  public List<String> getAvailableApiRoot(List<String> roots) {
    List<String> fqdnList = blacklistService.getAvailableFqdnList(roots);
    deduplicateDebug(log, LOG_KEY_FQDN, "Got available apiRoot : {} for {}.", fqdnList, roots);
    return fqdnList;
  }

  /**
   * Report the update to blacklist.
   */
  public <T, R> Function<Mono<ClientResponse<T>>, Publisher<ClientResponse<T>>> feedback(
      ClientRequest<R> request) {
    return mainProcess ->  mainProcess
            .doOnSuccess(
                resp -> {
                  if (StringUtils.hasLength(request.getApiRoot()) && resp.getHttpStatus() != null) {
                    deduplicateDebug(
                        log,
                        LOG_KEY_BOOK,
                        "Report feedback to apiRoot: {}, http code: {}.",
                        request.getApiRoot(),
                        resp.getHttpStatus());
                    blacklistService.book(request.getApiRoot(), from(resp.getHttpStatus().value()));
                  }
                })
            .onErrorResume(
                processError -> {
                  debug(log, processError, "Fail to report feedback");

                  if (StringUtils.hasLength(request.getApiRoot())
                      && ExceptionHelper.isHttpConnectException(processError)) {
                    log.debug("Report feedback to apiRoot: {}, error:{}.",
                        request.getApiRoot(), processError.getMessage());
                    blacklistService.book(request.getApiRoot(), FailureType.CONNECTION_ERROR);
                  }
                  return Mono.error(processError);
                });
  }
}
