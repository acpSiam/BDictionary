package top.acpsiam.bdictionary.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.HashSet;

import top.acpsiam.bdictionary.R;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PracticeWidgetTest {
    private Context app;
    private SharedPreferences prefs;
    private String[][] words;
    private CardDeck deck;
    private static final long NOW = 1_800_000_000_000L;

    @Before public void setup() {
        app = RuntimeEnvironment.getApplication();
        prefs = app.getSharedPreferences("flashcards", 0);
        prefs.edit().clear().commit();
        words = PracticeWidget.readCards(app);
        deck = new CardDeck(prefs, 1, words);
    }

    private void grade(String grade, long time) {
        deck.act(CardDeck.SHOW, deck.serial(), time);
        deck.act(grade, deck.serial(), time);
    }

    @Test public void deckContainsUniqueBilingualPairs() {
        assertEquals(120, words.length);
        HashSet<String> seen = new HashSet<>();
        for (String[] pair : words) {
            assertTrue(seen.add(pair[0]));
            assertTrue(pair[0].matches("[a-zA-Z]+"));
            assertTrue(pair[1].matches(".*[অ-হ].*"));
        }
    }

    @Test public void againReturnsAfterTwoInterveningCards() {
        grade(CardDeck.AGAIN, NOW);
        assertEquals(words[1][0], deck.prompt());
        grade(CardDeck.KNOWN, NOW);
        assertEquals(words[2][0], deck.prompt());
        grade(CardDeck.KNOWN, NOW);
        assertEquals(words[0][0], deck.prompt());
        assertFalse(deck.revealed());
    }

    @Test public void dueWordsComeBeforeNewOnesAndIntervalsGrow() {
        long day = 86_400_000L;
        grade(CardDeck.KNOWN, NOW);
        grade(CardDeck.KNOWN, NOW + day);
        assertEquals(words[0][0], deck.prompt());
        grade(CardDeck.KNOWN, NOW + day);
        grade(CardDeck.KNOWN, NOW + 2 * day);
        assertEquals(words[1][0], deck.prompt());
        grade(CardDeck.KNOWN, NOW + 4 * day);
        // Card 2 was due on day 3, before card 0's second review on day 4.
        assertEquals(words[2][0], deck.prompt());
        grade(CardDeck.KNOWN, NOW + 4 * day);
        assertEquals(words[0][0], deck.prompt());
    }

    @Test public void staleTapCannotGradeAnotherCard() {
        grade(CardDeck.KNOWN, NOW);
        deck.act(CardDeck.SHOW, deck.serial(), NOW);
        deck.act(CardDeck.KNOWN, 1, NOW);
        assertEquals(words[1][0], deck.word());
        assertTrue(deck.revealed());
    }

    @Test public void widgetsCanBeRemovedIndependently() {
        deck.act(CardDeck.FLIP, 0, NOW);
        grade(CardDeck.KNOWN, NOW);
        var second = new CardDeck(prefs, 10, words);
        second.act(CardDeck.SHOW, 0, NOW);
        assertEquals(words[1][1], new CardDeck(prefs, 1, words).prompt());
        CardDeck.forget(prefs, 1);
        assertEquals(words[0][0], new CardDeck(prefs, 1, words).prompt());
        assertTrue(new CardDeck(prefs, 10, words).revealed());
    }

    @Test public void receiverUpdatesOnlyTheAddressedWidget() {
        var manager = android.appwidget.AppWidgetManager.getInstance(app);
        var shadow = org.robolectric.Shadows.shadowOf(manager);
        var info = new android.appwidget.AppWidgetProviderInfo();
        info.provider = new android.content.ComponentName(app, PracticeWidget.class);
        info.initialLayout = R.layout.practice_widget;
        int id = shadow.createWidget(PracticeWidget.class, info.initialLayout);
        shadow.putWidgetInfo(id, info);
        var receiver = new PracticeWidget();
        receiver.onReceive(app, new android.content.Intent("top.acpsiam.bdictionary.widget.show")
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra("serial", 0));
        View card = shadow.getViewFor(id);
        assertEquals(View.VISIBLE, card.findViewById(R.id.card_grades).getVisibility());
        assertEquals(words[0][1], ((TextView) card.findViewById(R.id.card_answer)).getText().toString());
        receiver.onDeleted(app, new int[]{id});
        assertTrue(prefs.getAll().isEmpty());
    }

    @Test public void remoteViewsSwitchFromQuestionToGrading() {
        FrameLayout parent = new FrameLayout(app);
        View screen = PracticeWidget.views(app, 1, deck).apply(app, parent);
        assertEquals(View.VISIBLE, screen.findViewById(R.id.card_show).getVisibility());
        assertEquals(View.GONE, screen.findViewById(R.id.card_grades).getVisibility());
        deck.act(CardDeck.SHOW, 0, NOW);
        PracticeWidget.views(app, 1, deck).reapply(app, screen);
        assertEquals(View.GONE, screen.findViewById(R.id.card_show).getVisibility());
        assertEquals(View.VISIBLE, screen.findViewById(R.id.card_grades).getVisibility());
        assertEquals(words[0][1], ((TextView) screen.findViewById(R.id.card_answer)).getText().toString());
    }
}
