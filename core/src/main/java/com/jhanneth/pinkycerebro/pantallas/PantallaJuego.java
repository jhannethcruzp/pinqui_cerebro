package com.jhanneth.pinkycerebro.pantallas;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.jhanneth.pinkycerebro.Constantes;
import com.jhanneth.pinkycerebro.MainGame;
import com.jhanneth.pinkycerebro.interfaces.PuenteAndroid;
import com.jhanneth.pinkycerebro.modelos.Cerebro;

public class PantallaJuego implements Screen {

    private enum Modo { NORMAL, MEDITANDO, EJERCICIO }

    private static final float ANCHO = 480f;
    private static final float ALTO = 800f;

    private static final String[] NOMBRES_ESCENARIO = {"Estudio", "Cocina", "Dormitorio", "Spa"};

    private final MainGame game;
    private final FitViewport viewport;
    private final ShapeRenderer shapeRenderer;
    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();

    // Todas las texturas que cargamos (para liberarlas una sola vez en dispose)
    private final Array<Texture> propias = new Array<Texture>();

    // Fondos: solo fondo_estudio.png es obligatorio, los demas son opcionales
    private final Texture fondoEstudio, fondoCocina, fondoDormitorio, fondoSpa;

    // Cerebro: obligatorias
    private final Texture imgFeliz, imgTriste, imgHambriento, imgEstresado;
    // Cerebro: opcionales (si no existe el PNG se usa una alternativa)
    private final Texture imgCansado, imgDormido, imgComiendo, imgMeditando, imgEjercicio;

    // Botones del juego: fila de arriba y fila de abajo
    private final Rectangle btnComer, btnLeer, btnReir;
    private final Rectangle btnMeditar, btnEjercicio, btnDormir;
    // Botones de navegacion (a los lados del cerebro)
    private final Rectangle btnMenu, btnEscenario;

    private final Vector3 toque = new Vector3();

    // Estado de pantalla
    private Modo modo = Modo.NORMAL;
    private String mensaje = "";
    private float tiempoMensaje = 0f;
    private float altoMensaje = 0f;

    // Ejercicio
    private float tiempoEjercicio = 0f;
    private int sacudidas = 0;

    public PantallaJuego(MainGame game) {
        this.game = game;
        this.viewport = new FitViewport(ANCHO, ALTO);
        this.shapeRenderer = new ShapeRenderer();
        this.font = new BitmapFont();
        this.font.getData().setScale(1.3f);

        // --- Fondos ---
        fondoEstudio = cargar("fondo_estudio.png");
        fondoCocina = cargarOpcional("fondo_cocina.png", fondoEstudio);
        fondoDormitorio = cargarOpcional("fondo_dormitorio.png", fondoEstudio);
        fondoSpa = cargarOpcional("fondo_spa.png", fondoEstudio);

        // --- Cerebro ---
        imgFeliz = cargar("cerebro_feliz.png");
        imgTriste = cargar("cerebro_triste.png");
        imgHambriento = cargar("cerebro_hambriento.png");
        imgEstresado = cargar("cerebro_estresado.png");
        imgCansado = cargarOpcional("cerebro_cansado.png", imgFeliz);
        imgDormido = cargarOpcional("cerebro_dormido.png", imgCansado);
        imgComiendo = cargarOpcional("cerebro_comiendo.png", imgFeliz);
        imgMeditando = cargarOpcional("cerebro_meditando.png", imgFeliz);
        imgEjercicio = cargarOpcional("cerebro_ejercicio.png", imgFeliz);

        // 2 filas x 3 botones
        btnComer = new Rectangle(20, 100, 140, 60);
        btnLeer = new Rectangle(170, 100, 140, 60);
        btnReir = new Rectangle(320, 100, 140, 60);
        btnMeditar = new Rectangle(20, 25, 140, 60);
        btnEjercicio = new Rectangle(170, 25, 140, 60);
        btnDormir = new Rectangle(320, 25, 140, 60);

        // Navegacion: a la izquierda y derecha del cerebro
        btnMenu = new Rectangle(10, 440, 100, 45);
        btnEscenario = new Rectangle(370, 440, 100, 45);
    }

