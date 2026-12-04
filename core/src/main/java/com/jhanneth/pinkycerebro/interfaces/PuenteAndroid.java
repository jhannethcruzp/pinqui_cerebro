package com.jhanneth.pinkycerebro.interfaces;

public interface PuenteAndroid {

    // ---- Callbacks (se ejecutan en el hilo de libGDX, es seguro tocar el juego) ----

    /** Resultado de las fotos de comida y de libros. */
    interface ResultadoFoto {
        /**
         * @param valida  true si ML Kit confirmo que es fruta/verdura (o portada de libro)
         * @param detalle si es valida: nombre de la fruta o titulo del libro.
         *                si no es valida: la etiqueta que ML Kit vio (puede venir vacia).
         */
        void alResultado(boolean valida, String detalle);
    }

    interface ResultadoSonrisa {
        void alResultado(boolean sonrio);
    }

    // ---- Camara + ML Kit ----
    void abrirCamaraComida(ResultadoFoto callback);   // Image Labeling: fruta o verdura
    void abrirCamaraLibro(ResultadoFoto callback);    // Image Labeling + Text Recognition: portada
    void abrirCamaraSonrisa(ResultadoSonrisa callback);

    // ---- Meditacion "OM" (microfono) ----
    /** Devuelve false si todavia no hay permiso de microfono (lo pide) o si fallo. */
    boolean iniciarMeditacion();
    void detenerMeditacion();
    /** 0 a 1. Llega a 1 cuando sostuvo el OM el tiempo necesario. */
    float obtenerProgresoMeditacion();
    /** true si en este instante se escucha el sonido sostenido. */
    boolean estaHaciendoOm();
    /** Mensaje de error del microfono o null si todo va bien. */
    String obtenerErrorMeditacion();

    // ---- Sensores ----
    float obtenerNivelLuz();
    /** Cantidad de sacudidas desde la ultima llamada (y reinicia el contador). */
    int consumirSacudidas();
    /** true si el celular se esta agitando en este momento. */
    boolean estaAgitando();
    boolean estaCercaProximidad();
}
