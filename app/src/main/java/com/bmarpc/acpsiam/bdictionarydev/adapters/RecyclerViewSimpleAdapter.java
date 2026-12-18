package com.bmarpc.acpsiam.bdictionarydev.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.databinding.RecyclerViewSimpleItemsBinding;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore.SavedWord;

import java.util.List;
import java.util.function.Consumer;

public class RecyclerViewSimpleAdapter extends RecyclerView.Adapter<RecyclerViewSimpleAdapter.Holder> {
    private final List<SavedWord> items;
    private final Consumer<SavedWord> open, delete;

    public RecyclerViewSimpleAdapter(List<SavedWord> items, Consumer<SavedWord> open, Consumer<SavedWord> delete) {
        this.items = items;
        this.open = open;
        this.delete = delete;
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(RecyclerViewSimpleItemsBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        SavedWord item = items.get(position);
        holder.ui.libraryEnWordId.setText(item.word);
        holder.ui.libraryBnWordId.setText(item.meaning);
        holder.ui.recyclerViewItemDeleteButton.setVisibility(delete == null ? View.GONE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> open.accept(item));
        if (delete != null) {
            holder.ui.recyclerViewItemDeleteButton.setContentDescription(
                    holder.itemView.getContext().getString(R.string.remove_saved, item.word));
            holder.ui.recyclerViewItemDeleteButton.setOnClickListener(v -> delete.accept(item));
        }
    }

    @Override public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final RecyclerViewSimpleItemsBinding ui;
        Holder(RecyclerViewSimpleItemsBinding ui) {
            super(ui.getRoot());
            this.ui = ui;
        }
    }
}