    private Texture cargar(String archivo) {
        Texture t = new Texture(archivo);
        propias.add(t);
        return t;
    }

    /** Si el archivo no existe en assets, devuelve la alternativa en vez de cerrar el juego. */
    private Texture cargarOpcional(String archivo, Texture alternativa) {
        if (Gdx.files.internal(archivo).exists()) return cargar(archivo);
        return alternativa;
    }

    // =====================================================================
    //  Bucle principal
    // =====================================================================
    @Override
    public void render(float delta) {
        actualizarLogica(delta);

        Gdx.gl.glClearColor(0.05f, 0.05f, 0.1f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        game.batch.setProjectionMatrix(viewport.getCamera().combined);
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);

        final Cerebro c = game.cerebro;
        final PuenteAndroid p = game.puente;

        // 1. Fondo (cambia segun la actividad) y cerebro
        game.batch.begin();
        dibujarFondo(obtenerFondo());
        game.batch.draw(obtenerTexturaCerebro(), 115, 250, 250, 250);
        game.batch.end();

        // Altura del mensaje (para dibujar su fondo)
        if (tiempoMensaje > 0f) {
            layout.setText(font, mensaje, Color.WHITE, 420, Align.center, true);
            altoMensaje = layout.height;
        }

        // 2. Formas: barras, fondo del mensaje y botones
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        if (c.isDurmiendo()) {
            shapeRenderer.setColor(0f, 0f, 0.08f, 0.55f);
            shapeRenderer.rect(0, 0, ANCHO, ALTO);
        }

        // Franja oscura detras de las barras para que se lean sobre cualquier fondo
        shapeRenderer.setColor(0f, 0f, 0f, 0.45f);
        shapeRenderer.rect(0, 660, ANCHO, 140);

        dibujarBarra(20, 750, c.getHambre(), Color.ORANGE);
        dibujarBarra(250, 750, c.getEnergia(), Color.YELLOW);
        dibujarBarra(20, 700, c.getFelicidad(), Color.PINK);
        dibujarBarra(250, 700, c.getConocimiento(), Color.CYAN);

        if (modo == Modo.MEDITANDO && p != null) {
            dibujarBarraAncha(20, 185, 440, p.obtenerProgresoMeditacion(),
                p.estaHaciendoOm() ? Color.GREEN : Color.GRAY);
        } else if (modo == Modo.EJERCICIO) {
            dibujarBarraAncha(20, 185, 440,
                Math.min(1f, sacudidas / (float) Constantes.SACUDIDAS_OBJETIVO), Color.RED);
        }

        if (tiempoMensaje > 0f) {
            shapeRenderer.setColor(0f, 0f, 0f, 0.75f);
            shapeRenderer.rect(10, 615 - altoMensaje - 15, 460, altoMensaje + 30);
        }

        boolean dormido = c.isDurmiendo();
        boton(btnComer, "FF9800", !dormido && modo == Modo.NORMAL);
        boton(btnLeer, "00BCD4", !dormido && modo == Modo.NORMAL);
        boton(btnReir, "E91E63", !dormido && modo == Modo.NORMAL);
        boton(btnMeditar, "4CAF50", !dormido && modo != Modo.EJERCICIO);
        boton(btnEjercicio, "F44336", !dormido && modo != Modo.MEDITANDO);
        boton(btnDormir, "673AB7", true);
        boton(btnMenu, "455A64", true);
        boton(btnEscenario, "009688", !dormido);
        shapeRenderer.end();

        // 3. Textos
        game.batch.begin();
        font.setColor(Color.WHITE);
        font.draw(game.batch, "Hambre", 20, 788);
        font.draw(game.batch, "Energia", 250, 788);
        font.draw(game.batch, "Felicidad", 20, 738);
        font.draw(game.batch, "Saber", 250, 738);

        font.setColor(c.comioHoy() ? Color.GREEN : Color.LIGHT_GRAY);
        font.draw(game.batch, "Fruta/verdura: " + (c.comioHoy() ? "LISTO" : "pendiente"), 20, 672);
        font.setColor(Color.LIGHT_GRAY);
        font.draw(game.batch, "Libros hoy: " + c.getLibrosHoy() + "/" + Constantes.MAX_LIBROS_DIA, 270, 672);

        font.setColor(Color.WHITE);
        textoModo(c, p);

        if (tiempoMensaje > 0f) {
            font.setColor(Color.WHITE);
            font.draw(game.batch, mensaje, 30, 615, 420, Align.center, true);
        }

        textoBoton(btnComer, "COMER");
        textoBoton(btnLeer, "LEER");
        textoBoton(btnReir, "REIR");
        textoBoton(btnMeditar, modo == Modo.MEDITANDO ? "CANCELAR" : "MEDITAR");
        textoBoton(btnEjercicio, modo == Modo.EJERCICIO ? "CANCELAR" : "EJERCICIO");
        textoBoton(btnDormir, dormido ? "DESPERTAR" : "DORMIR");
        textoBoton(btnMenu, "MENU");
        textoBoton(btnEscenario, "ESCENA");
        game.batch.end();

        // IMPORTANTE: debe ser lo ultimo del render, porque puede cambiar de pantalla
        manejarToques();
    }

