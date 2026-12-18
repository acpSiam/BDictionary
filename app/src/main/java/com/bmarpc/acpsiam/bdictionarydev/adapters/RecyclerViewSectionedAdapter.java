package com.bmarpc.acpsiam.bdictionarydev.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.otherclasses.MyMethods;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textview.MaterialTextView;

import java.util.List;

import com.bmarpc.acpsiam.bdictionarydev.helpers.Entry;
import java.util.function.Consumer;

public class RecyclerViewSectionedAdapter extends RecyclerView.Adapter<RecyclerViewSectionedAdapter.ItemViewHolder> {
    private final List<Entry> items;
    private final Consumer<Entry> favourite;
    private int selected = RecyclerView.NO_POSITION;

    public RecyclerViewSectionedAdapter(List<Entry> items, Consumer<Entry> favourite) {
        this.items = items;
        this.favourite = favourite;
    }

    @NonNull @Override public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new ItemViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.recycler_view_sectioned_items, parent, false));
    }

    @Override public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        Entry item = items.get(position);
        holder.idiom.setText(item.word);
        holder.idiomBn.setText(item.meaning);
        holder.idiomExample.setText(item.example);
        holder.idiomDefinition.setText(item.definition);
        holder.idiomExampleContainer.setVisibility(item.example.isEmpty() ? View.GONE : View.VISIBLE);
        holder.idiomDefinitionContainer.setVisibility(item.definition.isEmpty() ? View.GONE : View.VISIBLE);
        boolean expandable = !item.example.isEmpty() || !item.definition.isEmpty();
        holder.arrowSign.setVisibility(expandable ? View.VISIBLE : View.GONE);
        holder.arrowSign.setRotation(selected == position ? 180 : 0);
        holder.extrasLinearLayout.setVisibility(selected == position ? View.VISIBLE : View.GONE);
        holder.favouritesButton.setIconResource(item.favourite ?
                R.drawable.ic_baseline_favorite_24 : R.drawable.ic_round_favorite_border_24);
        holder.favouritesButton.setOnClickListener(v -> favourite.accept(item));
        holder.itemView.setOnClickListener(v -> {
            int index = holder.getAdapterPosition();
            if (!expandable || index == RecyclerView.NO_POSITION) return;
            int old = selected;
            selected = old == index ? RecyclerView.NO_POSITION : index;
            if (old != RecyclerView.NO_POSITION) notifyItemChanged(old);
            if (selected != RecyclerView.NO_POSITION) notifyItemChanged(selected);
        });
        holder.copyButton.setOnClickListener(v -> {
            Context context = v.getContext();
            String text = item.word + "\n" + context.getString(R.string.meaning) + ": " + item.meaning;
            if (!item.example.isEmpty()) text += "\n" + context.getString(R.string.sentences) + ": " + item.example;
            if (!item.definition.isEmpty()) text += "\n" + context.getString(R.string.def) + ": " + item.definition;
            MyMethods.copyToClipboard(context, text);
        });
    }

    @Override public int getItemCount() { return items.size(); }

    static class ItemViewHolder extends RecyclerView.ViewHolder {
        MaterialTextView idiom, idiomBn, idiomExample, idiomDefinition;
        ImageView arrowSign;
        LinearLayout extrasLinearLayout, idiomExampleContainer, idiomDefinitionContainer;
        MaterialButton copyButton, favouritesButton;

        ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            idiom = itemView.findViewById(R.id.idiom_english_id);
            idiomBn = itemView.findViewById(R.id.idiom_meaning_id);
            idiomExample = itemView.findViewById(R.id.idiom_example_id);
            idiomExampleContainer = itemView.findViewById(R.id.idiom_example_layout_id);
            idiomDefinition = itemView.findViewById(R.id.idiom_definition_id);
            idiomDefinitionContainer = itemView.findViewById(R.id.idiom_definition_layout_id);
            arrowSign = itemView.findViewById(R.id.idiom_arrow_down_imageview_id);
            extrasLinearLayout = itemView.findViewById(R.id.idiom_extras_linear_layout_id);
            favouritesButton = itemView.findViewById(R.id.idioms_items_favourites_button_id);
            copyButton = itemView.findViewById(R.id.idioms_items_copy_button_id);

            extrasLinearLayout.setVisibility(View.GONE);
        }
    }
}
