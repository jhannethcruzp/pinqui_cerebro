package com.jhanneth.pinkycerebro.android.sensores;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import java.util.concurrent.atomic.AtomicInteger;

public class GestorSensores implements SensorEventListener {

    /** Aceleracion (m/s2, sin gravedad) a partir de la cual cuenta como sacudida. */
    private static final float UMBRAL_SACUDIDA = 11f;
    /** Tiempo minimo entre dos sacudidas contadas. */
    private static final long INTERVALO_MIN_MS = 220L;
    /** Cuanto tiempo se considera "agitando" despues de la ultima sacudida. */
    private static final long VENTANA_AGITANDO_MS = 500L;

    private final SensorManager sensorManager;
    private final Sensor sensorLuz;
    private final Sensor acelerometro;
    private final Sensor proximidad;

    private volatile float nivelLuz = 100f;
    private volatile boolean cercaProximidad = false;
    private volatile long ultimaSacudidaMs = 0L;
    private final AtomicInteger sacudidasPendientes = new AtomicInteger(0);

    // Filtro para quitar la gravedad del acelerometro
    private final float[] gravedad = new float[3];
    private boolean gravedadInicializada = false;

    public GestorSensores(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        sensorLuz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        proximidad = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
    }

    public void iniciar() {
        gravedadInicializada = false;
        if (sensorLuz != null)
            sensorManager.registerListener(this, sensorLuz, SensorManager.SENSOR_DELAY_NORMAL);
        if (acelerometro != null)
            sensorManager.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_GAME);
        if (proximidad != null)
            sensorManager.registerListener(this, proximidad, SensorManager.SENSOR_DELAY_NORMAL);
    }

    public void detener() {
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        int tipo = event.sensor.getType();

        if (tipo == Sensor.TYPE_LIGHT) {
            nivelLuz = event.values[0];

        } else if (tipo == Sensor.TYPE_ACCELEROMETER) {
            if (!gravedadInicializada) {
                System.arraycopy(event.values, 0, gravedad, 0, 3);
                gravedadInicializada = true;
                return;
            }
            final float alfa = 0.8f;
            float lx = 0, ly = 0, lz = 0;
            for (int i = 0; i < 3; i++) {
                gravedad[i] = alfa * gravedad[i] + (1f - alfa) * event.values[i];
            }
            lx = event.values[0] - gravedad[0];
            ly = event.values[1] - gravedad[1];
            lz = event.values[2] - gravedad[2];
            double fuerza = Math.sqrt(lx * lx + ly * ly + lz * lz);

            long ahora = System.currentTimeMillis();
            if (fuerza > UMBRAL_SACUDIDA && ahora - ultimaSacudidaMs > INTERVALO_MIN_MS) {
                ultimaSacudidaMs = ahora;
                sacudidasPendientes.incrementAndGet();
            }

        } else if (tipo == Sensor.TYPE_PROXIMITY) {
            cercaProximidad = event.values[0] < proximidad.getMaximumRange();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No se requiere implementacion
    }

    public float getNivelLuz() { return nivelLuz; }

    public boolean isCercaProximidad() { return cercaProximidad; }

    /** true si hubo una sacudida hace menos de medio segundo. */
    public boolean isAgitando() {
        return System.currentTimeMillis() - ultimaSacudidaMs < VENTANA_AGITANDO_MS;
    }

    /** Devuelve las sacudidas acumuladas y reinicia el contador. */
    public int consumirSacudidas() {
        return sacudidasPendientes.getAndSet(0);
    }
}