    /** Texto informativo debajo del cerebro segun lo que este pasando. */
    private void textoModo(Cerebro c, PuenteAndroid p) {
        String texto = null;
        if (c.isDurmiendo()) {
            texto = "Durmiendo... faltan " + formatoTiempo(c.tiempoRestanteSuenoMs())
                + "\nDeja el celular quieto";
        } else if (modo == Modo.MEDITANDO && p != null) {
            int pct = (int) (p.obtenerProgresoMeditacion() * 100f);
            texto = (p.estaHaciendoOm() ? "Te escucho... OOOM  " : "Di OOOOM sostenido  ") + pct + "%";
        } else if (modo == Modo.EJERCICIO) {
            texto = "AGITA EL CELULAR!  " + sacudidas + "/" + Constantes.SACUDIDAS_OBJETIVO
                + "  (" + (int) Math.ceil(tiempoEjercicio) + "s)";
        }
        if (texto != null) {
            font.draw(game.batch, texto, 20, 240, 440, Align.center, true);
        }
    }

    // =====================================================================
    //  Logica
    // =====================================================================
    private void actualizarLogica(float delta) {
        final Cerebro c = game.cerebro;
        final PuenteAndroid p = game.puente;

        c.actualizar(delta);
        String pendiente = c.consumirMensaje();
        if (pendiente != null && !pendiente.isEmpty()) mostrarMensaje(pendiente);
        if (tiempoMensaje > 0f) tiempoMensaje -= delta;

        // La musica se silencia al dormir y al meditar (si no, el microfono la escucharia)
        boolean silencio = c.isDurmiendo() || modo == Modo.MEDITANDO;
        if (silencio) game.pausarMusica();
        else game.reanudarMusica();

        if (p != null) {
            if (c.isDurmiendo()) {
                // Mover el celular mientras duerme lo despierta antes de tiempo
                // (ignoramos los primeros 3 s para que el toque del boton no cuente)
                if (p.estaAgitando() && c.tiempoDormidoMs() > 3000) {
                    mostrarMensaje(c.despertar());
                }
                p.consumirSacudidas();
            } else if (modo == Modo.NORMAL && p.estaCercaProximidad()) {
                c.alegrar(delta * 6f); // caricia con la mano cerca del sensor
            }
        }

        if (modo == Modo.MEDITANDO) actualizarMeditacion();
        else if (modo == Modo.EJERCICIO) actualizarEjercicio(delta);
    }

