package com.jhanneth.pinkycerebro.modelos;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.jhanneth.pinkycerebro.Constantes;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Modelo del personaje. Todo el paso del tiempo se calcula con el reloj real
 * (System.currentTimeMillis), asi que tambien funciona cuando el juego esta cerrado.
 *
 * Nota: los textos que devuelve estan en ASCII (sin tildes ni enie) porque la
 * fuente por defecto de libGDX no dibuja bien esos caracteres.
 */
public class Cerebro {

    public enum Estado {
        FELIZ, TRISTE, HAMBRIENTO, DORMIDO, ESTRESADO, COMIENDO
    }

    // Barras de estado (0 a 100)
    private float hambre;
    private float energia;
    private float felicidad;
    private float conocimiento;

    // Sueno
    private boolean durmiendo = false;
    private long inicioSuenoMs = 0L;

    private long ultimaActualizacionMs;
    private float tiempoComiendo = 0f;
    private float tiempoDesdeGuardado = 0f;

    // Controles diarios
    private String fechaComida = "";
    private String fechaLibros = "";
    private int librosHoy = 0;
    private String titulosHoy = "|";

    /** Mensaje que el juego debe mostrar (por ejemplo, al despertar solo). */
    private String mensajePendiente = null;

    private final Preferences prefs;

    public Cerebro() {
        prefs = Gdx.app.getPreferences("PinkyCerebroDatos");
        cargarProgreso();
    }

    // =====================================================================
    //  Paso del tiempo
    // =====================================================================
    public void actualizar(float delta) {
        if (tiempoComiendo > 0f) tiempoComiendo -= delta;

        long ahora = System.currentTimeMillis();
        long transcurridoMs = ahora - ultimaActualizacionMs;
        if (transcurridoMs < 0) transcurridoMs = 0; // el reloj del telefono se atraso
        ultimaActualizacionMs = ahora;

        if (durmiendo) {
            if (ahora - inicioSuenoMs >= Constantes.DURACION_SUENO_MS) {
                mensajePendiente = despertar();
            }
        } else {
            float horas = transcurridoMs / 3600000f * Constantes.VELOCIDAD_TIEMPO;
            if (horas > Constantes.MAX_HORAS_OFFLINE) horas = Constantes.MAX_HORAS_OFFLINE;
            aplicarDecaimiento(horas);
        }

        tiempoDesdeGuardado += delta;
        if (tiempoDesdeGuardado > 30f) guardarProgreso();
    }

    private void aplicarDecaimiento(float horas) {
        hambre = limitar(hambre - Constantes.DECAE_HAMBRE_HORA * horas);
        energia = limitar(energia - Constantes.DECAE_ENERGIA_HORA * horas);
        felicidad = limitar(felicidad - Constantes.DECAE_FELICIDAD_HORA * horas);
        conocimiento = limitar(conocimiento - Constantes.DECAE_CONOCIMIENTO_HORA * horas);
    }

    // =====================================================================
    //  1. COMER (foto de fruta o verdura, 1 por dia)
    // =====================================================================
    public boolean comioHoy() {
        return hoy().equals(fechaComida);
    }

    public boolean puedeComerHoy() {
        return Constantes.IGNORAR_LIMITE_DIARIO || !comioHoy();
    }

    public String alimentarConFruta(String nombre) {
        hambre = limitar(hambre + 50f);
        felicidad = limitar(felicidad + 8f);
        conocimiento = limitar(conocimiento + 2f);
        fechaComida = hoy();
        tiempoComiendo = 2f;
        guardarProgreso();
        return "Que rico, " + soloAscii(nombre) + "! Las frutas y verduras le dan vitaminas "
            + "y antioxidantes al cerebro.";
    }

    // =====================================================================
    //  2. LEER (foto de portadas de libros)
    // =====================================================================
    private void normalizarLibrosDelDia() {
        String hoy = hoy();
        if (!hoy.equals(fechaLibros)) {
            fechaLibros = hoy;
            librosHoy = 0;
            titulosHoy = "|";
        }
    }

    public int getLibrosHoy() {
        normalizarLibrosDelDia();
        return librosHoy;
    }

    public int librosRestantesHoy() {
        if (Constantes.IGNORAR_LIMITE_DIARIO) return Constantes.MAX_LIBROS_DIA;
        normalizarLibrosDelDia();
        return Math.max(0, Constantes.MAX_LIBROS_DIA - librosHoy);
    }

    public boolean esLibroRepetido(String titulo) {
        if (Constantes.IGNORAR_LIMITE_DIARIO || titulo == null) return false;
        normalizarLibrosDelDia();
        String t = clave(titulo);
        if (t.isEmpty() || t.equals("libro")) return false;
        return titulosHoy.contains("|" + t + "|");
    }

    public String registrarLibro(String titulo) {
        normalizarLibrosDelDia();
        librosHoy++;
        String t = clave(titulo);
        if (!t.isEmpty() && !t.equals("libro")) titulosHoy += t + "|";

        conocimiento = limitar(conocimiento + 15f);
        energia = limitar(energia - 3f);
        felicidad = limitar(felicidad + 5f);
        guardarProgreso();

        String mostrar = soloAscii(titulo);
        if (mostrar.length() > 30) mostrar = mostrar.substring(0, 30);
        return "Leiste \"" + mostrar + "\"! Leer fortalece las conexiones entre neuronas. "
            + "Libros hoy: " + librosHoy + "/" + Constantes.MAX_LIBROS_DIA;
    }

    // =====================================================================
    //  3. DORMIR (el celular debe quedar sin usarse)
    // =====================================================================
    public boolean puedeDormir() {
        return Constantes.MODO_PRUEBA || energia < 85f;
    }

