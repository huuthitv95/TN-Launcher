package com.tnlauncher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import android.text.TextUtils;

import com.wazemod.api.IWazeModData;
import com.wazemod.api.IWazeModListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Cliente oficial de la Data API de Waze Mod (v14+, Android 10 / API 29+).
 *
 * No guarda coordenadas, ruta ni destino: solo recibe el paquete de datos de navegación que publica Waze Mod
 * por Binder. El permiso se da una sola vez desde la pantalla del teléfono (REQUEST_ACCESS) y Waze Mod lo enlaza
 * a este paquete + certificado, y se puede revocar en Ajustes de Waze Mod.
 *
 * Diseñado para degradarse sin fallos cuando no hay host v14+ (o cuando el host no puede arrancar).
 */
final class WazeMod {
    static final String ACTION_BIND = "com.wazemod.api.action.BIND";
    static final String ACTION_REQUEST_ACCESS = "com.wazemod.api.action.REQUEST_ACCESS";

    /** Código de la alerta más cercana de Waze Mod (1..81). */
    static final int ALERT_POLICE = 1, ALERT_SPEED_CAMERA = 2, ALERT_RED_LIGHT = 3,
        ALERT_DANGER = 4, ALERT_ACCIDENT = 5, ALERT_JAM = 6, ALERT_ROAD_CLOSED = 7,
        ALERT_LIMIT_CHANGE = 8;

    interface Listener {
        void onState(int state, String detail);
        void onSnapshot(Snapshot snapshot);
    }

    static final int DISCONNECTED = 0;
    static final int NEEDS_PERMISSION = 1;
    static final int CONNECTING = 2;
    static final int CONNECTED = 3;
    static final int NO_HOST = 4;

    /** Datos de la última instantánea recibida (solo lectura desde la UI). */
    static final class Snapshot {
        int api, speed, speedLimit, speedMin, turn, thenTurn, turnDistanceM, roundaboutExit;
        int etaMinutes, remainingM, avgRemainingM, avgRecommendedSpeed, avgPercent;
        boolean navigating, overspeed, avgZone;
        String currentStreet = "", nextStreet = "", etaClock = "";
        Bundle[] lanes;
        Bundle[] alerts;
        long timestamp;

        static Snapshot from(Bundle b) {
            if (b == null) return null;
            Snapshot s = new Snapshot();
            s.api = b.getInt("api", 0);
            s.timestamp = b.getLong("timestamp", 0);
            s.navigating = b.getBoolean("navigating", false);
            s.speed = b.getInt("speed", 0);
            s.speedLimit = b.getInt("speed_limit", 0);
            s.speedMin = b.getInt("speed_min", 0);
            s.overspeed = b.getBoolean("overspeed", false);
            s.turn = b.getInt("turn", 0);
            s.thenTurn = b.getInt("then_turn", 0);
            s.turnDistanceM = b.getInt("turn_distance_m", -1);
            s.roundaboutExit = b.getInt("roundabout_exit", 0);
            s.lanes = parcelableArray(b, "lanes");
            s.currentStreet = str(b, "current_street");
            s.nextStreet = str(b, "next_street");
            s.etaClock = str(b, "eta_clock");
            s.etaMinutes = b.getInt("eta_minutes", -1);
            s.remainingM = b.getInt("remaining_m", -1);
            s.avgZone = b.getBoolean("avg_zone", false);
            s.avgRemainingM = b.getInt("avg_remaining_m", -1);
            s.avgRecommendedSpeed = b.getInt("avg_recommended_speed", 0);
            s.avgPercent = b.getInt("avg_percent", -1);
            s.alerts = parcelableArray(b, "alerts");
            return s;
        }

        private static String str(Bundle b, String k) {
            String v = b.getString(k);
            return v != null ? v : "";
        }

        private static Bundle[] parcelableArray(Bundle b, String k) {
            android.os.Parcelable[] p = b.getParcelableArray(k);
            if (p == null) return null;
            Bundle[] out = new Bundle[p.length];
            int n = 0;
            for (int i = 0; i < p.length; i++) {
                if (p[i] instanceof Bundle) out[n++] = (Bundle) p[i];
            }
            if (n == p.length) return out;
            Bundle[] exact = new Bundle[n];
            System.arraycopy(out, 0, exact, 0, n);
            return exact;
        }
    }

