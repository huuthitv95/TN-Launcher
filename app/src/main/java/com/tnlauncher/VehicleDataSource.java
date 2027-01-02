package com.tnlauncher;

/**
 * Contrato de datos reales del vehículo para widgets del inicio.
 *
 * Regla estricta: ningún campo se inventa ni se calcula a partir de otro sensor.
 * Si no hay una fuente física vigente (OBD en vivo, FYT o GPS con fix reciente),
 * el campo vale {@code null} y la interfaz debe ocultar ese elemento.
 *
 * Nunca se reetiqueta {@link Obd#VOLT} (batería de 12 V) como porcentaje de batería
 * EV, ni {@link Obd#FUEL} (depósito de combustible) como autonomía eléctrica,
 * ni {@link Obd#OILT} (temperatura de aceite) como temperatura de batería.
 */
interface VehicleDataSource {

    /** Datos con marca de tiempo; todo campo sin fuente real es {@code null}. */
    final class Snapshot {
        /** Velocidad real (OBD PID 0D o GPS con fix vigente), en km/h. */
        public final Float speedKmh;
        /** Porcentaje real del depósito de combustible (OBD PID 2F), NO batería EV. */
        public final Float fuelPercent;
        /** Temperatura real del refrigerante (OBD PID 05), en °C. */
        public final Float coolantC;
        /** Temperatura real del aceite del motor (OBD PID 5C), en °C. */
        public final Float oilTempC;
        /** Tensión real de la batería de 12 V (FYT MCU o ATRV), en V; NO SoC EV. */
        public final Float batteryVoltageV;
        /** Temperatura ambiente real (FYT CAN o OBD PID 46), en °C. */
        public final Float ambientTempC;
        /** Odómetro real del vehículo (OBD PID A6), en km. */
        public final Float odometerKm;
        /** Revoluciones reales del motor (OBD PID 0C). */
        public final Float rpm;
        /** SystemClock.elapsedRealtime() de la lectura más reciente. */
        public final long at;

        Snapshot(Float speedKmh, Float fuelPercent, Float coolantC, Float oilTempC,
                 Float batteryVoltageV, Float ambientTempC, Float odometerKm, Float rpm, long at) {
            this.speedKmh = speedKmh;
            this.fuelPercent = fuelPercent;
            this.coolantC = coolantC;
            this.oilTempC = oilTempC;
            this.batteryVoltageV = batteryVoltageV;
            this.ambientTempC = ambientTempC;
            this.odometerKm = odometerKm;
            this.rpm = rpm;
            this.at = at;
        }

        /** Nada de lo que pueda dibujarse tiene dato real. */
        boolean empty() {
            return speedKmh == null && fuelPercent == null && coolantC == null && oilTempC == null
                && batteryVoltageV == null && ambientTempC == null && odometerKm == null && rpm == null;
        }
    }

    interface Listener { void onVehicle(); }

    /** Verdadero solo si hay un adaptador conectado a hardware real (nunca al auto simulado «demo»). */
    boolean isReal();

    /** Instantánea actual, o {@code null} si no hay fuente real. */
    Snapshot snapshot();

    void setListener(Listener listener);
}
