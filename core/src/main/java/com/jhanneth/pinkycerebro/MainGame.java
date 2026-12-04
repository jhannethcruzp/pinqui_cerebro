package com.jhanneth.pinkycerebro;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.jhanneth.pinkycerebro.interfaces.PuenteAndroid;
import com.jhanneth.pinkycerebro.modelos.Cerebro;
import com.jhanneth.pinkycerebro.pantallas.PantallaMenu;

public class MainGame extends Game {

    public SpriteBatch batch;
    public PuenteAndroid puente;
    public Cerebro cerebro;

    /** Musica de fondo (assets/audio/fondo1.mp3). Puede ser null si no existe el archivo. */
    public Music musica;

    /** Escenario elegido con el boton ESCENA (se conserva al volver al menu). */
    public int escenario = 0;

    public MainGame(PuenteAndroid puente) {
        this.puente = puente;
    }

    @Override
    public void create() {
        batch = new SpriteBatch();
        cerebro = new Cerebro();
        iniciarMusica();
        setScreen(new PantallaMenu(this));
    }

    private void iniciarMusica() {
        if (Gdx.files.internal("audio/fondo1.mp3").exists()) {
            musica = Gdx.audio.newMusic(Gdx.files.internal("audio/fondo1.mp3"));
            musica.setLooping(true);
            musica.setVolume(0.5f);
            musica.play();
        }
    }

    public void pausarMusica() {
        if (musica != null && musica.isPlaying()) musica.pause();
    }

    public void reanudarMusica() {
        if (musica != null && !musica.isPlaying()) musica.play();
    }

    @Override
    public void dispose() {
        if (cerebro != null) {
            cerebro.guardarProgreso();
        }
        if (getScreen() != null) {
            getScreen().dispose();
        }
        if (musica != null) {
            musica.dispose();
        }
        if (batch != null) {
            batch.dispose();
        }
        super.dispose();
    }
}