    /**
     * Convierte los carriles de Waze Mod (máscaras de dirección/recomendado 1..128) a las máscaras
     * que dibuja Nav.LaneStripView (bit 256 = LANE_VALID cuando el carril es recomendado).
     * Nunca mezclar con Nav.Step.lanes, que usa otra fuente y otro tipo (int[]).
     */
    static int[] laneMasks(Bundle[] lanes) {
        if (lanes == null || lanes.length == 0) return null;
        int[] out = new int[lanes.length];
        for (int i = 0; i < lanes.length; i++) {
            int dirs = lanes[i] != null ? lanes[i].getInt("directions", 0) : 0;
            int rec = lanes[i] != null ? lanes[i].getInt("recommended", 0) : 0;
            int mask = (dirs | rec) & 255;
            if (mask == 0) mask = Nav.LANE_STRAIGHT;
            if ((rec & 255) != 0) mask |= Nav.LANE_VALID;
            out[i] = mask;
        }
        return out;
    }


    private final Context ctx;
    private final Handler main = new Handler();
    private Listener listener;
    private String hostPackage;
    private String hostLabel;
    private IWazeModData api;
    private Snapshot snapshot;
    private Bundle lastInjected;
    private int state = DISCONNECTED;
    private boolean enabled, bound, registering, testInjected;
    private int apiVersion;

    WazeMod(Context c) { ctx = c.getApplicationContext(); }

    void setListener(Listener l) {
        listener = l;
        if (l != null) main.post(new Runnable() { public void run() {
            l.onState(state, hostLabel);
            if (snapshot != null) l.onSnapshot(snapshot);
        }});
    }

    boolean isEnabled() { return enabled; }
    int state() { return state; }
    String hostLabel() { return hostLabel; }
    String hostPackage() { return hostPackage; }
    Snapshot snapshot() { return snapshot; }
    Bundle lastInjected() { return lastInjected; }
    /** El oyente puesto ahora (solo lo mira la prueba del panel en builds .debug). */
    Listener listenerForTest() { return listener; }

    /** Todos los host que ofrecen la Data API, sin hard-codear paquetes (Waze normal, Waze Mod Dual…). */
    static List<ResolveInfo> discover(Context c) {
        PackageManager pm = c.getPackageManager();
        List<ResolveInfo> services = pm.queryIntentServices(new Intent(ACTION_BIND), 0);
        List<ResolveInfo> out = new ArrayList<ResolveInfo>();
        if (services != null) {
            for (ResolveInfo r : services) {
                if (r.serviceInfo != null && r.serviceInfo.packageName != null) out.add(r);
            }
        }
        return out;
    }

    /** Activa/desactiva la integración. Al activar, busca host y se conecta si ya tiene permiso. */
    void setEnabled(boolean on) {
        if (testInjected) {
            if (!on) clearInjected();
            return;
        }
        enabled = on;
        if (!on) {
            disconnect(false);
            setState(DISCONNECTED, null);
            return;
        }
        discoverHost();
    }

    /** Elige un host explícitamente (cuando hay más de uno instalado). */
    void useHost(ResolveInfo info) {
        if (testInjected) return;
        if (info == null || info.serviceInfo == null) {
            discoverHost();
            return;
        }
        stopBinding();
        hostPackage = info.serviceInfo.packageName;
        PackageManager pm = ctx.getPackageManager();
        CharSequence lbl = null;
        try { lbl = info.serviceInfo.applicationInfo.loadLabel(pm); } catch (Throwable ignored) { }
        hostLabel = !TextUtils.isEmpty(lbl) ? lbl.toString() : hostPackage;
        connect();
    }

    /** Busca el host de la Data API. Devuelve false si no hay ninguno compatible. */
    boolean discoverHost() {
        if (testInjected) return true;
        List<ResolveInfo> found = discover(ctx);
        if (found.isEmpty()) {
            stopBinding();
            hostPackage = null;
            hostLabel = null;
            snapshot = null;
            setState(NO_HOST, null);
            return false;
        }
        // Si el host elegido sigue instalado, lo conserva; si no, toma el primero.
        if (hostPackage != null) {
            for (ResolveInfo r : found) {
                if (hostPackage.equals(r.serviceInfo.packageName)) {
                    connect();
                    return true;
                }
            }
        }
        ResolveInfo first = found.get(0);
        if (found.size() == 1) useHost(first);
        else {
            // Varios hosts: no se adivina; el usuario elige en Ajustes → Waze Mod.
            stopBinding();
            hostPackage = null;
            hostLabel = null;
            snapshot = null;
            setState(DISCONNECTED, null);
        }
        return true;
    }

