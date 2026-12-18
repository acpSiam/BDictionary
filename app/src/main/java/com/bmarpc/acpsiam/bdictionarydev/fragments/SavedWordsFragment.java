package com.bmarpc.acpsiam.bdictionarydev.fragments;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.activities.MainActivity;
import com.bmarpc.acpsiam.bdictionarydev.adapters.RecyclerViewSimpleAdapter;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore.SavedWord;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public abstract class SavedWordsFragment extends Fragment {
    private final boolean favourites;
    private DictionaryStore store;
    private final List<SavedWord> items = new ArrayList<>();
    private RecyclerViewSimpleAdapter adapter;
    private View content, empty;
    private boolean loading, finished;
    private long before;

    protected SavedWordsFragment(boolean favourites) {
        super(favourites ? R.layout.fragment_favourites : R.layout.fragment_history);
        this.favourites = favourites;
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        store = DictionaryStore.get(requireContext());
        content = view.findViewById(favourites ? R.id.favourites_main_layout_id : R.id.main_layout_id);
        empty = view.findViewById(favourites ? R.id.favourites_main_layout_empty_id : R.id.main_layout_empty_id);
        RecyclerView list = view.findViewById(favourites ? R.id.favourites_recycler_view_id : R.id.history_recycler_view_id);
        LinearLayoutManager layout = new LinearLayoutManager(requireContext());
        list.setLayoutManager(layout);
        empty.setVisibility(View.GONE);
        content.setVisibility(View.GONE);
        items.clear();
        before = Long.MAX_VALUE;
        finished = loading = false;
        adapter = new RecyclerViewSimpleAdapter(items, item -> {
            if (isResumed()) ((MainActivity) requireActivity()).openSavedWord(item.word, favourites);
        }, favourites ? this::remove : null);
        list.setAdapter(adapter);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                if (layout.findLastVisibleItemPosition() >= items.size() - 8) nextPage();
            }
        });
        if (!favourites) view.findViewById(R.id.delete_history_button).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.clear_history)
                        .setIcon(R.drawable.ic_round_delete_forever_24)
                        .setPositiveButton(R.string.clear, (dialog, which) ->
                                store.run(getViewLifecycleOwner(), store::clearHistory, n -> {
                                    finished = true;
                                    int count = items.size();
                                    items.clear();
                                    adapter.notifyItemRangeRemoved(0, count);
                                    showContent();
                                }))
                        .setNegativeButton(R.string.no, null).show());
        nextPage();
    }

    private void nextPage() {
        if (loading || finished) return;
        loading = true;
        long start = before;
        store.run(getViewLifecycleOwner(), () -> store.saved(favourites, start), page -> {
            loading = false;
            finished = page.size() < 50;
            if (!page.isEmpty()) before = page.get(page.size() - 1).id;
            int oldCount = items.size();
            items.addAll(page);
            adapter.notifyItemRangeInserted(oldCount, page.size());
            showContent();
        });
    }

    private void remove(SavedWord item) {
        store.run(getViewLifecycleOwner(), () -> store.deleteFavourite(item.word), n -> {
            int index = items.indexOf(item);
            if (index < 0) return;
            items.remove(index);
            adapter.notifyItemRemoved(index);
            showContent();
        });
    }

    private void showContent() {
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        content.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
