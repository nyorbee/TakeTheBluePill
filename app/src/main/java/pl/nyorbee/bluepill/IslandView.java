package pl.nyorbee.bluepill;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.Random;

/**
 * Wyspa w stylu DOS (Norton Commander): czcionka VGA 8x16 bez wygładzania,
 * wszystko rysowane w "pikselach VGA" (u = tyle pikseli ekranu).
 */
@SuppressLint("ViewConstructor")
public class IslandView extends View {

    // paleta DOS
    private Theme th = Theme.ALL[0];

    private final IslandManager mgr;
    private final Paint tp = new Paint();
    private final Paint fp = new Paint();
    private final Paint bp = new Paint();
    private final Paint cp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Typeface vga;
    private final GestureDetector gd;
    private final Random rnd = new Random();

    private int u = 3;                 // piksel VGA w px
    private MediaInfo info;
    private int mode = IslandManager.COLLAPSED;
    private boolean morphing;
    private int bg = 0xFF0000AA;

    private Bitmap colorSrc;
    private int coverBg;
    private Bitmap themeSrc;
    private Theme coverTheme;

    // wizualizer
    private final float[] viz = new float[6];
    private final float[] vizT = new float[6];
    private final float[] peak = new float[6];
    private float phase;

    // tytuł przewijany
    private String lastTitle = "";
    private long titleSince;

    // przyciski i pasek
    private final Rect rBar = new Rect();
    // przyciski rozwiniętej: do 5 (|◄ «10 ▐▐ 30» ►|), układ zależy od trybu przycisków
    private final Rect[] rBtn = {new Rect(), new Rect(), new Rect(), new Rect(), new Rect()};
    private int[] btnIds = {};
    private int hot;                   // podświetlony przycisk (dotyk)
    private boolean seeking;
    private float downX, downY;
    private boolean swiped;
    private float seekFrac = -1;

