package top.acpsiam.bdictionary.helpers;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.Intent;
import top.acpsiam.bdictionary.activities.QuickLookupActivity;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import top.acpsiam.bdictionary.R;
import top.acpsiam.bdictionary.activities.MainActivity;
import top.acpsiam.bdictionary.activities.SetupActivity;
import top.acpsiam.bdictionary.views.WordSearchView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class DictionaryTest {
    private Context app;
    private DictionaryStore store;

    @org.junit.After public void closeConnections() {
        DictionaryStore.resetForTests();
    }

    @Before public void installAssets() throws Exception {
        app = RuntimeEnvironment.getApplication();
        store = DictionaryStore.get(app);
        store.install();
    }

    @Test public void prefixAndExactLookupsUseIndexes() {
        assertEquals(20, store.suggest("a").size());
        assertEquals("Apple", store.suggest("aPpLe").get(0));
        assertTrue(store.suggest("apple").contains("A bad apple"));
        assertTrue(store.suggest("").isEmpty());
        assertTrue(store.suggest("%").isEmpty());
        assertTrue(store.suggest("_").isEmpty());
        assertNull(store.lookup("A%"));
        assertEquals("She'd", store.lookup("she'd").word);
        assertTrue(store.suggest("She'").contains("She'd"));
        for (String term : Arrays.asList("A bad apple", "Abide by", "A bad penny always turns up", "Apple")) {
            assertNotNull(term, store.lookup(term));
        }
        for (Source source : Source.values()) {
            try (DBHelper helper = new DBHelper(app, source)) {
                SQLiteDatabase db = helper.getReadableDatabase();
                indexed(db, source.suggestions(false), "a", "b");
                indexed(db, source.suggestions(true), "a", "b");
                indexed(db, source.exact(), "apple");
            }
        }
    }

    private void indexed(SQLiteDatabase db, String sql, String... args) {
        try (Cursor c = db.rawQuery("EXPLAIN QUERY PLAN " + sql, args)) {
            assertTrue(c.moveToFirst());
            String detail = c.getString(3);
            assertTrue(detail, detail.contains("SEARCH"));
            assertFalse("Unexpected sort or table scan for " + sql, c.moveToNext());
        }
    }

    @Test public void upgradingVersionOnePreservesUserTables() {
        Entry apple = store.lookup("Apple");
        store.toggle(apple);
        store.record(apple);
        try (DBHelper helper = new DBHelper(app, Source.WORDS)) {
            SQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("DROP INDEX by_word");
            db.execSQL("DROP INDEX by_favourite");
            db.execSQL("DROP TABLE phrase_parts");
            db.setVersion(1);
        }
        try (DBHelper upgraded = new DBHelper(app, Source.WORDS)) {
            SQLiteDatabase db = upgraded.getWritableDatabase();
            assertEquals(2, db.getVersion());
            indexed(db, Source.WORDS.suggestions(false), "a", "b");
            indexed(db, Source.WORDS.suggestions(true), "a", "b");
        }
        assertTrue(store.lookup("Apple").favourite);
        assertEquals("Apple", store.saved(false, Long.MAX_VALUE).get(0).word);
    }

    @Test public void savedEntriesAndQuiz() throws Exception {
        store.toggle(store.lookup("Cat"));
        store.toggle(store.lookup("Category"));
        store.deleteFavourite("cat");
        assertTrue(store.lookup("Category").favourite);
        assertFalse(store.lookup("Cat").favourite);
        store.record(store.lookup("She'd"));
        store.install();
        assertEquals("She'd", store.saved(false, Long.MAX_VALUE).get(0).word);
        assertEquals(1, store.clearHistory());
        assertTrue(store.sections(Source.IDIOMS).contains("A"));
        assertFalse(store.section(Source.IDIOMS, "A").isEmpty());
        List<DictionaryStore.Question> questions = store.quiz(Arrays.asList(Source.values()), 30);
        assertEquals(30, questions.size());
        for (DictionaryStore.Question question : questions) {
            assertEquals(4, new HashSet<>(question.options).size());
            assertTrue(question.options.contains(question.answer));
        }
    }

    @Test public void searchScreenRejectsStaleEditsAndClearsResults() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        controller.windowFocusChanged(true);
        MainActivity screen = controller.get();
        screen.getSupportFragmentManager().executePendingTransactions();
        WordSearchView search = screen.findViewById(R.id.search_text_id);
        assertNotNull(search);
        assertTrue(search.requestFocus());
        assertTrue(search.hasWindowFocus());
        search.setText("Cat");
        search.setText("apple");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(130));
        drain(screen);
        assertNotNull(search.getAdapter());
        assertEquals("Apple", search.getAdapter().getItem(0));
        search.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
        drain(screen);
        TextView word = screen.findViewById(R.id.main_word);
        assertEquals("Apple", word.getText().toString());
        search.setText("Category");
        search.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
        search.setText("");
        drain(screen);
        assertEquals(View.GONE, screen.findViewById(R.id.hidden_translation_layout_id).getVisibility());
        assertEquals(1, store.saved(false, Long.MAX_VALUE).size());
        controller.pause().stop().destroy();
    }

    @Test public void tappingASuggestionLooksUpTheSelectedWord() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity screen = controller.get();
        screen.getSupportFragmentManager().executePendingTransactions();
        WordSearchView search = screen.findViewById(R.id.search_text_id);
        assertTrue(search.requestFocus());
        search.setText("She'");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(130));
        drain(screen);
        assertTrue(search.isPopupShowing());
        search.setListSelection(0);
        search.performCompletion();
        drain(screen);
        assertEquals("She'd", search.getText().toString());
        assertEquals("She'd", ((TextView) screen.findViewById(R.id.main_word)).getText().toString());
        assertFalse(search.isPopupShowing());
        controller.pause().stop().destroy();
    }

    @Test public void setupOnlyPromptsOnce() throws Exception {
        var first = Robolectric.buildActivity(SetupActivity.class).setup();
        first.get().findViewById(R.id.setup_activity_start_button_id).performClick();
        drain(first.get());
        assertTrue(first.get().isFinishing());
        first.pause().stop().destroy();
        var next = Robolectric.buildActivity(SetupActivity.class).setup();
        drain(next.get());
        assertTrue(next.get().isFinishing());
        assertNull(next.get().findViewById(R.id.setup_activity_start_button_id));
        next.pause().stop().destroy();
    }

    @Test public void dailyDeckUsesRealWordsAndOnlyRecordsFullLookups() throws Exception {
        String[] prompts = app.getResources().getStringArray(R.array.daily_prompts);
        HashSet<String> unique = new HashSet<>();
        for (String prompt : prompts) {
            String term = prompt.substring(0, prompt.indexOf('|'));
            assertTrue(unique.add(term));
            assertFalse(term, store.lookup(term).meaning.isEmpty());
        }
        assertEquals(48, unique.size());
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity screen = controller.get();
        screen.getSupportFragmentManager().executePendingTransactions();
        TextView term = screen.findViewById(R.id.daily_term);
        String first = term.getText().toString();
        screen.findViewById(R.id.next_word).performClick();
        assertNotEquals(first, term.getText().toString());
        screen.findViewById(R.id.reveal_word).performClick();
        drain(screen);
        assertEquals(store.lookup(term.getText().toString()).meaning,
                ((TextView) screen.findViewById(R.id.daily_meaning)).getText().toString());
        assertTrue(store.saved(false, Long.MAX_VALUE).isEmpty());
        screen.findViewById(R.id.reveal_word).performClick();
        drain(screen);
        drain(screen);
        assertEquals(term.getText(), ((TextView) screen.findViewById(R.id.main_word)).getText());
        assertEquals(1, store.saved(false, Long.MAX_VALUE).size());
        controller.pause().stop().destroy();
    }

    @Test public void preferenceControlsAffectSuggestionsReadingAndHistory() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity screen = controller.get();
        var settings = new top.acpsiam.bdictionary.fragments.PreferenceScreenFragment();
        screen.selectFragment(settings, false, "Settings");
        screen.getSupportFragmentManager().executePendingTransactions();
        settings.<androidx.preference.SwitchPreferenceCompat>findPreference("save_history").setChecked(false);
        settings.<androidx.preference.SwitchPreferenceCompat>findPreference("daily").setChecked(false);
        settings.<androidx.preference.ListPreference>findPreference("definition_sp").setValue("22");
        settings.<androidx.preference.ListPreference>findPreference("suggest_after").setValue("3");
        settings.<androidx.preference.ListPreference>findPreference("quiz_seconds").setValue("30");
        settings.<androidx.preference.ListPreference>findPreference("speech_rate").setValue("0.75");
        ReadingSettings values = new ReadingSettings(screen);
        assertEquals(30, values.quizSeconds());
        assertEquals(.75f, values.speed(), .001f);
        screen.selectFragment(new top.acpsiam.bdictionary.fragments.TranslationFragment(), true, "BDictionary");
        screen.getSupportFragmentManager().executePendingTransactions();
        assertEquals(View.GONE, screen.findViewById(R.id.daily_card).getVisibility());
        WordSearchView field = screen.findViewById(R.id.search_text_id);
        assertTrue(field.requestFocus());
        field.setText("ap");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(170));
        drain(screen);
        assertNull(field.getAdapter());
        field.setText("Apple");
        screen.findViewById(R.id.run_search).performClick();
        drain(screen);
        drain(screen);
        assertTrue(store.saved(false, Long.MAX_VALUE).isEmpty());
        assertEquals("Apple", ((TextView) screen.findViewById(R.id.main_word)).getText().toString());
        assertEquals(24 * screen.getResources().getDisplayMetrics().scaledDensity,
                ((TextView) screen.findViewById(R.id.translated_word)).getTextSize(), .1f);
        screen.findViewById(R.id.clear_search).performClick();
        assertEquals(0, field.length());
        assertEquals(View.VISIBLE, screen.findViewById(R.id.voice_input_button).getVisibility());
        controller.pause().stop().destroy();
    }

    @Test public void themeSwitchRestoresWordAndKeepsSystemBarsInSync() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity screen = controller.get();
        screen.getSupportFragmentManager().executePendingTransactions();
        WordSearchView field = screen.findViewById(R.id.search_text_id);
        field.setText("Apple");
        field.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
        drain(screen);
        drain(screen);
        int oldColor = barColor(screen);
        var toggle = (com.airbnb.lottie.LottieAnimationView) screen.findViewById(R.id.dark_light_toggle_button_id);
        toggle.setComposition(com.airbnb.lottie.LottieCompositionFactory.fromRawResSync(screen, R.raw.theme_toggle).getValue());
        toggle.performClick();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(900));
        MainActivity themed = controller.get();
        drain(themed);
        assertNotEquals(oldColor, barColor(themed));
        assertEquals("Apple", ((TextView) themed.findViewById(R.id.main_word)).getText().toString());
        assertEquals(1, store.saved(false, Long.MAX_VALUE).size());
        assertTrue(themed.findViewById(R.id.dark_light_toggle_button_id).isEnabled());
        controller.pause().stop().destroy();
    }

    @Test public void switchingTwiceKeepsSettingsOpenAndRestoresPalette() {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity first = controller.get();
        first.selectFragment(new top.acpsiam.bdictionary.fragments.PreferenceScreenFragment(),
                false, "Settings");
        first.getSupportFragmentManager().executePendingTransactions();
        int original = barColor(first);
        for (int i = 0; i < 2; i++) {
            MainActivity before = controller.get();
            var toggle = (com.airbnb.lottie.LottieAnimationView) before.findViewById(R.id.dark_light_toggle_button_id);
            toggle.setComposition(com.airbnb.lottie.LottieCompositionFactory
                    .fromRawResSync(before, R.raw.theme_toggle).getValue());
            toggle.performClick();
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(900));
            MainActivity after = controller.get();
            assertNotSame(before, after);
            assertTrue(after.getSupportFragmentManager().findFragmentById(R.id.fragment_layout_id)
                    instanceof top.acpsiam.bdictionary.fragments.PreferenceScreenFragment);
            assertEquals(View.GONE, after.findViewById(R.id.bottom_navigation_view_id).getVisibility());
            assertEquals(i == 1, barColor(after) == original);
        }
        controller.pause().stop().destroy();
    }

    @Test public void reverseLookupIsIndexedAndNormalizesBangla() {
        assertEquals("Water", store.lookup("পানি").meaning);
        assertEquals("Water", store.lookup("জল").meaning);
        assertEquals("Cat", store.lookup("বিড়াল").meaning);
        assertEquals("Cat", store.lookup("বি\u200dড়াল").meaning);
        assertEquals("Book", store.lookup("বই").meaning);
        assertEquals("Love", store.lookup("ভালোবাসা").meaning);
        assertEquals("A bad workman quarrels with his tools",
                store.lookup("নাচতে না  জানলে উঠোন বাঁকা").meaning);
        assertEquals("How are you?", store.lookup("তুমি কেমন আছো?").meaning);
        assertEquals("Good morning", store.lookup("শুভ সকাল।").meaning);
        assertNull(store.lookup("পানি%"));
        assertTrue(store.suggest("ব").size() <= 20);
        assertEquals("পানি", store.suggest("পানি").get(0));
        assertTrue(store.suggest("ব%").isEmpty());
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(app.getDatabasePath(BanglaIndex.FILE)
                .getPath(), null, SQLiteDatabase.OPEN_READONLY)) {
            indexed(db, BanglaIndex.SUGGEST, "ব", "ভ");
            indexed(db, BanglaIndex.LOOKUP, "বই");
        }
    }

    @Test public void reverseSearchOpensEnglishAndKeepsHistoryAndFavourites() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity activity = controller.get();
        activity.getSupportFragmentManager().executePendingTransactions();
        WordSearchView field = activity.findViewById(R.id.search_text_id);
        assertTrue(field.requestFocus());
        field.setText("পানি");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(150));
        drain(activity);
        assertTrue(field.isPopupShowing());
        field.setListSelection(0);
        field.performCompletion();
        drain(activity);
        drain(activity);
        TextView meaning = activity.findViewById(R.id.translated_word);
        assertEquals("Water", meaning.getText().toString());
        assertEquals("পানি", store.saved(false, Long.MAX_VALUE).get(0).word);
        activity.findViewById(R.id.fragment_translate_save_button).performClick();
        drain(activity);
        assertTrue(store.lookup("পানি").favourite);
        assertFalse(store.lookup("Water").favourite);
        android.view.ViewGroup links = activity.findViewById(R.id.english_links);
        assertEquals(1, links.getChildCount());
        links.getChildAt(0).performClick();
        drain(activity);
        assertEquals("Water", field.getText().toString());
        assertEquals("জল", meaning.getText().toString());
        assertEquals(View.GONE, activity.findViewById(R.id.english_results).getVisibility());
        controller.pause().stop().destroy();
    }

    @Test public void missingReverseIndexReinstallsWithoutErasingUserData() throws Exception {
        store.record(store.lookup("Cat"));
        store.toggle(store.lookup("Apple"));
        assertTrue(app.getDatabasePath(BanglaIndex.FILE).delete());
        assertFalse(store.installed());
        store.install();
        assertTrue(store.installed());
        assertTrue(store.lookup("Apple").favourite);
        assertEquals("Cat", store.saved(false, Long.MAX_VALUE).get(0).word);
        assertEquals("Cat", store.lookup("বিড়াল").meaning);
    }

    @Test public void developerContactsOpenOnlyRequestedDestinations() {
        var controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        activity.selectFragment(new top.acpsiam.bdictionary.fragments.DeveloperContactFragment(),
                false, "Developer Info");
        activity.getSupportFragmentManager().executePendingTransactions();
        activity.findViewById(R.id.website_button).performClick();
        assertEquals("https://acpsiam.top", shadowOf(activity).getNextStartedActivity().getDataString());
        activity.findViewById(R.id.github_button).performClick();
        assertEquals("https://github.com/acpSiam", shadowOf(activity).getNextStartedActivity().getDataString());
        activity.findViewById(R.id.email_button).performClick();
        Intent mail = shadowOf(activity).getNextStartedActivity();
        assertEquals(Intent.ACTION_SENDTO, mail.getAction());
        assertEquals("mailto:acpsiam@gmail.com", mail.getDataString());
        controller.pause().stop().destroy();
    }

    @Test public void originalHomeAnimationLoadsWithoutExternalAssets() {
        var result = com.airbnb.lottie.LottieCompositionFactory.fromRawResSync(app, R.raw.little_reader);
        var composition = result.getValue();
        assertNotNull(composition);
        assertTrue(composition.getImages().isEmpty());
        assertTrue(composition.getFonts().isEmpty());
        assertTrue(composition.getWarnings().isEmpty());
        assertEquals(6000f, composition.getDuration(), 2f);
    }

    @Test public void tappingHistoryReopensBanglaWithoutDuplicatingIt() throws Exception {
        store.record(store.lookup("পানি"));
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity host = controller.get();
        var nav = (com.google.android.material.bottomnavigation.BottomNavigationView)
                host.findViewById(R.id.bottom_navigation_view_id);
        nav.setSelectedItemId(R.id.bottom_nav_history);
        host.getSupportFragmentManager().executePendingTransactions();
        drain(host);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
        var rows = (androidx.recyclerview.widget.RecyclerView) host.findViewById(R.id.history_recycler_view_id);
        View first = rows.findViewHolderForAdapterPosition(0).itemView;
        assertEquals(View.GONE, first.findViewById(R.id.recycler_view_item_delete_button).getVisibility());
        assertTrue(first.performClick());
        host.getSupportFragmentManager().executePendingTransactions();
        drain(host);
        drain(host);
        assertEquals(R.id.bottom_nav_translate, nav.getSelectedItemId());
        assertEquals("পানি", ((TextView) host.findViewById(R.id.search_text_id)).getText().toString());
        assertEquals("Water", ((TextView) host.findViewById(R.id.translated_word)).getText().toString());
        assertEquals(1, store.saved(false, Long.MAX_VALUE).size());
        controller.pause().stop().destroy();
    }

    @Test public void favouriteDeleteAndLookupAreIndependent() throws Exception {
        store.toggle(store.lookup("Apple"));
        store.toggle(store.lookup("Cat"));
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity host = controller.get();
        var nav = (com.google.android.material.bottomnavigation.BottomNavigationView)
                host.findViewById(R.id.bottom_navigation_view_id);
        nav.setSelectedItemId(R.id.bottom_nav_favourites);
        host.getSupportFragmentManager().executePendingTransactions();
        drain(host);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
        var rows = (androidx.recyclerview.widget.RecyclerView) host.findViewById(R.id.favourites_recycler_view_id);
        rows.findViewHolderForAdapterPosition(0).itemView.findViewById(R.id.recycler_view_item_delete_button)
                .performClick();
        drain(host);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
        assertEquals(R.id.bottom_nav_favourites, nav.getSelectedItemId());
        assertFalse(store.lookup("Cat").favourite);
        assertTrue(store.saved(false, Long.MAX_VALUE).isEmpty());
        rows.findViewHolderForAdapterPosition(0).itemView.performClick();
        host.getSupportFragmentManager().executePendingTransactions();
        drain(host);
        drain(host);
        assertEquals(R.id.bottom_nav_translate, nav.getSelectedItemId());
        assertEquals("Apple", ((TextView) host.findViewById(R.id.main_word)).getText().toString());
        assertEquals("Apple", ((TextView) host.findViewById(R.id.search_text_id)).getText().toString());
        assertTrue(store.lookup("Apple").favourite);
        assertEquals(1, store.saved(false, Long.MAX_VALUE).size());
        assertFalse(((WordSearchView) host.findViewById(R.id.search_text_id)).isPopupShowing());
        controller.pause().stop().destroy();
    }

    private static int barColor(MainActivity activity) {
        View content = activity.findViewById(android.R.id.content);
        int color = ((android.graphics.drawable.ColorDrawable) content.getBackground()).getColor();
        int container = com.google.android.material.color.MaterialColors.getColor(
                activity.findViewById(R.id.drawer_layout_id), com.google.android.material.R.attr.colorSecondaryContainer);
        assertEquals(container, color);
        assertEquals(android.graphics.Color.TRANSPARENT, activity.getWindow().getStatusBarColor());
        assertEquals(android.graphics.Color.TRANSPARENT, activity.getWindow().getNavigationBarColor());
        return color;
    }

    private void drain(androidx.lifecycle.LifecycleOwner screen) throws Exception {
        store.run(screen, () -> true, ignored -> {}).get(10, TimeUnit.SECONDS);
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test public void drawerSpansWindowButKeepsMenuAndMainContentSafe() {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        MainActivity host = controller.get();
        View root = host.findViewById(android.R.id.content);
        var drawer = (androidx.drawerlayout.widget.DrawerLayout) host.findViewById(R.id.drawer_layout_id);
        View panel = host.findViewById(R.id.drawer_panel);
        View main = host.findViewById(R.id.main_pane);
        drawer.openDrawer(panel, false);
        var bars = new androidx.core.view.WindowInsetsCompat.Builder()
                .setInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars(),
                        androidx.core.graphics.Insets.of(0, 72, 0, 120))
                .setInsets(androidx.core.view.WindowInsetsCompat.Type.displayCutout(),
                        androidx.core.graphics.Insets.of(32, 0, 0, 0)).build();
        androidx.core.view.ViewCompat.dispatchApplyWindowInsets(root, bars);
        drawer.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY));
        drawer.layout(0, 0, 1080, 1920);
        assertEquals(0, root.getPaddingTop());
        assertEquals(0, root.getPaddingBottom());
        assertEquals(1920, panel.getHeight());
        assertEquals(72, panel.getPaddingTop());
        assertEquals(120, panel.getPaddingBottom());
        assertEquals(32, panel.getPaddingLeft());
        assertEquals(72, host.findViewById(R.id.side_navigation_view_id).getTop());
        assertEquals(1800, host.findViewById(R.id.side_navigation_view_id).getBottom());
        assertEquals(72, main.getPaddingTop());
        assertEquals(120, main.getPaddingBottom());
        controller.pause().stop().destroy();
    }

    @Test public void selectedTextCanBeSavedWithoutRecordingHistory() throws Exception {
        var intent = new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")
                .putExtra(Intent.EXTRA_PROCESS_TEXT, " “পানি।” ");
        var controller = Robolectric.buildActivity(QuickLookupActivity.class, intent).setup();
        QuickLookupActivity screen = controller.get();
        drain(screen);
        assertEquals("Water", ((TextView) screen.findViewById(R.id.quick_meaning)).getText().toString());
        screen.findViewById(R.id.quick_save).performClick();
        drain(screen);
        assertTrue(store.lookup("পানি").favourite);
        assertTrue(store.saved(false, Long.MAX_VALUE).isEmpty());
        screen.findViewById(R.id.quick_full).performClick();
        Intent open = shadowOf(screen).getNextStartedActivity();
        assertEquals(MainActivity.class.getName(), open.getComponent().getClassName());
        controller.pause().stop().destroy();
        var full = Robolectric.buildActivity(MainActivity.class, open).setup();
        full.get().getSupportFragmentManager().executePendingTransactions();
        drain(full.get());
        drain(full.get());
        assertEquals("পানি", ((TextView) full.get().findViewById(R.id.search_text_id)).getText().toString());
        assertEquals(1, store.saved(false, Long.MAX_VALUE).size());
        full.pause().stop().destroy();
    }

    @Test public void sharedPassageChipsHandleRapidChangesAndRotation() throws Exception {
        var intent = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Apple পানি Apple!");
        var controller = Robolectric.buildActivity(QuickLookupActivity.class, intent).setup();
        QuickLookupActivity screen = controller.get();
        drain(screen);
        var words = (android.view.ViewGroup) screen.findViewById(R.id.quick_words);
        assertEquals(2, words.getChildCount());
        words.getChildAt(1).performClick();
        words.getChildAt(0).performClick();
        drain(screen);
        assertEquals("Apple", ((TextView) screen.findViewById(R.id.quick_word)).getText().toString());
        controller.recreate();
        drain(controller.get());
        assertEquals("Apple", ((TextView) controller.get().findViewById(R.id.quick_word)).getText().toString());
        assertTrue(store.saved(false, Long.MAX_VALUE).isEmpty());
        controller.pause().stop().destroy();
    }

    @Test public void selectionSupportsIdiomsAndRejectsOversizeOrForeignActions() throws Exception {
        var intent = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "A   bad apple!");
        var screen = Robolectric.buildActivity(QuickLookupActivity.class, intent).setup();
        drain(screen.get());
        assertEquals("A bad apple", ((TextView) screen.get().findViewById(R.id.quick_word)).getText().toString());
        assertEquals(View.VISIBLE, screen.get().findViewById(R.id.quick_actions).getVisibility());
        screen.pause().stop().destroy();
        for (Intent bad : Arrays.asList(new Intent(Intent.ACTION_VIEW).setType("text/plain"),
                new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "a".repeat(501)),
                new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain"))) {
            var invalid = Robolectric.buildActivity(QuickLookupActivity.class, bad).create();
            assertTrue(invalid.get().isFinishing());
            invalid.destroy();
        }
    }

    @Test public void websiteOpensOnlyOnTapAndSendsNoSearchText() {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        try {
            var host = controller.get();
            var settings = new top.acpsiam.bdictionary.fragments.PreferenceScreenFragment();
            host.selectFragment(settings, false, "Settings");
            host.getSupportFragmentManager().executePendingTransactions();
            var website = settings.findPreference("dictionary_website");
            assertNotNull(website);
            assertEquals("bdictionary.acpsiam.top", website.getSummary());
            assertNull(shadowOf(host).getNextStartedActivity());
            website.performClick();
            Intent opened = shadowOf(host).getNextStartedActivity();
            assertEquals(Intent.ACTION_VIEW, opened.getAction());
            assertEquals("https://bdictionary.acpsiam.top/", opened.getDataString());
            assertNull(opened.getExtras());
        } finally {
            controller.pause().stop().destroy();
        }
    }

    @Test public void settingsDemoStartsOnlyTheLocalLookupCard() throws Exception {
        var controller = Robolectric.buildActivity(MainActivity.class).setup().windowFocusChanged(true);
        var host = controller.get();
        var settings = new top.acpsiam.bdictionary.fragments.PreferenceScreenFragment();
        host.selectFragment(settings, false, "Settings");
        host.getSupportFragmentManager().executePendingTransactions();
        settings.findPreference("quick_lookup").performClick();
        var dialog = (androidx.appcompat.app.AlertDialog)
                org.robolectric.shadows.ShadowDialog.getLatestDialog();
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        Intent sent = shadowOf(host).getNextStartedActivity();
        assertEquals(QuickLookupActivity.class.getName(), sent.getComponent().getClassName());
        var card = Robolectric.buildActivity(QuickLookupActivity.class, sent).setup();
        drain(card.get());
        assertEquals(4, ((android.view.ViewGroup) card.get().findViewById(R.id.quick_words)).getChildCount());
        card.get().findViewById(R.id.quick_close).performClick();
        assertTrue(card.get().isFinishing());
        assertTrue(store.saved(false, Long.MAX_VALUE).isEmpty());
        card.pause().stop().destroy();
        controller.pause().stop().destroy();
    }
}
