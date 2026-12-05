package com.example.myapplication.util;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Ajutor pentru afișarea edge-to-edge (obligatorie de la targetSdk 35): aplicația desenează sub
 * barele de sistem și sub tastatură, așa că trebuie să-și lase singură spațiu pentru ele.
 */
public final class WindowInsetsHelper {

    private WindowInsetsHelper() {
    }

    /**
     * Pentru ecranele cu formular: barele de sistem devin padding, iar tastatura devine margine
     * jos. Marginea micșorează view-ul, iar un ScrollView micșorat derulează singur până la
     * câmpul care are focusul, deci câmpul nu rămâne ascuns sub tastatură.
     *
     * <p>{@code root} trebuie să fie view-ul dat lui {@code setContentView()}.</p>
     */
    public static void applySystemBarsAndIme(@NonNull View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);

            int keyboard = Math.max(0, ime.bottom - bars.bottom);
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
            if (params.bottomMargin != keyboard) {
                params.bottomMargin = keyboard;
                view.setLayoutParams(params);
            }
            return insets;
        });
    }

    public static void hideKeyboard(@NonNull Activity activity) {
        View decorView = activity.getWindow().getDecorView();
        WindowCompat.getInsetsController(activity.getWindow(), decorView)
                .hide(WindowInsetsCompat.Type.ime());
    }
}
