package com.bmarpc.acpsiam.bdictionarydev.helpers;

import android.content.Context;
import android.content.SharedPreferences;
import com.bmarpc.acpsiam.bdictionarydev.R;

public final class ReadingSettings {
    private final SharedPreferences prefs;

    public ReadingSettings(Context context) {
        prefs = context.getSharedPreferences(context.getString(R.string.SHARED_PREFERENCES_APP_PROCESS),
                Context.MODE_PRIVATE);
    }

    public int letters() { return Integer.parseInt(prefs.getString("suggest_after", "1")); }
    public int textSize() { return Integer.parseInt(prefs.getString("definition_sp", "16")); }
    public int quizSeconds() { return Integer.parseInt(prefs.getString("quiz_seconds", "10")); }
    public float speed() { return Float.parseFloat(prefs.getString("speech_rate", "1.0")); }
    public boolean saveHistory() { return prefs.getBoolean("save_history", true); }
    public boolean showDaily() { return prefs.getBoolean("daily", true); }
}
