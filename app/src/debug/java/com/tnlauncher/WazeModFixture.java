package com.tnlauncher;

import android.os.Bundle;
import android.os.SystemClock;

/**
 * Fixtures deterministas de la Data API de Waze Mod SOLO para el variant debug.
 * AGP no incluye app/src/debug en el APK de release; no hay constantes de escenario
 * ni datos de prueba en el bytecode de producción.
 */
final class WazeModFixture {
    static final String[] TEST_SCENARIOS = {
        "full", "overspeed", "speed-min", "avg-zone", "limit-change",
        "jam", "alerts3", "lanes", "roundabout-then", "non-navigating"
    };

    private WazeModFixture() { }

    private static Bundle testAlert(int type, int dist, int value, int sev, int delay) {
        Bundle a = new Bundle();
        a.putInt("type", type);
        a.putInt("distance_m", dist);
        if (value > 0) a.putInt("value", value);
        if (sev > 0) a.putInt("jam_severity", sev);
        if (delay > 0) a.putInt("jam_delay_min", delay);
        return a;
    }

    private static Bundle testLane(int directions, int recommended) {
        Bundle l = new Bundle();
        l.putInt("directions", directions);
        l.putInt("recommended", recommended);
        return l;
    }

    /** Construye una instantánea completa de los 22 campos de la Data API para un escenario conocido. */
    static Bundle demoBundle(String scenario) {
        if (scenario == null) return null;
        boolean known = false;
        for (int i = 0; i < TEST_SCENARIOS.length; i++) if (TEST_SCENARIOS[i].equals(scenario)) known = true;
        if (!known) return null;
        Bundle b = new Bundle();
        b.putInt("api", 1);
        b.putLong("timestamp", SystemClock.elapsedRealtime());
        b.putBoolean("navigating", true);
        b.putInt("speed", 72);
        b.putInt("speed_limit", 60);
        b.putInt("speed_min", 0);
        b.putBoolean("overspeed", false);
        b.putInt("turn", 1);
        b.putInt("then_turn", 3);
        b.putInt("turn_distance_m", 450);
        b.putInt("roundabout_exit", 0);
        b.putString("current_street", "Av. El Dorado");
        b.putString("next_street", "Calle 53");
        b.putString("eta_clock", "14:35");
        b.putInt("eta_minutes", 18);
        b.putInt("remaining_m", 7400);
        b.putBoolean("avg_zone", false);
        b.putInt("avg_remaining_m", -1);
        b.putInt("avg_recommended_speed", 0);
        b.putInt("avg_percent", -1);
        b.putParcelableArray("lanes", new Bundle[]{ testLane(1 | 2, 2), testLane(1, 1), testLane(1 | 16, 0) });
        b.putParcelableArray("alerts", new Bundle[]{ testAlert(WazeMod.ALERT_SPEED_CAMERA, 1200, 0, 0, 0) });

        if ("full".equals(scenario)) {
            b.putInt("speed", 92); b.putInt("speed_limit", 80); b.putInt("speed_min", 60);
            b.putBoolean("overspeed", true); b.putInt("turn", 10); b.putInt("then_turn", 3);
            b.putInt("roundabout_exit", 2);
            b.putBoolean("avg_zone", true); b.putInt("avg_remaining_m", 1200);
            b.putInt("avg_recommended_speed", 65); b.putInt("avg_percent", 112);
            b.putParcelableArray("alerts", new Bundle[]{
                testAlert(WazeMod.ALERT_LIMIT_CHANGE, 320, 60, 0, 0),
                testAlert(WazeMod.ALERT_JAM, 850, 0, 4, 12),
                testAlert(WazeMod.ALERT_SPEED_CAMERA, 1400, 0, 0, 0)
            });
        } else if ("overspeed".equals(scenario)) {
            b.putInt("speed", 110); b.putInt("speed_limit", 80); b.putBoolean("overspeed", true);
        } else if ("speed-min".equals(scenario)) {
            b.putInt("speed", 35); b.putInt("speed_limit", 80); b.putInt("speed_min", 60);
        } else if ("avg-zone".equals(scenario)) {
            b.putInt("speed", 78); b.putInt("speed_limit", 80);
            b.putBoolean("avg_zone", true); b.putInt("avg_remaining_m", 1500);
            b.putInt("avg_recommended_speed", 55); b.putInt("avg_percent", 120);
        } else if ("limit-change".equals(scenario)) {
            b.putParcelableArray("alerts", new Bundle[]{ testAlert(WazeMod.ALERT_LIMIT_CHANGE, 320, 60, 0, 0) });
        } else if ("jam".equals(scenario)) {
            b.putParcelableArray("alerts", new Bundle[]{ testAlert(WazeMod.ALERT_JAM, 650, 0, 5, 18) });
        } else if ("alerts3".equals(scenario)) {
            b.putParcelableArray("alerts", new Bundle[]{
                testAlert(WazeMod.ALERT_POLICE, 220, 0, 0, 0),
                testAlert(WazeMod.ALERT_LIMIT_CHANGE, 540, 50, 0, 0),
                testAlert(WazeMod.ALERT_JAM, 980, 0, 3, 7)
            });
        } else if ("lanes".equals(scenario)) {
            b.putParcelableArray("lanes", new Bundle[]{
                testLane(2, 2), testLane(1, 1), testLane(1, 1), testLane(1 | 32, 32)
            });
        } else if ("roundabout-then".equals(scenario)) {
            b.putInt("turn", 10); b.putInt("then_turn", 2); b.putInt("roundabout_exit", 3);
            b.putInt("turn_distance_m", 180);
        } else if ("non-navigating".equals(scenario)) {
            b.putBoolean("navigating", false); b.putInt("speed", 52); b.putInt("speed_limit", 60);
            b.putInt("turn", 0); b.putInt("then_turn", 0);
            b.putString("next_street", ""); b.putString("eta_clock", "");
            b.putInt("eta_minutes", -1); b.putInt("remaining_m", -1);
            b.remove("lanes");
            b.putParcelableArray("alerts", new Bundle[]{ testAlert(WazeMod.ALERT_SPEED_CAMERA, 700, 0, 0, 0) });
        }
        return b;
    }
}
