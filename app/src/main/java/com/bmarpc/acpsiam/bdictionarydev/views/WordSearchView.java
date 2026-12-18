package com.bmarpc.acpsiam.bdictionarydev.views;

import android.content.Context;
import android.util.AttributeSet;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;

/** Results are already filtered by SQLite. Do not filter the previous 20 rows again. */
public final class WordSearchView extends MaterialAutoCompleteTextView {
    public WordSearchView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override protected void performFiltering(CharSequence text, int keyCode) {
        // TranslationFragment schedules a cancellable query after the edit settles.
    }
}
