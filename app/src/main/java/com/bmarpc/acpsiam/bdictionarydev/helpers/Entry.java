package com.bmarpc.acpsiam.bdictionarydev.helpers;

import android.database.Cursor;

public final class Entry {
    public final String word, meaning, example, definition, pronunciation, synonyms,
            banglaSynonyms, type, banglaDefinition, antonyms;
    public boolean favourite;

    public final boolean fromBangla;
    public final String[] englishLinks;

    Entry(String term, String gloss, String[] links) {
        word = term;
        meaning = gloss;
        fromBangla = true;
        englishLinks = links;
        example = definition = pronunciation = synonyms = banglaSynonyms = type = banglaDefinition = antonyms = "";
    }

    Entry(Cursor row) {
        fromBangla = false;
        englishLinks = new String[0];
        word = text(row, 0);
        meaning = text(row, 1);
        example = text(row, 2);
        definition = text(row, 3);
        pronunciation = text(row, 4);
        synonyms = text(row, 5);
        banglaSynonyms = text(row, 6);
        type = text(row, 7);
        banglaDefinition = text(row, 8);
        antonyms = text(row, 9);
    }

    private static String text(Cursor row, int column) {
        return row.isNull(column) ? "" : row.getString(column);
    }

    public boolean hasMain() {
        return !(example.isEmpty() && synonyms.isEmpty() && banglaSynonyms.isEmpty() && antonyms.isEmpty());
    }

    public boolean hasAdditional() {
        return !(definition.isEmpty() && type.isEmpty() && banglaDefinition.isEmpty());
    }
}
