package pl.nyorbee.bluepill;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.util.DisplayMetrics;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Ustawienia i kreator uprawnień (strona assets/index.html w stylu DOS). */
public class MainActivity extends Activity {

    private WebView web;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Cfg.initDefaults(this);
        getWindow().setStatusBarColor(0xFF0000AA);
        getWindow().setNavigationBarColor(0xFF0000AA);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0000AA);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0000AA);
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            root.setFitsSystemWindows(true);
        }

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) {
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "A");
        setContentView(root);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onResume() {
        super.onResume();
        // HyperOS potrafi odpiąć usługę, prosimy o ponowne podpięcie
        if (Perms.notifGranted(this) && !MediaWatcher.connected) {
            NotificationListenerService.requestRebind(new ComponentName(this, MediaWatcher.class));
        }
        web.evaluateJavascript("window.onResume && onResume()", null);
    }

    @Override
    protected void onStop() {
        super.onStop();
        IslandManager im = IslandManager.get(this);
        if (im.isDemo()) {
            im.setDemo(false, false);
            web.evaluateJavascript("window.onDemoOff && onDemoOff()", null);
        }
    }

    /** Most JavaScript ↔ Java. */
    class Bridge {

        @JavascriptInterface
        public String config() {
            JSONObject o = new JSONObject();
            try {
                Activity c = MainActivity.this;
                for (String k : new String[]{Cfg.SCALE, Cfg.CW, Cfg.CH, Cfg.EW, Cfg.POSX, Cfg.POSY,
                        Cfg.REW_BACK, Cfg.REW_FWD, Cfg.EXP_TIMEOUT, Cfg.COL_TIMEOUT, Cfg.PAUSE_HIDE, Cfg.EQ_STYLE, Cfg.THEME, Cfg.CAM_GAP, Cfg.SWIPE_L, Cfg.SWIPE_R, Cfg.TAP_C, Cfg.DTAP_C, Cfg.HOLD_C, Cfg.TAP_E, Cfg.DTAP_E, Cfg.HOLD_E}) {
                    o.put(k, Cfg.i(c, k));
                }
                for (String k : new String[]{Cfg.SEEKBAR, Cfg.NEVER_HIDE, Cfg.SHOW_ALL, Cfg.COL_TIME, Cfg.SHOW_EQ, Cfg.HAPTIC, Cfg.HIDE_LAND, Cfg.HIDE_PAUSED_ONLY}) {
                    o.put(k, Cfg.b(c, k));
                }
                o.put(Cfg.COLOR_MODE, Cfg.s(c, Cfg.COLOR_MODE));
                o.put(Cfg.COLOR, Cfg.s(c, Cfg.COLOR));
                DisplayMetrics m = new DisplayMetrics();
                getWindowManager().getDefaultDisplay().getRealMetrics(m);
                o.put("screenDp", Math.round(Math.min(m.widthPixels, m.heightPixels) / m.density));
            } catch (Exception ignored) {
            }
            return o.toString();
        }

        @JavascriptInterface
        public void set(String key, String value) {
            Activity c = MainActivity.this;
            android.content.SharedPreferences.Editor e = Cfg.p(c).edit();
            switch (key) {
                case Cfg.SEEKBAR:
                case Cfg.NEVER_HIDE:
                case Cfg.SHOW_ALL:
                case Cfg.COL_TIME:
                case Cfg.SHOW_EQ:
                case Cfg.HAPTIC:
                case Cfg.HIDE_LAND:
                case Cfg.HIDE_PAUSED_ONLY:
                    e.putBoolean(key, "true".equals(value));
                    break;
                case Cfg.COLOR_MODE:
                case Cfg.COLOR:
                    e.putString(key, value);
                    break;
                default:
                    try {
                        e.putInt(key, Integer.parseInt(value));
                    } catch (NumberFormatException ex) {
                        return;
                    }
            }
            e.apply();
            IslandManager.get(c).applyConfig();
        }

        @JavascriptInterface
        public String status() {
            return Perms.status(MainActivity.this).toString();
        }

        @JavascriptInterface
        public void open(String id) {
            runOnUiThread(() -> Perms.open(MainActivity.this, id));
        }

        @JavascriptInterface
        public void markDone(String id, boolean v) {
            Perms.markDone(MainActivity.this, id, v);
        }

        @JavascriptInterface
        public void setupFinished() {
            Cfg.p(MainActivity.this).edit().putBoolean(Cfg.SETUP_DONE, true).apply();
        }

        @JavascriptInterface
        /**
         * all = false: tylko zaznaczone aplikacje (lista w ustawieniach sama się nie wydłuża).
         * all = true: okno wyboru – wykryte odtwarzacze na górze, potem wszystkie zainstalowane.
         */
        public String apps(boolean all) {
            Activity c = MainActivity.this;
            PackageManager pm = getPackageManager();
            Set<String> allowed = Cfg.set(c, Cfg.APPS);
            Set<String> seen = Cfg.set(c, Cfg.SEEN);
            Set<String> pk = new HashSet<>(allowed);
            if (all) {
                pk.addAll(seen);
                Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                for (ResolveInfo r : pm.queryIntentActivities(i, 0)) pk.add(r.activityInfo.packageName);
            }
            pk.remove(getPackageName());
            List<JSONObject> list = new ArrayList<>();
            for (String p : pk) {
                try {
                    String label;
                    try {
                        label = pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString();
                    } catch (PackageManager.NameNotFoundException ex) {
                        continue;   // odinstalowana
                    }
                    JSONObject o = new JSONObject();
                    o.put("pkg", p);
                    o.put("label", label);
                    o.put("on", allowed.contains(p));
                    o.put("seen", seen.contains(p));
                    list.add(o);
                } catch (Exception ignored) {
                }
            }
            list.sort((a, b2) -> {
                boolean x = a.optBoolean("on"), y = b2.optBoolean("on");
                if (x != y) return x ? -1 : 1;
                boolean sx = a.optBoolean("seen"), sy = b2.optBoolean("seen");
                if (sx != sy) return sx ? -1 : 1;
                return a.optString("label").compareToIgnoreCase(b2.optString("label"));
            });
            JSONArray arr = new JSONArray();
            for (JSONObject o : list) arr.put(o);
            return arr.toString();
        }

        @JavascriptInterface
        public void setApp(String pkg, boolean on) {
            Activity c = MainActivity.this;
            Set<String> s = Cfg.set(c, Cfg.APPS);
            if (on) s.add(pkg);
            else s.remove(pkg);
            Cfg.putSet(c, Cfg.APPS, s);
            MediaWatcher.refresh();
        }

        @JavascriptInterface
        public boolean demo(boolean on, boolean expanded) {
            if (on && !IslandAccess.connected && !Perms.overlayGranted(MainActivity.this)) return false;
            IslandManager.get(MainActivity.this).setDemo(on, expanded);
            return true;
        }

        @JavascriptInterface
        public boolean fitCamera() {
            boolean ok = Cfg.fitToCamera(MainActivity.this);
            IslandManager.get(MainActivity.this).applyConfig();
            return ok;
        }

        /** "pl" na telefonach z polskim językiem, "en" na każdym innym. */
        @JavascriptInterface
        public String lang() {
            return "pl".equals(java.util.Locale.getDefault().getLanguage()) ? "pl" : "en";
        }

        @JavascriptInterface
        public String version() {
            try {
                return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (Exception e) {
                return "?";
            }
        }
    }
}
