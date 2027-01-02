package com.tnlauncher;

import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Piezas universales del inicio (todos los temas), montadas como últimas hijas de {@code root}:
 * <ul>
 *   <li>Tarjeta de navegación alimentada exclusivamente por la Data API de Waze Mod — visible tanto si el
 *       mapa de Waze Mod se abrió en ventana libre como si se usa el mapa integrado de TN Launcher.</li>
 *   <li>Widget del vehículo con la distribución de tres columnas de la referencia adjunta, colores del tema
 *       activo y datos únicamente a través de {@link VehicleDataSource}. Todo campo sin dato real se oculta.</li>
 * </ul>
 * No copia la identidad ni los elementos propietarios de la referencia (logotipo, matrícula, símbolos de
 * airbag, marchas, ECO, SOC EV o autonomía): ésos no tienen fuente real en TN Launcher.
 */
final class HomeWidgets {

    private static final long SNAP_MAX_AGE_MS = 60000L;

    private final Main m;
    private final VehicleDataSource vehicle;
    private final VehicleDataSource.Listener vehicleListener = new VehicleDataSource.Listener() {
        public void onVehicle() { m.runOnUiThread(new Runnable() { public void run() { refreshVehicle(); } }); }
    };

    private FrameLayout navCard, vehCard;
    private TextView navTitle, navSub, navDist, navEta, navBadge;
    private Nav.ManeuverView navTurnIc, navThenIc;
    private LinearLayout navRow;
    private TextView vehSpeed, vehUnit;
    private LinearLayout vehLeft, vehMid, vehRight;
    private TextView vehClock, vehDate, vehTemp, vehWxDesc, vehVolt, vehFuel, vehCoolant, vehAmbient;
    private ImageView vehWxIc;
    private View vehDivL, vehDivR;

    HomeWidgets(Main m, VehicleDataSource vehicle) {
        this.m = m;
        this.vehicle = vehicle;
    }

    void build() {
        navCard = vehCard = null;
        navTitle = navSub = navDist = navEta = navBadge = null;
        navTurnIc = navThenIc = null; navRow = null;
        vehSpeed = vehUnit = vehClock = vehDate = vehTemp = vehWxDesc = null;
        vehVolt = vehFuel = vehCoolant = vehAmbient = null;
        vehWxIc = null; vehDivL = vehDivR = null;
        vehLeft = vehMid = vehRight = null;

        navCard = new FrameLayout(m);
        navCard.setBackground(m.widgetBg(16f).getBackground());
        m.place(m.root, navCard, 16f, 8f, m.premW() - 32f, 80f);
        buildNav();

        vehCard = new FrameLayout(m);
        vehCard.setBackground(m.widgetBg(20f).getBackground());
        m.place(m.root, vehCard, 16f, 8f, m.premW() - 32f, 120f);
        buildVehicle(120f);

        if (vehicle != null) vehicle.setListener(vehicleListener);
        reposition();
        refreshNav();
        refreshVehicle();
    }

