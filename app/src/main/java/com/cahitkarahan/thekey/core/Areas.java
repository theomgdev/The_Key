package com.cahitkarahan.thekey.core;

/** Life areas, after Jim Rohn's "wheel": financial, material, skills, plus the rest of a whole life. */
public final class Areas {
    private Areas() {}

    public static final String[] KEYS = {"health", "wealth", "things", "skills", "people", "growth", "work", "giving", "joy"};
    /** Muted, warm colors that read on both dark and light themes. */
    public static final int[] COLORS = {
            0xFF4FC3A1, 0xFFE0B04A, 0xFFE08A4A, 0xFF7AA2F7, 0xFFF0715F,
            0xFF9CCC65, 0xFF8E9AAF, 0xFFB69CFF, 0xFFF48FB1};
    public static final String[] EMOJI = {"🫀", "💰", "🏡", "🧠", "🤝", "🌱", "💼", "🌍", "🎈"};

    public static int index(String key) {
        if (key == null) return -1;
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return -1;
    }

    public static int color(String key) {
        int i = index(key);
        return i < 0 ? 0xFF8E9AAF : COLORS[i];
    }

    /** Words (EN + TR) that map typed tags to an area. */
    private static final String[][] WORDS = {
            {"health", "sağlık", "saglik", "spor", "sport", "fitness", "gym", "body", "beden", "diet", "diyet", "sleep", "uyku"},
            {"wealth", "money", "para", "finance", "finans", "finansal", "invest", "yatırım", "yatirim", "savings", "birikim"},
            {"things", "material", "home", "ev", "house", "car", "araba", "eşya", "esya", "maddi"},
            {"skills", "skill", "beceri", "learn", "öğren", "ogren", "study", "ders", "code", "kod", "language", "dil"},
            {"people", "family", "aile", "friends", "arkadaş", "arkadas", "love", "aşk", "ask", "social", "sosyal", "ilişki", "iliski"},
            {"growth", "personal", "kişisel", "kisisel", "mind", "zihin", "read", "okuma", "spirit", "ruh", "gelişim", "gelisim"},
            {"work", "iş", "is", "job", "career", "kariyer", "business", "office", "ofis", "proje", "project"},
            {"giving", "give", "charity", "bağış", "bagis", "help", "yardım", "yardim", "contribution", "katkı", "katki"},
            {"joy", "fun", "eğlence", "eglence", "hobby", "hobi", "travel", "seyahat", "gezi", "game", "oyun"}};

    private static final java.util.Locale TR = new java.util.Locale("tr", "TR");

    /** Case-insensitive in any device locale: tries both the plain and the Turkish lowercase (I/ı, İ/i). */
    public static String fromWord(String w) {
        if (w == null) return "";
        String s = w.toLowerCase(java.util.Locale.ROOT), t = w.toLowerCase(TR);
        for (int a = 0; a < WORDS.length; a++)
            for (String x : WORDS[a]) if (x.equals(s) || x.equals(t)) return KEYS[a];
        return "";
    }
}
