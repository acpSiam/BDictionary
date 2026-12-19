package top.acpsiam.bdictionary.widget;

import android.content.SharedPreferences;

/** A separate review queue for each widget. Only the public practice deck is used. */
final class CardDeck {
    static final String SHOW = "show", FLIP = "flip", AGAIN = "again", KNOWN = "known";
    private static final long DAY = 86_400_000L;
    private static final int[] DAYS = {1, 3, 7, 14, 30};
    private final SharedPreferences storage;
    private final String prefix;
    private final String[][] words;
    private int index;
    private int turn;
    private boolean reverse, shown;
    private int serial;

    CardDeck(SharedPreferences storage, int widget, String[][] words) {
        this.storage = storage;
        this.words = words;
        prefix = widget + "/";
        index = storage.getInt(prefix + "index", 0);
        if (index < 0 || index >= words.length) index = 0;
        turn = storage.getInt(prefix + "turn", 0);
        serial = storage.getInt(prefix + "serial", 0);
        reverse = storage.getBoolean(prefix + "reverse", false);
        shown = storage.getBoolean(prefix + "shown", false);
    }

    String word() { return words[index][0]; }
    String prompt() { return words[index][reverse ? 1 : 0]; }
    String answer() { return words[index][reverse ? 0 : 1]; }
    boolean revealed() { return shown; }
    boolean reversed() { return reverse; }
    int serial() { return serial; }

    // An old launcher view or a rapid double tap must never grade the next word.
    void act(String action, int expected, long now) {
        if (expected != serial) return;
        SharedPreferences.Editor edit = storage.edit();
        if (FLIP.equals(action)) {
            reverse = !reverse;
            shown = false;
        } else if (SHOW.equals(action) && !shown) {
            shown = true;
        } else if (shown && (AGAIN.equals(action) || KNOWN.equals(action))) {
            String key = prefix + word();
            turn++;
            if (AGAIN.equals(action)) {
                // Come back after two other cards, or after a break.
                edit.putInt(key + "/turn", turn + 2).putLong(key, now + 600_000L)
                        .remove(key + "/level");
            } else {
                int level = storage.getInt(key + "/level", 0);
                edit.remove(key + "/turn");
                // Early practice should not turn one session into a month of progress.
                if (level == 0 || storage.getLong(key, 0L) <= now) {
                    edit.putLong(key, now + DAYS[Math.min(level, DAYS.length - 1)] * DAY)
                            .putInt(key + "/level", Math.min(level + 1, DAYS.length));
                }
            }
            index = pickNext(now);
            shown = false;
        } else return;
        serial++;
        edit.putInt(prefix + "index", index).putInt(prefix + "turn", turn)
                .putBoolean(prefix + "reverse", reverse).putBoolean(prefix + "shown", shown)
                .putInt(prefix + "serial", serial).apply();
    }

    private int pickNext(long now) {
        int unseen = -1, review = -1;
        long earliest = Long.MAX_VALUE;
        for (int step = 1; step < words.length; step++) {
            int i = (index + step) % words.length;
            String key = prefix + words[i][0];
            long due = storage.getLong(key, 0L);
            if (due == 0) {
                if (unseen == -1) unseen = i;
                continue;
            }
            if (storage.getInt(key + "/turn", Integer.MAX_VALUE) <= turn) return i;
            if (due < earliest) {
                earliest = due;
                review = i;
            }
        }
        if (earliest <= now || unseen == -1) return review;
        return unseen;
    }

    static void forget(SharedPreferences storage, int widget) {
        SharedPreferences.Editor edit = storage.edit();
        for (String key : storage.getAll().keySet()) {
            if (key.startsWith(widget + "/")) edit.remove(key);
        }
        edit.apply();
    }
}
