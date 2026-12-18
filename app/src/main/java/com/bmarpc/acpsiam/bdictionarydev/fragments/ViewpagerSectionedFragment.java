package com.bmarpc.acpsiam.bdictionarydev.fragments;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.adapters.RecyclerViewSectionedAdapter;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;
import com.bmarpc.acpsiam.bdictionarydev.helpers.Source;

public class ViewpagerSectionedFragment extends Fragment {
    public ViewpagerSectionedFragment() {
        super(R.layout.fragment_view_pager_sectioned);
    }

    public static ViewpagerSectionedFragment newInstance(String section, String datasetType) {
        ViewpagerSectionedFragment fragment = new ViewpagerSectionedFragment();
        Bundle args = new Bundle();
        args.putString("section", section);
        args.putString("datasetType", datasetType);
        fragment.setArguments(args);
        return fragment;
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        RecyclerView list = view.findViewById(R.id.recyclerView_idioms);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        String section = requireArguments().getString("section");
        Source source = Source.valueOf(requireArguments().getString("datasetType"));
        DictionaryStore store = DictionaryStore.get(requireContext());
        store.run(getViewLifecycleOwner(), () -> store.section(source, section), items -> {
            RecyclerViewSectionedAdapter adapter = new RecyclerViewSectionedAdapter(items, item ->
                    store.run(getViewLifecycleOwner(), () -> store.toggle(item), saved -> {
                        item.favourite = saved;
                        list.getAdapter().notifyItemChanged(items.indexOf(item));
                        Toast.makeText(requireContext(), saved ? R.string.added_to_favourites :
                                R.string.removed_from_favourites, Toast.LENGTH_SHORT).show();
                    }));
            list.setAdapter(adapter);
        });
    }
}
