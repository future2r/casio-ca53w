package name.ulbricht.casio.ca53w.watch;

import java.util.ArrayList;
import java.util.List;

/// Records the sounds.
final class RecordingBuzzer implements Buzzer {

    private final List<String> sounds = new ArrayList<>();

    @Override
    public void click() {
        this.sounds.add("click");
    }

    @Override
    public void signal() {
        this.sounds.add("signal");
    }

    @Override
    public void elapsed() {
        this.sounds.add("elapsed");
    }

    @Override
    public void alarm(final boolean on) {
        this.sounds.add(on ? "alarm on" : "alarm off");
    }

    /// Returns the sounds other than clicks and forgets all.
    List<String> take() {
        final var result = this.sounds.stream().filter(sound -> !sound.equals("click")).toList();
        this.sounds.clear();
        return result;
    }

    /// Counts the clicks and forgets all.
    long clicks() {
        final var result = this.sounds.stream().filter(sound -> sound.equals("click")).count();
        this.sounds.clear();
        return result;
    }
}
