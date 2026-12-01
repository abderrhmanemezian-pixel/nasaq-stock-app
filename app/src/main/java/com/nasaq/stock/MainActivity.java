package com.nasaq.stock;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

public class MainActivity extends Activity {
  // الرابط (مع الرمز) ما يكونش في الكود: يتلصق مرة وحدة في التطبيق ويتحفظ في التيليفون
  static final String HOST = "nasaq-stock.abderrhmanemezian.workers.dev";
  String URL;
  android.content.SharedPreferences prefs;

  public class Bridge {
    @JavascriptInterface public void save(String link) {
      final String l = link == null ? "" : link.trim();
      runOnUiThread(() -> {
        Uri u = Uri.parse(l);
        if (HOST.equals(u.getHost()) && u.getQueryParameter("k") != null) {
          prefs.edit().putString("url", l).apply(); URL = l; web.loadUrl(l);
        } else web.evaluateJavascript("document.getElementById('e').innerText='الرابط ماشي صحيح'", null);
      });
    }
    @JavascriptInterface public void reset() { runOnUiThread(() -> { prefs.edit().remove("url").apply(); URL = null; showSetup(); }); }
  }

  void showSetup() {
    String h = "<html dir='rtl'><head><meta name='viewport' content='width=device-width,initial-scale=1'></head>"
      + "<body style='font-family:sans-serif;padding:24px;background:#f0fdfa'>"
      + "<h2 style='color:#0F766E'>📦 تسيير الادارة</h2><p>الصق رابط المدير تاع تطبيق السلعة (مرة وحدة برك):</p>"
      + "<textarea id='t' style='width:100%;height:110px;font-size:15px;direction:ltr'></textarea>"
      + "<p id='e' style='color:#b91c1c'></p>"
      + "<button onclick=\"Android.save(document.getElementById('t').value)\" style='width:100%;font-size:18px;padding:12px;background:#0F766E;color:#fff;border:0;border-radius:8px'>دخول</button>"
      + "</body></html>";
    web.loadDataWithBaseURL(null, h, "text/html", "UTF-8", null);
  }
  WebView web; ProgressBar bar; ValueCallback<Uri[]> fileCb;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    FrameLayout root = new FrameLayout(this);
    web = new WebView(this);
    bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    root.addView(web);
    root.addView(bar, new FrameLayout.LayoutParams(-1, 8));
    setContentView(root);

    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setDatabaseEnabled(true);
    s.setCacheMode(WebSettings.LOAD_DEFAULT);
    CookieManager.getInstance().setAcceptCookie(true);
    prefs = getSharedPreferences("nasaq", MODE_PRIVATE);
    URL = prefs.getString("url", null);
    web.addJavascriptInterface(new Bridge(), "Android");

    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (HOST.equals(u.getHost())) return false;
        if (u.getScheme() != null && u.getScheme().startsWith("http") && URL == null) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) {}
        return true; // tel:, wa.me, روابط خارجية
      }
      @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
        if (r.isForMainFrame() && URL != null) v.loadDataWithBaseURL(null, "<html dir='rtl'><body style='font-family:sans-serif;text-align:center;padding-top:40%'><h3>ما كاينش أنترنت</h3><button onclick='location.href=\"" + URL + "\"' style='font-size:18px;padding:10px 24px'>عاود</button><br><br><a href='#' onclick='Android.reset()' style='color:#888'>بدّل الرابط</a></body></html>", "text/html", "UTF-8", null);
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onProgressChanged(WebView v, int p) { bar.setProgress(p); bar.setVisibility(p < 100 ? View.VISIBLE : View.GONE); }
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (fileCb != null) fileCb.onReceiveValue(null);
        fileCb = cb;
        try { startActivityForResult(p.createIntent(), 7); } catch (Exception e) { fileCb = null; return false; }
        return true;
      }
    });
    if (URL == null) showSetup();
    else if (b != null) web.restoreState(b); else web.loadUrl(URL);
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req == 7 && fileCb != null) { fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data)); fileCb = null; }
    else super.onActivityResult(req, res, data);
  }
  @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }
  @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
