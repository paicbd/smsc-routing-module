package paicbd.smsc.routing.component;

import com.paicbd.smsc.dto.MessageEvent;
import com.paicbd.smsc.dto.MessageRegister;
import com.paicbd.smsc.dto.RoutingRule;
import com.paicbd.smsc.scylla.ScyllaManager;
import com.paicbd.smsc.utils.GeneralSmscConstants;
import com.paicbd.smsc.utils.RegEventState;
import com.paicore.sba.stack.openapi.model.UeSmsContextData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoutingMatcherTest {
    @Mock
    private ConcurrentMap<Integer, List<RoutingRule>> routingRules;

    @Mock
    private ScyllaManager scyllaManager;

    @InjectMocks
    private RoutingMatcher routingMatcher;

    @Test
    @DisplayName("getRouting without rules for network id")
    void getRoutingWhenDoesNotExistRulesForNetworkId() {
        MessageEvent messageEvent = MessageEvent.builder()
                .originNetworkId(1)
                .build();

        RoutingRule foundRoutingRule = routingMatcher.getRouting(messageEvent);
        verify(routingRules).get(1);
        assertNull(foundRoutingRule);
    }

    @Test
    @DisplayName("getRouting when routing has no filter rules")
    void getRoutingWhenRoutingHasNotFilterRules() {
        RoutingRule.Destination destination = new RoutingRule.Destination();
        destination.setPriority(1);
        destination.setNetworkId(2);
        destination.setProtocol(GeneralSmscConstants.SMPP_PROTOCOL);
        destination.setNetworkType("GW");

        RoutingRule routingRule = RoutingRule.builder()
                .originNetworkId(1)
                .destination(List.of(destination))
                .hasFilterRules(false)
                .build();

        MessageEvent messageEvent = MessageEvent.builder()
                .originNetworkId(1)
                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                .build();

        routingRules = spy(new ConcurrentHashMap<>());
        routingRules.put(1, List.of(routingRule));
        routingMatcher = new RoutingMatcher(routingRules, scyllaManager);

        RoutingRule foundRoutingRule = routingMatcher.getRouting(messageEvent);
        verify(routingRules, times(2)).get(1);

        assertNotNull(foundRoutingRule);
        assertEquals(1, foundRoutingRule.getDestination().size());
    }

    @ParameterizedTest
    @MethodSource("allRoutingVariations")
    @DisplayName("getRouting parameterized cases")
    void getRouting(MessageEvent messageEvent, RoutingRule routingRule, boolean expectedNull) {
        routingRules = spy(new ConcurrentHashMap<>());
        routingRules.put(1, List.of(routingRule));
        routingMatcher = new RoutingMatcher(routingRules, scyllaManager);

        RoutingRule foundRoutingRule = routingMatcher.getRouting(messageEvent);
        verify(routingRules, atLeast(1)).get(1);

        if (expectedNull) {
            assertNull(foundRoutingRule);
            return;
        }

        assertNotNull(foundRoutingRule);
        assertEquals(1, foundRoutingRule.getDestination().size());

        RoutingRule.Destination destination = foundRoutingRule.getDestination().getFirst();
        assertEquals(1, destination.getPriority());
        assertEquals(2, destination.getNetworkId());
        assertEquals(GeneralSmscConstants.SMPP_PROTOCOL, destination.getProtocol());
        assertEquals("GW", destination.getNetworkType());
        assertEquals(routingRule.toString(), foundRoutingRule.toString());
    }

    static Stream<Arguments> allRoutingVariations() {
        List<RoutingRule.Destination> destinations =
                List.of(new RoutingRule.Destination(1, 2, GeneralSmscConstants.SMPP_PROTOCOL, "GW"));

        // MessageEvent, RoutingRule, ExpectedNullWhileFoundRoutingRule
        return Stream.of(
                Arguments.of(
                        MessageEvent.builder()
                                .originNetworkId(1)
                                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                                .sourceAddr("50580808080")
                                .sourceAddrTon(1)
                                .sourceAddrNpi(1)
                                .destinationAddr("50581818181")
                                .destAddrTon(1)
                                .destAddrNpi(1)
                                .imsi("4400127890123")
                                .networkNodeNumber("23")
                                .sccpCallingPartyAddress("0123456789")
                                .sriResponse(true)
                                .build(),
                        RoutingRule.builder()
                                .originRegexSourceAddr("^505\\d*")
                                .originRegexSourceAddrTon("^1\\d*")
                                .originRegexSourceAddrNpi("^1\\d*")
                                .originRegexDestinationAddr("^505\\d*")
                                .originRegexDestAddrTon("^1\\d*")
                                .originRegexDestAddrNpi("^1\\d*")
                                .regexImsiDigitsMask("^44\\d*")
                                .regexNetworkNodeNumber("^23\\d*")
                                .regexCallingPartyAddress("^012\\d*")
                                .sriResponse(true)
                                .destination(destinations)
                                .hasFilterRules(true)
                                .build(),
                        false
                ),
                Arguments.of(
                        MessageEvent.builder()
                                .originNetworkId(1)
                                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                                .sourceAddr("50580808080")
                                .sourceAddrTon(1)
                                .sourceAddrNpi(1)
                                .destinationAddr("50581818181")
                                .destAddrTon(1)
                                .destAddrNpi(1)
                                .imsi("4400127890123")
                                .networkNodeNumber("23")
                                .sccpCallingPartyAddress("0123456789")
                                .sriResponse(true)
                                .build(),
                        RoutingRule.builder()
                                .originRegexSourceAddr("^505\\d*")
                                .originRegexSourceAddrTon("^1\\d*")
                                .originRegexSourceAddrNpi("^1\\d*")
                                .originRegexDestinationAddr("^506\\d*")
                                .originRegexDestAddrTon("^1\\d*")
                                .originRegexDestAddrNpi("^1\\d*")
                                .regexImsiDigitsMask("^44\\d*")
                                .regexNetworkNodeNumber("^23\\d*")
                                .regexCallingPartyAddress("^012\\d*")
                                .sriResponse(true)
                                .destination(destinations)
                                .hasFilterRules(true)
                                .build(),
                        true
                ),
                Arguments.of(
                        MessageEvent.builder()
                                .originNetworkId(1)
                                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                                .sourceAddr("50580808080")
                                .sourceAddrTon(1)
                                .sourceAddrNpi(1)
                                .destinationAddr("50581818181")
                                .destAddrTon(1)
                                .destAddrNpi(1)
                                .imsi("4400127890123")
                                .networkNodeNumber("23")
                                .sccpCallingPartyAddress("0123456789")
                                .sriResponse(true)
                                .shortMessage("Your OTP is 123456")
                                .build(),
                        RoutingRule.builder()
                                .originRegexSourceAddr("")
                                .originRegexSourceAddrTon("^1\\d*")
                                .originRegexSourceAddrNpi("^1\\d*")
                                .originRegexDestinationAddr("^506\\d*")
                                .originRegexDestAddrTon("^1\\d*")
                                .originRegexDestAddrNpi("^1\\d*")
                                .regexImsiDigitsMask("^44\\d*")
                                .regexNetworkNodeNumber("^23\\d*")
                                .regexCallingPartyAddress("^012\\d*")
                                .regexShortMessage("(?i).*OTP.*")
                                .sriResponse(true)
                                .destination(destinations)
                                .hasFilterRules(true)
                                .build(),
                        true
                ),
                Arguments.of(
                        MessageEvent.builder()
                                .originNetworkId(1)
                                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                                .sourceAddr("50580808080")
                                .sourceAddrTon(1)
                                .sourceAddrNpi(1)
                                .destinationAddr("50581818181")
                                .destAddrTon(1)
                                .destAddrNpi(1)
                                .imsi("4400127890123")
                                .networkNodeNumber("23")
                                .sccpCallingPartyAddress("0123456789")
                                .sriResponse(true)
                                .build(),
                        RoutingRule.builder()
                                .originRegexSourceAddr("")
                                .originRegexSourceAddrTon("^1\\d*")
                                .originRegexSourceAddrNpi("^1\\d*")
                                .originRegexDestinationAddr("^506\\d*")
                                .originRegexDestAddrTon("^1\\d*")
                                .originRegexDestAddrNpi("^1\\d*")
                                .regexImsiDigitsMask("^44\\d*")
                                .regexNetworkNodeNumber("^23\\d*")
                                .regexCallingPartyAddress("^012\\d*")
                                .sriResponse(true)
                                .destination(destinations)
                                .hasFilterRules(true)
                                .build(),
                        true
                ),
                Arguments.of(
                        MessageEvent.builder()
                                .originNetworkId(1)
                                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                                .sourceAddr("50580808080")
                                .sourceAddrTon(1)
                                .sourceAddrNpi(1)
                                .destinationAddr("50581818181")
                                .destAddrTon(1)
                                .destAddrNpi(1)
                                .imsi("4400127890123")
                                .networkNodeNumber("23")
                                .sccpCallingPartyAddress("0123456789")
                                .customParams(getCustomParamsForMessage())
                                .build(),
                        RoutingRule.builder()
                                .originNetworkId(1)
                                .originRegexSourceAddr("")
                                .originRegexSourceAddrTon("")
                                .originRegexSourceAddrNpi("")
                                .originRegexDestinationAddr("")
                                .originRegexDestAddrTon("")
                                .originRegexDestAddrNpi("")
                                .regexImsiDigitsMask("")
                                .regexNetworkNodeNumber("")
                                .regexCallingPartyAddress("")
                                .destination(destinations)
                                .customParamsMatcher(
                                        getCustomParamMatcherList(true, false, "ABDF-107", 505))
                                .hasFilterRules(true)
                                .build(),
                        false
                ),
                Arguments.of(
                        MessageEvent.builder()
                                .originNetworkId(1)
                                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                                .sourceAddr("50580808080")
                                .sourceAddrTon(1)
                                .sourceAddrNpi(1)
                                .destinationAddr("50581818181")
                                .destAddrTon(1)
                                .destAddrNpi(1)
                                .imsi("4400127890123")
                                .networkNodeNumber("23")
                                .sccpCallingPartyAddress("0123456789")
                                .customParams(getCustomParamsForMessage())
                                .build(),
                        RoutingRule.builder()
                                .originNetworkId(1)
                                .originRegexSourceAddr("")
                                .originRegexSourceAddrTon("")
                                .originRegexSourceAddrNpi("")
                                .originRegexDestinationAddr("")
                                .originRegexDestAddrTon("")
                                .originRegexDestAddrNpi("")
                                .regexImsiDigitsMask("")
                                .regexNetworkNodeNumber("")
                                .regexCallingPartyAddress("")
                                .destination(destinations)
                                .customParamsMatcher(
                                        getCustomParamMatcherList(false, true, "ABDE-107", 508))
                                .hasFilterRules(true)
                                .build(),
                        true
                )
        );
    }

    private static Map<String, Object> getCustomParamsForMessage() {
        return Map.of("external",
                Map.ofEntries(
                        Map.entry("isVip", true),
                        Map.entry("isFake", false),
                        Map.entry("priorityRule", "ABDF-107"),
                        Map.entry("deep", Map.ofEntries(Map.entry("prefix", 505)))
                )
        );
    }

    private static List<RoutingRule.CustomParamMatcher> getCustomParamMatcherList(
            Object isVipMatcher, Object isFakeMatcher, Object priorityRuleMatcher, Object deepPrefixMatcher) {
        return List.of(
                new RoutingRule.CustomParamMatcher("customParams.external.isVip", isVipMatcher),
                new RoutingRule.CustomParamMatcher("customParams.external.isFake", isFakeMatcher),
                new RoutingRule.CustomParamMatcher("external.priorityRule", priorityRuleMatcher), // the customParam prefix is ignored if exists
                new RoutingRule.CustomParamMatcher("external.deep.prefix", deepPrefixMatcher)
        );
    }

    @Test
    @DisplayName("validate SIP destination when the MSISDN has an active SIP registration")
    void validateProtocolWithRegisterDataWhenSipIsSupportedThenKeepCurrentDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(activeSipRegistration());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination),
                event
        );

        assertEquals(currentDestination, result);
        assertTrue(event.isSipMessageSupported());
        assertEquals("sip:user@domain", event.getDestination());
        verify(scyllaManager).getSipRegistrationByMsisdn("50599999999");
    }

    @Test
    @DisplayName("validate SIP registration is discarded when its state is not ACTIVE")
    void validateProtocolWithRegisterDataWhenSipRegistrationIsNotActiveThenLookForAnotherDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        MessageRegister inactiveRegistration = MessageRegister.builder()
                .msisdn("50599999999")
                .aor("sip:user@domain")
                .regEventState(RegEventState.INACTIVE)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(inactiveRegistration);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination),
                event
        );

        assertEquals(secondDestination, result);
        assertFalse(event.isSipMessageSupported());
        assertNull(event.getDestination());
    }

    @Test
    @DisplayName("validate non-SIP destination when SIP not supported")
    void validateProtocolWithRegisterDataWhenSipIsNotSupportedThenReturnNextNonSipDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination thirdDestination = new RoutingRule.Destination(3, 4, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(null);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination, thirdDestination),
                event
        );

        assertNotNull(result);
        assertEquals(4, result.getNetworkId());
        assertEquals(GeneralSmscConstants.SMPP_PROTOCOL, result.getProtocol());
        assertFalse(event.isSipMessageSupported());
        assertTrue(retryDestNetworkIds(event).containsAll(List.of("2", "3")));
    }

    @Test
    @DisplayName("validate HTTP2 destination is used as fallback when SIP not supported and the SUPI is registered")
    void validateProtocolWithRegisterDataWhenSipIsNotSupportedThenReturnRegisteredHttp2Destination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(null);
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(ueSmsContextData());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination),
                event
        );

        assertEquals(secondDestination, result);
        assertFalse(event.isSipMessageSupported());
        assertEquals("imsi-001010000000001", event.getDestination());
        verify(scyllaManager).getSipRegistrationByMsisdn("50599999999");
        verify(scyllaManager).getActiveSmsfUeSmsContextByGpsi("50599999999");
    }

    @Test
    @DisplayName("validate HTTP2 destination is discarded when the subscriber is marked inactive")
    void validateProtocolWithRegisterDataWhenHttp2SubscriberIsInactiveThenLookForAnotherDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(null);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination),
                event
        );

        assertEquals(secondDestination, result);
        assertFalse(event.isHttp2MessageSupported());
        assertNull(event.getDestination());
    }


    @Test
    @DisplayName("validate HTTP2 fallback is discarded too when the SUPI is not registered and SIP is not supported")
    void validateProtocolWithRegisterDataWhenNeitherSipNorHttp2AreRegisteredThenReturnNextProtocolDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination thirdDestination = new RoutingRule.Destination(3, 4, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(null);
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(null);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination, thirdDestination),
                event
        );

        assertNotNull(result);
        assertEquals(4, result.getNetworkId());
        assertEquals(GeneralSmscConstants.SMPP_PROTOCOL, result.getProtocol());
        assertNull(event.getDestination());
        assertTrue(retryDestNetworkIds(event).containsAll(List.of("2", "3")));
    }

    @Test
    @DisplayName("validate non destination when Only have SIP destination and SIP not supported")
    void validateProtocolWithRegisterDataWhenOnlyHaveSipDestinationAndSipIsNotSupportedThenReturnNoDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(null);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination),
                event
        );

        assertNull(result);
        assertTrue(retryDestNetworkIds(event).containsAll(List.of("2", "3")));
    }

    @Test
    @DisplayName("validate registeredDelivery is set to 0 when origin is SMPP from Gateway and SIP is supported")
    void validateProtocolWithRegisterDataWhenOriginIsSmppGatewayThenRegisteredDeliveryIsZero() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                .originNetworkType("GW")
                .registeredDelivery(1)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(activeSipRegistration());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        assertTrue(event.isSipMessageSupported());
        assertEquals(0, event.getRegisteredDelivery());
        assertEquals("sip:user@domain", event.getDestination());
    }

    @Test
    @DisplayName("validate registeredDelivery is set to 0 when origin is HTTP from Gateway and SIP is supported")
    void validateProtocolWithRegisterDataWhenOriginIsHttpGatewayThenRegisteredDeliveryIsZero() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .originProtocol(GeneralSmscConstants.HTTP_PROTOCOL)
                .originNetworkType("GW")
                .registeredDelivery(1)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(activeSipRegistration());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        assertTrue(event.isSipMessageSupported());
        assertEquals(0, event.getRegisteredDelivery());
        assertEquals("sip:user@domain", event.getDestination());
    }

    @Test
    @DisplayName("validate registeredDelivery is kept when origin is SMPP from Service Provider and SIP is supported")
    void validateProtocolWithRegisterDataWhenOriginIsSmppServiceProviderThenRegisteredDeliveryUnchanged() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                .originNetworkType("SP")
                .registeredDelivery(1)
                .build();
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(activeSipRegistration());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        assertTrue(event.isSipMessageSupported());
        assertEquals(1, event.getRegisteredDelivery());
        assertEquals("sip:user@domain", event.getDestination());
    }

    @Test
    @DisplayName("validate SIP lookup is skipped when the event already resolved the SIP registration")
    void validateProtocolWithRegisterDataWhenSipMessageSupportedIsAlreadyTrueThenSkipScyllaLookup() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .sipMessageSupported(true)
                .build();

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        verify(scyllaManager, never()).getSipRegistrationByMsisdn(anyString());
    }

    @Test
    @DisplayName("validate destination is returned untouched when its protocol needs no registration lookup")
    void validateProtocolWithRegisterDataWhenProtocolDoesNotRequireRegistrationThenReturnCurrentDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        verify(scyllaManager, never()).getSipRegistrationByMsisdn(anyString());
        verify(scyllaManager, never()).getActiveSmsfUeSmsContextByGpsi(anyString());
    }

    @Test
    @DisplayName("validate HTTP2 destination when the GPSI has an SMSF UE SMS context")
    void validateProtocolWithRegisterDataWhenHttp2IsSupportedThenKeepCurrentDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(ueSmsContextData());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination),
                event
        );

        assertEquals(currentDestination, result);
        assertEquals("imsi-001010000000001", event.getDestination());
        verify(scyllaManager).getActiveSmsfUeSmsContextByGpsi("50599999999");
    }

    @Test
    @DisplayName("validate SIP destination is used as fallback when HTTP2 not supported and the MSISDN is registered")
    void validateProtocolWithRegisterDataWhenHttp2IsNotSupportedThenReturnRegisteredSipDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination thirdDestination = new RoutingRule.Destination(3, 4, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(null);
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(activeSipRegistration());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination, thirdDestination),
                event
        );

        assertEquals(secondDestination, result);
        assertTrue(event.isSipMessageSupported());
        assertEquals("sip:user@domain", event.getDestination());
        verify(scyllaManager).getActiveSmsfUeSmsContextByGpsi("50599999999");
        verify(scyllaManager).getSipRegistrationByMsisdn("50599999999");
    }

    @Test
    @DisplayName("validate SIP fallback is discarded too when the MSISDN is not registered and HTTP2 not supported")
    void validateProtocolWithRegisterDataWhenNeitherHttp2NorSipAreRegisteredThenReturnNextProtocolDestination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination thirdDestination = new RoutingRule.Destination(3, 4, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(null);
        when(scyllaManager.getSipRegistrationByMsisdn("50599999999")).thenReturn(null);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination, thirdDestination),
                event
        );

        assertNotNull(result);
        assertEquals(4, result.getNetworkId());
        assertEquals(GeneralSmscConstants.SMPP_PROTOCOL, result.getProtocol());
        assertFalse(event.isSipMessageSupported());
        assertNull(event.getDestination());
        assertTrue(retryDestNetworkIds(event).containsAll(List.of("2", "3")));
    }

    @Test
    @DisplayName("validate next destination when HTTP2 not supported skips every HTTP2 destination")
    void validateProtocolWithRegisterDataWhenHttp2IsNotSupportedThenSkipsEveryHttp2Destination() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination thirdDestination = new RoutingRule.Destination(3, 4, GeneralSmscConstants.SMPP_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(null);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination, thirdDestination),
                event
        );

        assertNotNull(result);
        assertEquals(4, result.getNetworkId());
        assertEquals(GeneralSmscConstants.SMPP_PROTOCOL, result.getProtocol());
        assertNull(event.getDestination());
        // the whole HTTP2 protocol is discarded after a single lookup, the second HTTP2 route is not queried again
        verify(scyllaManager, times(1)).getActiveSmsfUeSmsContextByGpsi("50599999999");
        assertTrue(retryDestNetworkIds(event).containsAll(List.of("2", "3")));
    }

    @Test
    @DisplayName("validate no destination when only HTTP2 destinations exist and HTTP2 not supported")
    void validateProtocolWithRegisterDataWhenOnlyHttp2DestinationsLeftAndHttp2NotSupportedThenReturnNull() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        RoutingRule.Destination secondDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(null);

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination, secondDestination),
                event
        );

        assertNull(result);
        assertNull(event.getDestination());
        assertTrue(retryDestNetworkIds(event).containsAll(List.of("2", "3")));
    }

    @Test
    @DisplayName("validate registeredDelivery is set to 0 when origin is SMPP from Gateway and HTTP2 is supported")
    void validateProtocolWithRegisterDataWhenOriginIsSmppGatewayAndHttp2SupportedThenRegisteredDeliveryIsZero() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                .originNetworkType("GW")
                .registeredDelivery(1)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(ueSmsContextData());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        assertEquals(0, event.getRegisteredDelivery());
        assertEquals("imsi-001010000000001", event.getDestination());
    }

    @Test
    @DisplayName("validate registeredDelivery is kept when origin is SMPP from Service Provider and HTTP2 is supported")
    void validateProtocolWithRegisterDataWhenOriginIsSmppServiceProviderAndHttp2SupportedThenRegisteredDeliveryUnchanged() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .originProtocol(GeneralSmscConstants.SMPP_PROTOCOL)
                .originNetworkType("SP")
                .registeredDelivery(1)
                .build();
        when(scyllaManager.getActiveSmsfUeSmsContextByGpsi("50599999999")).thenReturn(ueSmsContextData());

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        assertEquals(1, event.getRegisteredDelivery());
        assertEquals("imsi-001010000000001", event.getDestination());
    }

    @Test
    @DisplayName("validate HTTP2 lookup is skipped when the event already resolved the SMSF context")
    void validateProtocolWithRegisterDataWhenHttp2MessageSupportedIsAlreadyTrueThenSkipScyllaLookup() {
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.HTTP2_PROTOCOL, "GW");
        MessageEvent event = MessageEvent.builder()
                .destinationAddr("50599999999")
                .retryDestNetworkId("")
                .destNetworkId(2)
                .http2MessageSupported(true)
                .build();

        RoutingRule.Destination result = routingMatcher.validateProtocolWithRegisterData(
                currentDestination,
                List.of(currentDestination),
                event
        );

        assertEquals(currentDestination, result);
        verify(scyllaManager, never()).getActiveSmsfUeSmsContextByGpsi(anyString());
    }

    private static MessageRegister activeSipRegistration() {
        return MessageRegister.builder()
                .msisdn("50599999999")
                .aor("sip:user@domain")
                .regEventState(RegEventState.ACTIVE)
                .build();
    }

    private static UeSmsContextData ueSmsContextData() {
        UeSmsContextData registerData = new UeSmsContextData();
        registerData.setSupi("imsi-001010000000001");
        return registerData;
    }

    private static List<String> retryDestNetworkIds(MessageEvent event) {
        return Arrays.stream(event.getRetryDestNetworkId().split(",")).distinct().toList();
    }

    @Test
    @DisplayName("getDestinationForAlternative when RetryDestNetworkId Is Null")
    void getDestinationForAlternativeWhenRetryDestNetworkIdIsNull() {
        RoutingRule routingRule = new RoutingRule();
        RoutingRule.Destination currentDestination = new RoutingRule.Destination(1, 2, GeneralSmscConstants.SIP_PROTOCOL, "GW");
        RoutingRule.Destination nextDestination = new RoutingRule.Destination(2, 3, GeneralSmscConstants.HTTP_PROTOCOL, "GW");

        routingRule.setDestination(List.of(currentDestination, nextDestination));
        MessageEvent event = MessageEvent.builder()
                .sourceAddr("50588888888")
                .destinationAddr("50599999999")
                .originNetworkId(1)
                .destNetworkId(2)
                .retryDestNetworkId(null)
                .build();

        RoutingRule.Destination result = routingMatcher.getDestinationForAlternative(routingRule, event);
        assertNotNull(result);
        assertEquals(2, result.getPriority());
        assertEquals(3, result.getNetworkId());
    }
}
