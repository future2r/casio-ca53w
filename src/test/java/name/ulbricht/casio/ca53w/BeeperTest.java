package name.ulbricht.casio.ca53w;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/// The synthesized sounds of the buzzer.
class BeeperTest {

    @Test
    void shortSoundsEndWithABufferOfSilence() {
        // Leaves only silence in the line buffer, even if a driver keeps looping it
        for (final var sound : Beeper.Sound.values()) {
            final var samples = Beeper.synthesize(sound, true);
            final var tail = Beeper.BUFFER_FRAMES * 2;
            for (var i = samples.length - tail; i < samples.length; i++) {
                assertEquals(0, samples[i], sound + " byte " + i);
            }
        }
    }

    @Test
    void soundsAreAudibleExceptThePause() {
        for (final var sound : Beeper.Sound.values()) {
            var audible = false;
            for (final var sample : Beeper.synthesize(sound, false)) {
                audible |= sample != 0;
            }
            assertEquals(sound != Beeper.Sound.ALARM_PAUSE, audible, sound.name());
        }
    }

    @Test
    void lengthFollowsTheDuration() {
        // 44.1 kHz, 16 bit mono: 60 ms beep and 60 ms pause
        assertEquals(2 * 2 * (44_100 * 60 / 1000), Beeper.synthesize(Beeper.Sound.ALARM_BEEP, false).length);
        assertTrue(Beeper.synthesize(Beeper.Sound.SIGNAL, false).length > Beeper.synthesize(Beeper.Sound.CLICK,
                false).length);
    }
}
