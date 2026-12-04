package com.jhanneth.pinkycerebro.android.mlkit;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;

import androidx.core.content.FileProvider;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Abre la camara, toma una foto de tamano completo y la analiza con ML Kit.
 * Modos: COMIDA (fruta/verdura), LIBRO (portada) y SONRISA.
 * Devuelve EXTRA_VALIDO (boolean) y EXTRA_TEXTO (String) a AndroidLauncher.
 */
public class CamaraMLKitActivity extends Activity {

    public static final String EXTRA_MODO = "modo";
    public static final String MODO_COMIDA = "COMIDA";
    public static final String MODO_LIBRO = "LIBRO";
    public static final String MODO_SONRISA = "SONRISA";

    public static final String EXTRA_VALIDO = "valido";
    public static final String EXTRA_TEXTO = "texto";

    private static final int REQ_FOTO = 101;
    private static final String KEY_RUTA = "ruta_foto";

    // Etiquetas del modelo base de ML Kit (en ingles, en minusculas)
    private static final Set<String> ETIQUETAS_SANAS = new HashSet<>(Arrays.asList(
        "fruit", "vegetable", "produce", "natural foods", "citrus", "leaf vegetable",
        "root vegetable", "cruciferous vegetables", "salad", "berry",
        "apple", "banana", "orange", "lemon", "tomato", "carrot", "broccoli", "cucumber",
        "strawberry", "grape", "pear", "peach", "pineapple", "watermelon", "mango",
        "avocado", "lettuce", "cabbage", "potato", "onion", "pumpkin", "garlic",
        "bell pepper", "cherry", "kiwifruit", "melon", "plum", "papaya", "spinach",
        "corn", "coconut", "cauliflower", "radish", "beet"));

    private static final Set<String> ETIQUETAS_CHATARRA = new HashSet<>(Arrays.asList(
        "fast food", "junk food", "dessert", "cake", "pizza", "hamburger", "french fries",
        "candy", "chocolate", "ice cream", "cookie", "doughnut", "snack", "baked goods",
        "soft drink", "cola"));

    private static final Map<String, String> TRADUCCION = new HashMap<>();
    static {
        // Sin tildes ni enie: la fuente por defecto de libGDX no las dibuja
        TRADUCCION.put("fruit", "fruta");
        TRADUCCION.put("vegetable", "verdura");
        TRADUCCION.put("apple", "manzana");
        TRADUCCION.put("banana", "banano");
        TRADUCCION.put("orange", "naranja");
        TRADUCCION.put("lemon", "limon");
        TRADUCCION.put("tomato", "tomate");
        TRADUCCION.put("carrot", "zanahoria");
        TRADUCCION.put("broccoli", "brocoli");
        TRADUCCION.put("cucumber", "pepino");
        TRADUCCION.put("strawberry", "frutilla");
        TRADUCCION.put("grape", "uva");
        TRADUCCION.put("pear", "pera");
        TRADUCCION.put("peach", "durazno");
        TRADUCCION.put("pineapple", "pina");
        TRADUCCION.put("watermelon", "sandia");
        TRADUCCION.put("avocado", "palta");
        TRADUCCION.put("lettuce", "lechuga");
        TRADUCCION.put("cabbage", "repollo");
        TRADUCCION.put("potato", "papa");
        TRADUCCION.put("onion", "cebolla");
        TRADUCCION.put("pumpkin", "zapallo");
        TRADUCCION.put("garlic", "ajo");
        TRADUCCION.put("corn", "choclo");
        TRADUCCION.put("spinach", "espinaca");
        TRADUCCION.put("produce", "fruta o verdura");
        TRADUCCION.put("natural foods", "alimento natural");
    }

    private String modoActual;
    private File archivoFoto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        modoActual = getIntent().getStringExtra(EXTRA_MODO);

