package com.bmarpc.acpsiam.bdictionarydev.fragments;

import android.app.Dialog;
import android.content.Intent;
import com.bmarpc.acpsiam.bdictionarydev.activities.QuickLookupActivity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;
import com.bmarpc.acpsiam.bdictionarydev.helpers.DictionaryStore;
import com.bmarpc.acpsiam.bdictionarydev.helpers.PlayUpdates;
import com.bmarpc.acpsiam.bdictionarydev.BuildConfig;
import com.bmarpc.acpsiam.bdictionarydev.helpers.LanguageHelper;
import com.bmarpc.acpsiam.bdictionarydev.activities.MainActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.bmarpc.acpsiam.bdictionarydev.R;

import java.util.Locale;

public class PreferenceScreenFragment extends PreferenceFragmentCompat {

    private Dialog dialog;

    @Override public void onCreatePreferences(@Nullable Bundle state, @Nullable String rootKey) {
        String name = getString(R.string.SHARED_PREFERENCES_APP_PROCESS);
        getPreferenceManager().setSharedPreferencesName(name);
        setPreferencesFromResource(R.xml.preference_screen, rootKey);
        SharedPreferences prefs = requireContext().getSharedPreferences(name, Context.MODE_PRIVATE);
        Preference palette = findPreference(getString(R.string.COLOR_PREFERENCE));
        String color = prefs.getString(getString(R.string.SELECTED_THEME_COLOR), "BLUE");
        String readable = color.toLowerCase(Locale.ROOT).replace('_', ' ');
        palette.setSummary(Character.toUpperCase(readable.charAt(0)) + readable.substring(1));
        palette.setOnPreferenceClickListener(item -> {
            viewCustomDialogForColorChange();
            return true;
        });
        Preference language = findPreference(getString(R.string.CURRENT_LOCALE));
        language.setOnPreferenceChangeListener((item, value) -> {
            if (!value.equals(LanguageHelper.getCurrentLocalePref(requireContext()))) {
                LanguageHelper.setLocale(requireActivity(), (String) value);
                requireActivity().recreate();
            }
            return true;
        });
        Preference quick = findPreference("quick_lookup");
        quick.setOnPreferenceClickListener(item -> {
            dialog = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.quick_title)
                    .setMessage(R.string.quick_help)
                    .setPositiveButton(R.string.quick_try, (d, button) ->
                            startActivity(new Intent(requireContext(), QuickLookupActivity.class)
                                    .setAction(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, "Horizon · পানি · Sunset · বন্ধু")))
                    .setNegativeButton(android.R.string.cancel, null).show();
            return true;
        });
        Preference check = findPreference("play_check");
        check.setSummary(getString(R.string.version_format, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));
        check.setOnPreferenceClickListener(item -> {
            ((MainActivity) requireActivity()).checkForUpdates();
            return true;
        });
        Preference listing = findPreference("play_listing");
        listing.setVisible(!BuildConfig.DEBUG);
        listing.setOnPreferenceClickListener(item -> {
            PlayUpdates.openListing(requireActivity());
            return true;
        });
        Preference privacy = findPreference("privacy_policy");
        privacy.setOnPreferenceClickListener(item -> {
            dialog = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.privacy_title)
                    .setMessage(R.string.privacy_body)
                    .setPositiveButton(android.R.string.ok, null).show();
            return true;
        });
        Preference clear = findPreference("clear_history");
        clear.setOnPreferenceClickListener(item -> {
            dialog = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.pref_clear)
                    .setMessage(R.string.pref_clear_confirm)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.clear, (d, button) -> {
                        DictionaryStore store = DictionaryStore.get(requireContext());
                        store.run(getViewLifecycleOwner(), store::clearHistory, n ->
                                Toast.makeText(requireContext(), R.string.pref_cleared, Toast.LENGTH_SHORT).show());
                    }).show();
            return true;
        });
    }

    public void viewCustomDialogForColorChange() {

        dialog = new Dialog(getActivity());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_color_preference);


        LinearLayout blue, cyan, purple, lime, mintGreen, coral, goldenYellow, violet, indigo, orange, red;


        blue = dialog.findViewById(R.id.color_pref_blue_id);
        cyan = dialog.findViewById(R.id.color_pref_cyan_id);
        purple = dialog.findViewById(R.id.color_pref_purple_id);
        lime = dialog.findViewById(R.id.color_pref_lime_id);
        mintGreen = dialog.findViewById(R.id.color_pref_mint_green_id);
        coral = dialog.findViewById(R.id.color_pref_coral_id);
        goldenYellow = dialog.findViewById(R.id.color_pref_golden_yellow_id);
        violet = dialog.findViewById(R.id.color_pref_violet_id);
        indigo = dialog.findViewById(R.id.color_pref_indigo_id);
        orange = dialog.findViewById(R.id.color_pref_orange_id);
        red = dialog.findViewById(R.id.color_pref_red_id);


        cyan.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_CYAN)));
        purple.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_PURPLE)));
        lime.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_LIME)));
        coral.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_CORAL)));
        violet.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_VIOLET)));
        indigo.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_INDIGO)));
        blue.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_BLUE)));
        mintGreen.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_GREEN)));
        goldenYellow.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_YELLOW)));
        orange.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_ORANGE)));
        red.setOnClickListener(view -> setTheme(getString(R.string.PREFERRED_COLOR_RED)));



        dialog.show();
        Window window = dialog.getWindow();
        assert window != null;
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

    }

    private void setTheme(String color) {
        dialog.dismiss();
        ((MainActivity) requireActivity()).changePalette(color);
    }

    @Override public void onDestroyView() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
        super.onDestroyView();
    }
}
