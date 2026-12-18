package com.bmarpc.acpsiam.bdictionarydev.helpers;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

final class DBHelper extends SQLiteOpenHelper {
    static final String FAVOURITES = "b_dictionary_favs";
    static final String HISTORY = "b_dictionary_history";
    private final Source source;

    DBHelper(Context context, Source source) {
        super(context, source.file, null, 2);
        this.source = source;
    }

    @Override public void onCreate(SQLiteDatabase db) {
        // Assets have user_version 0. Never replace a user's existing tables.
        if (source == Source.WORDS) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + FAVOURITES +
                    " (_id INTEGER PRIMARY KEY AUTOINCREMENT, en TEXT NOT NULL UNIQUE, bn TEXT NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS " + HISTORY +
                    " (_id INTEGER PRIMARY KEY AUTOINCREMENT, en TEXT NOT NULL, bn TEXT NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS by_favourite ON " + FAVOURITES + "(en COLLATE NOCASE)");
        }
        for (String statement : source.indexes()) db.execSQL(statement);
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) onCreate(db);
    }
}
