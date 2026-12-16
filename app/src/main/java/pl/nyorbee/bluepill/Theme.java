package pl.nyorbee.bluepill;

import android.graphics.Bitmap;
import android.graphics.Color;

/**
 * Motywy wzorowane na prawdziwych programach z czasów DOS-a (kolory z palety
 * trybu tekstowego CGA/EGA/VGA, monitory mono mają swoje fosforowe barwy),
 * dobieranie motywu do okładki oraz kolory napisów dla dowolnego własnego tła.
 */
public final class Theme {
    public final String id;
    public final int bg, title, sub, accent, dim, border, btnFace, btnText, btnShadow;

    private Theme(String id, int... c) {
        this.id = id;
        bg = 0xFF000000 | c[0];
        title = 0xFF000000 | c[1];
        sub = 0xFF000000 | c[2];
        accent = 0xFF000000 | c[3];
        dim = 0xFF000000 | c[4];
        border = 0xFF000000 | c[5];
        btnFace = 0xFF000000 | c[6];
        btnText = 0xFF000000 | c[7];
        btnShadow = 0xFF000000 | c[8];
    }

    /** Ta sama kolejność co THEMES w index.html. */
    public static final Theme[] ALL = {
            //        id          tło       tytuł     podtytuł  akcent    przygasz. ramka     klawisz   napis kl. cień
            new Theme("nc",       0x0000AA, 0xFFFF55, 0x55FFFF, 0x55FFFF, 0x00AAAA, 0x55FFFF, 0x00AAAA, 0x000000, 0x000000), // Norton Commander
            new Theme("tp7",      0x0000AA, 0xFFFF55, 0xAAAAAA, 0xFFFFFF, 0x5555FF, 0xFFFFFF, 0xAAAAAA, 0x000000, 0x000000), // Turbo Pascal 7
            new Theme("edit",     0x0000AA, 0xFFFFFF, 0xAAAAAA, 0xAAAAAA, 0x5555FF, 0xAAAAAA, 0xAAAAAA, 0x000000, 0x000000), // MS-DOS Edit / QBasic
            new Theme("award",    0x0000AA, 0xFFFF55, 0xFFFFFF, 0xFF5555, 0xAAAAAA, 0xFFFFFF, 0xAA0000, 0xFFFFFF, 0x000000), // Award BIOS
            new Theme("ami",      0xAAAAAA, 0x0000AA, 0x000000, 0x0000AA, 0x555555, 0xFFFFFF, 0x0000AA, 0xFFFFFF, 0x555555), // AMI BIOS
            new Theme("tv",       0xAAAAAA, 0x000000, 0x555555, 0x00AA00, 0x555555, 0xFFFFFF, 0x00AA00, 0x000000, 0x000000), // Turbo Vision
            new Theme("tverr",    0xAA0000, 0xFFFFFF, 0xFFFF55, 0xFFFF55, 0x550000, 0xFFFFFF, 0x00AA00, 0x000000, 0x000000), // Turbo Vision – błąd
            new Theme("tvhelp",   0x00AAAA, 0x000000, 0x0000AA, 0xFFFF55, 0x005555, 0xFFFFFF, 0x0000AA, 0xFFFFFF, 0x005555), // Turbo Vision – pomoc
            new Theme("prompt",   0x000000, 0xFFFFFF, 0xAAAAAA, 0xAAAAAA, 0x555555, 0xAAAAAA, 0xAAAAAA, 0x000000, 0x555555), // wiersz poleceń DOS
            new Theme("mono",     0x000000, 0x55FF55, 0x00AA00, 0x55FF55, 0x005500, 0x00AA00, 0x00AA00, 0x000000, 0x005500), // monitor zielony
            new Theme("amber",    0x000000, 0xFFB000, 0xC08000, 0xFFB000, 0x553800, 0xC08000, 0xC08000, 0x000000, 0x553800), // monitor bursztynowy
            new Theme("bsod",     0x0000AA, 0xFFFFFF, 0xAAAAAA, 0xFFFFFF, 0x5555FF, 0xAAAAAA, 0xAAAAAA, 0x0000AA, 0x000000), // niebieski ekran Windows 9x
    };

