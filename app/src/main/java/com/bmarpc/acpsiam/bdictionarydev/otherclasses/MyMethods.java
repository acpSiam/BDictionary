package com.bmarpc.acpsiam.bdictionarydev.otherclasses;

import static android.content.Context.CLIPBOARD_SERVICE;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.color.MaterialColors;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import android.view.animation.AlphaAnimation;
import android.widget.Toast;

import com.bmarpc.acpsiam.bdictionarydev.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MyMethods {




    public static void simpleMaterialDialogue(Context context, int drawable, int title, int message){
        new MaterialAlertDialogBuilder(context)
                .setIcon(drawable)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.okay, (dialog, which) -> dialog.dismiss())
                .create()
                .show();
    }


    public static void animateButtonVisibility(View view, int visibility) {
        if (view.getVisibility() != visibility) {
            if (visibility == View.VISIBLE) {
                AlphaAnimation fadeIn = new AlphaAnimation(0.0f, 1.0f);
                fadeIn.setDuration(300);
                view.startAnimation(fadeIn);
            } else {
                AlphaAnimation fadeOut = new AlphaAnimation(1.0f, 0.0f);
                fadeOut.setDuration(300);
                view.startAnimation(fadeOut);
            }
            view.setVisibility(visibility);
        }
    }






    public static void copyToClipboard(Context context, String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("BDictionary", text);
        clipboard.setPrimaryClip(clip);
        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show();
    }



    @SuppressWarnings("deprecation")
    public static void applyInsets(Activity activity, boolean main) {
        Window window = activity.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        View content = activity.findViewById(android.R.id.content);
        int background = MaterialColors.getColor(content, main
                ? com.google.android.material.R.attr.colorSecondaryContainer
                : com.google.android.material.R.attr.colorSurface);
        // Draw the same surface behind the transparent system bars, including Android 15+.
        content.setBackgroundColor(background);
        window.setStatusBarColor(Color.TRANSPARENT);
        boolean light = ColorUtils.calculateLuminance(background) > 0.4;
        // Android 7 has only white navigation icons.
        window.setNavigationBarColor(Build.VERSION.SDK_INT < 26 && light
                ? ColorUtils.blendARGB(background, Color.BLACK, .6f) : Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 28) window.setNavigationBarDividerColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, content);
        controller.setAppearanceLightStatusBars(light);
        controller.setAppearanceLightNavigationBars(light);
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            // DrawerLayout and its scrim fill the window. Inset each interactive area once.
            View body = main ? activity.findViewById(R.id.main_pane) : view;
            body.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            if (main) {
                View panel = activity.findViewById(R.id.drawer_panel);
                boolean rtl = ViewCompat.getLayoutDirection(panel) == ViewCompat.LAYOUT_DIRECTION_RTL;
                panel.setPadding(rtl ? 0 : safe.left, safe.top, rtl ? safe.right : 0, safe.bottom);
            }
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(content);
    }

    public static void restartActivity(Activity activity) {
        Intent intent = new Intent(activity, activity.getClass());
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.overridePendingTransition(R.anim.anime_fade_in, R.anim.anime_fade_out);
        activity.finish();
    }
}
