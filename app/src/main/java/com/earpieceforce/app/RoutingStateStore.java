package com.earpieceforce.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Persists display state only. The original audio settings stay in the live service's memory. */
final class RoutingStateStore {
    static final String ACTION_STATUS_CHANGED = "com.earpieceforce.app.STATUS_CHANGED";

    private static final String PREFS = "routing_state";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_STATUS = "status";
    private static final String KEY_ROUTE = "route";
    private static final String KEY_SYSTEM_WIDE = "system_wide";

    private RoutingStateStore() {
    }

    static void save(Context context, boolean enabled, String status, String route, String systemWide) {
        preferences(context).edit()
                .putBoolean(KEY_ENABLED, enabled)
                .putString(KEY_STATUS, status)
                .putString(KEY_ROUTE, route)
                .putString(KEY_SYSTEM_WIDE, systemWide)
                .apply();
    }

    static void saveSystemWideObservation(Context context, String observation) {
        preferences(context).edit().putString(KEY_SYSTEM_WIDE, observation).apply();
    }

    static Snapshot read(Context context) {
        SharedPreferences prefs = preferences(context);
        return new Snapshot(
                prefs.getBoolean(KEY_ENABLED, false),
                prefs.getString(KEY_STATUS, context.getString(R.string.status_idle)),
                prefs.getString(KEY_ROUTE, context.getString(R.string.route_idle)),
                prefs.getString(KEY_SYSTEM_WIDE, context.getString(R.string.system_wide_idle))
        );
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static final class Snapshot {
        final boolean enabled;
        final String status;
        final String route;
        final String systemWide;

        Snapshot(boolean enabled, String status, String route, String systemWide) {
            this.enabled = enabled;
            this.status = status;
            this.route = route;
            this.systemWide = systemWide;
        }
    }
}

