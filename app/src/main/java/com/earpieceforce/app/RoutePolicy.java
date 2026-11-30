package com.earpieceforce.app;

/** Pure policy facts shared by the implementation and its local unit tests. */
final class RoutePolicy {
    private static final int API_31 = 31;

    private RoutePolicy() {
    }

    static boolean supportsExplicitCommunicationDevice(int sdkInt) {
        return sdkInt >= API_31;
    }

    static boolean guaranteesOtherAppMediaRouting() {
        // Public Android communication routing is deliberately not a system-media routing API.
        return false;
    }
}
