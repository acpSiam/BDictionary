package com.bmarpc.acpsiam.bdictionarydev.helpers;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.bmarpc.acpsiam.bdictionarydev.activities.MainActivity;
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallErrorCode;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import java.time.Duration;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PlayUpdatesTest {
    private ActivityController<MainActivity> controller;
    private MainActivity host;
    private FakeAppUpdateManager play;
    private PlayUpdates updates;

    @Before public void create() {
        controller = Robolectric.buildActivity(MainActivity.class).create();
        host = controller.get();
        play = new FakeAppUpdateManager(host);
        updates = new PlayUpdates(host, play);
        controller.start().resume().visible().windowFocusChanged(true);
    }

    @After public void destroy() {
        updates.pause();
        controller.pause().stop().destroy();
        DictionaryStore.resetForTests();
    }

    private void settle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
    }

    private TextView notice() {
        settle();
        return host.findViewById(com.google.android.material.R.id.snackbar_text);
    }

    private void action() {
        View button = host.findViewById(com.google.android.material.R.id.snackbar_action);
        assertNotNull(button);
        button.performClick();
        settle();
    }

    @Test public void flexibleUpdateWaitsForRestartAndResumesAfterBackground() {
        play.setUpdateAvailable(99);
        updates.resume();
        assertEquals(host.getString(R.string.play_available), notice().getText().toString());
        action();
        assertTrue(play.isConfirmationDialogVisible());
        play.userAcceptsUpdate();
        assertEquals(Integer.valueOf(AppUpdateType.FLEXIBLE), play.getTypeForUpdateInProgress());
        play.downloadStarts();
        updates.pause();
        play.downloadCompletes();
        assertNull(notice());
        updates.resume();
        assertEquals(host.getString(R.string.play_ready), notice().getText().toString());
        assertFalse(play.isInstallSplashScreenVisible());
        action();
        assertTrue(play.isInstallSplashScreenVisible());
    }

    @Test public void cancellationDoesNotNagAndManualCheckCanRetry() {
        play.setUpdateAvailable(99);
        updates.resume();
        assertNotNull(notice());
        action();
        play.userRejectsUpdate();
        updates.pause();
        updates.resume();
        assertNull(notice());
        updates.check(true);
        assertNotNull(notice());
        action();
        play.userAcceptsUpdate();
        play.downloadStarts();
        play.downloadCompletes();
        assertEquals(host.getString(R.string.play_ready), notice().getText().toString());
    }

    @Test public void silentWhenCurrentOrOffline() {
        play.setUpdateNotAvailable();
        updates.resume();
        assertNull(notice());
        play.setInstallErrorCode(InstallErrorCode.ERROR_API_NOT_AVAILABLE);
        updates.check(false);
        assertNull(notice());
        updates.check(true);
        assertEquals(host.getString(R.string.play_unavailable), notice().getText().toString());
    }
}
