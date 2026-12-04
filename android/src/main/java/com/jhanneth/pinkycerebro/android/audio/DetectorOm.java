package com.jhanneth.pinkycerebro.android.audio;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

/**
 * Detecta un sonido vocal SOSTENIDO (como "OOOOM" o un "mmmm") con el microfono.
 *
 * ML Kit no tiene reconocimiento de voz propio, y los reconocedores de voz normales
 * no entienden un "OM" alargado. Por eso se analiza la senal de audio:
 *   - volumen (RMS) por encima del ruido ambiente medido al inicio, y
 *   - pocos cruces por cero (un sonido vocal grave; el ruido, los "sss" y los
 *     aplausos tienen muchos cruces por cero).
 *
 * El progreso solo avanza mientras se escucha el sonido. Se permiten pausas cortas
 * para respirar; si el silencio dura mas de SILENCIO_MAX_SEG el progreso se reinicia.
 */
public class DetectorOm {

    private static final int TASA = 16000;                 // Hz
    private static final int VENTANA = TASA / 10;          // 100 ms por analisis
    private static final float PASO_SEG = VENTANA / (float) TASA;
    private static final int FRAMES_CALIBRACION = 5;       // 0.5 s para medir el ruido
    private static final float UMBRAL_MINIMO = 400f;
    private static final float UMBRAL_MAXIMO = 4000f;
    private static final float MAX_ZCR = 0.15f;
    private static final float SILENCIO_MAX_SEG = 4f;

    private final float duracionSeg;

    private volatile boolean activo = false;
    private volatile boolean haciendoOm = false;
    private volatile float progreso = 0f;
    private volatile String error = null;
    private Thread hilo;

    public DetectorOm(float duracionSeg) {
        this.duracionSeg = duracionSeg;
    }

    public synchronized boolean iniciar() {
        if (activo) return true;
        error = null;
        progreso = 0f;
        haciendoOm = false;
        activo = true;
        hilo = new Thread(new Runnable() {
            @Override public void run() { bucle(); }
        }, "DetectorOm");
        hilo.start();
        return true;
    }

    public synchronized void detener() {
        activo = false;
        haciendoOm = false;
        if (hilo != null) {
            try {
                hilo.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            hilo = null;
        }
    }

    private void bucle() {
        int minimo = AudioRecord.getMinBufferSize(TASA,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minimo <= 0) {
            error = "Este telefono no permite grabar audio.";
            activo = false;
            return;
        }

        AudioRecord grabador = null;
        try {
            grabador = new AudioRecord(MediaRecorder.AudioSource.MIC, TASA,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                Math.max(minimo, VENTANA * 4));
            if (grabador.getState() != AudioRecord.STATE_INITIALIZED) {
                error = "No pude abrir el microfono. Revisa el permiso.";
                return;
            }
            grabador.startRecording();

            short[] buffer = new short[VENTANA];
            float ruidoAcumulado = 0f;
            int framesCalibrados = 0;
            float umbral = UMBRAL_MINIMO;
            float acumulado = 0f;
            float silencio = 0f;

            while (activo) {
                int leidos = grabador.read(buffer, 0, VENTANA);
                if (leidos < 0) {
                    error = "Error al leer el microfono.";
                    return;
                }
                if (leidos == 0) continue;

                double suma = 0;
                int cruces = 0;
                for (int i = 0; i < leidos; i++) {
                    suma += buffer[i] * buffer[i];
                    if (i > 0 && ((buffer[i] >= 0) != (buffer[i - 1] >= 0))) cruces++;
                }
                float rms = (float) Math.sqrt(suma / leidos);
                float zcr = cruces / (float) leidos;

                // Calibracion: medir el ruido ambiente
                if (framesCalibrados < FRAMES_CALIBRACION) {
                    ruidoAcumulado += rms;
                    framesCalibrados++;
                    if (framesCalibrados == FRAMES_CALIBRACION) {
                        float ruido = ruidoAcumulado / FRAMES_CALIBRACION;
                        umbral = Math.min(UMBRAL_MAXIMO, Math.max(UMBRAL_MINIMO, ruido * 2.5f));
                    }
                    continue;
                }

                boolean sonidoOm = rms > umbral && zcr < MAX_ZCR;

                if (sonidoOm) {
                    acumulado += PASO_SEG;
                    silencio = 0f;
                    haciendoOm = true;
                } else {
                    haciendoOm = false;
                    silencio += PASO_SEG;
                    if (silencio > SILENCIO_MAX_SEG) acumulado = 0f; // se corto: empieza de nuevo
                }

                progreso = Math.min(1f, acumulado / duracionSeg);
                if (progreso >= 1f) {
                    activo = false; // meta cumplida: termina el hilo
                }
            }
        } catch (SecurityException e) {
            error = "Falta el permiso del microfono.";
        } catch (Exception e) {
            error = "Fallo el microfono: " + e.getMessage();
        } finally {
            haciendoOm = false;
            if (grabador != null) {
                try { grabador.stop(); } catch (Exception ignorada) { }
                grabador.release();
            }
        }
    }

    public float getProgreso() { return progreso; }
    public boolean isHaciendoOm() { return haciendoOm; }
    public String getError() { return error; }
}
