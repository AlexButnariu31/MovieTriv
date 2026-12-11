package com.example.myapplication.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.myapplication.MovieTriviaApp;

/**
 * Lucrarea pornită de WorkManager o dată pe zi: afișează notificarea „Este timpul pentru o
 * rundă de trivia!”, dacă reamintirea este încă pornită în Setări.
 */
public class ReminderWorker extends Worker {

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (MovieTriviaApp.from(context).getGamePreferences().isReminderEnabled()) {
            NotificationHelper.showReminder(context);
        }
        return Result.success();
    }
}
