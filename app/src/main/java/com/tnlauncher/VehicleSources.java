package com.tnlauncher;

import android.os.SystemClock;

/**
 * Adaptadores de {@link VehicleDataSource} sobre las fuentes físicas que ya tiene TN Launcher.
 * El auto simulado («demo») y el gancho de velocidad de pruebas jamás se exponen como datos reales.
 */
final class VehicleSources {

    private VehicleSources() { }

    /** Vencimiento de una lectura OBD o FYT: pasado ese tiempo el dato se oculta. */
    static final long MAX_AGE_MS = 5000L;

    /** Un sensor OBD solo cuenta si el escáner está en vivo y la lectura es reciente. */
    private static Float obd(Obd.Sensor s, long now, long maxAge, boolean demo) {
        if (demo || Obd.status != Obd.LIVE || s == null || !s.has()) return null;
        return now - s.at <= maxAge ? s.value : null;
    }

    static boolean demoObd(Main m) {
        return m == null || "demo".equals(m.prefs.getString("obd_addr", "demo"));
    }

    /** Compone la instantánea con todo lo que haya llegado de OBD real y del MCU FYT. */
    static VehicleDataSource.Snapshot read(Main m, long now) {
        if (m == null) return null;
        boolean demo = demoObd(m);
        boolean obdOk = !demo && Obd.running() && Obd.status == Obd.LIVE;

        Float speed = null;
        long at = 0;
        if (obdOk && m.prefs.getBoolean("obd_speed", true)) {
            Float v = obd(Obd.SPEED, now, 3000L, false);
            if (v != null) { speed = v; at = Math.max(at, Obd.SPEED.at); }
        }
        // GPS con fix reciente: fuente física real, no simulación
        if (speed == null && m.lastOk && now - m.lastFix < 5000L && !Float.isNaN(m.lastKmh)) {
            speed = m.lastKmh;
            at = Math.max(at, m.lastFix);
        }

        Float fuel = null, coolant = null, oil = null, odo = null, rpm = null, ambient = null;
        if (obdOk) {
            Obd.Sensor[] sensors = { Obd.FUEL, Obd.COOLANT, Obd.OILT, Obd.ODO, Obd.RPM, Obd.AMBIENT };
            Float[] out = new Float[sensors.length];
            for (int i = 0; i < sensors.length; i++) {
                out[i] = obd(sensors[i], now, MAX_AGE_MS, false);
                if (out[i] != null) at = Math.max(at, sensors[i].at);
            }
            fuel = out[0]; coolant = out[1]; oil = out[2]; odo = out[3]; rpm = out[4]; ambient = out[5];
        }

        Float volt = null;
        if (m.fyt != null && m.fyt.hasVolt()) { volt = m.fyt.voltDeci / 10f; at = Math.max(at, now); }
        else if (obdOk) {
            Float v = obd(Obd.VOLT, now, MAX_AGE_MS, false);
            if (v != null) { volt = v; at = Math.max(at, Obd.VOLT.at); }
        }
        if (m.fyt != null && m.fyt.hasTemp()) { ambient = m.fyt.tempDeci / 10f; at = Math.max(at, now); }

        VehicleDataSource.Snapshot s = new VehicleDataSource.Snapshot(
            speed, fuel, coolant, oil, volt, ambient, odo, rpm, at);
        return s.empty() ? null : s;
    }

    /** Única fuente del widget: OBD real + FYT + GPS, sin simulaciones. */
    static final class Live implements VehicleDataSource {
        private final Main m;
        private Listener listener;
        private final Obd.Listener obdListener = new Obd.Listener() { public void onObd() { fire(); } };

        Live(Main m) { this.m = m; }

        private void fire() { if (listener != null) listener.onVehicle(); }

        @Override public boolean isReal() { return !demoObd(m); }

        @Override public VehicleDataSource.Snapshot snapshot() { return read(m, SystemClock.elapsedRealtime()); }

        @Override public void setListener(Listener l) {
            if (listener != null) Obd.removeListener(obdListener);
            listener = l;
            if (l != null) Obd.addListener(obdListener);
        }
    }
}