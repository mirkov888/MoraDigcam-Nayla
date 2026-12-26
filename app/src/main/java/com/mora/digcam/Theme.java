package com.mora.digcam;

/** Tema tampilan: bodi, warna aksen, pita roll, dan menu LCD. */
final class Theme {
    final String name;
    /** 4 warna bodi, warna merek, warna tulisan kecil. */
    final int[] body;
    final int accent, menu, tab, tabOff, strip, cell;
    /** 0 = tema lama; 1..10 = material prosedural. */
    int material;
    boolean darkKeys;

    Theme(String name, int[] body, int accent, int menu, int tab, int tabOff, int strip, int cell) {
        this.name = name;
        this.body = body;
        this.accent = accent;
        this.menu = menu;
        this.tab = tab;
        this.tabOff = tabOff;
        this.strip = strip;
        this.cell = cell;
    }

    private static int[] c(int... x) { return x; }

    static final Theme[] ALL = {
        new Theme("Silver Klasik", c(0xFFDDE0E4, 0xFFB4B8BF, 0xFFCBCED3, 0xFFA2A6AE, 0xFF2B2D31, 0xFF53565D),
                0xFFFF8A1F, 0xF2101C3A, 0xFF2F62CC, 0xFF1B2F5E, 0xFF17110D, 0xFF2A211B),
        new Theme("Midnight Gold", c(0xFF3A3C42, 0xFF1F2024, 0xFF2C2E33, 0xFF17181B, 0xFFF0D79A, 0xFFB9A67A),
                0xFFD89A12, 0xF2121214, 0xFF8A6410, 0xFF2A2A2E, 0xFF0C0C0E, 0xFF1D1D21),
        new Theme("Sakura Y2K", c(0xFFFBDCE6, 0xFFEDAFC4, 0xFFF6C8D7, 0xFFDD96AF, 0xFF6A2444, 0xFF8A4A66),
                0xFFF0488C, 0xF2391A33, 0xFFC0397A, 0xFF5E2A4E, 0xFF3A1628, 0xFF55243C),
        new Theme("Kopi Retro", c(0xFFF3EBDD, 0xFFDCCFB8, 0xFFE9DFCC, 0xFFCABB9F, 0xFF4A2F1E, 0xFF6E5A45),
                0xFFC4562B, 0xF2302019, 0xFF9A4A26, 0xFF4E352A, 0xFF2B1B12, 0xFF402A1D),
        new Theme("Cyber Blue", c(0xFF5C8FD6, 0xFF2F5C9E, 0xFF4A7CC0, 0xFF24487E, 0xFFF4F7FC, 0xFFD3DEF2),
                0xFF00A6D6, 0xF2041A2E, 0xFF007FAE, 0xFF0D3350, 0xFF061422, 0xFF10263B),
        new Theme("Ruby", c(0xFFD8504A, 0xFF9C241F, 0xFFC23C36, 0xFF7E1A16, 0xFFFFF4F2, 0xFFF6CFCB),
                0xFFE0302A, 0xF22A0C0C, 0xFFA8221E, 0xFF4A1716, 0xFF1C0808, 0xFF321211),
        new Theme("Sage", c(0xFFCBD5C0, 0xFF98A88C, 0xFFB7C3AB, 0xFF83947A, 0xFF25321F, 0xFF44543C),
                0xFF5E8C3A, 0xF2182214, 0xFF496E2E, 0xFF2A3A22, 0xFF141B10, 0xFF232E1C),
        new Theme("Galaxy", c(0xFF5B4A8C, 0xFF262046, 0xFF443872, 0xFF1A1534, 0xFFF1ECFF, 0xFFC3B7EA),
                0xFF9B5CFF, 0xF2150F2E, 0xFF6A3CC4, 0xFF2D2352, 0xFF0F0B20, 0xFF1F1840),
        m(1, 0xFF33353B, 0xFF17181B, 0xFFF2F2F2, 0xFFE0453A, 0xFFFF6A1E, true),
        m(2, 0xFF0F7A4E, 0xFF06402B, 0xFFF4FFF8, 0xFFCFF5E2, 0xFF35E08A, true),
        m(3, 0xFFDCD6C8, 0xFFB7B0A0, 0xFF1C1C1A, 0xFF34342E, 0xFF6AA800, false),
        m(4, 0xFFE8188C, 0xFF17C6CE, 0xFFFFFFFF, 0xFFFFE8F4, 0xFFFF7A1E, false),
        m(5, 0xFFC01F7E, 0xFF7E0F55, 0xFFFFFFFF, 0xFFFFE0F2, 0xFFFF4FB8, false),
        m(6, 0xFFF8BCD0, 0xFFF29CBA, 0xFF7A1D45, 0xFF8A3A5C, 0xFFF0608F, false),
        m(7, 0xFFA98BE0, 0xFF7C5CC0, 0xFFFFFFFF, 0xFFF0E8FF, 0xFF8C5AE0, false),
        m(8, 0xFFA9E4D2, 0xFF5FBFB0, 0xFF0F4A42, 0xFF1C5A52, 0xFF12998A, false),
        m(9, 0xFFF6C3DC, 0xFFB2E8EC, 0xFF4A2A55, 0xFF5A3A66, 0xFFF0588C, false),
        m(10, 0xFF9BA1AA, 0xFF4A4E56, 0xFF0E1012, 0xFF15181C, 0xFFE8252A, true),
    };

    private static Theme m(int material, int top, int low, int brand, int small, int accent, boolean darkKeys) {
        Theme t = new Theme(Material.NAMES[material - 1], new int[]{top, low, mix(top, low, .4f), mix(low, 0xFF000000, .15f), brand, small},
                accent, 0xF2141418, mix(accent, 0xFF000000, .4f), 0xFF222228, 0xFF151515, 0xFF222222);
        t.material = material;
        t.darkKeys = darkKeys;
        return t;
    }

    static Theme now = ALL[0];

    static void use(int i) { apply(ALL[i]); }

    static void apply(Theme t) {
        now = t;
        Draw.ORANGE = now.accent;
    }

    /** Campur warna: t 0 = a, 1 = b. */
    static int mix(int a, int b, float t) {
        int out = 0xFF000000;
        for (int s = 0; s < 24; s += 8)
            out |= Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return out;
    }
}
