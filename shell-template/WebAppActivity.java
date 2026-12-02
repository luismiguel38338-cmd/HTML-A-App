package com.lmproduce.shell;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.InputStream;
import java.util.Properties;

/**
 * Actividad principal de la aplicación carcasa generada por HTML A APP RD (LM Produce).
 * Carga los archivos locales desde assets/www/ dentro de un WebView configurado
 * para funcionar completamente sin conexión.
 */
public class WebAppActivity extends Activity {

    private WebView webView;
    private boolean offlineMode = true;
    private boolean fullscreenMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Properties config = loadConfig();
        fullscreenMode = Boolean.parseBoolean(config.getProperty("fullscreen", "false"));
        offlineMode = Boolean.parseBoolean(config.getProperty("offline", "true"));
        String entryFile = config.getProperty("entry", "index.html");

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (fullscreenMode) {
            getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
            );
            applyImmersiveMode();
        } else {
            getWindow().setStatusBarColor(Color.parseColor("#12141A"));
        }

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#12141A"));
        setContentView(webView);

        configureWebView(webView);
        webView.loadUrl("file:///android_asset/www/" + entryFile);
    }

    private Properties loadConfig() {
        Properties props = new Properties();
        try (InputStream is = getAssets().open("htmlaapp_config.properties")) {
            props.load(is);
        } catch (Exception ignored) {
            // Usa valores predeterminados si no existe configuración
        }
        return props;
    }

    @SuppressWarnings("deprecation")
    private void applyImmersiveMode() {
        View decorView = getWindow().getDecorView();
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        decorView.setSystemUiVisibility(flags);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && fullscreenMode) {
            applyImmersiveMode();
        }
    }

    @SuppressWarnings("SetJavaScriptEnabled")
    private void configureWebView(WebView view) {
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            settings.setAllowFileAccessFromFileURLs(true);
        }
        if (offlineMode) {
            settings.setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
            settings.setBlockNetworkLoads(true);
        } else {
            settings.setCacheMode(WebSettings.LOAD_DEFAULT);
            settings.setBlockNetworkLoads(false);
        }

        view.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                Uri uri = request.getUrl();
                return handleUri(uri);
            }

            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handleUri(Uri.parse(url));
            }

            private boolean handleUri(Uri uri) {
                if (uri == null) return false;
                String scheme = uri.getScheme();
                if ("file".equalsIgnoreCase(scheme)) {
                    // Navegación interna dentro de los archivos empaquetados
                    return false;
                }
                if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
                    if (!offlineMode) {
                        return false;
                    }
                    // En modo offline, intenta abrir enlaces externos fuera de la app
                    openExternalIntent(uri);
                    return true;
                }
                openExternalIntent(uri);
                return true;
            }

            private void openExternalIntent(Uri uri) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                } catch (Exception ignored) {
                }
            }
        });

        view.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onJsAlert(WebView v, String url, String message, JsResult result) {
                new AlertDialog.Builder(WebAppActivity.this)
                    .setMessage(message)
                    .setPositiveButton("Aceptar", (d, w) -> result.confirm())
                    .setOnCancelListener(d -> result.cancel())
                    .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView v, String url, String message, JsResult result) {
                new AlertDialog.Builder(WebAppActivity.this)
                    .setMessage(message)
                    .setPositiveButton("Aceptar", (d, w) -> result.confirm())
                    .setNegativeButton("Cancelar", (d, w) -> result.cancel())
                    .setOnCancelListener(d -> result.cancel())
                    .show();
                return true;
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
