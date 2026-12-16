package name.ulbricht.casio.ca53w;

import java.util.EnumSet;
import java.util.function.BiConsumer;
import java.util.function.LongSupplier;

import javafx.scene.input.KeyEvent;

import name.ulbricht.casio.ca53w.ui.KeyboardMapping;
import name.ulbricht.casio.ca53w.watch.Key;
import name.ulbricht.casio.ca53w.watch.Watch;

/// Passes the keys of the mouse and the PC keyboard on to the watch and repeats `MODE/C` while it is
/// held during setting.
final class KeyInput {

    /// Holding `MODE/C` while setting repeats it after this delay ...
    static final long REPEAT_DELAY_NANOS = 600_000_000L;

    /// ... at this interval.
    static final long REPEAT_INTERVAL_NANOS = 120_000_000L;

    private final Watch watch;
    private final BiConsumer<Key, Boolean> view;
    private final LongSupplier nanoTime;
    private final EnumSet<Key> down = EnumSet.noneOf(Key.class);
    private boolean repeating;
    private long nextRepeat;

    /// Creates the input with no key held.
    ///
    /// @param watch    the watch to operate
    /// @param view     shows a key pressed (`true`) or released (`false`)
    /// @param nanoTime the time source for the repetition, [System#nanoTime()] in the application
    KeyInput(final Watch watch, final BiConsumer<Key, Boolean> view, final LongSupplier nanoTime) {
        this.watch = watch;
        this.view = view;
        this.nanoTime = nanoTime;
    }

    /// Presses a key of the watch.
    void press(final Key key) {
        this.down.add(key);
        if (key == Key.MODE) {
            // A key that stops the alarm does nothing else
            this.repeating = !this.watch.isAlarmSounding();
            this.nextRepeat = this.nanoTime.getAsLong() + REPEAT_DELAY_NANOS;
        }
        this.watch.press(key);
    }

    /// Releases a key of the watch.
    void release(final Key key) {
        this.down.remove(key);
        this.watch.release(key);
    }

    /// Releases all held keys; needed when the window loses the focus, because it then gets no more
    /// key events.
    void releaseAll() {
        for (final var key : EnumSet.copyOf(this.down)) {
            this.view.accept(key, false);
            release(key);
        }
    }

    /// Handles a pressed PC key. Key combinations such as Alt+Space belong to the system, and the
    /// repetition of the PC keyboard is ignored.
    void keyPressed(final KeyEvent event) {
        if (event.isAltDown() || event.isControlDown() || event.isMetaDown()) {
            return;
        }
        KeyboardMapping.of(event.getCode()).ifPresent(key -> {
            event.consume();
            if (!this.down.contains(key)) {
                this.view.accept(key, true);
                press(key);
            }
        });
    }

    /// Handles a released PC key.
    void keyReleased(final KeyEvent event) {
        KeyboardMapping.of(event.getCode()).ifPresent(key -> {
            event.consume();
            this.view.accept(key, false);
            release(key);
        });
    }

    /// Repeats `MODE/C` if it is held long enough while setting; call it for every frame. A sounding alarm
    /// pauses the repetition, which would stop it like a new key press.
    void repeat() {
        final var now = this.nanoTime.getAsLong();
        if (this.repeating && this.down.contains(Key.MODE) && this.watch.isSetting()
                && !this.watch.isAlarmSounding() && now - this.nextRepeat >= 0) {
            this.watch.press(Key.MODE);
            this.nextRepeat = now + REPEAT_INTERVAL_NANOS;
        }
    }
}
