package com.bmarpc.acpsiam.bdictionarydev.helpers;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** A versioned, precomputed asset. All queries run on DictionaryStore's worker. */
final class BanglaIndex {
    static final String FILE = "bangla-v1.db";
    static final String SUGGEST = "SELECT term FROM reverse WHERE term >= ? AND term < ? ORDER BY term LIMIT 20";
    static final String LOOKUP = "SELECT term,meaning,links FROM reverse WHERE term = ?";
    private static final Pattern JOINERS = Pattern.compile("[\u200b-\u200d\ufeff]");
    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");
    private static final Pattern END_PUNCTUATION = Pattern.compile("[?!।.]+$");
    private final Context context;
    private SQLiteDatabase database;

    BanglaIndex(Context context) {
        this.context = context;
    }

    static boolean matches(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) >= 0x0980 && text.charAt(i) <= 0x09ff) return true;
        }
        return false;
    }

    // Keep in sync with tools/build_bangla.py. In particular, ড় and ড + ় are equivalent.
    private static String normalized(String text) {
        String clean = JOINERS.matcher(text).replaceAll("");
        return Normalizer.normalize(SPACES.matcher(clean).replaceAll(" ").trim(), Normalizer.Form.NFC);
    }

    private SQLiteDatabase db() {
        if (database == null) database = SQLiteDatabase.openDatabase(
                context.getDatabasePath(FILE).getPath(), null, SQLiteDatabase.OPEN_READONLY);
        return database;
    }

    List<String> suggest(String prefix) {
        String key = normalized(prefix);
        List<String> results = new ArrayList<>();
        if (key.isEmpty()) return results;
        try (Cursor c = db().rawQuery(SUGGEST, new String[]{key, key + "\uDBFF\uDFFF"})) {
            while (c.moveToNext()) results.add(c.getString(0));
        }
        return results;
    }

    Entry lookup(String word) {
        String key = normalized(word);
        Entry entry = exact(key);
        if (entry != null) return entry;
        String plain = END_PUNCTUATION.matcher(key).replaceAll("").trim();
        return plain.equals(key) ? null : exact(plain);
    }

    private Entry exact(String key) {
        try (Cursor c = db().rawQuery(LOOKUP, new String[]{key})) {
            if (!c.moveToFirst()) return null;
            String links = c.getString(2);
            return new Entry(c.getString(0), c.getString(1), links.isEmpty() ? new String[0] : links.split("\n"));
        }
    }

    void close() {
        if (database != null) database.close();
    }
}