    /** Lanza la pantalla de permiso en el teléfono (ACTION_REQUEST_ACCESS). */
    Intent requestAccessIntent() {
        if (hostPackage == null) discoverHost();
        if (hostPackage == null) return null;
        Intent i = new Intent(ACTION_REQUEST_ACCESS);
        i.setPackage(hostPackage);
        // Sin FLAG_ACTIVITY_NEW_TASK: Waze Mod valida getCallingPackage() y
        // ese flag lo deja a null y además cancela onActivityResult().
        return i;
    }

    /** Abre el host para que el usuario conceda el permiso desde la actividad de Waze Mod. */
    boolean requestAccess(android.app.Activity act, int reqCode) {
        Intent i = requestAccessIntent();
        if (i == null) return false;
        try {
            act.startActivityForResult(i, reqCode);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    /** Llamar desde onActivityResult cuando vuelve REQUEST_ACCESS con RESULT_OK. */
    void onAccessResult(boolean ok) {
        if (!enabled) return;
        if (!ok) { setState(NEEDS_PERMISSION, hostLabel); return; }
        connect();
    }

    private void connect() {
        if (testInjected || !enabled || hostPackage == null) return;
        stopBinding();
        setState(CONNECTING, hostLabel);
        Intent i = new Intent(ACTION_BIND).setPackage(hostPackage);
        try {
            bound = ctx.bindService(i, conn, Context.BIND_AUTO_CREATE);
            if (!bound) setState(NEEDS_PERMISSION, hostLabel);
        } catch (SecurityException e) {
            bound = false;
            setState(NEEDS_PERMISSION, hostLabel);
        } catch (Throwable e) {
            bound = false;
            setState(DISCONNECTED, hostLabel);
        }
    }

    /** Se llama al volver a la pantalla, para reconectar si el host cambió o el permiso fue concedido. */
    void refresh() {
        if (testInjected || !enabled) return;
        if (hostPackage != null && state != CONNECTED && !bound) connect();
        else discoverHost();
    }

    /**
     * Puente reflectivo invocado SOLO por el hook --es prueba de un build .debug.
     * El fixture vive en app/src/debug; el bytecode de release no contiene ni el
     * fixture ni la ruta de inyección (sin referencias compiladas a clases debug).
     */
    void injectFromDebugHook(String scenario) {
        if (!ctx.getPackageName().endsWith(".debug")) return;
        try {
            Class<?> hook = Class.forName("com.tnlauncher.WazeModFixture");
            java.lang.reflect.Method m = hook.getDeclaredMethod("demoBundle", String.class);
            m.setAccessible(true);
            Bundle b = (Bundle) m.invoke(null, scenario);
            if (b != null) injectForTest(b);
        } catch (Throwable ignored) { }
    }

    /** Publica una instantánea determinista por el mismo camino que onUpdate del Binder. */
    void injectForTest(Bundle b) {
        if (!ctx.getPackageName().endsWith(".debug") || b == null) return;
        stopBinding();
        lastInjected = b;
        testInjected = true;
        enabled = true;
        hostPackage = "com.tnlauncher.debug";
        hostLabel = "Waze Mod";
        apiVersion = 14;
        // La instantánea se guarda ANTES de avisar al estado: si el oyente pregunta por ella en onState
        // (el panel la pinta ahí), ya está puesta, igual que pasa con el Binder de verdad.
        snapshot = Snapshot.from(b);
        setState(CONNECTED, hostLabel);
        publish(snapshot);
    }

    /** Cierra la inyección de prueba y deja el estado desconectado sin huella del host falso. */
    void clearInjected() {
        if (!testInjected) return;
        testInjected = false;
        enabled = false;
        disconnect(true);
        setState(DISCONNECTED, null);
    }

    boolean isTestInjected() { return testInjected; }

    /** Desconecta sin cambiar el ajuste de activación. */
    void disconnect(boolean clearHost) {
        stopBinding();
        // En .debug, onPause/pauseAll llama disconnect(false) aunque no haya ningún enlace real abierto.
        // Si se borrara ahí la inyección determinista, onResume volvería a enlazarse al Binder real y
        // publicaría una instantánea vacía (0 km/h) pisando el escenario de prueba en Ajustes → Conexión
        // y en el panel. Solo clearInjected() o el cierre de la actividad (clearHost) la terminan.
        if (testInjected && !clearHost && ctx.getPackageName().endsWith(".debug")) return;
        testInjected = false;
        snapshot = null;
        apiVersion = 0;
        if (clearHost) { hostPackage = null; hostLabel = null; }
        setState(DISCONNECTED, hostLabel);
    }

    private void stopBinding() {
        if (registering && api != null) {
            try { api.unregisterListener(stub); } catch (Throwable ignored) { }
        }
        if (bound) {
            try { ctx.unbindService(conn); } catch (Throwable ignored) { }
            bound = false;
        }
        registering = false;
        api = null;
    }

    private final ServiceConnection conn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder service) {
            // Un enlace real que llegue tarde no debe pisotear la inyección determinista de prueba.
            if (testInjected) { try { ctx.unbindService(this); } catch (Throwable ignored) { } bound = false; return; }
            IWazeModData d = IWazeModData.Stub.asInterface(service);
            if (d == null) { setState(DISCONNECTED, hostLabel + I18n.t(" (sin interfaz)")); return; }
            try {
                int v = d.getApiVersion();
                if (v < 1) setState(DISCONNECTED, hostLabel + I18n.t(" (api {})").replace("{}", String.valueOf(v)));
                if (v < 1) return;
                apiVersion = v;
                api = d;
                Bundle first = d.getSnapshot();
                if (first != null) publish(Snapshot.from(first));
                d.registerListener(stub);
                registering = true;
                setState(CONNECTED, hostLabel);
            } catch (SecurityException e) {
                stopBinding();
                setState(NEEDS_PERMISSION, hostLabel + I18n.t(" (acceso denegado)"));
            } catch (RemoteException e) {
                stopBinding();
                setState(DISCONNECTED, hostLabel + I18n.t(" (fallo {})").replace("{}", e.getClass().getSimpleName()));
            } catch (Throwable e) {
                stopBinding();
                setState(DISCONNECTED, hostLabel + I18n.t(" (fallo {})").replace("{}", e.getClass().getSimpleName()));
            }
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            // Caída del proceso host: se mantiene el enlace en la sesión y se reintenta al volver.
            registering = false;
            api = null;
            setState(DISCONNECTED, hostLabel);
        }

        @Override public void onBindingDied(ComponentName name) {
            stopBinding();
            setState(DISCONNECTED, hostLabel);
        }
    };

