package top.acpsiam.bdictionary.fragments;

import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Locale;
import java.util.Set;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class OfflineSpeechTest {
    private final Locale bangla = Locale.forLanguageTag("bn-BD");

    @Test public void skipsOnlineAndUninstalledVoices() {
        Voice online = new Voice("remote", bangla, 500, 100, true, Set.of());
        Voice missing = new Voice("absent", bangla, 500, 100, false,
                Set.of(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED));
        Voice other = new Voice("local", Locale.US, 300, 100, false, Set.of());
        assertNull(TranslationFragment.offlineVoice(null, bangla));
        assertNull(TranslationFragment.offlineVoice(Set.of(online, missing, other), bangla));
    }

    @Test public void prefersLocalBangladeshVoiceThenOtherBanglaVoices() {
        Voice bd = new Voice("bd", bangla, 300, 100, false, Set.of());
        Voice fallback = new Voice("in", Locale.forLanguageTag("bn-IN"), 500, 100, false, Set.of());
        assertSame(bd, TranslationFragment.offlineVoice(Set.of(bd, fallback), bangla));
        assertSame(fallback, TranslationFragment.offlineVoice(Set.of(fallback), bangla));
    }
}
