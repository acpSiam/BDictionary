package com.bmarpc.acpsiam.bdictionarydev.activities;

import android.animation.Animator;
import android.animation.ValueAnimator;
import androidx.lifecycle.ViewModelProvider;
import com.bmarpc.acpsiam.bdictionarydev.helpers.ThemeTransition;
import android.animation.AnimatorListenerAdapter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.activity.OnBackPressedCallback;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.airbnb.lottie.LottieAnimationView;
import com.bmarpc.acpsiam.bdictionarydev.BuildConfig;
import com.bmarpc.acpsiam.bdictionarydev.helpers.PlayUpdates;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.fragments.DeveloperContactFragment;
import com.bmarpc.acpsiam.bdictionarydev.fragments.FavouritesFragment;
import com.bmarpc.acpsiam.bdictionarydev.fragments.HistoryFragment;
import com.bmarpc.acpsiam.bdictionarydev.fragments.PhraseFragment;
import com.bmarpc.acpsiam.bdictionarydev.helpers.Source;
import com.bmarpc.acpsiam.bdictionarydev.fragments.PreferenceScreenFragment;
import com.bmarpc.acpsiam.bdictionarydev.fragments.QuizFragment;
import com.bmarpc.acpsiam.bdictionarydev.fragments.TranslationFragment;
import com.bmarpc.acpsiam.bdictionarydev.helpers.LanguageHelper;
import com.bmarpc.acpsiam.bdictionarydev.otherclasses.MyMethods;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationView;


public class MainActivity extends AppCompatActivity {
    SharedPreferences sharedPreferences;
    private PlayUpdates updates;
    private ValueAnimator transition;
    private ThemeTransition themeTransition;
    BottomNavigationView bottomNavigationView;
    private boolean home = true;
    DrawerLayout drawerLayout;
    NavigationView navigationView;
    MaterialButton drawerButton;
    LottieAnimationView darkLightToggle;

    TextView sideNavTextViewAppVersion, activityHeaderTextview;

    static final String EXTRA_ENTRY = "quick_entry";

    static int selectedTheme(android.content.Context context, SharedPreferences prefs) {
        boolean dark = prefs.getBoolean(context.getString(R.string.THEME_STATE), true);
        String color = prefs.getString(context.getString(R.string.SELECTED_THEME_COLOR), "BLUE");
        switch (color) {
            case "CYAN": return dark ? R.style.Cyan_AppTheme_Dark : R.style.Cyan_AppTheme;
            case "PURPLE": return dark ? R.style.Purple_AppTheme_Dark : R.style.Purple_AppTheme;
            case "LIME": return dark ? R.style.Lime_AppTheme_Dark : R.style.Lime_AppTheme;
            case "CORAL": return dark ? R.style.Coral_AppTheme_Dark : R.style.Coral_AppTheme;
            case "VIOLET": return dark ? R.style.Violet_AppTheme_Dark : R.style.Violet_AppTheme;
            case "INDIGO": return dark ? R.style.Indigo_AppTheme_Dark : R.style.Indigo_AppTheme;
            case "MINT_GREEN": return dark ? R.style.Mint_Green_AppTheme_Dark : R.style.Mint_Green_AppTheme;
            case "GOLDEN_YELLOW": return dark ? R.style.Golden_Yellow_AppTheme_Dark : R.style.Golden_Yellow_AppTheme;
            case "ORANGE": return dark ? R.style.Orange_AppTheme_Dark : R.style.Orange_AppTheme;
            case "RED": return dark ? R.style.Red_AppTheme_Dark : R.style.Red_AppTheme;
            default: return dark ? R.style.Blue_AppTheme_Dark : R.style.Blue_AppTheme;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sharedPreferences = getSharedPreferences(getString(R.string.SHARED_PREFERENCES_APP_PROCESS), MODE_PRIVATE);
        setTheme(selectedTheme(this, sharedPreferences));
        super.onCreate(savedInstanceState);
        LanguageHelper.setLocale(this, LanguageHelper.getCurrentLocalePref(this));

        setContentView(R.layout.activity_main);
        MyMethods.applyInsets(this, true);
        updates = new PlayUpdates(this, BuildConfig.DEBUG ? null : AppUpdateManagerFactory.create(this));

        //*Finding IDs
        activityHeaderTextview = findViewById(R.id.activity_header_title_text_view_id);
        bottomNavigationView = findViewById(R.id.bottom_navigation_view_id);

        drawerLayout = findViewById(R.id.drawer_layout_id);
        navigationView = findViewById(R.id.side_navigation_view_id);
        drawerLayout.setDrawerTitle(GravityCompat.START, getString(R.string.open_drawer));
        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            private boolean opening;

            @Override public void onDrawerSlide(View panel, float offset) {
                if (!opening && offset > 0) {
                    opening = true;
                    androidx.core.view.WindowCompat.getInsetsController(getWindow(), panel)
                            .hide(androidx.core.view.WindowInsetsCompat.Type.ime());
                }
                if (offset == 0) opening = false;
            }
        });
        drawerButton = findViewById(R.id.drawer_button_id);
        darkLightToggle = findViewById(R.id.dark_light_toggle_button_id);