    private final IWazeModListener.Stub stub = new IWazeModListener.Stub() {
        @Override public void onUpdate(final Bundle snapshotBundle) {
            // El callback llega en el hilo del Binder: siempre se publica en el hilo principal.
            main.post(new Runnable() { public void run() {
                if (api == null) return;
                publish(Snapshot.from(snapshotBundle));
                if (state != CONNECTED) setState(CONNECTED, hostLabel);
            }});
        }

        @Override public void onRevoked() {
            main.post(new Runnable() { public void run() {
                stopBinding();
                snapshot = null;
                setState(NEEDS_PERMISSION, hostLabel);
            }});
        }
    };

    private void publish(final Snapshot s) {
        snapshot = s;
        if (listener != null) listener.onSnapshot(s);
    }

    private void setState(final int st, final String label) {
        state = st;
        if (listener != null) listener.onState(st, label);
    }

    /** Etiqueta corta para la UI (en español; I18n la traduce). */
    static String stateText(int st) {
        switch (st) {
            case CONNECTED: return "Conectado";
            case CONNECTING: return "Conectando…";
            case NEEDS_PERMISSION: return "Permiso pendiente";
            case NO_HOST: return "Waze Mod v14+ no encontrado";
            default: return "Desconectado";
        }
    }

    static int apiVersion() { return 1; }

    /** Traduce el código de maniobra de Waze Mod al ícono de Nav.ManeuverView (0..9). */
    static int turnIcon(int turn) {
        switch (turn) {
            case 1: return 0;   // recto
            case 2: return 6;   // izquierda
            case 3: return 2;   // derecha
            case 4: return 7;   // leve izquierda
            case 5: return 1;   // leve derecha
            case 6: return 5;   // cerrada izquierda
            case 7: return 3;   // cerrada derecha
            case 8: return 4;   // giro en U
            case 10: case 11: case 12: case 19: case 20: return 8;  // rotonda
            case 13: return 7;  // mantener izquierda
            case 14: return 1;  // mantener derecha
            case 15: return 6;  // salida izquierda
            case 16: return 2;  // salida derecha
            case 17: return 9;  // llegada
            default: return 0;
        }
    }