        if (savedInstanceState != null) {
            // La actividad se recreo (rotacion, poca memoria): la camara ya fue lanzada
            String ruta = savedInstanceState.getString(KEY_RUTA);
            if (ruta != null) archivoFoto = new File(ruta);
            return;
        }
        lanzarCamara();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (archivoFoto != null) outState.putString(KEY_RUTA, archivoFoto.getAbsolutePath());
    }

    private void lanzarCamara() {
        try {
            File carpeta = new File(getCacheDir(), "fotos");
            //noinspection ResultOfMethodCallIgnored
            carpeta.mkdirs();
            archivoFoto = new File(carpeta, "foto_" + System.currentTimeMillis() + ".jpg");

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archivoFoto);

            Intent camara = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            camara.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            camara.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(camara, REQ_FOTO);
        } catch (Exception e) {
            cancelar();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQ_FOTO && resultCode == RESULT_OK
            && archivoFoto != null && archivoFoto.exists() && archivoFoto.length() > 0) {
            try {
                InputImage imagen = cargarImagen(archivoFoto);
                if (MODO_COMIDA.equals(modoActual)) {
                    procesarComida(imagen);
                } else if (MODO_LIBRO.equals(modoActual)) {
                    procesarLibro(imagen);
                } else {
                    procesarSonrisa(imagen);
                }
                return;
            } catch (Exception | OutOfMemoryError e) {
                // cae al cancelar()
            }
        }
        cancelar();
    }

    /** Carga la foto reducida (max ~1600 px) y con la rotacion EXIF correcta. */
    private InputImage cargarImagen(File archivo) throws Exception {
        String ruta = archivo.getAbsolutePath();

        BitmapFactory.Options medidas = new BitmapFactory.Options();
        medidas.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(ruta, medidas);

        int ladoMayor = Math.max(medidas.outWidth, medidas.outHeight);
        int muestreo = 1;
        while (ladoMayor / muestreo > 1600) muestreo *= 2;

        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inSampleSize = muestreo;
        Bitmap bitmap = BitmapFactory.decodeFile(ruta, opciones);
        if (bitmap == null) throw new IllegalStateException("No se pudo leer la foto");

        int rotacion = 0;
        int orientacion = new ExifInterface(ruta).getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        if (orientacion == ExifInterface.ORIENTATION_ROTATE_90) rotacion = 90;
        else if (orientacion == ExifInterface.ORIENTATION_ROTATE_180) rotacion = 180;
        else if (orientacion == ExifInterface.ORIENTATION_ROTATE_270) rotacion = 270;

        return InputImage.fromBitmap(bitmap, rotacion);
    }

    // =====================================================================
    //  COMIDA: fruta o verdura
    // =====================================================================
    private void procesarComida(InputImage imagen) {
        final ImageLabeler etiquetador = ImageLabeling.getClient(
            new ImageLabelerOptions.Builder().setConfidenceThreshold(0.5f).build());

        etiquetador.process(imagen)
            .addOnSuccessListener(etiquetas -> {
                float mejorSana = 0f, mejorChatarra = 0f;
                String nombreSano = null;
                String primera = etiquetas.isEmpty() ? "" : etiquetas.get(0).getText();

                for (ImageLabel etiqueta : etiquetas) {
                    String texto = etiqueta.getText().toLowerCase(Locale.US);
                    float confianza = etiqueta.getConfidence();
                    if (ETIQUETAS_SANAS.contains(texto)) {
                        if (confianza > mejorSana) {
                            mejorSana = confianza;
                            nombreSano = texto;
                        }
                    } else if (ETIQUETAS_CHATARRA.contains(texto)) {
                        mejorChatarra = Math.max(mejorChatarra, confianza);
                    }
                }
                etiquetador.close();

                // Si ve mas "comida chatarra" que fruta/verdura, no vale
                boolean valida = nombreSano != null && mejorSana >= mejorChatarra;
                terminar(valida, valida ? traducir(nombreSano) : traducir(primera.toLowerCase(Locale.US)));
            })
            .addOnFailureListener(e -> {
                etiquetador.close();
                cancelar();
            });
    }

    private String traducir(String etiquetaIngles) {
        String t = TRADUCCION.get(etiquetaIngles);
        return t != null ? t : etiquetaIngles;
    }

    // =====================================================================
    //  LIBRO: portada
    // =====================================================================
    private void procesarLibro(final InputImage imagen) {
        final ImageLabeler etiquetador = ImageLabeling.getClient(
            new ImageLabelerOptions.Builder().setConfidenceThreshold(0.5f).build());

        etiquetador.process(imagen)
            .addOnSuccessListener(etiquetas -> {
                float confianzaLibro = 0f;
                for (ImageLabel etiqueta : etiquetas) {
                    String texto = etiqueta.getText().toLowerCase(Locale.US);
                    if (texto.equals("book") || texto.equals("publication")) {
                        confianzaLibro = Math.max(confianzaLibro, etiqueta.getConfidence());
                    }
                }
                etiquetador.close();

                if (confianzaLibro < 0.5f) {
                    terminar(false, "");
                } else {
                    leerTitulo(imagen, confianzaLibro);
                }
            })
            .addOnFailureListener(e -> {
                etiquetador.close();
                cancelar();
            });
    }

    private void leerTitulo(InputImage imagen, final float confianzaLibro) {
        final TextRecognizer reconocedor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        reconocedor.process(imagen)
            .addOnSuccessListener(texto -> {
                String titulo = lineaMasGrande(texto);
                reconocedor.close();
                // Valido si se ve un titulo, o si ML Kit esta muy seguro de que es un libro
                boolean valida = titulo != null || confianzaLibro >= 0.7f;
                terminar(valida, titulo != null ? titulo : "Libro");
            })
            .addOnFailureListener(e -> {
                reconocedor.close();
                // Sin OCR: solo vale si ML Kit esta muy seguro
                terminar(confianzaLibro >= 0.7f, "Libro");
            });
    }

    /** El titulo suele ser la linea con las letras mas grandes. */
    private String lineaMasGrande(Text texto) {
        String mejor = null;
        int mejorAlto = 0;
        for (Text.TextBlock bloque : texto.getTextBlocks()) {
            for (Text.Line linea : bloque.getLines()) {
                String t = linea.getText().trim();
                Rect caja = linea.getBoundingBox();
                if (t.length() < 3 || caja == null) continue;
                if (caja.height() > mejorAlto) {
                    mejorAlto = caja.height();
                    mejor = t;
                }
            }
        }
        if (mejor != null && mejor.length() > 40) mejor = mejor.substring(0, 40);
        return mejor;
    }

    // =====================================================================
    //  SONRISA
    // =====================================================================
    private void procesarSonrisa(InputImage imagen) {
        FaceDetectorOptions opciones = new FaceDetectorOptions.Builder()
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build();

        final FaceDetector detector = FaceDetection.getClient(opciones);
        detector.process(imagen)
            .addOnSuccessListener(rostros -> {
                boolean sonrio = false;
                for (Face rostro : rostros) {
                    Float prob = rostro.getSmilingProbability();
                    if (prob != null && prob > 0.5f) {
                        sonrio = true;
                        break;
                    }
                }
                detector.close();
                terminar(sonrio, "");
            })
            .addOnFailureListener(e -> {
                detector.close();
                cancelar();
            });
    }

    // =====================================================================
    //  Resultado
    // =====================================================================
    private void terminar(boolean valido, String texto) {
        borrarFoto();
        Intent resultado = new Intent();
        resultado.putExtra(EXTRA_VALIDO, valido);
        resultado.putExtra(EXTRA_TEXTO, texto == null ? "" : texto);
        setResult(RESULT_OK, resultado);
        finish();
    }

    private void cancelar() {
        borrarFoto();
        setResult(RESULT_CANCELED);
        finish();
    }

    private void borrarFoto() {
        if (archivoFoto != null && archivoFoto.exists()) {
            //noinspection ResultOfMethodCallIgnored
            archivoFoto.delete();
        }
    }
}