    private void actualizarMeditacion() {
        PuenteAndroid p = game.puente;
        if (p == null) { modo = Modo.NORMAL; return; }

        String error = p.obtenerErrorMeditacion();
        if (error != null) {
            p.detenerMeditacion();
            modo = Modo.NORMAL;
            mostrarMensaje(error);
            return;
        }
        if (p.obtenerProgresoMeditacion() >= 1f) {
            p.detenerMeditacion();
            modo = Modo.NORMAL;
            mostrarMensaje(game.cerebro.meditar());
        }
    }

    private void actualizarEjercicio(float delta) {
        PuenteAndroid p = game.puente;
        if (p == null) { modo = Modo.NORMAL; return; }

        tiempoEjercicio -= delta;
        sacudidas += p.consumirSacudidas();

        if (sacudidas >= Constantes.SACUDIDAS_OBJETIVO || tiempoEjercicio <= 0f) {
            float fraccion = Math.min(1f, sacudidas / (float) Constantes.SACUDIDAS_OBJETIVO);
            modo = Modo.NORMAL;
            if (fraccion < 0.2f) {
                mostrarMensaje("Casi no te moviste. Intenta de nuevo y agita con ganas!");
            } else {
                mostrarMensaje(game.cerebro.hacerEjercicio(fraccion));
            }
        }
    }

    // =====================================================================
    //  Toques
    // =====================================================================
    private void manejarToques() {
        if (!Gdx.input.justTouched()) return;

        toque.set(Gdx.input.getX(), Gdx.input.getY(), 0);
        viewport.unproject(toque);
        final float x = toque.x, y = toque.y;
        final Cerebro c = game.cerebro;

        // Salir a la pantalla principal (siempre disponible)
        if (btnMenu.contains(x, y)) { volverAlMenu(); return; }

        if (btnDormir.contains(x, y)) { alPulsarDormir(); return; }

        if (c.isDurmiendo()) {
            mostrarMensaje("Shh... esta durmiendo. Faltan " + formatoTiempo(c.tiempoRestanteSuenoMs()));
            return;
        }

        if (btnEscenario.contains(x, y)) { cambiarEscenario(); return; }
        if (btnMeditar.contains(x, y)) { alPulsarMeditar(); return; }
        if (btnEjercicio.contains(x, y)) { alPulsarEjercicio(); return; }

        if (modo != Modo.NORMAL) return; // durante una actividad no se abre la camara

        if (btnComer.contains(x, y)) alPulsarComer();
        else if (btnLeer.contains(x, y)) alPulsarLeer();
        else if (btnReir.contains(x, y)) alPulsarReir();
    }

    /** Vuelve a la pantalla de inicio. Despues de llamarlo no se debe dibujar nada mas. */
    private void volverAlMenu() {
        cancelarModos();
        game.cerebro.guardarProgreso();
        game.setScreen(new PantallaMenu(game));
        dispose();
    }

    private void cambiarEscenario() {
        game.escenario = (game.escenario + 1) % NOMBRES_ESCENARIO.length;
        mostrarMensaje("Escenario: " + NOMBRES_ESCENARIO[game.escenario]);
    }

    private void alPulsarDormir() {
        final Cerebro c = game.cerebro;
        if (c.isDurmiendo()) {
            mostrarMensaje(c.despertar());
            return;
        }
        cancelarModos();
        if (!c.puedeDormir()) {
            mostrarMensaje("Todavia no tiene sueno. Gasta energia con ejercicio o estudiando.");
            return;
        }
        c.dormir();
        mostrarMensaje("Zzz... Bloquea el celular y no lo uses. Necesita dormir sin interrupciones.");
    }

    private void alPulsarMeditar() {
        final PuenteAndroid p = game.puente;
        if (modo == Modo.MEDITANDO) { cancelarModos(); mostrarMensaje("Meditacion cancelada."); return; }
        if (modo == Modo.EJERCICIO) return;
        if (p == null) { mostrarMensaje("El microfono solo funciona en el celular."); return; }

        if (p.iniciarMeditacion()) {
            modo = Modo.MEDITANDO;
            mostrarMensaje("Haz silencio un instante y luego di OOOOM sostenido.\n"
                + "Puedes respirar entre cada OM.");
        } else {
            String error = p.obtenerErrorMeditacion();
            mostrarMensaje(error != null ? error
                : "Permite el microfono y pulsa MEDITAR otra vez.");
        }
    }

