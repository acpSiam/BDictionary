package com.bmarpc.acpsiam.bdictionarydev.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;
import com.bmarpc.acpsiam.bdictionarydev.helpers.LanguageHelper;
import com.bmarpc.acpsiam.bdictionarydev.otherclasses.MyMethods;
import com.google.android.material.chip.Chip;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

public class SetupActivity extends AppCompatActivity {
    private static final int SETUP_VERSION = 6;
    private DictionaryStore store;
    private SharedPreferences prefs;
    private boolean installing;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = DictionaryStore.get(this);
        prefs = getSharedPreferences(getString(R.string.SHARED_PREFERENCES_APP_PROCESS), MODE_PRIVATE);
        int version = prefs.getInt(getString(R.string.SETUP_DB_VERSION), 0);
        if (version == SETUP_VERSION) {
            // A backup can restore preferences without the large database files.
            store.run(this, store::installed, ready -> {
                if (ready) openDictionary();
                else showSetup(true);
            });
        } else {
            showSetup(version > 0 || (state != null && state.getBoolean("installing")));
        }
    }

    private void showSetup(boolean automatic) {
        String language = LanguageHelper.getCurrentLocalePref(this);
        LanguageHelper.setLocale(this, language);
        setContentView(R.layout.activity_setup);
        MyMethods.applyInsets(this, false);
        Chip english = findViewById(R.id.setup_en_language_pref_chip_id);
        Chip bangla = findViewById(R.id.setup_bn_language_pref_chip_id);
        english.setChecked(language.equals("en"));
        bangla.setChecked(language.equals("bn"));
        english.setOnClickListener(v -> chooseLanguage("en"));
        bangla.setOnClickListener(v -> chooseLanguage("bn"));

        ExtendedFloatingActionButton start = findViewById(R.id.setup_activity_start_button_id);
        View progress = findViewById(R.id.install_progress);
        start.setOnClickListener(v -> {
            if (installing) return;
            installing = true;
            start.setEnabled(false);
            english.setEnabled(false);
            bangla.setEnabled(false);
            start.setText(R.string.preparing_search);
            progress.setVisibility(View.VISIBLE);
            store.run(this, store::install, done -> {
                prefs.edit().putInt(getString(R.string.SETUP_DB_VERSION), SETUP_VERSION).apply();
                openDictionary();
            }, () -> {
                installing = false;
                progress.setVisibility(View.GONE);
                start.setText(R.string.start);
                start.setEnabled(true);
                english.setEnabled(true);
                bangla.setEnabled(true);
                Toast.makeText(this, R.string.error_copying, Toast.LENGTH_LONG).show();
            });
        });
        if (automatic) start.performClick();
    }

    private void chooseLanguage(String code) {
        LanguageHelper.setLocale(this, code);
        MyMethods.restartActivity(this);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("installing", installing);
        super.onSaveInstanceState(out);
    }

    private void openDictionary() {
        if (isFinishing()) return;
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