    /**
     * Coloca la tarjeta de ruta y el widget del vehículo en el hueco que dejan libres la cabecera, los avisos
     * de Waze Mod y las tarjetas del tema activo. Nunca tapa la barra de control ni los avisos centrados.
     */
    void reposition() {
        if (navCard == null || vehCard == null) return;
        float s = m.s;
        float W = m.premW();
        float H = m.boardH;
        // Los avisos centrados de Waze Mod se apilan desde 64*px; si los hay, la tarjeta de ruta baja tras ellos.
        float bannerY = 64f;
        int banners = 0;
        TextView[] bs = { m.speedWarnTv, m.wazeSpeedWarnTv, m.wazeAlertTv, m.roadAlertTv };
        for (int i = 0; i < bs.length; i++) {
            TextView v = bs[i];
            if (v == null || v.getParent() != m.root || v.getVisibility() != View.VISIBLE) continue;
            int px = v.getHeight();
            if (px <= 0) px = Math.round((v.getTextSize() * Math.min(v.getMaxLines() > 0 ? v.getMaxLines() : 1, 3)
                + v.getPaddingTop() + v.getPaddingBottom()) * 1.35f);
            bannerY += (px / s) + 8f;
            banners++;
        }
        if (banners > 0) bannerY += 4f;
        float bottom = m.premium ? (m.premPillH + 18f) : (m.noDock ? 16f : 100f);
        // En los premium el widget se pega arriba del todo, bajo la cabecera flotante; en los clásicos baja
        // hasta la franja de las tarjetas para no tapar la cabecera ni el reloj grande del tema.
        float top = m.premium ? m.widgetTop() : Math.max(74f, bannerY);
        float availH = Math.max(110f, H - top - bottom);
        float gap = 10f;
        // En los temas clásicos el widget se alinea con las tarjetas laterales (debajo de la cabecera y de los avisos);
        // en los premium, arriba del todo junto a la cabecera y el mapa.
        float vehH = Math.min(150f, Math.max(108f, availH * 0.30f));
        float cardH = m.wazeSnapshotFresh(60000L) != null ? Math.min(72f, Math.max(56f, availH - vehH - gap)) : 0f;
        if (cardH > 0) {
            layout(navCard, 16f, top, W - 32f, cardH);
            top += cardH + gap;
            availH = Math.max(108f, H - top - bottom);
            vehH = Math.min(150f, Math.max(108f, availH));
        } else vehCard.setVisibility(View.VISIBLE);
        navCard.setVisibility(cardH > 0 ? View.VISIBLE : View.GONE);
        layout(vehCard, 16f, top, W - 32f, vehH);
    }

