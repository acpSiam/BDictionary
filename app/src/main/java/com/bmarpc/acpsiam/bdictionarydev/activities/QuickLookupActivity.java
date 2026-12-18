package com.bmarpc.acpsiam.bdictionarydev.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.databinding.ActivityQuickLookupBinding;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;
import com.bmarpc.acpsiam.bdictionarydev.helpers.Entry;
import com.bmarpc.acpsiam.bdictionarydev.helpers.LanguageHelper;
import com.bmarpc.acpsiam.bdictionarydev.helpers.ReadingSettings;
import com.google.android.material.chip.Chip;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only Android text selection action. No clipboard listener or overlay permission. */
public final class QuickLookupActivity extends AppCompatActivity {
    private static final Pattern WORD = Pattern.compile(
            "[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}\\u200c\\u200d]*(?:['-][\\p{L}\\p{M}\\p{N}]+)*");
    private ActivityQuickLookupBinding ui;
    private DictionaryStore store;
    private String selection, current;
    private int request;
    private boolean ready;

    @Override protected void onCreate(Bundle state) {
        var prefs = getSharedPreferences(getString(R.string.SHARED_PREFERENCES_APP_PROCESS), MODE_PRIVATE);
        setTheme(MainActivity.selectedTheme(this, prefs));
        getTheme().applyStyle(R.style.QuickOverlay, true);
        super.onCreate(state);
        LanguageHelper.setLocale(this, LanguageHelper.getCurrentLocalePref(this));
        // Even when the caller's selection is editable, never replace its text.
        setResult(RESULT_CANCELED);
        selection = readSelection(getIntent());
        if (selection.isEmpty()) {
            Toast.makeText(this, R.string.quick_shorter, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        ui = ActivityQuickLookupBinding.inflate(getLayoutInflater());
        setContentView(ui.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(ui.getRoot(), (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            // Measure the chip rows at their actual width on the first pass.
            int maxWidth = Math.round(480 * getResources().getDisplayMetrics().density);
            int width = getResources().getDisplayMetrics().widthPixels - safe.left - safe.right;
            int gutter = Math.max(0, (width - maxWidth) / 2);
            view.setPadding(safe.left + gutter, safe.top, safe.right + gutter, safe.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(ui.getRoot());
        ui.getRoot().setOnClickListener(v -> finish());
        ui.quickClose.setOnClickListener(v -> finish());
        ui.quickMeaning.setTextSize(new ReadingSettings(this).textSize() + 2);
        store = DictionaryStore.get(this);
        addWords();
        lookup(state == null ? selection : state.getString("term", selection));
    }

    private static String readSelection(Intent intent) {
        if (!"text/plain".equals(intent.getType())) return "";
        String key;
        if (Intent.ACTION_PROCESS_TEXT.equals(intent.getAction())) key = Intent.EXTRA_PROCESS_TEXT;
        else if (Intent.ACTION_SEND.equals(intent.getAction())) key = Intent.EXTRA_TEXT;
        else return "";
        try {
            CharSequence value = intent.getCharSequenceExtra(key);
            if (value == null || value.length() > 500) return "";
            // Discard spans, external links and surrounding punctuation.
            return value.toString().replace('’', '\'').replaceAll("[\\s\\p{Z}]+", " ")
                    .replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{M}\\p{N}]+$", "");
        } catch (RuntimeException invalidExtra) {
            return "";
        }
    }

    private void addWords() {
        Set<String> words = new LinkedHashSet<>();
        Matcher parts = WORD.matcher(selection);
        while (parts.find() && words.size() < 16) words.add(parts.group());
        if (words.isEmpty() || (words.size() == 1 && words.contains(selection))) return;
        ui.quickWords.setVisibility(View.VISIBLE);
        for (String term : words) {
            Chip chip = new Chip(this);
            chip.setText(term);
            chip.setOnClickListener(v -> lookup(term));
            ui.quickWords.addView(chip);
        }
    }

    private void lookup(String term) {
        int id = ++request;
        current = term;
        ui.quickWord.setText(term);
        ui.quickMeaning.setText(R.string.quick_loading);
        ui.quickActions.setVisibility(View.GONE);
        boolean needsSetup = !ready;
        store.run(this, () -> {
            if (needsSetup && !store.installed()) store.install();
            return store.lookup(term);
        }, entry -> {
            if (id != request || isFinishing()) return;
            ready = true;
            boolean words = ui.quickWords.getChildCount() > 0;
            ui.quickChoose.setVisibility(words && (entry != null || !term.equals(selection))
                    ? View.VISIBLE : View.GONE);
            if (entry == null) {
                ui.quickMeaning.setText(words && term.equals(selection)
                        ? R.string.quick_choose : R.string.wrong_word_lottie_speech);
                return;
            }
            ui.quickWord.setText(entry.word);
            ui.quickMeaning.setText(entry.meaning);
            ui.quickActions.setVisibility(View.VISIBLE);
            showSaved(entry.favourite);
            ui.quickSave.setOnClickListener(v -> save(entry, id));
            ui.quickFull.setOnClickListener(v -> {
                startActivity(new Intent(this, MainActivity.class)
                        .putExtra(MainActivity.EXTRA_ENTRY, entry.word));
                finish();
            });
        }, () -> {
            if (id == request) ui.quickMeaning.setText(R.string.database_error);
        });
    }

    private void save(Entry entry, int id) {
        ui.quickSave.setEnabled(false);
        store.run(this, () -> store.toggle(entry), saved -> {
            if (id == request) showSaved(saved);
        }, () -> {
            if (id == request) ui.quickSave.setEnabled(true);
            Toast.makeText(this, R.string.database_error, Toast.LENGTH_SHORT).show();
        });
    }

    private void showSaved(boolean saved) {
        ui.quickSave.setEnabled(true);
        ui.quickSave.setText(saved ? R.string.quick_saved : R.string.save);
        ui.quickSave.setIconResource(saved ? R.drawable.ic_baseline_favorite_24
                : R.drawable.ic_round_favorite_border_24);
        ui.quickSave.setContentDescription(saved
                ? getString(R.string.remove_saved, current) : getString(R.string.save));
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("term", current);
        super.onSaveInstanceState(out);
    }
}
