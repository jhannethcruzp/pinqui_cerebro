package com.jhanneth.pinkycerebro.android;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.jhanneth.pinkycerebro.Constantes;
import com.jhanneth.pinkycerebro.MainGame;
import com.jhanneth.pinkycerebro.android.audio.DetectorOm;
import com.jhanneth.pinkycerebro.android.mlkit.CamaraMLKitActivity;
import com.jhanneth.pinkycerebro.android.sensores.GestorSensores;
import com.jhanneth.pinkycerebro.interfaces.PuenteAndroid;

/** Launcher de Android: conecta el juego (core) con ML Kit, el microfono y los sensores. */
public class AndroidLauncher extends AndroidApplication implements PuenteAndroid {

    private static final int REQ_CAMARA = 101;
    private static final int REQ_MICROFONO = 202;

    private GestorSensores sensores;
    private DetectorOm detectorOm;

    // Lo que esta esperando la foto que se esta tomando
    private ResultadoFoto callbackFoto;
    private ResultadoSonrisa callbackSonrisa;
    private String modoPendiente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sensores = new GestorSensores(this);
        detectorOm = new DetectorOm(Constantes.DURACION_MEDITACION_SEG);

        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useAccelerometer = false; // usamos nuestro propio GestorSensores
        config.useCompass = false;
        config.useImmersiveMode = true;
        initialize(new MainGame(this), config);
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensores.iniciar();
    }

    @Override
    protected void onPause() {
        sensores.detener();
        detectorOm.detener(); // nunca dejar el microfono abierto en segundo plano
        super.onPause();
    }

    // =====================================================================
    //  Camara + ML Kit
    // =====================================================================
    @Override
    public void abrirCamaraComida(ResultadoFoto callback) {
        lanzarCamara(CamaraMLKitActivity.MODO_COMIDA, callback, null);
    }

    @Override
    public void abrirCamaraLibro(ResultadoFoto callback) {
        lanzarCamara(CamaraMLKitActivity.MODO_LIBRO, callback, null);
    }

    @Override
    public void abrirCamaraSonrisa(ResultadoSonrisa callback) {
        lanzarCamara(CamaraMLKitActivity.MODO_SONRISA, null, callback);
    }

    private void lanzarCamara(final String modo, ResultadoFoto cf, ResultadoSonrisa cs) {
        callbackFoto = cf;
        callbackSonrisa = cs;
        modoPendiente = modo;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Intent intent = new Intent(AndroidLauncher.this, CamaraMLKitActivity.class);
                intent.putExtra(CamaraMLKitActivity.EXTRA_MODO, modo);
                startActivityForResult(intent, REQ_CAMARA);
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_CAMARA) return;

        final ResultadoFoto cf = callbackFoto;
        final ResultadoSonrisa cs = callbackSonrisa;
        final String modo = modoPendiente;
        callbackFoto = null;
        callbackSonrisa = null;
        modoPendiente = null;

        if (resultCode != RESULT_OK || data == null) return; // cancelo o fallo: no pasa nada

        final boolean valido = data.getBooleanExtra(CamaraMLKitActivity.EXTRA_VALIDO, false);
        final String texto = data.getStringExtra(CamaraMLKitActivity.EXTRA_TEXTO);

        // Volvemos al hilo de libGDX antes de tocar el juego
        Gdx.app.postRunnable(new Runnable() {
            @Override public void run() {
                if (CamaraMLKitActivity.MODO_SONRISA.equals(modo)) {
                    if (cs != null) cs.alResultado(valido);
                } else if (cf != null) {
                    cf.alResultado(valido, texto == null ? "" : texto);
                }
            }
        });
    }

    // =====================================================================
    //  Meditacion OM
    // =====================================================================
    private boolean tienePermisoMicrofono() {
        return Build.VERSION.SDK_INT < 23
            || checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public boolean iniciarMeditacion() {
        if (!tienePermisoMicrofono()) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (Build.VERSION.SDK_INT >= 23) {
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MICROFONO);
                    }
                }
            });
            return false;
        }
        return detectorOm.iniciar();
    }

    @Override public void detenerMeditacion() { detectorOm.detener(); }
    @Override public float obtenerProgresoMeditacion() { return detectorOm.getProgreso(); }
    @Override public boolean estaHaciendoOm() { return detectorOm.isHaciendoOm(); }
    @Override public String obtenerErrorMeditacion() { return detectorOm.getError(); }

    // =====================================================================
    //  Sensores
    // =====================================================================
    @Override public float obtenerNivelLuz() { return sensores.getNivelLuz(); }
    @Override public int consumirSacudidas() { return sensores.consumirSacudidas(); }
    @Override public boolean estaAgitando() { return sensores.isAgitando(); }
    @Override public boolean estaCercaProximidad() { return sensores.isCercaProximidad(); }
}
