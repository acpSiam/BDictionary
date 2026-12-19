package top.acpsiam.bdictionary.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.view.View;
import android.widget.RemoteViews;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;

import top.acpsiam.bdictionary.R;
import top.acpsiam.bdictionary.activities.QuickLookupActivity;
import top.acpsiam.bdictionary.helpers.LanguageHelper;

public final class PracticeWidget extends AppWidgetProvider {
    private static final String FILE = "flashcards";
    private static final String TAP = "top.acpsiam.bdictionary.widget.";
    private static String[][] cards;

    static String[][] readCards(Context context) {
        if (cards == null) {
            ArrayList<String[]> list = new ArrayList<>();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(
                    context.getResources().openRawResource(R.raw.practice_cards), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) list.add(line.split("[|]", 2));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            cards = list.toArray(new String[0][]);
        }
        return cards;
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) render(context, manager, id, null);
    }

    @Override public void onDeleted(Context context, int[] ids) {
        for (int id : ids) CardDeck.forget(context.getSharedPreferences(FILE, 0), id);
    }

    @Override public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null || !action.startsWith(TAP)) {
            super.onReceive(context, intent);
            return;
        }
        int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager.getAppWidgetInfo(id) != null) render(context, manager, id, intent);
    }

    private void render(Context context, AppWidgetManager manager, int id, Intent tap) {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale(LanguageHelper.getCurrentLocalePref(context)));
        Context local = context.createConfigurationContext(config);
        CardDeck deck = new CardDeck(context.getSharedPreferences(FILE, 0), id, readCards(context));
        if (tap != null) {
            deck.act(tap.getAction().substring(TAP.length()), tap.getIntExtra("serial", -1),
                    System.currentTimeMillis());
        }
        manager.updateAppWidget(id, views(local, id, deck));
    }

    static RemoteViews views(Context c, int id, CardDeck deck) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.practice_widget);
        v.setTextViewText(R.id.card_prompt, deck.prompt());
        v.setTextViewText(R.id.card_answer, deck.revealed() ? deck.answer() : c.getString(R.string.practice_hint));
        v.setTextViewText(R.id.card_reverse, deck.reversed() ? "বাংলা ⇄ EN" : "EN ⇄ বাংলা");
        v.setContentDescription(R.id.card_reverse, c.getString(R.string.practice_swap));
        v.setTextViewText(R.id.card_show, c.getString(R.string.practice_reveal));
        v.setTextViewText(R.id.card_again, c.getString(R.string.practice_again));
        v.setTextViewText(R.id.card_known, c.getString(R.string.practice_known));
        v.setViewVisibility(R.id.card_show, deck.revealed() ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.card_grades, deck.revealed() ? View.VISIBLE : View.GONE);
        bind(c, v, id, deck.serial(), R.id.card_reverse, CardDeck.FLIP);
        bind(c, v, id, deck.serial(), R.id.card_show, CardDeck.SHOW);
        bind(c, v, id, deck.serial(), R.id.card_again, CardDeck.AGAIN);
        bind(c, v, id, deck.serial(), R.id.card_known, CardDeck.KNOWN);
        Intent lookup = new Intent(c, QuickLookupActivity.class).setAction(Intent.ACTION_SEND)
                .setType("text/plain").putExtra(Intent.EXTRA_TEXT, deck.word());
        v.setOnClickPendingIntent(R.id.card_lookup, PendingIntent.getActivity(c, id, lookup,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }

    private static void bind(Context c, RemoteViews views, int id, int serial, int view, String action) {
        Intent click = new Intent(c, PracticeWidget.class).setAction(TAP + action)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("serial", serial);
        views.setOnClickPendingIntent(view, PendingIntent.getBroadcast(c, id, click,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_CANCEL_CURRENT));
    }
}
