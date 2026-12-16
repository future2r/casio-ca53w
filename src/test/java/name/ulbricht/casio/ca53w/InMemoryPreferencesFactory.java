package name.ulbricht.casio.ca53w;

import java.util.prefs.Preferences;
import java.util.prefs.PreferencesFactory;

/// A [PreferencesFactory] that keeps the preference trees in memory, so tests never touch the real
/// user preferences. Activated with `-Djava.util.prefs.PreferencesFactory` (see `test.jvm.options`
/// in the POM).
public final class InMemoryPreferencesFactory implements PreferencesFactory {

    private static final Preferences USER_ROOT = new InMemoryPreferences(null, "");
    private static final Preferences SYSTEM_ROOT = new InMemoryPreferences(null, "");

    /// Created by [Preferences] through reflection.
    public InMemoryPreferencesFactory() {
    }

    @Override
    public Preferences userRoot() {
        return USER_ROOT;
    }

    @Override
    public Preferences systemRoot() {
        return SYSTEM_ROOT;
    }
}
