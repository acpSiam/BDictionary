package top.acpsiam.bdictionary.fragments;

import static android.app.Activity.RESULT_OK;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.Set;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import top.acpsiam.bdictionary.helpers.ReadingSettings;
import top.acpsiam.bdictionary.views.DailyWord;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import top.acpsiam.bdictionary.R;
import top.acpsiam.bdictionary.databinding.FragmentTranslationBinding;
import top.acpsiam.bdictionary.helpers.DictionaryStore;
import top.acpsiam.bdictionary.helpers.Entry;
import top.acpsiam.bdictionary.otherclasses.MyMethods;
import top.acpsiam.bdictionary.views.WordSearchView;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.Future;

public class TranslationFragment extends Fragment {
    private final Handler debounce = new Handler(Looper.getMainLooper());
    private int revision;
    private Future<?> pending;
    private DictionaryStore store;
    private FragmentTranslationBinding ui;
    private WordSearchView search;
    private Entry current;
    private ReadingSettings settings;
    private DailyWord daily;
    private int restorePage;
    private TabLayoutMediator tabs;
    private ColorStateList normalTint;
    private TextToSpeech speech;
    private boolean speechReady;
    private String pendingSpeech;

    private final ActivityResultLauncher<Intent> voice = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (ui == null || result.getResultCode() != RESULT_OK || result.getData() == null) return;
                List<String> matches = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (matches != null && !matches.isEmpty()) {
                    search.setText(matches.get(0), false);
                    submit(matches.get(0), true);
                }
            });

    public static TranslationFragment forSavedWord(String word, boolean fromFavourites) {
        TranslationFragment fragment = new TranslationFragment();
        Bundle arguments = new Bundle();
        arguments.putString("saved_word", word);
        arguments.putBoolean("record_lookup", fromFavourites);
        fragment.setArguments(arguments);
        return fragment;
    }

    public TranslationFragment() {
        super(R.layout.fragment_translation);
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        ui = FragmentTranslationBinding.bind(view);
        store = DictionaryStore.get(requireContext());
        search = ui.searchTextId;
        settings = new ReadingSettings(requireContext());
        ui.translatedWord.setTextSize(settings.textSize() + 2);
        SpannableString hint = new SpannableString(getString(R.string.translate));
        hint.setSpan(new RelativeSizeSpan(.875f), 0, hint.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        search.setHint(hint);
        ui.runSearch.setOnClickListener(v -> {
            if (search.length() > 0) submit(search.getText().toString(), true);
            else {
                search.requestFocus();
                requireContext().getSystemService(InputMethodManager.class)
                        .showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        ui.clearSearch.setOnClickListener(v -> {
            search.getText().clear();
            search.requestFocus();
        });
        if (settings.showDaily()) {
            ui.dailyCard.dailyMeaning.setTextSize(settings.textSize() + 2);
            daily = new DailyWord(ui.dailyCard, getViewLifecycleOwner(), store, word -> {
                search.setText(word, false);
                search.setSelection(word.length());
                submit(word, true);
            }, state);
        } else {
            ui.dailyCard.getRoot().setVisibility(View.GONE);
        }
        normalTint = ui.fragmentTranslateSaveButton.getIconTint();
        ui.pager.setSaveEnabled(false);
        search.setOnItemClickListener((parent, row, position, id) -> submit(search.getText().toString(), true));
        search.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_DONE ||
                    (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                if (event == null || event.getAction() == KeyEvent.ACTION_DOWN) {
                    submit(search.getText().toString(), true);
                }
                return true;
            }
            return false;
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable text) {
                edited(text.toString().trim());
            }
        });
        ui.voiceInputButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.voice_language)
                .setItems(R.array.locale_labels, (dialog, choice) -> listen(choice == 0 ? "en-US" : "bn-BD"))
                .show());
        ui.fragmentTranslateSaveButton.setOnClickListener(v -> toggleFavourite());
        ui.fragmentTranslateSpeakButton.setOnClickListener(v -> speak(current.word, current.fromBangla ? BANGLA : Locale.ENGLISH));
        ui.translatedWord.setOnClickListener(v -> speak(current.meaning, current.fromBangla ? Locale.ENGLISH : BANGLA));
        ui.fragmentTranslateCopyButton.setOnClickListener(v ->
                MyMethods.copyToClipboard(requireContext(), current.word + " : " + current.meaning));
        empty(false);
    }

    @Override public void onViewStateRestored(Bundle state) {
        super.onViewStateRestored(state);
        if (state != null && state.containsKey("word")) {
            restorePage = state.getInt("page");
            submit(state.getString("word"), false);
        } else if (state == null && getArguments() != null && getArguments().containsKey("saved_word")) {
            String word = getArguments().getString("saved_word");
            search.setText(word, false);
            search.setSelection(word.length());
            // History reopens the existing entry. A favourite follows the normal privacy setting.
            submit(word, getArguments().getBoolean("record_lookup"));
        }
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        if (daily != null) daily.save(out);
        if (current != null && ui != null) {
            out.putString("word", current.word);
            out.putInt("page", ui.pager.getCurrentItem());
        }
        super.onSaveInstanceState(out);
    }

    private int invalidateSearch() {
        debounce.removeCallbacksAndMessages(null);
        if (pending != null) pending.cancel(false);
        return ++revision;
    }

    private void edited(String prefix) {
        int request = invalidateSearch();
        ui.voiceInputButton.setVisibility(search.length() == 0 ? View.VISIBLE : View.GONE);
        ui.clearSearch.setVisibility(search.length() == 0 ? View.GONE : View.VISIBLE);
        ui.searchError.setVisibility(View.GONE);
        if (search.isPerformingCompletion()) return;
        search.dismissDropDown();
        search.setAdapter(null);
        if (prefix.isEmpty()) {
            empty(false);
            return;
        }
        int minLetters = settings.letters();
        if (minLetters == 0 || prefix.length() < minLetters) return;
        debounce.postDelayed(() -> {
            if (!search.hasFocus()) return;
            pending = store.run(getViewLifecycleOwner(), () -> store.suggest(prefix), words -> {
                if (request != revision || !search.hasFocus() || !search.hasWindowFocus()) return;
                if (words.isEmpty()) return;
                search.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, words));
                search.showDropDown();
            });
        }, 120);
    }

    private void submit(String input, boolean record) {
        String word = input.trim();
        int request = invalidateSearch();
        search.dismissDropDown();
        search.setAdapter(null);
        if (word.isEmpty()) {
            empty(false);
            return;
        }
        pending = store.run(getViewLifecycleOwner(), () -> store.lookup(word), entry -> {
            if (revision != request) return;
            if (entry == null) {
                empty(true);
                ui.searchError.setVisibility(View.VISIBLE);
                return;
            }
            if (record) {
                if (settings.saveHistory()) {
                    store.run(getViewLifecycleOwner(), () -> store.record(entry), ignored -> {});
                }
                InputMethodManager keyboard = (InputMethodManager) requireContext()
                        .getSystemService(Context.INPUT_METHOD_SERVICE);
                keyboard.hideSoftInputFromWindow(search.getWindowToken(), 0);
            }
            display(entry, record);
        });
    }

    private void empty(boolean miss) {
        current = null;
        detachPages();
        ui.hiddenTranslationLayoutId.setVisibility(View.GONE);
        ui.viewpagerHiddenLayout.setVisibility(View.GONE);
        ui.englishResults.setVisibility(View.GONE);
        ui.lottieLayoutId.setVisibility(View.VISIBLE);
        ui.fragmentLibraryAnimationText.setText(miss ? R.string.wrong_word_lottie_speech : R.string.initial_lottie_speech);
    }

    private void display(Entry entry, boolean animate) {
        current = entry;
        ui.searchError.setVisibility(View.GONE);
        ui.mainWord.setText(entry.word);
        ui.translatedWord.setText(entry.meaning);
        updateHeart();
        ui.lottieLayoutId.setVisibility(View.GONE);
        ui.hiddenTranslationLayoutId.setVisibility(View.VISIBLE);
        detachPages();
        ui.viewpagerHiddenLayout.setVisibility(entry.fromBangla ? View.GONE : View.VISIBLE);
        ui.englishResults.setVisibility(entry.fromBangla ? View.VISIBLE : View.GONE);
        ui.englishLinks.removeAllViews();
        if (entry.fromBangla) {
            for (String word : entry.englishLinks) {
                Chip chip = new Chip(requireContext());
                chip.setText(word);
                chip.setCheckable(false);
                chip.setChipIconResource(R.drawable.ic_round_arrow_right_alt_24);
                chip.setOnClickListener(v -> {
                    search.setText(word, false);
                    search.setSelection(word.length());
                    submit(word, true);
                });
                ui.englishLinks.addView(chip);
            }
        } else {
            ui.pager.setAdapter(new Details(this, entry));
            tabs = new TabLayoutMediator(ui.tabLayoutId, ui.pager, (tab, position) ->
                    tab.setText(position == 0 && entry.hasMain() ? R.string.more : R.string.additional));
            tabs.attach();
            if (!animate && restorePage > 0) ui.pager.setCurrentItem(restorePage, false);
            ui.tabLayoutId.setVisibility(entry.hasMain() && entry.hasAdditional() ? View.VISIBLE : View.GONE);
        }
        restorePage = 0;

        if (animate) {
            View result = ui.hiddenTranslationLayoutId;
            result.animate().cancel();
            result.setTranslationY(8 * getResources().getDisplayMetrics().density);
            result.setAlpha(0.25f);
            result.animate().translationY(0).alpha(1).setDuration(180)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    private void updateHeart() {
        ui.fragmentTranslateSaveButton.setIconResource(current.favourite ?
                R.drawable.ic_baseline_favorite_24 : R.drawable.ic_round_favorite_border_24);
        ui.fragmentTranslateSaveButton.setIconTint(current.favourite ? ColorStateList.valueOf(Color.RED) : normalTint);
    }

    private void toggleFavourite() {
        Entry item = current;
        store.run(getViewLifecycleOwner(), () -> store.toggle(item), saved -> {
            if (current == null || !item.word.equals(current.word)) return;
            current.favourite = saved;
            updateHeart();
            Toast.makeText(requireContext(), saved ? R.string.added_to_favourites :
                    R.string.removed_from_favourites, Toast.LENGTH_SHORT).show();
        });
    }

    private static final Locale BANGLA = Locale.forLanguageTag("bn-BD");
    private Locale speechLocale;

    private void listen(String language) {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language);
        try {
            voice.launch(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(requireContext(), R.string.voice_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private void speak(String text, Locale language) {
        if (text.isEmpty() || text.equalsIgnoreCase("null")) {
            Toast.makeText(requireContext(), R.string.pronunciation_not_available, Toast.LENGTH_SHORT).show();
            return;
        }
        pendingSpeech = text;
        speechLocale = language;
        if (speechReady) {
            playSpeech();
        } else if (speech == null) {
            speech = new TextToSpeech(requireContext().getApplicationContext(), status -> {
                if (ui == null || speech == null) return;
                speechReady = status == TextToSpeech.SUCCESS;
                if (speechReady) playSpeech();
                else {
                    speech.shutdown();
                    speech = null;
                    Toast.makeText(requireContext(), R.string.pronunciation_not_available, Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    // A language alone can select a network voice. Only use an installed offline voice.
    static Voice offlineVoice(Set<Voice> voices, Locale target) {
        if (voices == null) return null;
        Voice best = null;
        for (Voice candidate : voices) {
            if (candidate == null || candidate.isNetworkConnectionRequired()
                    || !target.getLanguage().equals(candidate.getLocale().getLanguage())) continue;
            Set<String> features = candidate.getFeatures();
            if (features != null && features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
            if (best == null || voiceScore(candidate, target) > voiceScore(best, target)) best = candidate;
        }
        return best;
    }

    private static int voiceScore(Voice voice, Locale target) {
        int region = !target.getCountry().isEmpty()
                && target.getCountry().equals(voice.getLocale().getCountry()) ? 1000 : 0;
        return region + voice.getQuality();
    }

    private void playSpeech() {
        speech.setSpeechRate(settings.speed());
        Voice local = offlineVoice(speech.getVoices(), speechLocale);
        if (local == null || speech.setVoice(local) != TextToSpeech.SUCCESS ||
                speech.speak(pendingSpeech, TextToSpeech.QUEUE_FLUSH, null, "word") == TextToSpeech.ERROR) {
            Toast.makeText(requireContext(), R.string.pronunciation_not_available, Toast.LENGTH_SHORT).show();
        }
    }

    private void detachPages() {
        if (tabs != null) tabs.detach();
        tabs = null;
        if (ui.pager.getAdapter() != null) ui.pager.setAdapter(null);
    }

    @Override public void onDestroyView() {
        invalidateSearch();
        search.dismissDropDown();
        detachPages();
        if (speech != null) speech.shutdown();
        speech = null;
        speechReady = false;
        daily = null;
        search = null;
        ui = null;
        super.onDestroyView();
    }

    private static class Details extends FragmentStateAdapter {
        private final Entry entry;

        Details(Fragment parent, Entry entry) {
            super(parent);
            this.entry = entry;
        }

        @NonNull @Override public Fragment createFragment(int position) {
            Bundle data = new Bundle();
            Fragment page;
            if (position == 0 && entry.hasMain()) {
                page = new TranslationInnerFragmentMain();
                data.putString("synonyms", entry.synonyms);
                data.putString("banglaSynonyms", entry.banglaSynonyms);
                data.putString("antonyms", entry.antonyms);
                data.putString("example", entry.example);
            } else if (entry.hasAdditional()) {
                page = new TranslationInnerFragmentAdditional();
                data.putString("type", entry.type);
                data.putString("definition", entry.definition);
                data.putString("banglaDefinition", entry.banglaDefinition);
            } else {
                page = new TranslationInnerFragmentBlank();
            }
            page.setArguments(data);
            return page;
        }

        @Override public int getItemCount() {
            return entry.hasMain() && entry.hasAdditional() ? 2 : 1;
        }
    }
}
