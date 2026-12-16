package pl.nyorbee.bluepill;

import android.graphics.Color;

/**
 * Kolory napisów dopasowane do tła wyspy. Dla 16 kolorów DOS są gotowe motywy,
 * dla każdego innego koloru (koło, hex, okładka) dobierane są automatycznie
 * według jasności tła.
 */
public final class Theme {
    public int title, sub, accent, dim, border, btnFace, btnText, btnShadow;

    private Theme(int title, int sub, int accent, int dim, int border, int btnFace, int btnText, int btnShadow) {
        this.title = title;
        this.sub = sub;
        this.accent = accent;
        this.dim = dim;
        this.border = border;
        this.btnFace = btnFace;
        this.btnText = btnText;
        this.btnShadow = btnShadow;
    }

    private static Theme t(int... c) {
        return new Theme(0xFF000000 | c[0], 0xFF000000 | c[1], 0xFF000000 | c[2], 0xFF000000 | c[3],
                0xFF000000 | c[4], 0xFF000000 | c[5], 0xFF000000 | c[6], 0xFF000000 | c[7]);
    }

    //                tytuł     podtytuł  akcent    przygasz. ramka     klawisz   napis kl. cień
    static final int[] KEYS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xAA5500, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
    static final Theme[] DOS = {
            t(0xFFFFFF, 0xAAAAAA, 0xFFFFFF, 0x555555, 0xAAAAAA, 0xAAAAAA, 0x000000, 0x555555), // czarny: jak wiersz poleceń
            t(0xFFFF55, 0xAAAAAA, 0x55FFFF, 0xAAAAAA, 0xAAAAAA, 0xAAAAAA, 0x000000, 0x000000), // niebieski: Norton Commander
            t(0xFFFFFF, 0x000000, 0xFFFF55, 0x005500, 0x55FF55, 0xAAAAAA, 0x000000, 0x000000), // zielony
            t(0x000000, 0x0000AA, 0x0000AA, 0x55FFFF, 0x000000, 0x0000AA, 0xFFFFFF, 0x000000), // cyjan
            t(0xFFFF55, 0xFFAAAA, 0xFFFFFF, 0x550000, 0xFFAAAA, 0xAAAAAA, 0x000000, 0x000000), // czerwony
            t(0xFFFFFF, 0xFFAAFF, 0x55FFFF, 0x550055, 0xFF55FF, 0xAAAAAA, 0x000000, 0x000000), // magenta
            t(0xFFFF55, 0x000000, 0xFFFFFF, 0x552A00, 0xFFFF55, 0xAAAAAA, 0x000000, 0x000000), // brązowy
            t(0x000000, 0x555555, 0x0000AA, 0x555555, 0xFFFFFF, 0x00AA00, 0x000000, 0x000000), // jasnoszary: Turbo Vision
            t(0xFFFFFF, 0xAAAAAA, 0x55FFFF, 0x000000, 0xAAAAAA, 0xAAAAAA, 0x000000, 0x000000), // ciemnoszary
            t(0xFFFFFF, 0x0000AA, 0xFFFF55, 0x0000AA, 0xFFFFFF, 0x0000AA, 0xFFFFFF, 0x000000), // jasnoniebieski
            t(0x000000, 0x005500, 0x0000AA, 0x00AA00, 0x000000, 0x000000, 0x55FF55, 0x005500), // jasnozielony
            t(0x000000, 0x005555, 0x0000AA, 0x00AAAA, 0x000000, 0x0000AA, 0xFFFFFF, 0x005555), // jasnocyjan
            t(0xFFFFFF, 0x550000, 0xFFFF55, 0xAA0000, 0xFFFFFF, 0xAA0000, 0xFFFFFF, 0x550000), // jasnoczerwony
            t(0x000000, 0x550055, 0xFFFFFF, 0xAA00AA, 0x000000, 0xAA00AA, 0xFFFFFF, 0x550055), // jasnomagenta
            t(0x000000, 0x555555, 0xAA0000, 0xAA5500, 0x000000, 0x000000, 0xFFFF55, 0xAA5500), // żółty
            t(0x000000, 0x555555, 0x0000AA, 0xAAAAAA, 0x000000, 0x0000AA, 0xFFFFFF, 0x555555), // biały
    };

    static final Theme AUTO_DARK = DOS[1];
    static final Theme AUTO_LIGHT = DOS[15];

    public static Theme forBg(int bg) {
        int rgb = bg & 0xFFFFFF;
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i] == rgb) return DOS[i];
        double l = 0.2126 * lin(Color.red(bg)) + 0.7152 * lin(Color.green(bg)) + 0.0722 * lin(Color.blue(bg));
        return l > 0.30 ? AUTO_LIGHT : AUTO_DARK;
    }

    private static double lin(int c) {
        double v = c / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