    /** Aplica tamaño y posición en unidades del lienzo sin recrear la vista. */
    private void layout(FrameLayout card, float x, float y, float w, float hh) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) card.getLayoutParams();
        if (lp == null) return;
        lp.leftMargin = (int) (x * m.s);
        lp.topMargin = (int) (y * m.s);
        lp.width = (int) (w * m.s);
        lp.height = (int) (hh * m.s);
        card.setLayoutParams(lp);
    }

    void detach() {
        if (vehicle != null) vehicle.setListener(null);
        navCard = vehCard = null;
    }

    // ───────────────────────── tarjeta de navegación Waze Mod ─────────────────────────

    private void buildNav() {
        int text = m.widgetText();
        int muted = m.widgetMuted();
        int accent = m.widgetAccent();
        navRow = new LinearLayout(m);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setGravity(Gravity.CENTER_VERTICAL);
        m.place(navCard, navRow, 14f, 8f, -1f, -1f);
        FrameLayout.LayoutParams rp = (FrameLayout.LayoutParams) navRow.getLayoutParams();
        rp.width = (int) ((m.premW() - 60f) * m.s);
        navRow.setLayoutParams(rp);

        navTurnIc = new Nav.ManeuverView(m);
        navRow.addView(navTurnIc, new LinearLayout.LayoutParams((int) (44f * m.s), (int) (44f * m.s)));

        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        navRow.addView(col, new LinearLayout.LayoutParams(-2, -2, 1f));

        navTitle = m.tv("", 19, text, true);
        navTitle.setMaxWidth((int) (360 * m.s));
        col.addView(navTitle);

        navSub = m.tv("", 13, muted, false);
        navSub.setMaxWidth((int) (420 * m.s));
        col.addView(navSub);

        navDist = m.tv("", 17, accent, true);
        navRow.addView(navDist, new LinearLayout.LayoutParams(-2, -2));

        navThenIc = new Nav.ManeuverView(m);
        navRow.addView(navThenIc, new LinearLayout.LayoutParams((int) (32f * m.s), (int) (32f * m.s)));

        navEta = m.tv("", 14, muted, false);
        navRow.addView(navEta, new LinearLayout.LayoutParams(-2, -2));

        navBadge = m.tv("", 12, m.widgetBadgeText(), true);
        navBadge.setBackground(m.round(m.widgetBadgeBg(), 8f));
        navBadge.setGravity(Gravity.CENTER);
        navBadge.setPadding((int) (10 * m.s), (int) (5 * m.s), (int) (10 * m.s), (int) (5 * m.s));
        m.place(navCard, navBadge, 14f, 62f, -2f, -2f);
    }

    /** Se llama desde onSnapshot y desde el ticker: oculta la tarjeta si el dato Waze Mod es viejo o no hay ruta. */
    void refreshNav() {
        if (navCard == null) return;
        WazeMod.Snapshot w = m.wazeSnapshotFresh(SNAP_MAX_AGE_MS);
        if (w == null || !w.navigating) { navCard.setVisibility(View.GONE); return; }
        navCard.setVisibility(View.VISIBLE);
        int text = m.widgetText(), muted = m.widgetMuted(), accent = m.widgetAccent();

        navTitle.setText(w.currentStreet.length() > 0 ? w.currentStreet : I18n.t("En vivo"));
        navTitle.setTextColor(text);
        navSub.setText(w.nextStreet.length() > 0
            ? I18n.t("Después: {}").replace("{}", w.nextStreet) : WazeMod.stateText(m.wazeState()));
        navSub.setTextColor(muted);
        navDist.setText(w.turnDistanceM > 0 ? I18n.t("En {}").replace("{}", w.turnDistanceM + " m") : "");
        navDist.setTextColor(accent);
        navEta.setText(w.etaClock.length() > 0 ? w.etaClock + (w.etaMinutes > 0 ? " · " + w.etaMinutes + " min" : "")
            : w.etaMinutes > 0 ? w.etaMinutes + " min" : "");
        navEta.setTextColor(muted);

        navTurnIc.setIcon(WazeMod.turnIcon(w.turn));
        if (w.thenTurn > 0) {
            navThenIc.setVisibility(View.VISIBLE);
            navThenIc.setIcon(WazeMod.turnIcon(w.thenTurn));
        } else navThenIc.setVisibility(View.GONE);

        String badge = "";
        if (w.overspeed) badge = I18n.t("Exceso de velocidad") + " " + w.speed + "/" + w.speedLimit + " km/h";
        else if (w.avgZone) badge = I18n.t("Zona media · {}").replace("{}", w.avgRecommendedSpeed + " km/h");
        else if (w.speedLimit > 0) badge = I18n.t("Límite") + " " + w.speedLimit + " km/h";
        if (badge.length() > 0) {
            navBadge.setText(badge);
            navBadge.setVisibility(View.VISIBLE);
        } else navBadge.setVisibility(View.GONE);
    }

    // ───────────────────────── widget del vehículo ─────────────────────────

    private void buildVehicle(float h) {
        int text = m.widgetText(), muted = m.widgetMuted(), accent = m.widgetAccent();
        float pad = 14f;
        float colW = (m.premW() - 32f - pad * 2f) / 3f;

        vehLeft = new LinearLayout(m);
        vehLeft.setOrientation(LinearLayout.VERTICAL);
        m.place(vehCard, vehLeft, pad, 10f, colW, h - 20f);

        vehClock = m.tv("", 24, text, true);
        vehLeft.addView(vehClock);
        vehDate = m.tv("", 13, muted, false);
        vehLeft.addView(vehDate);

        vehMid = new LinearLayout(m);
        vehMid.setOrientation(LinearLayout.VERTICAL);
        vehMid.setGravity(Gravity.CENTER);
        m.place(vehCard, vehMid, pad + colW, 8f, colW, h - 16f);

        LinearLayout sp = new LinearLayout(m);
        sp.setOrientation(LinearLayout.HORIZONTAL);
        sp.setGravity(Gravity.BOTTOM);
        vehSpeed = m.tv("", 46, text, true);
        vehSpeed.setIncludeFontPadding(false);
        sp.addView(vehSpeed);
        vehUnit = m.tv("km/h", 13, muted, false);
        vehUnit.setPadding((int) (4 * m.s), 0, 0, (int) (6 * m.s));
        sp.addView(vehUnit);
        vehMid.addView(sp);

        vehRight = new LinearLayout(m);
        vehRight.setOrientation(LinearLayout.VERTICAL);
        vehRight.setGravity(Gravity.RIGHT);
        m.place(vehCard, vehRight, pad + colW * 2f, 10f, colW, h - 20f);

        LinearLayout wx = new LinearLayout(m);
        wx.setOrientation(LinearLayout.HORIZONTAL);
        wx.setGravity(Gravity.CENTER_VERTICAL);
        vehWxIc = new ImageView(m);
        vehWxIc.setScaleType(ImageView.ScaleType.FIT_CENTER);
        wx.addView(vehWxIc, new LinearLayout.LayoutParams((int) (28 * m.s), (int) (28 * m.s)));
        vehTemp = m.tv("", 22, text, true);
        wx.addView(vehTemp);
        vehRight.addView(wx);
        vehWxDesc = m.tv("", 12, muted, false);
        vehRight.addView(vehWxDesc);

        vehVolt = m.tv("", 13, accent, true);
        vehFuel = m.tv("", 13, muted, false);
        vehCoolant = m.tv("", 13, muted, false);
        vehAmbient = m.tv("", 13, muted, false);
        vehRight.addView(vehVolt);
        vehRight.addView(vehFuel);
        vehRight.addView(vehCoolant);
        vehRight.addView(vehAmbient);

        vehDivL = new View(m);
        vehDivL.setBackgroundColor(m.widgetDivider());
        m.place(vehCard, vehDivL, pad + colW - 5f, 16f, 1f, h - 32f);
        vehDivR = new View(m);
        vehDivR.setBackgroundColor(m.widgetDivider());
        m.place(vehCard, vehDivR, pad + colW * 2f + 5f, 16f, 1f, h - 32f);
    }

    /** Llamado desde el ticker y desde VehicleDataSource: reloj, clima y datos reales del vehículo. */
    void refreshVehicle() {
        if (vehCard == null) return;
        int text = m.widgetText(), muted = m.widgetMuted(), accent = m.widgetAccent();
        Date now = m.clockDemo != null ? m.clockDemo : new Date();
        SimpleDateFormat hf = new SimpleDateFormat(android.text.format.DateFormat.is24HourFormat(m) ? "HH:mm" : "h:mm a", Locale.getDefault());
        SimpleDateFormat df = new SimpleDateFormat("EEE, d MMM", Locale.getDefault());
        vehClock.setText(hf.format(now));
        vehClock.setTextColor(text);
        vehDate.setText(df.format(now));
        vehDate.setTextColor(muted);

        Weather.Now wx = m.weatherNow;
        if (wx != null && m.prefs.getBoolean("weather_on", true) && wx.city != null) {
            vehWxIc.setVisibility(View.VISIBLE);
            String ic = Weather.icon(wx.code, wx.day);
            vehWxIc.setImageBitmap(m.asset("ic/" + ic + ".png"));
            vehWxIc.setColorFilter(accent);
            vehTemp.setText(Math.round(wx.temp) + "°");
            vehTemp.setTextColor(text);
            vehWxDesc.setText(wx.city + " · " + Weather.describe(wx.code));
            vehWxDesc.setTextColor(muted);
        } else {
            vehWxIc.setVisibility(View.GONE);
            vehTemp.setVisibility(View.GONE);
            vehWxDesc.setVisibility(View.GONE);
        }

        VehicleDataSource.Snapshot v = vehicle != null && vehicle.isReal() ? vehicle.snapshot() : null;
        setSpeed(v != null && v.speedKmh != null ? v.speedKmh : null, text, muted);
        show(vehVolt, v != null && v.batteryVoltageV != null
            ? String.format(Locale.getDefault(), "%.1f V", v.batteryVoltageV) : null, accent);
        show(vehFuel, v != null && v.fuelPercent != null
            ? I18n.t("Combustible") + " " + Math.round(v.fuelPercent) + "%" : null, muted);
        show(vehCoolant, v != null && v.coolantC != null
            ? Math.round(v.coolantC) + " °C" : null, muted);
        show(vehAmbient, v != null && v.ambientTempC != null
            ? Math.round(v.ambientTempC) + "°" : null, muted);
    }

    private void setSpeed(Float kmh, int text, int muted) {
        if (kmh == null) { vehSpeed.setVisibility(View.GONE); vehUnit.setVisibility(View.GONE); return; }
        vehSpeed.setVisibility(View.VISIBLE);
        vehUnit.setVisibility(View.VISIBLE);
        vehSpeed.setText(String.valueOf(Math.round(kmh)));
        vehSpeed.setTextColor(text);
        boolean mph = m.useMph();
        vehUnit.setText(mph ? "mph" : "km/h");
        vehUnit.setTextColor(muted);
    }

    private void show(TextView v, String value, int color) {
        if (value == null || value.length() == 0) { v.setVisibility(View.GONE); return; }
        v.setVisibility(View.VISIBLE);
        v.setText(value);
        v.setTextColor(color);
    }
}