    /** Nombre legible de la maniobra (códigos 0..20 de la Data API). */
    static String turnLabel(int turn) {
        switch (turn) {
            case 0: return "Sin maniobra";
            case 1: return "Sigue recto";
            case 2: return "Gira a la izquierda";
            case 3: return "Gira a la derecha";
            case 4: return "Gira levemente a la izquierda";
            case 5: return "Gira levemente a la derecha";
            case 6: return "Gira cerrado a la izquierda";
            case 7: return "Gira cerrado a la derecha";
            case 8: return "Haz un giro en U";
            case 10: return "Rotonda";
            case 11: return "Rotonda, izquierda";
            case 12: return "Rotonda, derecha";
            case 13: return "Mantente a la izquierda";
            case 14: return "Mantente a la derecha";
            case 15: return "Salida izquierda";
            case 16: return "Salida derecha";
            case 17: return "Llegaste al destino";
            case 18: return "Ferry";
            case 19: return "Rotonda, recto";
            case 20: return "Rotonda, giro en U";
            default: return "Sigue recto";
        }
    }

    /** Etiqueta legible de una alerta de Waze Mod (1..81, tabla completa de la Data API). */
    static String alertLabel(int type) {
        switch (type) {
            case 1: return "Policía";
            case 2: return "Cámara de velocidad";
            case 3: return "Cámara de semáforo";
            case 4: return "Peligro";
            case 5: return "Accidente";
            case 6: return "Tráfico";
            case 7: return "Vía cerrada";
            case 8: return "Cambio de límite";
            case 9: return "Prohibido adelantar";
            case 10: return "Fin de prohibición de adelantar";
            case 11: return "Paso a nivel";
            case 12: return "Peaje";
            case 13: return "Vehículo detenido";
            case 14: return "Obras";
            case 15: return "Bache";
            case 16: return "Clima";
            case 17: return "Carril cerrado";
            case 18: return "Vía peligrosa";
            case 19: return "Salida de autopista";
            case 20: return "Área de descanso en autopista";
            case 21: return "Área de descanso";
            case 22: return "Fin de límite de velocidad";
            case 23: return "Inicio de zona residencial";
            case 24: return "Fin de zona residencial";
            case 25: return "Fin de todas las prohibiciones";
            case 26: return "Prohibido a automóviles";
            case 27: return "Prohibido a motocicletas";
            case 28: return "Prohibido girar a la izquierda";
            case 29: return "Prohibido girar a la derecha";
            case 30: return "Prohibido girar en U";
            case 31: return "Prohibido seguir recto";
            case 32: return "Obligatorio seguir recto";
            case 33: return "Obligatorio girar a la derecha";
            case 34: return "Obligatorio girar a la izquierda";
            case 35: return "Carril para automóviles";
            case 36: return "Carril para motocicletas";
            case 37: return "Vía de un solo sentido";
            case 38: return "Vía prohibida";
            case 39: return "Prohibición de giro combinada";
            case 40: return "Cámara de multas (teléfono)";
            case 41: return "Cámara falsa";
            case 42: return "Cámara de cinturón de seguridad";
            case 43: return "Cámara de distancia de seguridad";
            case 44: return "Cámara de carril bus";
            case 45: return "Cámara de ruido";
            case 46: return "Cámara de señal de stop";
            case 47: return "Animales";
            case 48: return "Objeto en la vía";
            case 49: return "Animal muerto en la vía";
            case 50: return "Inundación";
            case 51: return "Niebla";
            case 52: return "Granizo";
            case 53: return "Nieve";
            case 54: return "Hielo";
            case 55: return "Vía resbaladiza";
            case 56: return "Reductor de velocidad";
            case 57: return "Zona escolar";
            case 58: return "Incorporación al carril";
            case 59: return "Curva peligrosa";
            case 60: return "Cruce";
            case 61: return "Semáforo averiado";
            case 62: return "Ciclistas";
            case 63: return "Vehículo de emergencia";
            case 64: return "Seguridad personal";
            case 65: return "Prohibido recto y derecha";
            case 66: return "Prohibido izquierda y giro en U";
            case 67: return "Prohibido recto e izquierda";
            case 68: return "Prohibido izquierda y derecha";
            case 69: return "Automóviles: prohibido izquierda y giro en U";
            case 70: return "Automóviles: prohibido derecha y giro en U";
            case 71: return "Prohibido derecha y giro en U";
            case 72: return "Automóviles: prohibido girar a la izquierda";
            case 73: return "Automóviles: prohibido girar a la derecha";
            case 74: return "Automóviles: prohibido girar en U";
            case 75: return "Semáforo adelante";
            case 76: return "Estrechamiento por la izquierda";
            case 77: return "Estrechamiento por la derecha";
            case 78: return "Estrechamiento del arcén";
            case 79: return "Puente estrecho";
            case 80: return "Paso de peatones elevado";
            case 81: return "Paso de peatones en vía rápida";
            default: return "Alerta de vía";
        }
    }
}
