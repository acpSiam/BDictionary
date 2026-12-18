package com.bmarpc.acpsiam.bdictionarydev.helpers;

import static com.bmarpc.acpsiam.bdictionarydev.helpers.DBHelper.FAVOURITES;
import static com.bmarpc.acpsiam.bdictionarydev.helpers.DBHelper.HISTORY;
import static com.bmarpc.acpsiam.bdictionarydev.helpers.Source.WORDS;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.bmarpc.acpsiam.bdictionarydev.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/** Process-scoped connections. Reads and writes share one queue to preserve user action order. */
public final class DictionaryStore {
    private static DictionaryStore instance;
    private final android.app.Application app;
    private final BanglaIndex bangla;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final EnumMap<Source, DBHelper> databases = new EnumMap<>(Source.class);

    public static synchronized DictionaryStore get(Context context) {
        if (instance == null) instance = new DictionaryStore(context.getApplicationContext());
        return instance;
    }

    // Release connections between isolated application instances in local tests.
    @androidx.annotation.VisibleForTesting
    static synchronized void resetForTests() {
        if (instance == null) return;
        instance.io.shutdownNow();
        instance.bangla.close();
        for (DBHelper helper : instance.databases.values()) helper.close();
        instance = null;
    }

    private DictionaryStore(Context context) {
        app = (android.app.Application) context.getApplicationContext();
        bangla = new BanglaIndex(context);
        for (Source source : Source.values()) databases.put(source, new DBHelper(app, source));
    }

    public <T> Future<?> run(LifecycleOwner owner, Callable<T> task, Consumer<T> success) {
        return run(owner, task, success, () ->
                Toast.makeText(app, R.string.database_error, Toast.LENGTH_SHORT).show());
    }

    public <T> Future<?> run(LifecycleOwner owner, Callable<T> task, Consumer<T> success, Runnable failure) {
        Lifecycle lifecycle = owner.getLifecycle();
        return io.submit(() -> {
            try {
                T result = task.call();
                main.post(() -> {
                    if (lifecycle.getCurrentState() != Lifecycle.State.DESTROYED) success.accept(result);
                });
            } catch (Exception e) {
                Log.e("DictionaryStore", "Database operation failed", e);
                main.post(() -> {
                    if (lifecycle.getCurrentState() != Lifecycle.State.DESTROYED) failure.run();
                });
            }
        });
    }

    private SQLiteDatabase db(Source source) {
        return databases.get(source).getWritableDatabase();
    }

    public boolean installed() {
        for (Source source : Source.values()) {
            if (!app.getDatabasePath(source.file).isFile()) return false;
        }
        return app.getDatabasePath(BanglaIndex.FILE).isFile();
    }

    private void copyIfMissing(String name) throws IOException {
        File dest = app.getDatabasePath(name);
        if (!dest.isFile()) {
            File dir = dest.getParentFile();
            if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create database directory");
            File tmp = new File(dir, name + ".installing");
            try {
                try (InputStream input = app.getAssets().open(name);
                     FileOutputStream output = new FileOutputStream(tmp)) {
                    byte[] buffer = new byte[65536];
                    int n;
                    while ((n = input.read(buffer)) != -1) output.write(buffer, 0, n);
                    output.getFD().sync();
                }
                if (!tmp.renameTo(dest)) throw new IOException("Database install failed");
            } finally {
                if (tmp.exists()) tmp.delete();
            }
        }
    }

    public boolean install() throws IOException {
        for (Source source : Source.values()) {
            copyIfMissing(source.file);
            db(source);
        }
        copyIfMissing(BanglaIndex.FILE);
        return true;
    }

    public List<String> suggest(String prefix) {
        if (BanglaIndex.matches(prefix)) return bangla.suggest(prefix);
        List<String> results = new ArrayList<>();
        if (prefix.isEmpty()) return results;
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        String[] bounds = {prefix, prefix + "\uDBFF\uDFFF"};
        for (boolean inside : new boolean[]{false, true}) {
            Set<String> matches = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (Source source : Source.values()) {
                try (Cursor c = db(source).rawQuery(source.suggestions(inside), bounds)) {
                    while (c.moveToNext()) matches.add(c.getString(0));
                }
            }
            for (String word : matches) {
                if (seen.add(word)) results.add(word);
                if (results.size() == 20) return results;
            }
        }
        return results;
    }

    public Entry lookup(String word) {
        if (BanglaIndex.matches(word)) {
            Entry result = bangla.lookup(word);
            if (result != null) result.favourite = isFavourite(result.word);
            return result;
        }
        for (Source source : Source.values()) {
            try (Cursor c = db(source).rawQuery(source.exact(), new String[]{word})) {
                if (c.moveToFirst()) {
                    Entry entry = new Entry(c);
                    entry.favourite = isFavourite(entry.word);
                    return entry;
                }
            }
        }
        return null;
    }