    private void alPulsarEjercicio() {
        final PuenteAndroid p = game.puente;
        if (modo == Modo.EJERCICIO) { modo = Modo.NORMAL; mostrarMensaje("Ejercicio cancelado."); return; }
        if (modo == Modo.MEDITANDO) return;
        if (p == null) { mostrarMensaje("El acelerometro solo funciona en el celular."); return; }
        if (!game.cerebro.puedeHacerEjercicio()) {
            mostrarMensaje("Esta muy cansado para hacer ejercicio. Dejalo descansar o medita.");
            return;
        }
        p.consumirSacudidas(); // limpia lo acumulado
        sacudidas = 0;
        tiempoEjercicio = Constantes.DURACION_EJERCICIO_SEG;
        modo = Modo.EJERCICIO;
    }

    private void alPulsarComer() {
        final PuenteAndroid p = game.puente;
        final Cerebro c = game.cerebro;
        if (p == null) { mostrarMensaje("La camara solo funciona en el celular."); return; }
        if (!c.puedeComerHoy()) {
            mostrarMensaje("Hoy ya comio su fruta o verdura. Vuelve manana!");
            return;
        }
        mostrarMensaje("Toma una foto de una FRUTA o VERDURA.");
        p.abrirCamaraComida(new PuenteAndroid.ResultadoFoto() {
            @Override public void alResultado(boolean valida, String detalle) {
                if (valida) {
                    mostrarMensaje(c.alimentarConFruta(detalle));
                } else if (detalle == null || detalle.isEmpty()) {
                    mostrarMensaje("No reconoci ninguna fruta o verdura. Acercate mas y busca buena luz.");
                } else {
                    mostrarMensaje("Eso parece \"" + detalle + "\" y no es fruta ni verdura. "
                        + "Prueba con una manzana, un banano o una zanahoria.");
                }
            }
        });
    }

    private void alPulsarLeer() {
        final PuenteAndroid p = game.puente;
        final Cerebro c = game.cerebro;
        if (p == null) { mostrarMensaje("La camara solo funciona en el celular."); return; }
        if (c.librosRestantesHoy() <= 0) {
            mostrarMensaje("Ya leiste " + Constantes.MAX_LIBROS_DIA + " libros hoy. Descansa la mente!");
            return;
        }
        mostrarMensaje("Toma una foto de la PORTADA de un libro.");
        p.abrirCamaraLibro(new PuenteAndroid.ResultadoFoto() {
            @Override public void alResultado(boolean valida, String detalle) {
                if (!valida) {
                    mostrarMensaje("No vi la portada de un libro. Enfocala completa y con buena luz.");
                } else if (c.esLibroRepetido(detalle)) {
                    mostrarMensaje("Ese libro ya lo leiste hoy. Busca otro!");
                } else {
                    mostrarMensaje(c.registrarLibro(detalle));
                }
            }
        });
    }

    private void alPulsarReir() {
        final PuenteAndroid p = game.puente;
        if (p == null) { mostrarMensaje("La camara solo funciona en el celular."); return; }
        p.abrirCamaraSonrisa(new PuenteAndroid.ResultadoSonrisa() {
            @Override public void alResultado(boolean sonrio) {
                if (sonrio) {
                    game.cerebro.alegrar(25f);
                    game.cerebro.guardarProgreso();
                    mostrarMensaje("Linda sonrisa! Sonreir libera endorfinas.");
                } else {
                    mostrarMensaje("No vi ninguna sonrisa. Otra vez!");
                }
            }
        });
    }

    private void cancelarModos() {
        if (modo == Modo.MEDITANDO && game.puente != null) game.puente.detenerMeditacion();
        modo = Modo.NORMAL;
    }