        sideNavTextViewAppVersion = navigationView.getHeaderView(0).findViewById(R.id.side_nav_app_version_textview_id);
        sideNavTextViewAppVersion.setText(getString(R.string.version_format, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));
        sideNavTextViewAppVersion.setVisibility(View.VISIBLE);

        themeTransition = new ViewModelProvider(this).get(ThemeTransition.class);
        darkLightToggle.setSaveEnabled(false);
        darkLightToggle.setContentDescription(getString(nightTheme() ? R.string.switch_light : R.string.switch_dark));
        transition = themeTransition.reveal(this, darkLightToggle, nightTheme());
        // A tap before the JSON has loaded must not silently skip the switch animation.
        darkLightToggle.setOnClickListener(view -> {
            if (getSupportFragmentManager().isStateSaved()) return;
            if (darkLightToggle.getComposition() != null || !ThemeTransition.motionEnabled(this)) {
                toggleMode();
            } else {
                darkLightToggle.setEnabled(false);
                darkLightToggle.addLottieOnCompositionLoadedListener(composition -> {
                    if (!isDestroyed() && !isFinishing()) toggleMode();
                });
            }
        });

        if (savedInstanceState == null) {
            String word = getIntent().getStringExtra(EXTRA_ENTRY);
            selectFragment(word == null ? new TranslationFragment()
                    : TranslationFragment.forSavedWord(word, true), true, "BDictionary");
            bottomNavigationView.setSelectedItemId(R.id.bottom_nav_translate);
        } else {
            activityHeaderTextview.setText(getSupportFragmentManager().findFragmentById(R.id.fragment_layout_id)
                    instanceof PreferenceScreenFragment ? getString(R.string.nav_drawer_settings)
                    : savedInstanceState.getCharSequence("title"));
            home = savedInstanceState.getBoolean("home");
            bottomNavigationView.setVisibility(home ? View.VISIBLE : View.GONE);
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else if (!home) {
                    bottomNavigationView.setSelectedItemId(R.id.bottom_nav_translate);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.bottom_nav_favourites) {
                selectFragment(new FavouritesFragment(), true, "BDictionary");
            } else if (itemId == R.id.bottom_nav_translate) {
                selectFragment(new TranslationFragment(), true, "BDictionary");
            } else if (itemId == R.id.bottom_nav_history) {
                selectFragment(new HistoryFragment(), true, "BDictionary");
            }
            return true;
        });

        drawerButton.setOnClickListener(view -> drawerLayout.openDrawer(GravityCompat.START)); //*Open the side navigation drawer

        navigationView.setNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_drawer_home_id) {
                bottomNavigationView.setSelectedItemId(R.id.bottom_nav_translate);
            } else if (itemId == R.id.nav_drawer_idioms_id) {
                selectFragment(PhraseFragment.create(Source.IDIOMS), false, getString(R.string.nav_drawer_idioms));
            } else if (itemId == R.id.nav_drawer_proverbs_id) {
                selectFragment(PhraseFragment.create(Source.PROVERBS), false, getString(R.string.nav_drawer_proverbs));
            } else if (itemId == R.id.nav_drawer_prepositions_id) {
                selectFragment(PhraseFragment.create(Source.PREPOSITIONS), false, getString(R.string.nav_drawer_prepositions));
            } else if (itemId == R.id.nav_drawer_developer_info_id) {
                selectFragment(new DeveloperContactFragment(), false, getString(R.string.nav_drawer_developer_info));
            } else if (itemId == R.id.nav_drawer_settings_id) {
                selectFragment(new PreferenceScreenFragment(), false, getString(R.string.nav_drawer_settings));
            } else if (itemId == R.id.nav_drawer_copyright_id) {
                MyMethods.simpleMaterialDialogue(this, R.drawable.ic_round_copyright_24, R.string.copyright_notice, R.string.copyright_notice_app_dialog);
            } else if (itemId == R.id.nav_drawer_disclaimer_id) {
                MyMethods.simpleMaterialDialogue(this, R.drawable.ic_round_history_edu_24, R.string.nav_drawer_disclaimer, R.string.disclaimer_app_dialog);
            } else if (itemId == R.id.nav_drawer_quiz_id) {
                selectFragment(new QuizFragment(), false, getString(R.string.nav_drawer_quiz));
            }
            return true;
        });

    }

    public void openSavedWord(String word, boolean fromFavourites) {
        if (getSupportFragmentManager().isStateSaved()) return;
        // Mark the tab directly so its listener does not first create an empty search screen.
        bottomNavigationView.getMenu().findItem(R.id.bottom_nav_translate).setChecked(true);
        navigationView.setCheckedItem(R.id.nav_drawer_home_id);
        selectFragment(TranslationFragment.forSavedWord(word, fromFavourites), true, "BDictionary");
    }

    public void selectFragment(Fragment fragment, boolean homeFragment, String title) {

        activityHeaderTextview.setText(title);

        // Close the drawer if it is open
        if (drawerLayout.isOpen()) {
            drawerLayout.close();
        }

        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.anime_fade_in, R.anim.anime_fade_out)
                .replace(R.id.fragment_layout_id, fragment)
                .commit();

        // Hide the BottomNavigationView if it's not the home fragment
        if (!homeFragment) {
            bottomNavigationView.animate()
                    .alpha(0.0f)
                    .setDuration(200)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .setListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            super.onAnimationEnd(animation);
                            bottomNavigationView.setVisibility(View.GONE);
                        }
                    })
                    .start();
        } else {
            bottomNavigationView.animate()
                    .alpha(1.0f)
                    .setDuration(200)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .setListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationStart(Animator animation) {
                            super.onAnimationStart(animation);
                            bottomNavigationView.setVisibility(View.VISIBLE);
                        }
                    })
                    .start();
        }

        home = homeFragment;
    }

    private boolean nightTheme() {
        // Retrieve the current theme state from shared preferences
        return sharedPreferences.getBoolean(getString(R.string.THEME_STATE), true);
    }

    private void toggleMode() {
        if (getSupportFragmentManager().isStateSaved()) {
            darkLightToggle.setEnabled(true);
            return;
        }
        boolean dark = nightTheme();
        darkLightToggle.setEnabled(false);
        themeTransition.capture(this, darkLightToggle, dark);
        sharedPreferences.edit().putBoolean(getString(R.string.THEME_STATE), !dark).apply();
        recreate();
    }

    public void changePalette(String color) {
        if (getSupportFragmentManager().isStateSaved()) return;
        themeTransition.capture(this, null, nightTheme());
        sharedPreferences.edit().putString(getString(R.string.SELECTED_THEME_COLOR), color).apply();
        recreate();
    }

    public void checkForUpdates() {
        updates.check(true);
    }

    @Override protected void onResume() {
        super.onResume();
        updates.resume();
    }

    @Override protected void onPause() {
        updates.pause();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (transition != null) transition.cancel();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        out.putCharSequence("title", activityHeaderTextview.getText());
        out.putBoolean("home", home);
        super.onSaveInstanceState(out);
    }
}
