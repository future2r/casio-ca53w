/// Simulation of the CASIO CA-53W-1 calculator watch.
module name.ulbricht.casio.ca53w {
    requires javafx.controls;
    // javax.sound.sampled for the buzzer
    requires java.desktop;
    // java.util.prefs for the settings
    requires java.prefs;

    // Only the JavaFX launcher needs access, to create the application class
    exports name.ulbricht.casio.ca53w to javafx.graphics;
}