    public static Theme byIndex(int i) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, i))];
    }

    // ===================== własne tło: napisy dobrane do jasności =====================

    /** Własny kolor tła (koło, hex, kolor okładki): ciemne tło = napisy jak NC, jasne = ciemne napisy. */
    public static Theme forBg(int bg) {
        int rgb = bg & 0xFFFFFF;
        double l = 0.2126 * lin(Color.red(bg)) + 0.7152 * lin(Color.green(bg)) + 0.0722 * lin(Color.blue(bg));
        if (l > 0.30) return new Theme("autoL", rgb, 0x000000, 0x555555, 0x0000AA, 0xAAAAAA, 0x000000, 0x0000AA, 0xFFFFFF, 0x555555);
        return new Theme("autoD", rgb, 0xFFFF55, 0xAAAAAA, 0x55FFFF, 0xAAAAAA, 0xAAAAAA, 0xAAAAAA, 0x000000, 0x000000);
    }

    private static double lin(int c) {
        double v = c / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    // ===================== motyw dobrany do okładki =====================

    /** 16 kolorów trybu tekstowego VGA. */
    static final int[] DOS16 = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xAA5500, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    /**
     * 1) okładka zmniejszona do 32x32, każdy piksel przypisany do najbliższego z 16 kolorów DOS
     *    (odległość w przestrzeni Lab, czyli tak, jak różnicę widzi oko),
     * 2) z tego udział procentowy każdego koloru; dominujący i drugi z kolei,
     * 3) wygrywa motyw, którego tło najlepiej pasuje do dominującego koloru,
     *    a akcent lub tytuł do drugiego (np. niebieska okładka z czerwienią → Award BIOS).
     */
    public static Theme forCover(Bitmap src) {
        Bitmap s;
        try {
            Bitmap b = src.getConfig() == Bitmap.Config.HARDWARE ? src.copy(Bitmap.Config.ARGB_8888, false) : src;
            s = Bitmap.createScaledBitmap(b, 32, 32, true);
        } catch (Exception e) {
            return ALL[0];
        }
        double[][] pal = new double[16][];
        for (int i = 0; i < 16; i++) pal[i] = lab(DOS16[i]);
        int[] cnt = new int[16];
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double[] p = lab(s.getPixel(x, y) & 0xFFFFFF);
                int best = 0;
                double bd = Double.MAX_VALUE;
                for (int i = 0; i < 16; i++) {
                    double d = dist(p, pal[i]);
                    if (d < bd) { bd = d; best = i; }
                }
                cnt[best]++;
            }
        }
        int first = 0, second = -1;
        for (int i = 1; i < 16; i++) if (cnt[i] > cnt[first]) first = i;
        for (int i = 0; i < 16; i++) if (i != first && (second < 0 || cnt[i] > cnt[second])) second = i;
        double[] dom = pal[first];
        double[] sec = pal[second];
        double share2 = cnt[second] / 1024.0;

        Theme best = ALL[0];
        double bestScore = Double.MAX_VALUE;
        for (Theme t : ALL) {
            double dBg = dist(lab(t.bg & 0xFFFFFF), dom);
            double dSec = Math.min(dist(lab(t.accent & 0xFFFFFF), sec), dist(lab(t.title & 0xFFFFFF), sec));
            double score = dBg + dSec * (0.3 + share2);
            if (score < bestScore) { bestScore = score; best = t; }
        }
        return best;
    }

    static double dist(double[] a, double[] b) {
        double dl = a[0] - b[0], da = a[1] - b[1], db = a[2] - b[2];
        return Math.sqrt(dl * dl + da * da + db * db);
    }

    /** sRGB → CIE Lab (D65). */
    static double[] lab(int rgb) {
        double r = lin((rgb >> 16) & 255), g = lin((rgb >> 8) & 255), b = lin(rgb & 255);
        double x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047;
        double y = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        double z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883;
        x = f(x);
        y = f(y);
        z = f(z);
        return new double[]{116 * y - 16, 500 * (x - y), 200 * (y - z)};
    }

    private static double f(double t) {
        return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116;
    }
}
