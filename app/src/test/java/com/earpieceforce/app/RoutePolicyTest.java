package com.earpieceforce.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RoutePolicyTest {
    @Test
    public void android11UsesLegacyCommunicationRouteFallback() {
        assertFalse(RoutePolicy.supportsExplicitCommunicationDevice(30));
    }

    @Test
    public void android12AndNewerCanRequestCommunicationDevice() {
        assertTrue(RoutePolicy.supportsExplicitCommunicationDevice(31));
        assertTrue(RoutePolicy.supportsExplicitCommunicationDevice(35));
    }

    @Test
    public void publicCommunicationRoutingNeverPromisesSystemWideMediaControl() {
        assertFalse(RoutePolicy.guaranteesOtherAppMediaRouting());
    }
}
