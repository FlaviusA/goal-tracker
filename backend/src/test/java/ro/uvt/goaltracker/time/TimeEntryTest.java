package ro.uvt.goaltracker.time;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TimeEntryTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 20, 10, 0, 0);

    @Test
    void stopRoundsToNearestMinute() {
        TimeEntry e = TimeEntry.startTimer(null, null, START);
        e.stop(START.plusMinutes(24).plusSeconds(31));
        assertThat(e.getDurationMinutes()).isEqualTo(25);
        assertThat(e.isRunning()).isFalse();
    }

    @Test
    void veryShortSessionCountsAsOneMinute() {
        TimeEntry e = TimeEntry.startTimer(null, null, START);
        e.stop(START.plusSeconds(5));
        assertThat(e.getDurationMinutes()).isEqualTo(1);
    }

    @Test
    void manualEntryComputesEndTime() {
        TimeEntry e = TimeEntry.manual(null, null, START, 45);
        assertThat(e.getEndedAt()).isEqualTo(START.plusMinutes(45));
        assertThat(e.isManual()).isTrue();
        assertThat(e.isRunning()).isFalse();
    }
}