    public void dormir() {
        durmiendo = true;
        inicioSuenoMs = System.currentTimeMillis();
        guardarProgreso();
    }

    /** Despierta al personaje (completo o antes de tiempo) y devuelve el mensaje a mostrar. */
    public String despertar() {
        if (!durmiendo) return "";
        long dormidoMs = Math.max(0L, System.currentTimeMillis() - inicioSuenoMs);
        float fraccion = Math.min(1f, dormidoMs / (float) Constantes.DURACION_SUENO_MS);
        durmiendo = false;

        String mensaje;
        if (fraccion >= 1f) {
            energia = 100f;
            felicidad = limitar(felicidad + 10f);
            conocimiento = limitar(conocimiento + 5f);
            mensaje = "Durmio todas las horas! Energia al maximo. Dormir bien ayuda al "
                + "cerebro a guardar lo que aprendio.";
        } else {
            energia = limitar(energia + (100f - energia) * fraccion * 0.8f);
            felicidad = limitar(felicidad - 12f * (1f - fraccion));
            mensaje = "Lo despertaste antes de tiempo y esta de mal humor. El cerebro "
                + "necesita dormir sin interrupciones.";
        }
        guardarProgreso();
        return mensaje;
    }

    public long tiempoRestanteSuenoMs() {
        long transcurrido = System.currentTimeMillis() - inicioSuenoMs;
        return Math.max(0L, Constantes.DURACION_SUENO_MS - transcurrido);
    }

    public long tiempoDormidoMs() {
        return Math.max(0L, System.currentTimeMillis() - inicioSuenoMs);
    }

    public boolean isDurmiendo() {
        return durmiendo;
    }

    // =====================================================================
    //  4. MEDITAR (OM sostenido)
    // =====================================================================
    public String meditar() {
        energia = limitar(energia + 35f);
        felicidad = limitar(felicidad + 10f);
        guardarProgreso();
        return "Que paz! Meditar reduce el estres y recarga la mente. +Energia";
    }

    // =====================================================================
    //  5. EJERCICIO (agitar el celular)
    // =====================================================================
    public boolean puedeHacerEjercicio() {
        return energia >= 20f;
    }

    /** @param fraccion de 0 a 1: que tanto completo el ejercicio. */
    public String hacerEjercicio(float fraccion) {
        energia = limitar(energia - 10f * fraccion);
        hambre = limitar(hambre - 6f * fraccion);
        felicidad = limitar(felicidad + 15f * fraccion);
        conocimiento = limitar(conocimiento + 4f * fraccion);
        guardarProgreso();
        return "Buen ejercicio! Moverse oxigena el cerebro y mejora el animo y la memoria.";
    }

    // =====================================================================
    //  Otros
    // =====================================================================
    public void alegrar(float cantidad) {
        felicidad = limitar(felicidad + cantidad);
    }

    /** Devuelve el mensaje pendiente (una sola vez) o null. */
    public String consumirMensaje() {
        String m = mensajePendiente;
        mensajePendiente = null;
        return m;
    }

    public Estado obtenerEstadoActual() {
        if (durmiendo) return Estado.DORMIDO;
        if (tiempoComiendo > 0) return Estado.COMIENDO;
        if (hambre < 30f) return Estado.HAMBRIENTO;
        if (energia < 25f) return Estado.ESTRESADO;
        if (felicidad < 35f) return Estado.TRISTE;
        return Estado.FELIZ;
    }

    // =====================================================================
    //  Guardado
    // =====================================================================
    public void guardarProgreso() {
        tiempoDesdeGuardado = 0f;
        prefs.putFloat("hambre", hambre);
        prefs.putFloat("energia", energia);
        prefs.putFloat("felicidad", felicidad);
        prefs.putFloat("conocimiento", conocimiento);
        prefs.putBoolean("durmiendo", durmiendo);
        prefs.putLong("inicioSueno", inicioSuenoMs);
        prefs.putLong("ultimaActualizacion", System.currentTimeMillis());
        prefs.putString("fechaComida", fechaComida);
        prefs.putString("fechaLibros", fechaLibros);
        prefs.putInteger("librosHoy", librosHoy);
        prefs.putString("titulosHoy", titulosHoy);
        prefs.flush();
    }

    public void cargarProgreso() {
        hambre = prefs.getFloat("hambre", 80f);
        energia = prefs.getFloat("energia", 80f);
        felicidad = prefs.getFloat("felicidad", 80f);
        conocimiento = prefs.getFloat("conocimiento", 20f);
        durmiendo = prefs.getBoolean("durmiendo", false);
        inicioSuenoMs = prefs.getLong("inicioSueno", 0L);
        ultimaActualizacionMs = prefs.getLong("ultimaActualizacion", System.currentTimeMillis());
        fechaComida = prefs.getString("fechaComida", "");
        fechaLibros = prefs.getString("fechaLibros", "");
        librosHoy = prefs.getInteger("librosHoy", 0);
        titulosHoy = prefs.getString("titulosHoy", "|");
    }

    // =====================================================================
    //  Utilidades
    // =====================================================================
    private static String hoy() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    private static String clave(String titulo) {
        if (titulo == null) return "";
        return titulo.toLowerCase(Locale.ROOT).replace("|", " ").trim();
    }

    private static String soloAscii(String s) {
        if (s == null) return "";
        return s.replaceAll("[^\\x20-\\x7E]", "").trim();
    }

    private float limitar(float valor) {
        if (valor < 0f) return 0f;
        if (valor > 100f) return 100f;
        return valor;
    }

    // Getters para dibujar las barras en pantalla
    public float getHambre() { return hambre; }
    public float getEnergia() { return energia; }
    public float getFelicidad() { return felicidad; }
    public float getConocimiento() { return conocimiento; }
}
