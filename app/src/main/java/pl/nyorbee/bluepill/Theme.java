package pl.nyorbee.bluepill;

import android.graphics.Bitmap;
import android.graphics.Color;

/**
 * Motywy wzorowane na prawdziwych programach z czasów DOS-a (kolory z palety
 * trybu tekstowego CGA/EGA/VGA, monitory mono mają swoje fosforowe barwy),
 * dobieranie motywu do okładki (tabela kolor → motyw) oraz kolory napisów
 * dla dowolnego własnego tła.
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
            // MS-DOS Shell 5/6 – schematy z DOSSHELL.INI (białe tło, kolorowe paski tytułu i przyciski)
            new Theme("hotpink",  0xFFFFFF, 0xAA00AA, 0x555555, 0xFF55FF, 0xAAAAAA, 0x000000, 0xAA00AA, 0xFFFFFF, 0x555555), // DOSSHELL Hot Pink
            new Theme("emerald",  0xFFFFFF, 0x00AA00, 0x555555, 0x00AA00, 0xAAAAAA, 0x000000, 0x00AA00, 0xFFFFFF, 0x555555), // DOSSHELL Emerald City
            new Theme("turq",     0x55FFFF, 0x000000, 0x0000AA, 0x5555FF, 0x00AAAA, 0x000000, 0xFFFFFF, 0x000000, 0x00AAAA), // DOSSHELL Turquoise
            new Theme("win31",    0xFFFFFF, 0x000080, 0x000000, 0x000080, 0xC0C0C0, 0x808080, 0xC0C0C0, 0x000000, 0x808080), // Windows 3.1
            // gry w 4 kolorach CGA
            new Theme("cga1",     0x000000, 0xFFFFFF, 0x55FFFF, 0xFF55FF, 0x55FFFF, 0x55FFFF, 0xFF55FF, 0x000000, 0x000000), // CGA paleta 1
            new Theme("cga0",     0x000000, 0xFFFF55, 0x55FF55, 0xFF5555, 0x55FF55, 0x55FF55, 0xFF5555, 0x000000, 0x000000), // CGA paleta 0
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

    // Grupy kolorów okładki
    static final int BLACK = 0, WHITE = 1, GRAY = 2, BROWN = 3, RED = 4, ORANGE = 5, YELLOW = 6, GREEN = 7,
            PALE_CYAN = 8, TEAL = 9, BLUE = 10, VIOLET = 11, PINK = 12, GROUPS = 13;

    /** Do której grupy należy piksel (odcień, nasycenie, jasność). */
    static int group(int rgb) {
        float[] hsv = new float[3];
        Color.colorToHSV(rgb | 0xFF000000, hsv);
        float h = hsv[0], sat = hsv[1], v = hsv[2];
        if (v < 0.18f) return BLACK;
        if (sat < 0.15f) return v > 0.85f ? WHITE : (v < 0.30f ? BLACK : GRAY);
        if (sat < 0.30f && v < 0.45f) return BLACK;   // ciemne, wyblakłe barwy (np. sina szarość nocnego zdjęcia) oko widzi jako czerń
        if (h >= 15 && h < 45 && v < 0.55f) return BROWN;
        // jasny, mało nasycony czerwony to dla oka róż (pastele), nie czerwień
        if (h < 15 || h >= 335) return (sat < 0.45f && v > 0.70f) ? PINK : RED;
        if (h < 40) return ORANGE;
        if (h < 70) return YELLOW;
        if (h < 150) return GREEN;
        if (h < 200) return (v >= 0.75f && sat < 0.75f) ? PALE_CYAN : TEAL;
        if (h < 255) return BLUE;
        if (h < 290) return VIOLET;
        return PINK;
    }

    static Theme byId(String id) {
        for (Theme t : ALL) if (t.id.equals(id)) return t;
        return ALL[0];
    }

    /**
     * Motyw do okładki według prostej tabeli:
     * 1) okładka zmniejszona do 32x32, każdy piksel przypisany do grupy kolorów
     *    (czarny, biały, szary, brązowy, czerwony, pomarańczowy, żółty, zielony,
     *    seledynowy, turkusowy, niebieski, fioletowy, różowy),
     * 2) grupa z największym udziałem decyduje o motywie, a przy niebieskim, czarnym,
     *    białym i szarym motyw rozdziela drugi kolor (jeśli zajmuje min. 6% okładki),
     * 3) pomarańcz/żółć z dużą domieszką czerwieni daje motyw czerwony.
     */
    public static Theme forCover(Bitmap src) {
        Bitmap s;
        try {
            Bitmap b = src.getConfig() == Bitmap.Config.HARDWARE ? src.copy(Bitmap.Config.ARGB_8888, false) : src;
            // tylko środkowy kwadrat, czyli to, co widać na wyspie (okładki odcinków bywają panoramiczne)
            int w = b.getWidth(), h = b.getHeight(), m = Math.min(w, h);
            Bitmap sq = Bitmap.createBitmap(b, (w - m) / 2, (h - m) / 2, m, m);
            s = Bitmap.createScaledBitmap(sq, 32, 32, true);
        } catch (Exception e) {
            return ALL[0];
        }
        float[] cnt = new float[GROUPS];
        float lightBlue = 0;   // jasne, pastelowe niebieskie (niebo, mgiełka)
        float[] hsv = new float[3];
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int px = s.getPixel(x, y);
                int g = group(px);
                // kolory liczą się trochę mocniej niż czerń, biel i szarość tła okładki
                cnt[g] += g <= GRAY ? 1f : 1.3f;
                if (g == BLUE) {
                    Color.colorToHSV(px | 0xFF000000, hsv);
                    if (hsv[2] > 0.70f && hsv[1] < 0.50f) lightBlue += 1.3f;
                }
            }
        }
        int first = 0;
        for (int i = 1; i < GROUPS; i++) if (cnt[i] > cnt[first]) first = i;
        int second = -1;
        float total = 0;
        for (float c : cnt) total += c;
        for (int i = 0; i < GROUPS; i++) {
            if (i == first || cnt[i] < total * 0.06f) continue;
            if (second < 0 || cnt[i] > cnt[second]) second = i;
        }
        // czerwień i pomarańcz (ogień, zachód słońca) leżą obok siebie: gdy czerwieni jest
        // sporo, okładka „wygląda na czerwoną”, nawet jeśli pomarańczu jest trochę więcej
        boolean warm = first == ORANGE || first == YELLOW || first == BROWN;
        if (warm && cnt[RED] >= cnt[first] * 0.5f && cnt[RED] >= total * 0.15f) return byId("tverr");
        // biała/kremowa okładka z czerwienią bez niebieskiego: z domieszką różu (róże, Aladdin Sane)
        // róż, czysta czerwień na bieli (Serial) – czerwony
        if (first == WHITE && second == RED && cnt[BLUE] < total * 0.10f)
            return byId(cnt[PINK] >= total * 0.03f ? "hotpink" : "tverr");
        float colored = 0;
        for (int i = BROWN; i < GROUPS; i++) colored += cnt[i];
        // czarno-białe zdjęcie (biel, czerń i szarości, prawie bez kolorów): szary AMI BIOS
        if (first == WHITE && second == BLACK && cnt[BLACK] >= total * 0.15f
                && cnt[GRAY] >= total * 0.05f && colored < total * 0.10f) return byId("ami");
        // jasny błękit z szarościami (zdjęcie w mgiełce): pastelowy Turquoise
        if (first == BLUE && second == GRAY && lightBlue >= cnt[BLUE] * 0.5f) return byId("turq");
        // czerń z wyraźnym fioletem (Purple Rain): CGA paleta 1
        if (first == BLACK && cnt[VIOLET] >= total * 0.05f) return byId("cga1");
        return byId(pick(first, second, second >= 0 ? cnt[second] / total : 0f));
    }

    /** Tabela: dominujący kolor (i ewentualnie drugi) → motyw. */
    static String pick(int first, int second, float share2) {
        switch (first) {
            case RED: return "tverr";
            case ORANGE:
            case YELLOW:
            case BROWN: return "amber";
            case GREEN: return "mono";
            case PALE_CYAN: return "turq";
            case TEAL: return "tvhelp";
            case VIOLET: return "cga1";
            case PINK: return "hotpink";
            case BLUE:
                if (second == RED || second == PINK) return "award";
                if (second == YELLOW || second == ORANGE) return "tp7";
                if (second == PALE_CYAN) return "turq";    // pastelowy błękit z miętą
                if (second == TEAL) return "nc";
                if (second == GRAY) return "edit";
                return "bsod";
            case BLACK:
                if (second == GREEN) return "mono";
                if (second == RED && share2 >= 0.10f) return "tverr";   // czarna okładka z czerwienią
                if (second == YELLOW) return share2 >= 0.30f ? "amber" : "cga0";
                if ((second == ORANGE || second == BROWN) && share2 >= 0.20f) return "amber";   // mały płomień na czerni to dalej czerń
                if (second == PINK || second == VIOLET || second == TEAL || second == PALE_CYAN) return "cga1";
                return "prompt";
            case WHITE:
                if (second == GREEN) return "emerald";
                if (second == ORANGE || second == BROWN || second == YELLOW) return "amber";   // np. twarz na beżowym tle
                if (second == PINK || second == VIOLET) return "hotpink";
                return "win31";
            case GRAY:
                if (second == GREEN) return "tv";
                return "ami";
        }
        return "nc";
    }

}
