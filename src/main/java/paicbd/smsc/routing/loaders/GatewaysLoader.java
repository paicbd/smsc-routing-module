package paicbd.smsc.routing.loaders;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentMap;

import com.paicbd.smsc.dto.Http2Gateway;
import com.paicbd.smsc.dto.SipGateways;
import com.paicbd.smsc.dto.diameter.DiameterConfig;
import com.paicbd.smsc.utils.Converter;
import com.paicbd.smsc.utils.GeneralSmscConstants;
import org.springframework.stereotype.Component;

import com.paicbd.smsc.dto.Gateway;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.Assert;
import com.paicbd.smsc.utils.RedisManager;

@Slf4j
@Component
@RequiredArgsConstructor
public class GatewaysLoader {
    private final RedisManager redisManager;
    private final ConcurrentMap<Integer, Gateway> gateways;
    private final ConcurrentMap<Integer, DiameterConfig> diameterGatewayMap;
    private final ConcurrentMap<Integer, SipGateways> sipGatewaysConcurrentMap;
    private final ConcurrentMap<Integer, Http2Gateway> http2GatewayMap;

    @PostConstruct
    public void init() {
        this.loadGateways();
        this.loadDiameterGateways();
        this.loadSipGateways();
        this.loadHttp2Gateways();
    }

    private void loadGateways() {
        Map<String, String> gatewaysRedisMap = redisManager.hgetAll(GeneralSmscConstants.SMPP_HTTP_GATEWAYS_HASH_NAME);
        if (gatewaysRedisMap.isEmpty()) {
            log.warn("No gateways found in cache.");
            return;
        }

        gatewaysRedisMap.forEach((networkId, gatewayInRaw) -> {
            Gateway gateway = Converter.stringToObject(gatewayInRaw, Gateway.class);
            Assert.notNull(gateway, "An error occurred while casting Gateway in loadGateways");
            gateways.put(gateway.getNetworkId(), gateway);
        });

        log.info("Finished loading gateways for {} networkIds", gateways.size());
    }

    private void loadDiameterGateways() {
        Map<String, String> diameterConfigMap = redisManager.hgetAll(GeneralSmscConstants.DIAMETER_GATEWAYS_HASH_NAME);
        if (diameterConfigMap.isEmpty()) {
            log.warn("No diameter configuration for gateways found in Redis");
            return;
        }

        diameterConfigMap.forEach((id, diameterConfigInRaw) -> {
           try {
               DiameterConfig diameterConfig =  Converter.stringToObject(diameterConfigInRaw, DiameterConfig.class);
               Assert.notNull(diameterConfig, "An error occurred while casting DiameterConfig in loadGateways");
               diameterGatewayMap.put(diameterConfig.getNetworkId(), diameterConfig);
           } catch (Exception e) {
               log.error("Error while casting DiameterConfig in loadGateways for id {}", id, e);
           }
        });
        log.info("Finished loading Diameter gateways for {} networkIds", diameterGatewayMap.size());
    }

    private void loadSipGateways() {
        Map<String, String> sipGatewaysMapFromRedis = redisManager.hgetAll(GeneralSmscConstants.SIP_GATEWAYS_HASH_NAME);
        if (sipGatewaysMapFromRedis.isEmpty()) {
            log.warn("No SIP gateways found for connect");
            return;
        }

        sipGatewaysMapFromRedis.forEach((id, sipGatewaysInRaw) -> {
            try {
                SipGateways sipGateways =  Converter.stringToObject(sipGatewaysInRaw, SipGateways.class);
                Assert.notNull(sipGateways, "An error occurred while casting sip gateway in loadSipGateways");
                sipGatewaysConcurrentMap.put(sipGateways.getNetworkId(), sipGateways);
            } catch (Exception e) {
                log.error("Error while casting sip gateways in loadSipGateways for id {}", id, e);
            }
        });
        log.info("Finished loading sip gateways for {} networkIds", sipGatewaysConcurrentMap.size());
    }

    public void updateGateway(String networkId) {
        Assert.notNull(networkId, "NetworkId is null on updateGateway");
        String gatewayInRaw = redisManager.hget(GeneralSmscConstants.SMPP_HTTP_GATEWAYS_HASH_NAME, networkId);
        if (gatewayInRaw == null) {
            log.warn("Gateways was not found on updateGateway");
            return;
        }
        Gateway gateway = Converter.stringToObject(gatewayInRaw, Gateway.class);
        Assert.notNull(gateway, "An error occurred while casting Gateway in updateGateway");

        gateways.put(gateway.getNetworkId(), gateway);
        log.info("The gateway has been updated successfully. NetworkId {}: Gateway {}", networkId, gateway);
    }

