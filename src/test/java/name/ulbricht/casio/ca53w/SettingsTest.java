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
    void unreadableValuesGiveTheInitialState() {
        this.node.put("alarm.time", "25:99");
        assertEquals(WatchSettings.initial(ZoneOffset.UTC), this.settings.watch(ZoneOffset.UTC));
        this.node.put("alarm.time", "07:00:30");
        assertEquals(WatchSettings.initial(ZoneOffset.UTC), this.settings.watch(ZoneOffset.UTC));
    }

    @Test
    void windowSizeSurvives() {
        assertEquals(432.0, this.settings.width(432));
        this.settings.saveWindow(500, 600);
        assertEquals(500.0, this.settings.width(432));
        assertEquals(600.0, this.settings.height(518));
    }
}