    private void mostrarMensaje(String texto) {
        if (texto == null || texto.isEmpty()) return;
        mensaje = texto;
        tiempoMensaje = 5f;
    }

    // =====================================================================
    //  Dibujo auxiliar
    // =====================================================================

    /**
     * Fondo segun la situacion: dormir, meditar y comer fuerzan su escenario;
     * el resto del tiempo se ve el escenario elegido con el boton ESCENA.
     */
    private Texture obtenerFondo() {
        if (game.cerebro.isDurmiendo()) return fondoDormitorio;
        if (modo == Modo.MEDITANDO) return fondoSpa;
        if (game.cerebro.obtenerEstadoActual() == Cerebro.Estado.COMIENDO) return fondoCocina;
        switch (game.escenario) {
            case 1: return fondoCocina;
            case 2: return fondoDormitorio;
            case 3: return fondoSpa;
            default: return fondoEstudio;
        }
    }

    /**
     * Dibuja el fondo llenando toda la pantalla SIN deformarlo: lo escala hasta cubrir
     * el alto y ancho del juego y recorta lo que sobra (las imagenes son horizontales).
     */
    private void dibujarFondo(Texture t) {
        float escala = Math.max(ANCHO / t.getWidth(), ALTO / t.getHeight());
        float w = t.getWidth() * escala;
        float h = t.getHeight() * escala;
        game.batch.draw(t, (ANCHO - w) / 2f, (ALTO - h) / 2f, w, h);
    }

    private void dibujarBarra(float x, float y, float valor, Color color) {
        shapeRenderer.setColor(Color.DARK_GRAY);
        shapeRenderer.rect(x, y, 210, 20);
        shapeRenderer.setColor(color);
        shapeRenderer.rect(x, y, (valor / 100f) * 210f, 20);
    }

    private void dibujarBarraAncha(float x, float y, float ancho, float valor01, Color color) {
        shapeRenderer.setColor(Color.DARK_GRAY);
        shapeRenderer.rect(x, y, ancho, 22);
        shapeRenderer.setColor(color);
        shapeRenderer.rect(x, y, Math.max(0f, Math.min(1f, valor01)) * ancho, 22);
    }

    private void boton(Rectangle r, String hex, boolean activo) {
        shapeRenderer.setColor(activo ? Color.valueOf(hex) : Color.valueOf("555555"));
        shapeRenderer.rect(r.x, r.y, r.width, r.height);
    }

    private void textoBoton(Rectangle r, String texto) {
        layout.setText(font, texto);
        float tx = r.x + (r.width - layout.width) / 2f;
        float ty = r.y + (r.height + layout.height) / 2f;
        font.draw(game.batch, texto, tx, ty);
    }

    private String formatoTiempo(long ms) {
        long totalSeg = ms / 1000L;
        long h = totalSeg / 3600L;
        long m = (totalSeg % 3600L) / 60L;
        long s = totalSeg % 60L;
        if (h > 0) return h + "h " + m + "m";
        return m + "m " + s + "s";
    }

    private Texture obtenerTexturaCerebro() {
        if (modo == Modo.MEDITANDO) return imgMeditando;
        if (modo == Modo.EJERCICIO) return imgEjercicio;
        switch (game.cerebro.obtenerEstadoActual()) {
            case DORMIDO: return imgDormido;
            case COMIENDO: return imgComiendo;
            case HAMBRIENTO: return imgHambriento;
            case ESTRESADO: return imgEstresado;
            case TRISTE: return imgTriste;
            default:
                // Esta "feliz", pero si le queda poca energia se ve cansado
                return game.cerebro.getEnergia() < 45f ? imgCansado : imgFeliz;
        }
    }

    // =====================================================================
    //  Ciclo de vida
    // =====================================================================
    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void show() {}
    @Override public void pause() {
        cancelarModos(); // el microfono no debe seguir abierto en segundo plano
        game.cerebro.guardarProgreso();
    }
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        shapeRenderer.dispose();
        font.dispose();
        for (Texture t : propias) t.dispose();
        propias.clear();
    }
}
