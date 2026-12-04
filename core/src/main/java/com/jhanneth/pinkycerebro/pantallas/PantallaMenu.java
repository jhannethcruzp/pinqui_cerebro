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
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.jhanneth.pinkycerebro.MainGame;

public class PantallaMenu implements Screen {

    private static final float ANCHO = 480f;
    private static final float ALTO = 800f;

    private final MainGame game;
    private final FitViewport viewport;
    private final ShapeRenderer shapeRenderer;
    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();

    private final Texture escudo;       // null si no existe escudo.png
    private final Texture logoCerebro;

    private final Rectangle btnIngresar;
    private final Rectangle btnSalir;
    private final Vector3 toque = new Vector3();

    public PantallaMenu(MainGame game) {
        this.game = game;
        this.viewport = new FitViewport(ANCHO, ALTO);
        this.shapeRenderer = new ShapeRenderer();
        this.font = new BitmapFont();

        if (Gdx.files.internal("escudo.png").exists()) {
            escudo = new Texture("escudo.png");
            escudo.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        } else {
            escudo = null;
        }
        logoCerebro = new Texture("cerebro_feliz.png");
        logoCerebro.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        btnIngresar = new Rectangle(115, 190, 250, 75);
        btnSalir = new Rectangle(115, 95, 250, 75);
    }

    @Override
    public void show() {
        game.reanudarMusica(); // por si venimos del juego con la musica en pausa
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.08f, 0.08f, 0.14f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(viewport.getCamera().combined);
        game.batch.setProjectionMatrix(viewport.getCamera().combined);

        // 1. Panel del curso y botones
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        shapeRenderer.setColor(1f, 1f, 1f, 0.12f);          // panel con el curso y la materia
        shapeRenderer.rect(30, 450, 420, 90);

        shapeRenderer.setColor(Color.valueOf("4CAF50"));    // INGRESAR
        shapeRenderer.rect(btnIngresar.x, btnIngresar.y, btnIngresar.width, btnIngresar.height);
        shapeRenderer.setColor(Color.valueOf("F44336"));    // SALIR
        shapeRenderer.rect(btnSalir.x, btnSalir.y, btnSalir.width, btnSalir.height);
        shapeRenderer.end();

        // 2. Imagenes y textos
        game.batch.begin();

        centrado("PINKY CEREBRO", 775, 2.2f, Color.CYAN);

        if (escudo != null) {
            dibujarAjustada(escudo, 140, 530, 200, 200);
        }

        centrado("Curso: 3er de secundaria", 522, 1.5f, Color.WHITE);
        centrado("Materia: Biologia", 482, 1.5f, Color.WHITE);

        dibujarAjustada(logoCerebro, 165, 290, 150, 150);

        textoEnBoton(btnIngresar, "INGRESAR", 1.8f);
        textoEnBoton(btnSalir, "SALIR", 1.8f);
        game.batch.end();

        // 3. Toques
        if (Gdx.input.justTouched()) {
            toque.set(Gdx.input.getX(), Gdx.input.getY(), 0);
            viewport.unproject(toque);
            if (btnIngresar.contains(toque.x, toque.y)) {
                game.setScreen(new PantallaJuego(game));
                dispose();
            } else if (btnSalir.contains(toque.x, toque.y)) {
                game.cerebro.guardarProgreso();
                Gdx.app.exit();
            }
        }
    }

    /** Texto centrado horizontalmente. y es la parte de arriba del texto. */
    private void centrado(String texto, float y, float escala, Color color) {
        font.getData().setScale(escala);
        font.setColor(color);
        layout.setText(font, texto);
        font.draw(game.batch, texto, (ANCHO - layout.width) / 2f, y);
    }

    private void textoEnBoton(Rectangle r, String texto, float escala) {
        font.getData().setScale(escala);
        font.setColor(Color.WHITE);
        layout.setText(font, texto);
        font.draw(game.batch, texto,
            r.x + (r.width - layout.width) / 2f,
            r.y + (r.height + layout.height) / 2f);
    }

    /** Dibuja la imagen dentro de la caja sin deformarla. */
    private void dibujarAjustada(Texture t, float x, float y, float cajaAncho, float cajaAlto) {
        float escala = Math.min(cajaAncho / t.getWidth(), cajaAlto / t.getHeight());
        float w = t.getWidth() * escala;
        float h = t.getHeight() * escala;
        game.batch.draw(t, x + (cajaAncho - w) / 2f, y + (cajaAlto - h) / 2f, w, h);
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        shapeRenderer.dispose();
        font.dispose();
        if (escudo != null) escudo.dispose();
        logoCerebro.dispose();
    }
}z
