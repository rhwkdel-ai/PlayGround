package com.tower.infinite;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    // 게임 주소: 바꾸려면 이 줄만 고치면 됩니다.
    private static final String GAME_URL = "https://claude.ai/artifact/QQXViYgv7MbZgZAyrYYngL";

    // 바깥 페이지의 틀을 감추고, 게임이 들어 있는 가장 큰 iframe을 화면 전체로 펼칩니다.
    private static final String FULLSCREEN_JS =
        "(function(){try{" +
        "var fs=[].slice.call(document.querySelectorAll('iframe'));" +
        "if(!fs.length)return 0;" +
        "fs.sort(function(a,b){var ra=a.getBoundingClientRect(),rb=b.getBoundingClientRect();return rb.width*rb.height-ra.width*ra.height;});" +
        "var f=fs[0];" +
        "f.style.cssText='position:fixed!important;left:0!important;top:0!important;width:100vw!important;height:100vh!important;" +
        "max-width:none!important;max-height:none!important;border:0!important;margin:0!important;z-index:2147483647!important;background:#000!important';" +
        "document.documentElement.style.overflow='hidden';document.body.style.overflow='hidden';document.body.style.background='#000';" +
        "return 1;}catch(e){return 0;}})()";

    private WebView web;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int tries = 0;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            getWindow().getAttributes().layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        // 게임의 나가기 버튼이 부르는 창구 (window.TowerApp.exit())
        web.addJavascriptInterface(new Bridge(), "TowerApp");
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                tries = 0;
                expandGame();
            }
        });

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(GAME_URL);
        hideBars();
    }

    private class Bridge {
        @JavascriptInterface
        public void exit() {
            runOnUiThread(() -> { CookieManager.getInstance().flush(); finishAndRemoveTask(); });
        }
    }

    // 페이지가 늦게 그려질 수 있어서 몇 초 동안 반복해서 펼칩니다.
    private void expandGame() {
        web.evaluateJavascript(FULLSCREEN_JS, null);
        if (tries++ < 20) handler.postDelayed(this::expandGame, 500);
    }

    private void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideBars();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        hideBars();
    }

    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(this)
            .setTitle("무한의 탑")
            .setMessage("게임을 종료할까요?")
            .setPositiveButton("종료", (d, w) -> finish())
            .setNeutralButton("새로고침", (d, w) -> web.reload())
            .setNegativeButton("계속", null)
            .show();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