    public List<String> sections(Source source) {
        List<String> result = new ArrayList<>();
        try (Cursor c = db(source).rawQuery("SELECT DISTINCT upper(substr(" + source.word +
                ",1,1)) FROM " + source.table + " ORDER BY 1", null)) {
            while (c.moveToNext()) result.add(c.getString(0));
        }
        return result;
    }

    public List<Entry> section(Source source, String letter) {
        List<Entry> items = new ArrayList<>();
        String sql = "SELECT " + source.columns() + " FROM " + source.table + " WHERE " +
                source.word + " COLLATE NOCASE >= ? AND " + source.word +
                " COLLATE NOCASE < ? ORDER BY " + source.word + " COLLATE NOCASE";
        String[] bounds = {letter, letter + "\uDBFF\uDFFF"};
        Set<String> saved = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        try (Cursor c = db(WORDS).rawQuery("SELECT en FROM " + FAVOURITES +
                " WHERE en COLLATE NOCASE >= ? AND en COLLATE NOCASE < ?", bounds)) {
            while (c.moveToNext()) saved.add(c.getString(0));
        }
        try (Cursor c = db(source).rawQuery(sql, bounds)) {
            while (c.moveToNext()) {
                Entry item = new Entry(c);
                item.favourite = saved.contains(item.word);
                items.add(item);
            }
        }
        return items;
    }

    private boolean isFavourite(String word) {
        try (Cursor c = db(WORDS).rawQuery("SELECT 1 FROM " + FAVOURITES +
                " WHERE en = ? COLLATE NOCASE LIMIT 1", new String[]{word})) {
            return c.moveToFirst();
        }
    }

    private long insert(String table, String word, String meaning) {
        ContentValues values = new ContentValues();
        values.put("en", word);
        values.put("bn", meaning);
        return db(WORDS).insertOrThrow(table, null, values);
    }

    public long record(Entry entry) {
        return insert(HISTORY, entry.word, entry.meaning);
    }

    public boolean toggle(Entry entry) {
        if (isFavourite(entry.word)) {
            deleteFavourite(entry.word);
            return false;
        }
        insert(FAVOURITES, entry.word, entry.meaning);
        return true;
    }

    public int deleteFavourite(String word) {
        return db(WORDS).delete(FAVOURITES, "en = ? COLLATE NOCASE", new String[]{word});
    }

    public int clearHistory() {
        return db(WORDS).delete(HISTORY, null, null);
    }

    public static final class SavedWord {
        public final long id;
        public final String word, meaning;

        SavedWord(Cursor row) {
            id = row.getLong(0);
            word = row.getString(1);
            meaning = row.getString(2);
        }
    }

    public List<SavedWord> saved(boolean favourites, long before) {
        List<SavedWord> page = new ArrayList<>();
        String table = favourites ? FAVOURITES : HISTORY;
        try (Cursor c = db(WORDS).rawQuery("SELECT _id,en,bn FROM " + table +
                " WHERE _id < ? ORDER BY _id DESC LIMIT 50", new String[]{Long.toString(before)})) {
            while (c.moveToNext()) page.add(new SavedWord(c));
        }
        return page;
    }

    public static final class Question implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final String word, answer;
        public final List<String> options;

        Question(String word, String answer, List<String> options) {
            this.word = word;
            this.answer = answer;
            this.options = options;
        }
    }

    public List<Question> quiz(List<Source> sources, int count) {
        List<Question> questions = new ArrayList<>();
        for (int i = 0; i < sources.size(); i++) {
            Source source = sources.get(i);
            int size = count / sources.size() + (i < count % sources.size() ? 1 : 0);
            SQLiteDatabase database = db(source);
            long max = android.database.DatabaseUtils.longForQuery(database,
                    "SELECT max(rowid) FROM " + source.table, null);
            // All bundled sources have dense rowids. Sample by primary key instead
            // of sorting 163k rows twice for each ten-question quiz.
            java.util.Random random = new java.util.Random();
            List<String> words = new ArrayList<>();
            List<String> meanings = new ArrayList<>();
            for (int attempt = 0; attempt < size * 32 && words.size() < size + 6; attempt++) {
                String id = Integer.toString(1 + random.nextInt((int) max));
                try (Cursor c = database.rawQuery("SELECT " + source.word + "," + source.meaning +
                        " FROM " + source.table + " WHERE rowid = ?", new String[]{id})) {
                    if (c.moveToFirst() && !c.isNull(1) && !c.getString(1).isEmpty()
                            && !meanings.contains(c.getString(1))) {
                        words.add(c.getString(0));
                        meanings.add(c.getString(1));
                    }
                }
            }
            if (words.size() < Math.max(size, 4)) throw new IllegalStateException("Too few distinct answers");
            for (int j = 0; j < size; j++) {
                List<String> options = new ArrayList<>(meanings);
                String answer = options.remove(j);
                java.util.Collections.shuffle(options, random);
                options = new ArrayList<>(options.subList(0, 3));
                options.add(answer);
                java.util.Collections.shuffle(options, random);
                questions.add(new Question(words.get(j), answer, options));
            }
        }
        java.util.Collections.shuffle(questions);
        return questions;
    }
}
