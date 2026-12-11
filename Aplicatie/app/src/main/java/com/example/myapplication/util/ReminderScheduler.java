package com.example.myapplication.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.concurrent.TimeUnit;

/**
 * Programează notificarea zilnică de reamintire (taskul 43) cu WorkManager: o lucrare periodică
 * unică ({@code enqueueUniquePeriodicWork}), deci nu se dublează dacă este programată de mai
 * multe ori, și care supraviețuiește repornirii telefonului.
 */
public final class ReminderScheduler {

    /** Numele lucrării unice din WorkManager. */
    public static final String WORK_NAME = "daily_reminder";
    /** Ora la care apare notificarea. */
    public static final LocalTime REMINDER_TIME = LocalTime.of(18, 0);

    private ReminderScheduler() {
    }

    /** Pornește reamintirea: prima la următoarea oră {@link #REMINDER_TIME}, apoi o dată pe zi. */
    public static void schedule(@NonNull Context context) {
        long delay = delayUntilNext(REMINDER_TIME, LocalDateTime.now()).toMillis();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(ReminderWorker.class,
                1, TimeUnit.DAYS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, request);
    }

    /** Oprește reamintirea (din Setări). */
    public static void cancel(@NonNull Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    }

    /** Cât mai este până la următoarea apariție a orei {@code time}, începând de la {@code now}. */
    @NonNull
    static Duration delayUntilNext(@NonNull LocalTime time, @NonNull LocalDateTime now) {
        LocalDateTime next = now.toLocalDate().atTime(time);
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }
        return Duration.between(now, next);
    }
}
