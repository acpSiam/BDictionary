package com.bmarpc.acpsiam.bdictionarydev.fragments;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.adapters.ViewPagerSectionedAdapter;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;
import com.bmarpc.acpsiam.bdictionarydev.helpers.Source;
import com.google.android.material.tabs.TabLayout;

public class PhraseFragment extends Fragment {
    public PhraseFragment() {
        super(R.layout.fragment_idioms);
    }

    public static PhraseFragment create(Source source) {
        Bundle args = new Bundle();
        args.putString("source", source.name());
        PhraseFragment page = new PhraseFragment();
        page.setArguments(args);
        return page;
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        Source source = Source.valueOf(requireArguments().getString("source"));
        DictionaryStore store = DictionaryStore.get(requireContext());
        ViewPager pager = view.findViewById(R.id.viewpager_idioms_id);
        TabLayout tabs = view.findViewById(R.id.tabLayout_idioms_id);
        store.run(getViewLifecycleOwner(), () -> store.sections(source), letters -> {
            pager.setAdapter(new ViewPagerSectionedAdapter(getChildFragmentManager(), letters, source.name()));
            tabs.setupWithViewPager(pager);
            view.findViewById(R.id.example_progress_idioms).setVisibility(View.GONE);
        });
    }
}
