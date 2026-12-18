package com.bmarpc.acpsiam.bdictionarydev.fragments;

import android.os.Bundle;
import com.bmarpc.acpsiam.bdictionarydev.helpers.ReadingSettings;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.fragment.app.Fragment;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.google.android.material.textview.MaterialTextView;

public class TranslationInnerFragmentAdditional extends Fragment {


    MaterialTextView wordType;
    LinearLayout wordTypeLayout, defEnLayout, defBnLayout, defEnContainer, defBnContainer;

    String WORD_TYPE, DEF_EN, DEF_BN;



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_translation_inner_additional, container, false);

        //*Finding IDs
        wordType = v.findViewById(R.id.word_type_id);
        wordTypeLayout = v.findViewById(R.id.word_type_layout_id);
        defEnContainer = v.findViewById(R.id.definition_en_layout_container_id);
        defEnLayout = v.findViewById(R.id.definition_en_layout_id);
        defBnContainer = v.findViewById(R.id.definition_bn_container_layout_id);
        defBnLayout = v.findViewById(R.id.definition_bn_layout_id);


        int size = new ReadingSettings(requireContext()).textSize();
        wordType.setTextSize(size);
        getTranslations(size);

        return v;
    }



    private void getTranslations(int size){
        WORD_TYPE = requireArguments().getString("type", "");
        DEF_EN = requireArguments().getString("definition", "");
        DEF_BN = requireArguments().getString("banglaDefinition", "");



        wordType.setText(WORD_TYPE);


        showDefinitions(defBnLayout, DEF_BN, ";", size);
        showDefinitions(defEnLayout, DEF_EN, "\\.;", size);
        validateFields();
    }

    private void showDefinitions(LinearLayout parent, String text, String separator, int size) {
        if (text.isEmpty()) return;
        for (String definition : text.trim().split(separator)) {
            View child = getLayoutInflater().inflate(R.layout.extra_sentences_layout, parent, false);
            MaterialTextView label = child.findViewById(R.id.sentences_id_inflate);
            label.setTextSize(size);
            label.setText(Html.fromHtml(definition.trim(), Html.FROM_HTML_MODE_COMPACT));
            parent.addView(child);
        }
    }

    private void validateFields() {
        if (wordType.getText().toString().trim().equals("")) {
            wordTypeLayout.setVisibility(View.GONE);
        } else {
            wordTypeLayout.setVisibility(View.VISIBLE);
        }


        if (DEF_BN.trim().equals("")) {
            defBnContainer.setVisibility(View.GONE);
        } else {
            defBnContainer.setVisibility(View.VISIBLE);
        }


        if (DEF_EN.trim().equals("")) {
            defEnContainer.setVisibility(View.GONE);
        } else {
            defEnContainer.setVisibility(View.VISIBLE);
        }
    }
}