    public void deleteGateway(String networkId) {
        Assert.notNull(networkId, "NetworkId is null on deleteGateway");
        gateways.remove(Integer.parseInt(networkId));
        log.info("The gateway has been deleted successfully. NetworkId {}", networkId);
    }

    public void updateSipGateways(String networkId) {
        Assert.notNull(networkId, "NetworkId is null on updateSipGateways");
        String sipGatewaysInRaw = redisManager.hget(GeneralSmscConstants.SIP_GATEWAYS_HASH_NAME, networkId);
        if (sipGatewaysInRaw == null) {
            log.warn("SIP gateway was not found on updateGateway");
            return;
        }
        SipGateways sipGateways = Converter.stringToObject(sipGatewaysInRaw, SipGateways.class);
        Assert.notNull(sipGateways, "An error occurred while casting SIP gateways in sipGateways");

        sipGatewaysConcurrentMap.put(sipGateways.getNetworkId(), sipGateways);
        log.info("The gateway has been updated successfully. NetworkId {}: SIP gateways {}", networkId, sipGateways);
    }

    public void deleteSipGateways(String networkId) {
        Assert.notNull(networkId, "NetworkId is null on deleteSipGateways");
        sipGatewaysConcurrentMap.remove(Integer.parseInt(networkId));
        log.info("The SIP gateways has been deleted successfully. NetworkId {}", networkId);
    }

    public void updateDiameterGateway(String id) {
        Assert.notNull(id, "Id is null on updateDiameterGateway");
        String diameterGatewayInRaw = redisManager.hget(GeneralSmscConstants.DIAMETER_GATEWAYS_HASH_NAME, id);
        if (diameterGatewayInRaw == null) {
            log.warn("Diameter Gateway was not found on updateGateway");
            return;
        }
        DiameterConfig diameterConfig =  Converter.stringToObject(diameterGatewayInRaw, DiameterConfig.class);
        Assert.notNull(diameterConfig, "An error occurred while casting DiameterConfig in updateDiameterGateway");
        diameterGatewayMap.put(diameterConfig.getNetworkId(), diameterConfig);
        log.info("The Diameter gateway has been updated successfully. NetworkId {}: Gateway {}", diameterConfig.getNetworkId(), diameterConfig);
    }

    public void deleteDiameterGateway(String id) {
        Assert.notNull(id, "Id is null on deleteDiameterGateway");
        diameterGatewayMap.entrySet().removeIf(entry -> entry.getValue().getId().toString().equals(id));
        log.info("The Diameter gateway has been deleted successfully. Id {}", id);
    }

    private void loadHttp2Gateways() {
        Map<String, String> http2GatewaysMapFromRedis = redisManager.hgetAll(GeneralSmscConstants.HTTP2_GATEWAYS_HASH_NAME);
        if (http2GatewaysMapFromRedis.isEmpty()) {
            log.warn("No HTTP2 gateways found for connect");
            return;
        }

        http2GatewaysMapFromRedis.forEach((id, http2GatewaysInRaw) -> {
            try {
                Http2Gateway http2Gateways =  Converter.stringToObject(http2GatewaysInRaw, Http2Gateway.class);
                Assert.notNull(http2Gateways, "An error occurred while casting HTTP2 gateway in loadHttp2Gateways");
                http2GatewayMap.put(http2Gateways.getNetworkId(), http2Gateways);
            } catch (Exception e) {
                log.error("Error while casting HTTP2 gateways in loadHttp2Gateways for id {}", id, e);
            }
        });
        log.info("Finished loading HTTP2 gateways for {} networkIds", http2GatewayMap.size());
    }

    public void updateHttp2Gateways(String networkId) {
        Assert.notNull(networkId, "NetworkId is null on updateHttp2Gateways");
        String http2GatewaysInRaw = redisManager.hget(GeneralSmscConstants.HTTP2_GATEWAYS_HASH_NAME, networkId);
        if (Objects.isNull(http2GatewaysInRaw)) {
            log.warn("HTTP2 gateway was not found on updateGateway");
            return;
        }
        Http2Gateway http2Gateways = Converter.stringToObject(http2GatewaysInRaw, Http2Gateway.class);
        Assert.notNull(http2Gateways, "An error occurred while casting HTTP2 gateways in sipGateways");

        http2GatewayMap.put(http2Gateways.getNetworkId(), http2Gateways);
        log.info("The gateway has been updated successfully. NetworkId {}: HTTP2 gateways {}", networkId, http2Gateways);
    }

    public void deleteHttp2Gateways(String networkId) {
        Assert.notNull(networkId, "NetworkId is null on deleteHttp2Gateways");
        http2GatewayMap.remove(Integer.parseInt(networkId));
        log.info("The HTTP2 gateways has been deleted successfully. NetworkId {}", networkId);
    }

}
