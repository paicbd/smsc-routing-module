package paicbd.smsc.routing.config;

import com.paicbd.smsc.dto.UtilsRecords;
import com.paicbd.smsc.utils.Generated;
import com.paicbd.smsc.ws.SocketClient;
import com.paicbd.smsc.ws.SocketSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import paicbd.smsc.routing.component.CustomFrameHandler;
import paicbd.smsc.routing.util.AppProperties;

import java.util.List;

import static com.paicbd.smsc.utils.WebsocketConstants.CONNECT_HTTP2_GATEWAY_ENDPOINT;
import static com.paicbd.smsc.utils.WebsocketConstants.CONNECT_HTTP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.CONNECT_SIP_GATEWAYS_ENDPOINT;
import static com.paicbd.smsc.utils.WebsocketConstants.CONNECT_SMPP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.CONNECT_SS7_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_HTTP2_GATEWAYS_ENDPOINT;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_HTTP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_HTTP_SERVICE_PROVIDER;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_ROUTING_RULE;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_SIP_GATEWAYS_ENDPOINT;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_SMPP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_SMPP_SERVICE_PROVIDER;
import static com.paicbd.smsc.utils.WebsocketConstants.DELETE_SS7_CONFIG;
import static com.paicbd.smsc.utils.WebsocketConstants.STOP_HTTP2_GATEWAY_ENDPOINT;
import static com.paicbd.smsc.utils.WebsocketConstants.STOP_HTTP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.STOP_SIP_GATEWAYS_ENDPOINT;
import static com.paicbd.smsc.utils.WebsocketConstants.STOP_SMPP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.UPDATE_GENERAL_SETTINGS_SMPP_HTTP;
import static com.paicbd.smsc.utils.WebsocketConstants.UPDATE_HTTP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.UPDATE_HTTP_SERVICE_PROVIDER;
import static com.paicbd.smsc.utils.WebsocketConstants.UPDATE_ROUTING_RULE;
import static com.paicbd.smsc.utils.WebsocketConstants.UPDATE_SMPP_GATEWAY;
import static com.paicbd.smsc.utils.WebsocketConstants.UPDATE_SMPP_SERVICE_PROVIDER;
import static com.paicbd.smsc.utils.WebsocketConstants.UPDATE_SS7_CONFIG;

@Slf4j
@Generated
@Configuration
@RequiredArgsConstructor
public class WebSocketConfig {
    private final AppProperties appProperties;
    private final SocketSession socketSession;
    private final CustomFrameHandler customFrameHandler;

    @Bean
    public SocketClient socketClient() {
        List<String> topicsToSubscribe = List.of(
                UPDATE_ROUTING_RULE,
                DELETE_ROUTING_RULE,
                UPDATE_GENERAL_SETTINGS_SMPP_HTTP,
                UPDATE_SS7_CONFIG,
                CONNECT_SS7_GATEWAY,
                DELETE_SS7_CONFIG,
                UPDATE_SMPP_GATEWAY,
                CONNECT_SMPP_GATEWAY,
                STOP_SMPP_GATEWAY,
                DELETE_SMPP_GATEWAY,
                UPDATE_SMPP_SERVICE_PROVIDER,
                DELETE_SMPP_SERVICE_PROVIDER,
                UPDATE_HTTP_GATEWAY,
                CONNECT_HTTP_GATEWAY,
                STOP_HTTP_GATEWAY,
                DELETE_HTTP_GATEWAY,
                UPDATE_HTTP_SERVICE_PROVIDER,
                DELETE_HTTP_SERVICE_PROVIDER,
                DELETE_SIP_GATEWAYS_ENDPOINT,
                CONNECT_SIP_GATEWAYS_ENDPOINT,
                STOP_SIP_GATEWAYS_ENDPOINT,
                CONNECT_HTTP2_GATEWAY_ENDPOINT,
                STOP_HTTP2_GATEWAY_ENDPOINT,
                DELETE_HTTP2_GATEWAYS_ENDPOINT
        );
        UtilsRecords.WebSocketConnectionParams wsp = new UtilsRecords.WebSocketConnectionParams(
                appProperties.isWsEnabled(),
                appProperties.getWsHost(),
                appProperties.getWsPort(),
                appProperties.getWsPath(),
                topicsToSubscribe,
                appProperties.getWsHeaderName(),
                appProperties.getWsHeaderValue(),
                appProperties.getWsRetryInterval(),
                "ROUTING-MODULE"
        );
        return new SocketClient(customFrameHandler, wsp, socketSession);
    }
}
