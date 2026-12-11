package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class ReminderSchedulerTest {

    private static final LocalTime SIX_PM = LocalTime.of(18, 0);

    @Test
    public void beforeTheReminderTimeItComesTheSameDay() {
        assertEquals(Duration.ofHours(4).plusMinutes(30),
                ReminderScheduler.delayUntilNext(SIX_PM, LocalDateTime.of(2026, 12, 5, 13, 30)));
    }

    @Test
    public void afterTheReminderTimeItComesTheNextDay() {
        assertEquals(Duration.ofHours(23),
                ReminderScheduler.delayUntilNext(SIX_PM, LocalDateTime.of(2026, 12, 5, 19, 0)));
    }

    @Test
    public void exactlyAtTheReminderTimeItWaitsAFullDay() {
        assertEquals(Duration.ofDays(1),
                ReminderScheduler.delayUntilNext(SIX_PM, LocalDateTime.of(2026, 12, 31, 18, 0)));
    }
}