    public IslandView(Context c, IslandManager m) {
        super(c);
        mgr = m;
        vga = Typeface.createFromAsset(c.getAssets(), "vga.ttf");
        tp.setTypeface(vga);
        tp.setAntiAlias(false);
        tp.setSubpixelText(false);
        tp.setHinting(Paint.HINTING_OFF);
        fp.setAntiAlias(false);
        bp.setFilterBitmap(false);
        bp.setAntiAlias(false);
        reloadCfg();
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            // Gdy dla danego stanu ustawione jest podwójne stuknięcie, pojedyncze czeka
            // na potwierdzenie (~0,3 s). Przyciski na rozwiniętej działają zawsze od razu.
            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                firstTapMode = mode;
                if (onBtn(e) || dtapKey() == null) {
                    tapHandled = true;
                    tap(e.getX(), e.getY());
                }
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (tapHandled) {
                    tapHandled = false;
                    return true;
                }
                tap(e.getX(), e.getY());
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                tapHandled = false;
                // GestureDetector i tak nastawia przytrzymanie na drugim dotknięciu; gdy podwójne
                // stuknięcie schowa wyspę, palec "nie puszcza" okna i po chwili odpalało się
                // przytrzymanie (np. play/pauza), które z powrotem pokazywało wyspę
                noLong = true;
                // pierwsze stuknięcie zmieniło już wyspę (np. rozwinęło zwiniętą): drugie szybkie
                // stuknięcie trafia w inny stan, więc nie wykonujemy jego akcji (inaczej rozwinięcie
                // od razu by się zwinęło albo odpaliło podwójne stuknięcie rozwiniętej)
                if (mode != firstTapMode) return true;
                String k = dtapKey();
                if (onBtn(e) || k == null) {
                    // drugie szybkie stuknięcie to zwykłe stuknięcie (np. dwa razy «10)
                    tap(e.getX(), e.getY());
                } else {
                    mgr.onGesture(k);
                }
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (noLong || !isAttachedToWindow() || !mgr.isVisible()) return;
                hot = 0;
                invalidate();
                mgr.onGesture(mode == IslandManager.EXPANDED ? Cfg.HOLD_E : Cfg.HOLD_C);
            }
        });
    }

    private boolean tapHandled;
    private int firstTapMode = -1;
    private boolean noLong;   // po podwójnym stuknięciu nie ma przytrzymania aż do następnego dotknięcia

    private boolean onBtn(MotionEvent e) {
        return mode == IslandManager.EXPANDED && buttonAt(e.getX(), e.getY()) != 0;
    }

    /** Klucz ustawienia podwójnego stuknięcia dla obecnego stanu albo null, gdy wyłączone. */
    private String dtapKey() {
        String k = mode == IslandManager.EXPANDED ? Cfg.DTAP_E : Cfg.DTAP_C;
        return Cfg.i(getContext(), k) == IslandManager.ACT_NONE ? null : k;
    }

    // ===================== konfiguracja =====================

    void reloadCfg() {
        Context c = getContext();
        u = Math.max(1, Math.min(4, Cfg.i(c, Cfg.SCALE)));
        tp.setTextSize(16 * u);
        colorSrc = null;
        themeSrc = null;
        updateBg();
        requestLayout();
        invalidate();
    }

    private int cw() {
        return 8 * u;
    }

    static final int BTN_TOP = 108, BTN_H = 28;

    int expandedHeight() {
        return (BTN_TOP + BTN_H + 3 + 13) * u;
    }

    int minExpandedWidth() {
        return minButtonsWidth() + 24 * u;
    }

    private String lBack() {
        return "«" + Cfg.i(getContext(), Cfg.REW_BACK);
    }

    private String lFwd() {
        return Cfg.i(getContext(), Cfg.REW_FWD) + "»";
    }

    /** Przyciski w kolejności od lewej, według trybu: 0 wszystkie, 1 przewijanie, 2 poprzedni/następny. */
    private int[] buttonIds() {
        switch (Cfg.i(getContext(), Cfg.BTN_MODE)) {
            case 1:
                return new int[]{IslandManager.BTN_BACK, IslandManager.BTN_PLAY, IslandManager.BTN_FWD};
            case 2:
                return new int[]{IslandManager.BTN_PREV, IslandManager.BTN_PLAY, IslandManager.BTN_NEXT};
            default:
                return new int[]{IslandManager.BTN_PREV, IslandManager.BTN_BACK, IslandManager.BTN_PLAY,
                        IslandManager.BTN_FWD, IslandManager.BTN_NEXT};
        }
    }

    private int btnGap(int n) {
        return (n > 3 ? 2 : 3) * cw();
    }

    /** najwęższy przycisk: najdłuższa etykieta + po znaku marginesu, nie węższy niż 5 znaków */
    private int minBtnW() {
        return Math.max(5, Math.max(cells(lBack()), cells(lFwd())) + 2) * cw();
    }

    /** zwykła szerokość: etykieta + po 2 znaki (jak dotąd przy 3 przyciskach) */
    private int normBtnW() {
        return Math.max(6, Math.max(cells(lBack()), cells(lFwd())) + 4) * cw();
    }

    private int minButtonsWidth() {
        int n = buttonIds().length;
        return n * minBtnW() + (n - 1) * btnGap(n) + 3 * u;
    }

    void setInfo(MediaInfo m) {
        info = m;
        if (m != null && !m.title.equals(lastTitle)) {
            lastTitle = m.title;
            titleSince = SystemClock.elapsedRealtime();
        }
        updateBg();
        restartTick();
        invalidate();
    }

    void setMode(int m) {
        if (mode != m) {
            mode = m;
            titleSince = SystemClock.elapsedRealtime();
            seeking = false;
            hot = 0;
        }
        restartTick();
        invalidate();
    }

    void setMorphing(boolean on) {
        morphing = on;
        invalidate();
    }

    private void updateBg() {
        Context c = getContext();
        String mode = Cfg.s(c, Cfg.COLOR_MODE);
        Bitmap cov = info != null ? info.cover : null;
        if ("theme".equals(mode) || ("coverTheme".equals(mode) && cov == null)) {
            // gotowy motyw (bez okładki tryb "do okładki" bierze wybrany motyw)
            th = Theme.byIndex(Cfg.i(c, Cfg.THEME));
        } else if ("coverTheme".equals(mode)) {
            if (themeSrc != cov) {
                themeSrc = cov;
                coverTheme = Theme.forCover(cov);
            }
            th = coverTheme;
        } else if ("cover".equals(mode) && cov != null) {
            if (colorSrc != cov) {
                colorSrc = cov;
                coverBg = coverColor(cov);
            }
            th = Theme.forBg(coverBg);
        } else {
            th = Theme.forBg(Cfg.color(c));
        }
        bg = th.bg;
    }

    /** Kolor z okładki: najczęstszy nasycony odcień, przyciemniony, żeby żółty tekst był czytelny. */
    static int coverColor(Bitmap src) {
        Bitmap s;
        try {
            s = Bitmap.createScaledBitmap(src.copy(Bitmap.Config.ARGB_8888, false), 24, 24, true);
        } catch (Exception e) {
            return 0xFF0000AA;
        }
        float[] hsv = new float[3];
        float[] sumS = new float[12], sumV = new float[12];
        int[] cnt = new int[12];
        long r = 0, g = 0, b = 0;
        for (int y = 0; y < 24; y++) {
            for (int x = 0; x < 24; x++) {
                int px = s.getPixel(x, y);
                r += Color.red(px);
                g += Color.green(px);
                b += Color.blue(px);
                Color.colorToHSV(px, hsv);
                if (hsv[1] > 0.35f && hsv[2] > 0.2f) {
                    int k = Math.min(11, (int) (hsv[0] / 30f));
                    cnt[k]++;
                    sumS[k] += hsv[1];
                    sumV[k] += hsv[2];
                }
            }
        }
        int best = -1;
        for (int k = 0; k < 12; k++) if (cnt[k] > 20 && (best < 0 || cnt[k] > cnt[best])) best = k;
        if (best < 0) {
            int n = 24 * 24;
            int avg = Color.rgb((int) (r / n), (int) (g / n), (int) (b / n));
            Color.colorToHSV(avg, hsv);
            hsv[2] = Math.min(hsv[2], 0.30f);
            return Color.HSVToColor(hsv);
        }
        hsv[0] = best * 30f + 15f;
        hsv[1] = Math.max(0.6f, sumS[best] / cnt[best]);
        hsv[2] = Math.min(0.50f, sumV[best] / cnt[best]);
        return Color.HSVToColor(hsv);
    }

    /** Okładka w pełnej rozdzielczości, przycięta do kwadratu. */
    private boolean drawCover(Canvas c, int l, int t, int size) {
        if (info == null || info.cover == null) return false;
        Bitmap b = info.cover;
        int sw = b.getWidth(), sh = b.getHeight(), m = Math.min(sw, sh);
        Rect src = new Rect((sw - m) / 2, (sh - m) / 2, (sw - m) / 2 + m, (sh - m) / 2 + m);
        try {
            c.drawBitmap(b, src, new Rect(l, t, l + size, t + size), cp);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ===================== rysowanie =====================

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        fp.setColor(bg);
        c.drawRect(0, 0, w, h, fp);
        if (morphing || info == null) {
            frame(c, w, h, u, false);
            return;
        }
        if (mode == IslandManager.EXPANDED) drawExpanded(c, w, h);
        else drawCollapsed(c, w, h);
    }

    /** Ramka: pojedyncza albo podwójna, linie 1 piksel VGA. */
    private void frame(Canvas c, int w, int h, int inset, boolean dbl) {
        fp.setColor(th.border);
        line(c, inset, inset, w - inset, h - inset);
        if (dbl) line(c, inset + 3 * u, inset + 3 * u, w - inset - 3 * u, h - inset - 3 * u);
    }

    private void line(Canvas c, int l, int t, int r, int b) {
        c.drawRect(l, t, r, t + u, fp);
        c.drawRect(l, b - u, r, b, fp);
        c.drawRect(l, t, l + u, b, fp);
        c.drawRect(r - u, t, r, b, fp);
    }

    private void text(Canvas c, String s, int x, int top, int color) {
        tp.setColor(color);
        c.drawText(s, x, top + 12 * u, tp);
    }

    private static int cells(String s) {
        return s.codePointCount(0, s.length());
    }

    private void drawCollapsed(Canvas c, int w, int h) {
        frame(c, w, h, 0, false);
        CLayout L = collapsedLayout(h, (int) Cfg.dp(getContext(), Cfg.i(getContext(), Cfg.CW)));
        int s = L.cover;
        if (!drawCover(c, L.coverX, (h - s) / 2, s)) {
            text(c, "♫", L.coverX + (s - cw()) / 2, (h - 16 * u) / 2, th.accent);
        }
        if (L.width != w && !morphing && relayout != null) post(relayout);
        if (L.timeX >= 0) {
            String rem = "-" + fmt(info.remainingMs());
            // przy prawej krawędzi wyrównany do prawej, po stronie aparatu do lewej
            int x = L.timeRight ? w - 4 * u - timeWidth(rem) : L.timeX;
            drawTime(c, rem, x, h);
        }
        if (L.eqRight >= 0) drawEq(c, L.eqRight, 4 * u, h - 4 * u);
    }

    /** Rozkład zwiniętej wyspy: liczony w jednym miejscu dla rozmiaru okna i dla rysowania. */
    static final class CLayout {
        int width;       // szerokość okna
        int camX;        // środek aparatu w oknie
        int cover;       // bok okładki
        int coverX;
        int eqRight = -1;
        int timeX = -1;
        boolean timeRight;
    }

    /**
     * Zwykle wyspa jest symetryczna wokół aparatu:
     *   bez czasu:  okładka | aparat | equalizer,
     *   z czasem:   okładka + equalizer | aparat | czas (ciasno, bez dodatkowej szerokości).
     * Gdy aparat jest przy krawędzi ekranu i symetryczna wyspa by się nie zmieściła,
     * cała zawartość idzie na stronę, po której jest miejsce:
     *   aparat z lewej:  aparat | okładka + equalizer + czas,
     *   aparat z prawej: okładka + equalizer + czas | aparat.
     */
    private Boolean topCut;

    CLayout collapsedLayout(int h, int baseW) {
        Context ctx = getContext();
        boolean eq = Cfg.b(ctx, Cfg.SHOW_EQ);
        boolean time = Cfg.b(ctx, Cfg.COL_TIME) && (info == null || info.durationMs > 0);
        int gap = 4 * u;
        int camHalf = cameraHalf(h);
        int cam = camHalf + 3 * u + (int) Cfg.dp(ctx, Cfg.i(ctx, Cfg.CAM_GAP));  // od środka aparatu do treści
        cam = Math.max(camHalf, cam);
        int s = ((h - 6 * u) / u) * u;
        int eqW = eq ? eqWidth() : 0;
        // szerokość z faktycznie wyświetlanego czasu (najmniej jak "-00:00"); gdy się zmieni
        // liczba znaków (np. z -1:00:00 na -59:59), okno przeliczy się samo w drawCollapsed
        int tc = time ? timeCells() : 0;
        laidCells = tc;
        int tw = time ? timeWidthCells(tc) : 0;

        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        getContext().getSystemService(android.view.WindowManager.class).getDefaultDisplay().getRealMetrics(dm);
        int screenW = dm.widthPixels;
        int camScreen = screenW / 2 + (int) Cfg.dp(ctx, Cfg.i(ctx, Cfg.POSX));
        int edge = (int) Cfg.dp(ctx, 4);

        CLayout L = new CLayout();
        L.cover = s;
        // bez ułatwień dostępu wyspa wisi pod paskiem stanu, z dala od aparatu, a telefon
        // bez wycięcia u góry nie ma aparatu do omijania: w obu razach zwykły układ
        // bez dziury na aparat, środek wyspy w ustawionym położeniu
        if (topCut == null) topCut = Cfg.hasTopCutout(ctx);   // wycięcie się nie zmienia, liczymy raz
        if (!mgr.overStatusBar() || !topCut) {
            int x = 3 * u;
            L.coverX = x;
            x += s;
            if (time) {
                if (eq) { x += gap + eqW; L.eqRight = x; }
                x += 2 * gap;
                L.timeX = x;
                x += tw;
                L.width = x + 4 * u;
            } else {
                int end = x + (eq ? 2 * gap + eqW : 0) + 4 * u;
                L.width = Math.max(end, baseW);
                if (eq) L.eqRight = L.width - 4 * u;
            }
            L.camX = L.width / 2;
            return L;
        }
        int leftNeed, rightNeed;
        if (time) {
            leftNeed = 3 * u + s + (eq ? gap + eqW : 0) + cam;
            rightNeed = cam + tw + 4 * u;
        } else {
            leftNeed = 3 * u + s + cam;
            rightNeed = cam + (eq ? eqW : 0) + 4 * u;
        }
        int half = Math.max(leftNeed, rightNeed);
        if (!time) half = Math.max(half, baseW / 2);
        if (camScreen - half >= edge && camScreen + half <= screenW - edge) {
            L.width = 2 * half;
            L.camX = half;
            L.coverX = 3 * u;
            if (time) {
                L.timeX = L.width - 4 * u - tw;
                L.timeRight = true;
                if (eq) L.eqRight = L.coverX + s + gap + eqW;     // equalizer tuż przy okładce
            } else if (eq) {
                L.eqRight = L.width - 4 * u;
            }
            return L;
        }
        // aparat przy krawędzi ekranu: wszystko po jednej stronie
        boolean camLeft = camScreen < screenW / 2;
        if (camLeft) {
            L.camX = 3 * u + camHalf;
            int x = L.camX + cam;
            L.coverX = x;
            x += s;
            if (eq) { x += gap + eqW; L.eqRight = x; }
            if (time) { x += gap; L.timeX = x; x += tw; }
            L.width = x + 4 * u;
        } else {
            int x = 3 * u;
            L.coverX = x;
            x += s;
            if (eq) { x += gap + eqW; L.eqRight = x; }
            if (time) { x += gap; L.timeX = x; x += tw; }
            L.camX = x + cam;
            L.width = L.camX + camHalf + 3 * u;
        }
        return L;
    }

    /** Szerokość czasu na zwiniętej: znaki + odstęp po minusie. */
    // Czas pogrubiony: każda kreska grubsza o ~pół piksela VGA, a między znakami dodatkowy
    // piksel odstępu, żeby pogrubione cyfry się nie zlewały. Po minusie jeszcze większy odstęp.
    private int boldOff() {
        return Math.max(1, u / 2);
    }

    private int timeAdvance() {
        return cw() + u;
    }

    int laidCells = -1;
    Runnable relayout;

    private int timeCells() {
        int n = info != null ? cells("-" + fmt(info.remainingMs())) : 6;
        return Math.max(6, n);
    }

    private int timeWidthCells(int n) {
        return n * timeAdvance() - u + boldOff() + 2 * u;
    }

    private int timeWidth(String t) {
        int n = cells(t);
        int w = n * timeAdvance() - u + boldOff();
        if (t.startsWith("-")) w += 2 * u;
        return w;
    }

    /** Rysuje czas pogrubiony, górna krawędź wiersza = top. */
    private void drawTimeAt(Canvas c, String t, int x, int top) {
        tp.setColor(th.title);
        int y = top + 12 * u;
        int dx = x, bo = boldOff();
        for (int i = 0; i < t.length(); ) {
            int cp = t.codePointAt(i);
            String ch = new String(Character.toChars(cp));
            c.drawText(ch, dx, y, tp);
            c.drawText(ch, dx + bo, y, tp);
            dx += timeAdvance();
            if (i == 0 && cp == '-') dx += 2 * u;
            i += Character.charCount(cp);
        }
    }

    /** Pozostały czas na zwiniętej, wyśrodkowany w pionie. */
    private void drawTime(Canvas c, String rem, int x, int h) {
        drawTimeAt(c, rem, x, (h - 16 * u) / 2);
    }

    /** Szerokość equalizera w danym stylu (px). */
    private int eqWidth() {
        switch (Cfg.i(getContext(), Cfg.EQ_STYLE)) {
            case 3: return 6 * 3 * u;
            case 5: return 20 * u;
            case 6: return 4 * 8 * Math.max(1, u - 1);
            default: return 5 * 4 * u;
        }
    }

    /** Połowa szerokości otworu aparatu (px) z wycięcia ekranu; gdy telefon nie podaje, szacunek. */
    private int cameraHalf(int h) {
        try {
            android.view.WindowManager wm = getContext().getSystemService(android.view.WindowManager.class);
            android.view.DisplayCutout cut = wm.getDefaultDisplay().getCutout();
            if (cut != null && !cut.getBoundingRects().isEmpty()) {
                // prostokąt wycięcia bywa większy niż sam otwór; bierzemy krótszy bok
                Rect r = cut.getBoundingRects().get(0);
                return Math.min(r.width(), r.height()) / 2;
            }
        } catch (Exception ignored) {
        }
        return (int) (h * 0.35f);
    }

    static final int EQ_GREEN = 0xFF55FF55, EQ_YELLOW = 0xFFFFFF55, EQ_RED = 0xFFFF5555;

    /** Equalizer w wybranym stylu, dosunięty do prawej krawędzi `right`. */
    private void drawEq(Canvas c, int right, int top, int bottom) {
        int style = Cfg.i(getContext(), Cfg.EQ_STYLE);
        boolean playing = info.playing;
        int maxH = bottom - top;
        fp.setColor(th.accent);
        switch (style) {
            case 1:   // segmenty LED
            case 2: { // Cubic Player: zielony / żółty / czerwony
                int bw = 3 * u, n = 5, step = 3 * u;
                for (int i = 0; i < n; i++) {
                    int x = right - (n - i) * (bw + u) + u;
                    int segs = playing ? Math.max(1, (int) (viz[i] * maxH) / step) : 1;
                    for (int k = 0; k < segs; k++) {
                        int y = bottom - k * step;
                        if (style == 2) {
                            float f = k * step / (float) maxH;
                            fp.setColor(f < 0.5f ? EQ_GREEN : f < 0.8f ? EQ_YELLOW : EQ_RED);
                        }
                        c.drawRect(x, y - 2 * u, x + bw, y, fp);
                    }
                }
                break;
            }
            case 3: { // lustrzane od środka
                int bw = 2 * u, n = 6, mid = (top + bottom) / 2;
                for (int i = 0; i < n; i++) {
                    int x = right - (n - i) * (bw + u) + u;
                    int hh = playing ? Math.max(u, ((int) (viz[i] * maxH / 2) / u) * u) : u / 2 + 1;
                    c.drawRect(x, mid - hh, x + bw, mid + hh, fp);
                }
                break;
            }
            case 4: { // słupki ze spadającymi szczytami
                int bw = 3 * u, n = 5, room = maxH - 3 * u;
                for (int i = 0; i < n; i++) {
                    int x = right - (n - i) * (bw + u) + u;
                    int bh = playing ? Math.max(u, ((int) (viz[i] * room) / (2 * u)) * 2 * u) : u;
                    fp.setColor(th.accent);
                    c.drawRect(x, bottom - bh, x + bw, bottom, fp);
                    float pv = playing ? peak[i] : 0f;
                    int py = bottom - Math.max(u, ((int) (pv * room) / (2 * u)) * 2 * u) - 2 * u;
                    fp.setColor(th.title);
                    c.drawRect(x, py, x + bw, py + u, fp);
                }
                break;
            }
            case 5: { // oscyloskop
                int w = 20 * u, mid = (top + bottom) / 2, prev = mid;
                for (int x = 0; x < w; x += u) {
                    int y = mid;
                    if (playing) {
                        double a = (x / (double) w) * Math.PI * 4 + phase;
                        float amp = (0.3f + 0.7f * viz[(x / (4 * u)) % viz.length]) * maxH / 2f * 0.9f;
                        y = mid + ((int) (Math.sin(a) * amp) / u) * u;
                    }
                    int px = right - w + x;
                    int y0 = x == 0 ? y : prev;
                    c.drawRect(px, Math.min(y, y0), px + u, Math.max(y, y0) + u, fp);
                    prev = y;
                }
                break;
            }
            case 6: { // znaki DOS ░▒▓█: jasność zamiast wysokości
                String ch = " ░▒▓█";
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 4; i++) {
                    int k = playing ? Math.min(4, (int) (viz[i] * 5)) : 1;
                    sb.append(ch.charAt(Math.max(1, k)));
                }
                int su = Math.max(1, u - 1);
                float old = tp.getTextSize();
                tp.setTextSize(16 * su);
                tp.setColor(th.accent);
                c.drawText(sb.toString(), right - 4 * 8 * su, (top + bottom) / 2 - 8 * su + 12 * su, tp);
                tp.setTextSize(old);
                break;
            }
            default: { // 0: słupki
                int bw = 3 * u, n = 5;
                for (int i = 0; i < n; i++) {
                    int x = right - (n - i) * (bw + u) + u;
                    int bh = playing ? Math.max(u, ((int) (viz[i] * maxH) / (2 * u)) * 2 * u) : u;
                    c.drawRect(x, bottom - bh, x + bw, bottom, fp);
                }
            }
        }
    }

    private void drawExpanded(Canvas c, int w, int h) {
        frame(c, w, h, 2 * u, true);
        int L = 12 * u, T = 12 * u, cwv = cw();
        // okładka
        int cs = 48 * u;
        if (!drawCover(c, L, T, cs)) {
            fp.setColor(0xFF000000);
            c.drawRect(L, T, L + cs, T + cs, fp);
            text(c, "♫", L + (cs - cwv) / 2, T + 16 * u, th.accent);
        }
        // tytuł (przewija się znak po znaku, gdy się nie mieści)
        int tx = L + cs + 8 * u;
        int avail = w - tx - L;
        int availCells = Math.max(1, avail / cwv);
        String title = info.title.isEmpty() ? getContext().getString(R.string.no_title) : info.title;
        c.save();
        c.clipRect(tx, T, tx + availCells * cwv, T + 22 * u);
        if (cells(title) <= availCells) {
            text(c, title, tx, T + 4 * u, th.title);
        } else {
            String loop = title + "   ·   ";
            int len = cells(loop);
            long el = SystemClock.elapsedRealtime() - titleSince;
            int off = el < 1500 ? 0 : (int) (((el - 1500) / 300) % len);
            int x = tx - off * cwv;
            text(c, loop, x, T + 4 * u, th.title);
            text(c, loop, x + len * cwv, T + 4 * u, th.title);
        }
        c.restore();
        // podtytuł, ucięty
        String sub = info.sub;
        if (cells(sub) > availCells) sub = cut(sub, availCells - 3) + "...";
        text(c, sub, tx, T + 26 * u, th.sub);

        // pasek postępu z bloków
        long dur = info.durationMs;
        long pos = info.position();
        if (seeking && seekFrac >= 0 && dur > 0) pos = (long) (seekFrac * dur);
        int n = Math.max(4, (w - 2 * L) / cwv);
        int x0 = (((w - n * cwv) / 2) / u) * u;
        int barTop = 70 * u;
        int filled = dur > 0 ? Math.round(n * (pos / (float) dur)) : 0;
        filled = Math.max(0, Math.min(n, filled));
        if (filled > 0) text(c, repeat('█', filled), x0, barTop, th.accent);
        if (filled < n) text(c, repeat('░', n - filled), x0 + filled * cwv, barTop, th.dim);
        rBar.set(x0, barTop - 8 * u, x0 + n * cwv, barTop + 24 * u);

        // czasy: upłynęło i pozostało
        int tt = 88 * u;
        drawTimeAt(c, fmt(pos), x0, tt);
        long remMs = dur > 0 ? (long) (Math.max(0, dur - pos) / (info.speed > 0 ? info.speed : 1f)) : 0;
        String rem = dur > 0 ? "-" + fmt(remMs) : "--:--";
        drawTimeAt(c, rem, x0 + n * cwv - timeWidth(rem), tt);
        // prędkość, gdy inna niż 1x (pozostały czas jest już przeliczony)
        if (Math.abs(info.speed - 1f) > 0.01f) {
            String sp = speedLabel(info.speed);
            text(c, sp, (w - cells(sp) * cwv) / 2, tt, th.accent);
        }

        // przyciski: szare klawisze z cieniem jak w DOS-owych programach, wszystkie tej samej
        // szerokości; przy 5 przyciskach zwężają się do miejsca w okienku, ale nie poniżej minimum
        int[] ids = buttonIds();
        btnIds = ids;
        int nb = ids.length, gap = btnGap(nb);
        int bAvail = w - 2 * L - 3 * u;
        int bw = Math.min(normBtnW(), (bAvail - (nb - 1) * gap) / nb);
        bw = Math.max(minBtnW(), (bw / u) * u);
        int total = nb * bw + (nb - 1) * gap;
        int bx = (((w - total) / 2) / u) * u;
        int by = BTN_TOP * u, bh = BTN_H * u;
        int pad = Math.min(6 * u, gap / 2);
        for (int i = 0; i < 5; i++) rBtn[i].setEmpty();
        for (int i = 0; i < nb; i++) {
            int x = bx + i * (bw + gap);
            boolean pressed = hot == ids[i];
            int off = pressed ? 2 * u : 0;
            if (!pressed) {
                fp.setColor(th.btnShadow);
                c.drawRect(x + 3 * u, by + 3 * u, x + bw + 3 * u, by + bh + 3 * u, fp);
            }
            fp.setColor(pressed ? th.accent : th.btnFace);
            c.drawRect(x + off, by + off, x + bw + off, by + bh + off, fp);
            int cx = x + off + bw / 2, cy = by + off + bh / 2;
            switch (ids[i]) {
                case IslandManager.BTN_PLAY:
                    playIcon(c, cx, cy, info.playing);
                    break;
                case IslandManager.BTN_PREV:
                    skipIcon(c, cx, cy, false);
                    break;
                case IslandManager.BTN_NEXT:
                    skipIcon(c, cx, cy, true);
                    break;
                default:
                    String lb = ids[i] == IslandManager.BTN_BACK ? lBack() : lFwd();
                    int tw = cells(lb) * cwv;
                    text(c, lb, x + off + (bw - tw) / 2, by + off + (bh - 16 * u) / 2, th.btnText);
            }
            rBtn[i].set(x - pad, by - pad, x + bw + pad, by + bh + pad);
        }
    }

    /** Ikona poprzedni / następny z pikseli VGA: kreska i schodkowy trójkąt. */
    private void skipIcon(Canvas c, int cx, int cy, boolean next) {
        fp.setColor(th.btnText);
        int rows = 13, tw = (6 * 3) / 2 + 1;     // trójkąt jak przy play, tylko niższy
        int barW = 2 * u, gap = u;
        int total = tw * u + gap + barW;
        int left = cx - total / 2;
        int t = cy - rows * u / 2;
        int barX = next ? left + tw * u + gap : left;
        c.drawRect(barX, t, barX + barW, t + rows * u, fp);
        int triL = next ? left : left + barW + gap;
        for (int r = 0; r < rows; r++) {
            int k = Math.min(r, rows - 1 - r);
            int wc = (k * 3) / 2 + 1;
            if (next) c.drawRect(triL, t + r * u, triL + wc * u, t + (r + 1) * u, fp);
            else c.drawRect(triL + (tw - wc) * u, t + r * u, triL + tw * u, t + (r + 1) * u, fp);
        }
    }

    /** Ikona play/pauza z pikseli VGA (trójkąt schodkowy, równe słupki). */
    private void playIcon(Canvas c, int cx, int cy, boolean playing) {
        fp.setColor(th.btnText);
        int ih = 14 * u;
        int top = cy - ih / 2;
        if (playing) {
            int bw = 4 * u, gap = 4 * u;
            int l = cx - bw - gap / 2;
            c.drawRect(l, top, l + bw, top + ih, fp);
            c.drawRect(cx + gap / 2, top, cx + gap / 2 + bw, top + ih, fp);
        } else {
            // 15 rzędów, szerokość rośnie na przemian o 1 i 2 piksele: równy bok, jeden piksel na czubku
            int rows = 15, maxW = 11;
            int left = cx - maxW * u / 2 + u;   // optycznie środek trójkąta
            int t = cy - rows * u / 2;
            for (int r = 0; r < rows; r++) {
                int k = Math.min(r, rows - 1 - r);
                int wcells = (k * 3) / 2 + 1;
                c.drawRect(left, t + r * u, left + wcells * u, t + (r + 1) * u, fp);
            }
        }
    }

    private static String cut(String s, int n) {
        if (n <= 0) return "";
        int end = s.offsetByCodePoints(0, Math.min(n, cells(s)));
        return s.substring(0, end);
    }

    private static String repeat(char ch, int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) sb.append(ch);
        return sb.toString();
    }

    static String speedLabel(float sp) {
        String v = String.format(java.util.Locale.ROOT, "%.2f", sp);
        while (v.endsWith("0")) v = v.substring(0, v.length() - 1);
        if (v.endsWith(".")) v = v.substring(0, v.length() - 1);
        return v + "x";
    }

    static String fmt(long ms) {
        long t = ms / 1000;
        long hh = t / 3600, mm = (t % 3600) / 60, ss = t % 60;
        if (hh > 0) return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hh, mm, ss);
        return String.format(java.util.Locale.ROOT, "%d:%02d", mm, ss);
    }

    // ===================== odświeżanie =====================

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!isAttachedToWindow() || info == null) return;
            long next;
            if (mode == IslandManager.COLLAPSED) {
                if (!info.playing) return;
                phase += 0.7f;
                for (int i = 0; i < viz.length; i++) {
                    if (rnd.nextFloat() < 0.5f) vizT[i] = 0.15f + rnd.nextFloat() * 0.85f;
                    viz[i] += (vizT[i] - viz[i]) * 0.6f;
                    peak[i] = Math.max(viz[i], peak[i] - 0.06f);
                }
                next = 90;
            } else {
                next = 250;
            }
            invalidate();
            postDelayed(this, next);
        }
    };

    private void restartTick() {
        removeCallbacks(tick);
        if (isAttachedToWindow()) post(tick);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        restartTick();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        // okno zdjęte w trakcie dotyku: skasuj czekające przytrzymanie / stuknięcie
        long t = SystemClock.uptimeMillis();
        MotionEvent cancel = MotionEvent.obtain(t, t, MotionEvent.ACTION_CANCEL, 0, 0, 0);
        gd.onTouchEvent(cancel);
        cancel.recycle();
        tapHandled = false;
        super.onDetachedFromWindow();
    }

    // ===================== dotyk =====================

    private void tap(float x, float y) {
        if (mode == IslandManager.COLLAPSED) {
            mgr.onGesture(Cfg.TAP_C);
            return;
        }
        int xi = (int) x, yi = (int) y;
        int b = buttonAt(x, y);
        if (b != 0) mgr.onButton(b);
        else mgr.onGesture(Cfg.TAP_E);
    }

    private int buttonAt(float x, float y) {
        int xi = (int) x, yi = (int) y;
        for (int i = 0; i < btnIds.length && i < rBtn.length; i++)
            if (rBtn[i].contains(xi, yi)) return btnIds[i];
        return 0;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        boolean expanded = mode == IslandManager.EXPANDED && !morphing && info != null;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) noLong = false;   // onDoubleTap ustawi z powrotem przy tym samym dotknięciu
        if (a == MotionEvent.ACTION_OUTSIDE) {
            if (expanded) mgr.onTapExpandedOutside();
            return false;
        }
        // przewijanie paskiem (tylko gdy włączone w opcjach)
        if (expanded && Cfg.b(getContext(), Cfg.SEEKBAR)) {
            if (a == MotionEvent.ACTION_DOWN && rBar.contains((int) e.getX(), (int) e.getY())
                    && info.durationMs > 0) {
                seeking = true;
            }
            if (seeking) {
                seekFrac = Math.max(0f, Math.min(1f, (e.getX() - rBar.left) / (float) rBar.width()));
                if (a == MotionEvent.ACTION_UP) {
                    seeking = false;
                    mgr.seekTo((long) (seekFrac * info.durationMs));
                    seekFrac = -1;
                } else if (a == MotionEvent.ACTION_CANCEL) {
                    seeking = false;
                    seekFrac = -1;
                }
                invalidate();
                return true;
            }
        }
        // przesunięcie palcem po zwiniętej wyspie (akcje wybierane w ustawieniach)
        if (mode == IslandManager.COLLAPSED && !morphing && info != null) {
            if (a == MotionEvent.ACTION_DOWN) {
                downX = e.getX();
                downY = e.getY();
                swiped = false;
            } else if (a == MotionEvent.ACTION_MOVE && !swiped) {
                float dx = e.getX() - downX, dy = e.getY() - downY;
                float min = 24 * getResources().getDisplayMetrics().density;
                if (Math.abs(dx) > min && Math.abs(dx) > 1.5f * Math.abs(dy)) {
                    swiped = true;
                    mgr.onSwipe(dx < 0);
                    // przerywa wykrywanie stuknięcia i przytrzymania
                    MotionEvent cancel = MotionEvent.obtain(e);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    gd.onTouchEvent(cancel);
                    cancel.recycle();
                    return true;
                }
            }
            if (swiped) return true;
        }
        if (expanded) {
            if (a == MotionEvent.ACTION_DOWN) hot = buttonAt(e.getX(), e.getY());
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) hot = 0;
            invalidate();
        }
        return gd.onTouchEvent(e) || super.onTouchEvent(e);
    }
}
