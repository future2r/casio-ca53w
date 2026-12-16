package name.ulbricht.casio.ca53w;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import name.ulbricht.casio.ca53w.watch.WatchSettings;

/// Storing the state of the watch and the window size in the (in-memory) preferences.
class SettingsTest {

    private final Preferences node = Preferences.userRoot().node("name/ulbricht/casio-ca53w-test");
    private final Settings settings = new Settings(this.node);

    @AfterEach
    void removeNode() throws BackingStoreException {
        this.node.removeNode();
    }

    @Test
    void newWatchStartsWithTheLocalTime() {
        assertEquals(WatchSettings.initial(ZoneOffset.ofHours(1)), this.settings.watch(ZoneOffset.ofHours(1)));
    }

    @Test
    void watchStateSurvives() {
        final var state = new WatchSettings(Duration.ofSeconds(3600 * 2 + 17).plusMillis(250), true,
                LocalTime.of(21, 5), true, true, Duration.ofHours(14).plusMinutes(30), false);
        this.settings.saveWatch(state);
        assertEquals(state, new Settings(this.node).watch(ZoneOffset.UTC));
    }

    @Test
    void unreadableValuesGetTheirInitialValue() {
        final var dual = Duration.ofMinutes(90);
        this.settings.saveWatch(new WatchSettings(Duration.ofHours(5), true, LocalTime.of(21, 5), true, true, dual,
                false));
        this.node.put("alarm.time", "25:99");
        assertEquals(new WatchSettings(Duration.ofHours(5), true, LocalTime.of(7, 0), true, true, dual, false),
                this.settings.watch(ZoneOffset.UTC));
        for (final var minutes : new int[] {-1, 1440}) {
            this.node.putInt("dualtime.offset", minutes);
            assertEquals(Duration.ZERO, this.settings.watch(ZoneOffset.UTC).dualOffset());
        }
    }

    @Test
    void secondsOfTheAlarmAreDropped() {
        this.node.put("alarm.time", "08:15:30");
        assertEquals(LocalTime.of(8, 15), this.settings.watch(ZoneOffset.UTC).alarm());
    }

    @Test
    void windowSizeSurvives() {
        assertEquals(432.0, this.settings.width(432, 2000));
        this.settings.saveWindow(500, 600);
        assertEquals(500.0, this.settings.width(432, 2000));
        assertEquals(600.0, this.settings.height(518, 1000));
    }

    @Test
    void windowSizeIsLimitedToTheScreen() {
        this.settings.saveWindow(2500, 1400);
        assertEquals(1870.0, this.settings.width(432, 1870));
        assertEquals(990.0, this.settings.height(518, 990));
    }
}
