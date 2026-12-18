package com.bmarpc.acpsiam.bdictionarydev.helpers;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;

import java.util.concurrent.TimeUnit;

/** Foreground Play checks only. The preview has no Play listing and uses a null manager. */
public final class PlayUpdates {
    private static final long REMINDER_DELAY = TimeUnit.DAYS.toMillis(1);
    private final AppCompatActivity host;
    private final AppUpdateManager manager;
    private final SharedPreferences reminders;
    private final ActivityResultLauncher<IntentSenderRequest> launcher;
    private final InstallStateUpdatedListener listener = state -> onStatus(state.installStatus());
    private boolean active, installing;
    private int generation;
    private Snackbar notification;

    public PlayUpdates(AppCompatActivity host, AppUpdateManager manager) {
        this.host = host;
        this.manager = manager;
        reminders = host.getSharedPreferences("play_reminders", Activity.MODE_PRIVATE);
        launcher = host.registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(),
                result -> {
                    int code = result.getResultCode();
                    if (code != Activity.RESULT_OK && code != Activity.RESULT_CANCELED) unavailable();
                });
    }

    public void resume() {
        if (manager == null || active) return;
        active = true;
        manager.registerListener(listener);
        check(false);
    }

    public void pause() {
        if (!active) return;
        active = false;
        generation++;
        manager.unregisterListener(listener);
        dismiss();
    }

    public void check(boolean manual) {
        if (manager == null) {
            if (manual) toast(R.string.play_preview);
            return;
        }
        if (!active || installing) return;
        int request = ++generation;
        manager.getAppUpdateInfo().addOnCompleteListener(host, task -> {
            if (!active || request != generation || installing) return;
            if (!task.isSuccessful()) {
                if (manual) unavailable();
                return;
            }
            AppUpdateInfo info = task.getResult();
            int status = info.installStatus();
            if (status == InstallStatus.DOWNLOADED) {
                ready();
            } else if (status == InstallStatus.DOWNLOADING || status == InstallStatus.PENDING
                    || status == InstallStatus.INSTALLING) {
                if (manual) toast(R.string.play_in_progress);
            } else if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                offer(info, manual);
            } else if (manual) {
                if (info.updateAvailability() == UpdateAvailability.UPDATE_NOT_AVAILABLE) {
                    toast(R.string.play_current);
                } else unavailable();
            }
        });
    }

    private void offer(AppUpdateInfo info, boolean manual) {
        int version = info.availableVersionCode();
        long now = System.currentTimeMillis();
        long age = now - reminders.getLong("time", 0);
        if (!manual && reminders.getInt("version", -1) == version && age >= 0 && age < REMINDER_DELAY) return;
        reminders.edit().putInt("version", version).putLong("time", now).apply();
        show(R.string.play_available, R.string.play_update, manual ? Snackbar.LENGTH_INDEFINITE : 12000,
                v -> {
                    if (!active) return;
                    if (!info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                            || !manager.startUpdateFlowForResult(info, launcher,
                                    AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build())) {
                        openListing(host);
                    }
                });
    }

    private void onStatus(int status) {
        if (!active) return;
        if (status == InstallStatus.DOWNLOADED) {
            generation++;
            ready();
        } else if (status == InstallStatus.FAILED || status == InstallStatus.CANCELED
                || status == InstallStatus.INSTALLED) {
            installing = false;
            dismiss();
            if (status == InstallStatus.FAILED) unavailable();
        }
    }

    private void ready() {
        show(R.string.play_ready, R.string.play_restart, Snackbar.LENGTH_INDEFINITE, v -> {
            if (!active || installing) return;
            installing = true;
            manager.completeUpdate().addOnCompleteListener(task -> {
                installing = false;
                if (active && !task.isSuccessful()) unavailable();
            });
        });
    }

    private void unavailable() {
        show(R.string.play_unavailable, R.string.play_store, 10000, v -> openListing(host));
    }

    private void show(int message, int action, int duration, View.OnClickListener click) {
        dismiss();
        View bottom = host.findViewById(R.id.bottom_navigation_view_id);
        notification = Snackbar.make(host.findViewById(android.R.id.content), message, duration);
        if (bottom.isShown()) notification.setAnchorView(bottom);
        else {
            View pane = host.findViewById(R.id.main_pane);
            android.view.ViewGroup.MarginLayoutParams params = (android.view.ViewGroup.MarginLayoutParams)
                    notification.getView().getLayoutParams();
            params.bottomMargin += pane.getPaddingBottom();
            notification.getView().setLayoutParams(params);
        }
        notification.setAction(action, click).show();
    }

    private void dismiss() {
        if (notification != null) notification.dismiss();
        notification = null;
    }

    private void toast(int message) {
        Toast.makeText(host, message, Toast.LENGTH_SHORT).show();
    }

    public static void openListing(Activity host) {
        Uri listing = Uri.parse("https://play.google.com/store/apps/details?id=" + host.getPackageName());
        Intent view = new Intent(Intent.ACTION_VIEW, listing).setPackage("com.android.vending");
        try {
            host.startActivity(view);
        } catch (ActivityNotFoundException | SecurityException noStore) {
            try {
                host.startActivity(view.setPackage(null));
            } catch (ActivityNotFoundException | SecurityException noBrowser) {
                Toast.makeText(host, R.string.contact_unavailable, Toast.LENGTH_SHORT).show();
            }
        }
    }
}
