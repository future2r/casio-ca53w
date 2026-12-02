package name.ulbricht.casio.ca53w;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

import name.ulbricht.casio.ca53w.watch.Buzzer;

/// The piezo buzzer of the watch: square wave beeps synthesized at runtime and played on a
/// background thread. The alarm repeats its pattern until it is stopped.
final class Beeper implements Buzzer {

    /// The single tone of the piezo buzzer in Hz.
    static final int TONE = 4096;

    /// Short sounds as pairs of frequency (Hz, 0 = pause) and duration (ms).
    enum Sound {
        /// Key confirmation.
        CLICK(TONE, 20),
        /// Hourly time signal: two short beeps.
        SIGNAL(TONE, 70, 0, 70, TONE, 70),
        /// Stopwatch, every ten minutes: one beep.
        ELAPSED(TONE, 120),
        /// One part of the alarm pattern: a beep and the following pause; four beeps make a burst.
        ALARM_BEEP(TONE, 60, 0, 60),
        /// The pause after a burst of the alarm.
        ALARM_PAUSE(0, 400);

        private final int[] notes;

        Sound(final int... notes) {
            this.notes = notes;
        }

        int[] notes() {
            return this.notes;
        }
    }

    private static final float RATE = 44_100;
    private static final short AMPLITUDE = 5000;
    private static final int ALARM_BEEPS = 4;

    /// Line buffer and trailing silence: 50 ms.
    static final int BUFFER_FRAMES = (int) RATE / 20;

    private final BlockingQueue<Sound> queue = new LinkedBlockingQueue<>();
    private volatile boolean alarm;

    /// Creates the buzzer and starts its thread.
    Beeper() {
        Thread.ofPlatform().name("buzzer").daemon().start(this::run);
    }

    @Override
    public void click() {
        this.queue.offer(Sound.CLICK);
    }

    @Override
    public void signal() {
        this.queue.offer(Sound.SIGNAL);
    }

    @Override
    public void elapsed() {
        this.queue.offer(Sound.ELAPSED);
    }

    @Override
    public void alarm(final boolean on) {
        this.alarm = on;
        if (on) {
            this.queue.clear();
        }
    }

    private void run() {
        final var format = new AudioFormat(RATE, 16, 1, true, false);
        try (var line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, BUFFER_FRAMES * 2);
            while (true) {
                if (this.alarm) {
                    playAlarm(line);
                    continue;
                }
                final var sound = this.queue.poll(20, TimeUnit.MILLISECONDS);
                if (sound != null) {
                    play(line, synthesize(sound, true));
                }
            }
        } catch (final LineUnavailableException | IllegalArgumentException e) {
            System.err.println("No sound: " + e.getMessage());
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /// Plays the alarm pattern in short parts, so that it stops soon after it is switched off.
    private void playAlarm(final SourceDataLine line) {
        final var beep = synthesize(Sound.ALARM_BEEP, false);
        final var pause = synthesize(Sound.ALARM_PAUSE, false);
        line.start();
        while (this.alarm) {
            for (var i = 0; i < ALARM_BEEPS && this.alarm; i++) {
                line.write(beep, 0, beep.length);
            }
            if (this.alarm) {
                line.write(pause, 0, pause.length);
            }
        }
        final var silence = new byte[BUFFER_FRAMES * 2];
        line.write(silence, 0, silence.length);
        line.drain();
        line.stop();
    }

    /// Plays samples; the line runs only while there is something to play, because a started line
    /// that runs dry replays stale buffer contents with some drivers.
    private static void play(final SourceDataLine line, final byte[] samples) {
        line.start();
        line.write(samples, 0, samples.length);
        line.drain();
        line.stop();
    }

    /// Returns the 16 bit little endian samples of a sound.
    ///
    /// @param sound    the sound
    /// @param silence  whether one buffer of silence follows, so that the line buffer holds nothing
    ///                 but silence once the sound has been played
    /// @return the samples
    static byte[] synthesize(final Sound sound, final boolean silence) {
        final var notes = sound.notes();
        var total = silence ? BUFFER_FRAMES : 0;
        for (var i = 1; i < notes.length; i += 2) {
            total += (int) (RATE * notes[i] / 1000);
        }
        final var out = new byte[total * 2];
        var position = 0;
        for (var i = 0; i < notes.length; i += 2) {
            final var length = (int) (RATE * notes[i + 1] / 1000);
            final double period = notes[i] > 0 ? RATE / notes[i] : 0;
            for (var sample = 0; sample < length; sample++, position += 2) {
                final var value = period == 0 ? 0 : sample % period < period / 2 ? AMPLITUDE : (short) -AMPLITUDE;
                out[position] = (byte) value;
                out[position + 1] = (byte) (value >> 8);
            }
        }
        return out;
    }
}
