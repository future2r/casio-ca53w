package name.ulbricht.casio.ca53w;

import static org.junit.jupiter.api.Assertions.assertEquals;

import javafx.scene.Group;
import javafx.scene.layout.StackPane;

import org.junit.jupiter.api.Test;

import name.ulbricht.casio.ca53w.ui.WatchView;

/// The scale of the drawing in the window.
class CasioCa53wAppTest {

    @Test
    void drawingFillsTheWindowFromTheStart() {
        final var root = new StackPane();
        root.resize(WatchView.WIDTH * 2, WatchView.HEIGHT * 3);
        final var content = new Group();
        CasioCa53wApp.bindScale(root, content);
        assertEquals(2, content.getScaleX());
        assertEquals(2, content.getScaleY());
        root.resize(WatchView.WIDTH * 4, WatchView.HEIGHT * 3);
        assertEquals(3, content.getScaleX());
        assertEquals(3, content.getScaleY());
    }
}
