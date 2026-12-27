package name.ulbricht.casio.ca53w;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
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

    /// A part of a sound.
    ///
    /// @param frequency the tone in Hz, 0 for a pause
    /// @param millis    the duration
    private record Note(int frequency, int millis) {

        static Note beep(final int millis) {
            return new Note(TONE, millis);
        }

        static Note pause(final int millis) {
            return new Note(0, millis);
        }

        /// The duration in samples.
        int length() {
            return (int) (RATE * this.millis / 1000);
        }

        /// The sample of the square wave at a position; a pause is silent.
        short sample(final int position) {
            if (this.frequency == 0) {
                return 0;
            }
            final double period = RATE / this.frequency;
            return position % period < period / 2 ? AMPLITUDE : -AMPLITUDE;
        }
    }

    /// The sounds as sequences of beeps and pauses.
    enum Sound {
        /// Key confirmation.
        CLICK(Note.beep(20)),
        /// Hourly time signal: two short beeps.
        SIGNAL(Note.beep(70), Note.pause(70), Note.beep(70)),
        /// Stopwatch, every ten minutes: one beep.
        ELAPSED(Note.beep(120)),
        /// One part of the alarm pattern: a beep and the following pause; four beeps make a burst.
        ALARM_BEEP(Note.beep(60), Note.pause(60)),
        /// The pause after a burst of the alarm.
        ALARM_PAUSE(Note.pause(400));

        private final List<Note> notes;

        Sound(final Note... notes) {
            this.notes = List.of(notes);
        }
    }

    private static final float RATE = 44_100;
    private static final short AMPLITUDE = 5000;
    private static final int ALARM_BEEPS = 4;

    private static final int BYTES_PER_SAMPLE = 2;

    /// Line buffer and trailing silence: 50 ms.
    static final int BUFFER_BYTES = (int) RATE / 20 * BYTES_PER_SAMPLE;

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
        final var format = new AudioFormat(RATE, 8 * BYTES_PER_SAMPLE, 1, true, false);
        try (var line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, BUFFER_BYTES);
            while (true) {
                if (this.alarm) {
                    playAlarm(line);
                    continue;
                }
                final var sound = this.queue.poll(20, TimeUnit.MILLISECONDS);
                if (sound != null) {
                    play(line, synthesizeWithSilence(sound));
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
        final var beep = synthesize(Sound.ALARM_BEEP);
        final var pause = synthesize(Sound.ALARM_PAUSE);
        line.start();
        while (this.alarm) {
            for (var i = 0; i < ALARM_BEEPS && this.alarm; i++) {
                line.write(beep, 0, beep.length);
            }
            if (this.alarm) {
                line.write(pause, 0, pause.length);
            }
        }
        final var silence = new byte[BUFFER_BYTES];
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

    /// Returns the samples of a sound followed by one buffer of silence, so that the line buffer holds
    /// nothing but silence once the sound has been played.
    static byte[] synthesizeWithSilence(final Sound sound) {
        final var samples = synthesize(sound);
        return Arrays.copyOf(samples, samples.length + BUFFER_BYTES);
    }

    /// Returns the 16 bit little endian samples of a sound.
    static byte[] synthesize(final Sound sound) {
        final var length = sound.notes.stream().mapToInt(Note::length).sum();
        final var samples = ByteBuffer.allocate(length * BYTES_PER_SAMPLE).order(ByteOrder.LITTLE_ENDIAN);
        for (final var note : sound.notes) {
            for (var position = 0; position < note.length(); position++) {
                samples.putShort(note.sample(position));
            }
        }
        return samples.array();
    }
}
