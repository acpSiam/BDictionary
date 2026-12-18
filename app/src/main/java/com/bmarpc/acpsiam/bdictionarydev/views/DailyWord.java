package com.bmarpc.acpsiam.bdictionarydev.views;

import android.os.Bundle;
import android.view.View;

import androidx.lifecycle.LifecycleOwner;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.databinding.CardDailyWordBinding;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;

import java.util.TimeZone;
import java.util.function.Consumer;

/** Daily flashcard. The database is only opened when the user asks for a meaning. */
public final class DailyWord {
    private final CardDailyWordBinding card;
    private final LifecycleOwner owner;
    private final DictionaryStore store;
    private final String[] prompts;
    private final int today;
    private int offset;
    private int request;
    private String term;

    public DailyWord(CardDailyWordBinding card, LifecycleOwner owner, DictionaryStore store,
                     Consumer<String> open, Bundle state) {
        this.card = card;
        this.owner = owner;
        this.store = store;
        prompts = card.getRoot().getResources().getStringArray(R.array.daily_prompts);
        long now = System.currentTimeMillis();
        today = (int) ((now + TimeZone.getDefault().getOffset(now)) / 86400000L);
        if (state != null && state.getInt("day") == today) offset = state.getInt("offset");
        card.nextWord.setOnClickListener(v -> {
            offset = (offset + 1) % prompts.length;
            show();
            card.dailyTerm.setAlpha(.4f);
            card.dailyTerm.animate().alpha(1f).setDuration(180).start();
        });
        card.revealWord.setOnClickListener(v -> {
            if (card.dailyMeaning.getVisibility() == View.VISIBLE) open.accept(term);
            else reveal();
        });
        show();
        if (state != null && state.getInt("day") == today && state.getBoolean("revealed")) reveal();
    }

    private void show() {
        request++;
        String prompt = prompts[(today + offset) % prompts.length];
        int separator = prompt.indexOf('|');
        term = prompt.substring(0, separator);
        card.dailyLabel.setText(offset == 0 ? R.string.word_today : R.string.word_practice);
        card.dailyTerm.setText(term);
        card.dailyExample.setText(prompt.substring(separator + 1));
        card.dailyMeaning.setVisibility(View.GONE);
        card.revealWord.setText(R.string.reveal_meaning);
        card.revealWord.setEnabled(true);
    }

    private void reveal() {
        int token = ++request;
        String word = term;
        card.revealWord.setEnabled(false);
        store.run(owner, () -> store.lookup(word), entry -> {
            if (token != request) return;
            card.revealWord.setEnabled(true);
            if (entry == null) return;
            card.dailyMeaning.setText(entry.meaning);
            card.dailyMeaning.setVisibility(View.VISIBLE);
            card.dailyMeaning.setAlpha(0f);
            card.dailyMeaning.animate().alpha(1f).setDuration(160).start();
            card.revealWord.setText(R.string.open_entry);
        }, () -> {
            if (token == request) card.revealWord.setEnabled(true);
        });
    }

    public void save(Bundle out) {
        out.putInt("day", today);
        out.putInt("offset", offset);
        out.putBoolean("revealed", card.dailyMeaning.getVisibility() == View.VISIBLE);
    }
}
