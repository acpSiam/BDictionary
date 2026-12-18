package com.bmarpc.acpsiam.bdictionarydev.helpers;

/** The four immutable dictionaries, in the original lookup precedence order. */
public enum Source {
    IDIOMS("idioms.db", "idioms_table", "idiom", "idiom_meaning", "idiom_example", "idiom_def"),
    PREPOSITIONS("prepositions.db", "prepositions_table", "prep", "prep_bn", "prep_example", "''"),
    PROVERBS("proverbs.db", "proverbs_table", "proverb", "proverb_meaning", "''", "''"),
    WORDS("dictionary.db", "b_dictionary", "en", "bn", "sents", "definition_en");

    final String file, table, word, meaning, projection;

    Source(String file, String table, String word, String meaning, String example, String definition) {
        this.file = file;
        this.table = table;
        this.word = word;
        this.meaning = meaning;
        projection = word + ", " + meaning + ", " + example + ", " + definition;
    }

    String columns() {
        if (this == WORDS) return projection + ", pron, en_syns, bn_syns, word_type, definition_bn, en_ants";
        return projection + ", '', '', '', " + (this == IDIOMS ? "'Idiom'" : "''") + ", '', ''";
    }

    // Executed once by SQLiteOpenHelper. Store only later word boundaries separately
    // so "apple" can still suggest "A bad apple" without scanning the dictionary.
    String[] indexes() {
        return new String[]{
            "CREATE INDEX IF NOT EXISTS by_word ON " + table + "(" + word + " COLLATE NOCASE)",
            "CREATE TABLE IF NOT EXISTS phrase_parts (part TEXT COLLATE NOCASE, term TEXT, " +
                "PRIMARY KEY(part, term)) WITHOUT ROWID",
            "WITH RECURSIVE parts(term, rest) AS (" +
                "SELECT " + word + ", " + word + " FROM " + table + " WHERE instr(" + word + ", ' ') > 0 " +
                "UNION ALL SELECT term, substr(rest, instr(rest, ' ') + 1) FROM parts WHERE instr(rest, ' ') > 0) " +
                "INSERT OR IGNORE INTO phrase_parts SELECT rest, term FROM parts WHERE rest <> term AND rest <> ''"
        };
    }

    String suggestions(boolean insidePhrase) {
        String key = insidePhrase ? "part" : word;
        String from = insidePhrase ? "term FROM phrase_parts" : word + " FROM " + table;
        // Explicit range predicates also use the index on older Android SQLite.
        // Quotes, percent signs and underscores are literal input.
        return "SELECT " + from + " WHERE " + key + " COLLATE NOCASE >= ? AND " +
                key + " COLLATE NOCASE < ? ORDER BY " + key + " COLLATE NOCASE LIMIT 20";
    }

    String exact() {
        return "SELECT " + columns() + " FROM " + table + " WHERE " + word + " = ? COLLATE NOCASE LIMIT 1";
    }
}
