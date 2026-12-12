package sg.playerledger;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.core.content.FileProvider;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/** Runs the Cashflow Fadz page, stored inside the app, fully offline. */
public class MainActivity extends Activity {
    private static final String START = "file:///android_asset/index.html";
    private static final int REQ_SCAN = 41;
    private WebView web;
    private Uri cameraUri;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(29, 43, 216));

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);   // games and presets are saved here
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String url = req.getUrl().toString();
                if (url.startsWith("file:///android_asset/")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, req.getUrl())); } catch (Exception ignored) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new ScanBridge(), "AndroidScan");
        setContentView(web);

        if (state != null) web.restoreState(state);
        else web.loadUrl(START);
    }

    /** Called from the page: AndroidScan.scan() opens the camera or gallery. */
    private class ScanBridge {
        @JavascriptInterface
        public void scan() { runOnUiThread(MainActivity.this::openPicker); }
    }

    private void openPicker() {
        Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
        pick.setType("image/*");
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        Intent chooser = Intent.createChooser(pick, "Scan profession card");
        try {
            File dir = new File(getCacheDir(), "scans");
            dir.mkdirs();
            File photo = new File(dir, "card.jpg");
            if (photo.exists()) photo.delete();
            cameraUri = FileProvider.getUriForFile(this, "sg.playerledger.files", photo);
            Intent cam = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cam.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
            cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{cam});
        } catch (Exception e) {
            cameraUri = null;
        }
        try { startActivityForResult(chooser, REQ_SCAN); }
        catch (Exception e) { sendToPage(null, "No camera or gallery app was found."); }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_SCAN) return;
        if (resultCode != RESULT_OK) { sendToPage(null, "cancel"); return; }
        Uri uri = (data != null && data.getData() != null) ? data.getData() : cameraUri;
        if (uri == null) { sendToPage(null, "No photo was taken."); return; }
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener(text -> sendToPage(toJson(text, image.getWidth(), image.getHeight()), null))
                .addOnFailureListener(e -> sendToPage(null, "The card could not be read."));
        } catch (Exception e) {
            sendToPage(null, "The photo could not be opened.");
        }
    }

    /** Every line of text with its position, for the page to match labels to numbers. */
    private static String toJson(Text text, int w, int h) {
        try {
            JSONArray lines = new JSONArray();
            for (Text.TextBlock b : text.getTextBlocks()) {
                for (Text.Line l : b.getLines()) {
                    Rect r = l.getBoundingBox();
                    if (r == null) continue;
                    JSONObject o = new JSONObject();
                    o.put("t", l.getText());
                    o.put("x", r.left); o.put("y", r.top); o.put("w", r.width()); o.put("h", r.height());
                    lines.put(o);
                }
            }
            JSONObject out = new JSONObject();
            out.put("w", w); out.put("h", h); out.put("lines", lines);
            return out.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private void sendToPage(String json, String error) {
        String js = "window.onCardText&&window.onCardText(" + (json == null ? "null" : json) + ","
            + (error == null ? "null" : JSONObject.quote(error)) + ")";
        web.post(() -> web.evaluateJavascript(js, null));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    /** Back closes an open form first; otherwise it leaves the app. */
    @Override
    public void onBackPressed() {
        web.evaluateJavascript(
            "(function(){var d=document.getElementById('dlg');if(d&&d.open){d.close();return 'closed'}return 'none'})()",
            value -> { if (!"\"closed\"".equals(value)) MainActivity.super.onBackPressed(); });
    }
}
