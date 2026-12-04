package com.jhanneth.pinkycerebro;

/**
 * Valores ajustables del juego en un solo lugar.
 * Ponlo en MODO_PRUEBA = false antes de publicar la app.
 */
public final class Constantes {

    private Constantes() {}

    /** true = tiempos cortos y sin limites diarios para poder probar rapido. */
    public static final boolean MODO_PRUEBA = true;

    // --- Dormir ---
    /** Tiempo que el celular debe quedar sin usarse para un sueno completo. */
    public static final long DURACION_SUENO_MS = MODO_PRUEBA ? 60_000L : 6L * 60L * 60L * 1000L;

    // --- Meditacion (OM) ---
    public static final float DURACION_MEDITACION_SEG = MODO_PRUEBA ? 15f : 60f;

    // --- Ejercicio (agitar el celular) ---
    public static final float DURACION_EJERCICIO_SEG = 20f;
    public static final int SACUDIDAS_OBJETIVO = 25;

    // --- Limites diarios ---
    public static final boolean IGNORAR_LIMITE_DIARIO = MODO_PRUEBA;
    public static final int MAX_LIBROS_DIA = 3;

    // --- Paso del tiempo (puntos que bajan por HORA real) ---
    public static final float DECAE_HAMBRE_HORA = 3.5f;
    public static final float DECAE_ENERGIA_HORA = 5f;
    public static final float DECAE_FELICIDAD_HORA = 3f;
    public static final float DECAE_CONOCIMIENTO_HORA = 0.5f;

    /** En modo prueba el tiempo corre 60 veces mas rapido (1 min real = 1 hora de juego). */
    public static final float VELOCIDAD_TIEMPO = MODO_PRUEBA ? 60f : 1f;

    /** Maximo de horas que se descuentan cuando el juego estuvo cerrado. */
    public static final float MAX_HORAS_OFFLINE = 12f;
}
