package com.gcc.tahdcoscanner;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.documentfile.provider.DocumentFile;
import androidx.webkit.WebViewAssetLoader;

import org.json.JSONObject;

import java.io.OutputStream;

public class MainActivity extends Activity {

    private static final int REQ_CAMERA = 1;
    private static final int REQ_FOLDER = 2;
    private static final String APP_URL = "https://appassets.androidplatform.net/assets/index.html";

    private WebView web;
    private PermissionRequest pendingPermission;
    private String pendingName, pendingData;   // file waiting for a folder to be chosen
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getSharedPreferences("tahdco", MODE_PRIVATE);

        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        // Serve the bundled app over https so camera, crypto and storage work
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                    } else {
                        pendingPermission = request;
                        requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
                    }
                });
            }
        });

        web.addJavascriptInterface(new Bridge(), "AndroidBridge");

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(APP_URL);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        if (requestCode == REQ_CAMERA && pendingPermission != null) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                pendingPermission.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
            } else {
                pendingPermission.deny();
            }
            pendingPermission = null;
        }
    }

    // ---------- folder + saving ----------

    private Uri savedFolder() {
        String u = prefs.getString("folder", null);
        if (u == null) return null;
        Uri uri = Uri.parse(u);
        DocumentFile dir = DocumentFile.fromTreeUri(this, uri);
        return (dir != null && dir.canWrite()) ? uri : null;
    }

    private String folderName(Uri uri) {
        DocumentFile dir = uri == null ? null : DocumentFile.fromTreeUri(this, uri);
        return dir == null || dir.getName() == null ? "" : dir.getName();
    }

    private void pickFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, REQ_FOLDER);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_FOLDER) return;
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (pendingName != null) js("onNativeSaved", false, "No folder chosen — file not saved.", "");
            pendingName = null; pendingData = null;
            return;
        }
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Exception ignored) { }
        prefs.edit().putString("folder", uri.toString()).apply();
        js("onNativeFolder", true, folderName(uri), "");
        if (pendingName != null) write(uri);
    }

    private void write(Uri folder) {
        String name = pendingName, b64 = pendingData;
        pendingName = null; pendingData = null;
        try {
            DocumentFile dir = DocumentFile.fromTreeUri(this, folder);
            if (dir == null) throw new Exception("Folder not available");
            DocumentFile old = dir.findFile(name);
            if (old != null) old.delete();
            DocumentFile f = dir.createFile("application/octet-stream", name);
            if (f == null) throw new Exception("Could not create file");
            try (OutputStream os = getContentResolver().openOutputStream(f.getUri())) {
                os.write(Base64.decode(b64, Base64.DEFAULT));
            }
            js("onNativeSaved", true, name, folderName(folder));
        } catch (Exception e) {
            js("onNativeSaved", false, "Save failed: " + e.getMessage(), "");
        }
    }

    private void js(String fn, boolean ok, String a, String b) {
        final String code = "window." + fn + " && window." + fn + "(" + ok + "," + JSONObject.quote(a) + "," + JSONObject.quote(b) + ")";
        runOnUiThread(() -> web.evaluateJavascript(code, null));
    }

    private class Bridge {
        @JavascriptInterface
        public void saveFile(final String name, final String base64) {
            runOnUiThread(() -> {
                pendingName = name; pendingData = base64;
                Uri f = savedFolder();
                if (f != null) write(f); else pickFolder();
            });
        }

        @JavascriptInterface
        public void chooseFolder() {
            runOnUiThread(() -> { pendingName = null; pendingData = null; pickFolder(); });
        }

        @JavascriptInterface
        public String folder() {
            return folderName(savedFolder());
        }
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
