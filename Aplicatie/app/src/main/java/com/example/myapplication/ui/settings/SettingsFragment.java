package com.example.myapplication.ui.settings;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.data.local.GamePreferences;
import com.example.myapplication.util.NotificationHelper;
import com.example.myapplication.util.ReminderScheduler;
import com.google.android.material.snackbar.Snackbar;

/**
 * Setările (taskul 42), salvate automat de PreferenceFragmentCompat în SharedPreferences, cu
 * aceleași chei ca {@link GamePreferences}:
 *
 * <ul>
 *   <li>dificultatea (durata temporizatorului) și sunetul se citesc la începutul fiecărui joc;</li>
 *   <li>tema se aplică imediat ({@link AppCompatDelegate#setDefaultNightMode});</li>
 *   <li>reamintirea zilnică pornește sau oprește lucrarea din WorkManager; pe Android 13+ cere
 *   întâi permisiunea POST_NOTIFICATIONS.</li>
 * </ul>
 */
public class SettingsFragment extends PreferenceFragmentCompat {

    @Nullable
    private SwitchPreferenceCompat reminder;

    /** Răspunsul la cererea permisiunii pentru notificări. */
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    enableReminder();
                } else {
                    showPermissionDenied();
                }
            });

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        ListPreference theme = findPreference(GamePreferences.KEY_THEME);
        if (theme != null) {
            theme.setOnPreferenceChangeListener((preference, value) -> {
                AppCompatDelegate.setDefaultNightMode(GamePreferences.nightModeFor((String) value));
                return true;
            });
        }

        reminder = findPreference(GamePreferences.KEY_REMINDER_ENABLED);
        if (reminder != null) {
            reminder.setOnPreferenceChangeListener((preference, value) -> {
                if (!(Boolean) value) {
                    ReminderScheduler.cancel(requireContext());
                    return true;
                }
                if (needsNotificationPermission()) {
                    // comutatorul rămâne oprit până când utilizatorul acceptă permisiunea
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
                    return false;
                }
                ReminderScheduler.schedule(requireContext());
                return true;
            });
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // lista derulează pe sub bara de navigare, dar ultimul rând rămâne deasupra ei
        RecyclerView list = getListView();
        list.setClipToPadding(false);
        int bottom = list.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(list, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), bottom + bars.bottom);
            return insets;
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // utilizatorul poate opri notificările din setările telefonului cât aplicația e închisă
        if (reminder != null && reminder.isChecked()
                && !NotificationHelper.canPostNotifications(requireContext())) {
            reminder.setChecked(false);
            ReminderScheduler.cancel(requireContext());
        }
    }

    private boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationHelper.canPostNotifications(requireContext());
    }

    private void enableReminder() {
        if (reminder != null) {
            reminder.setChecked(true);
        }
        ReminderScheduler.schedule(requireContext());
    }

    /** Fără permisiune: explicația și o scurtătură spre setările de notificări ale aplicației. */
    private void showPermissionDenied() {
        Context context = requireContext();
        Snackbar.make(requireView(), R.string.settings_reminder_denied, Snackbar.LENGTH_LONG)
                .setAction(R.string.action_open_settings, v -> startActivity(
                        new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName())))
                .show();
    }
}
