import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import java.nio.file.Files;
import java.nio.file.Path;

public class HomeDesktopCheck extends HomeDesktop {
    int frames;
    HomeDesktopCheck(Path directory) { super(directory); }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960,600);
        config.disableAudio(true);
        new Lwjgl3Application(new HomeDesktopCheck(Path.of(args[0])),config);
    }

    void choose(String text) {
        for (Actor actor : menu.rows.getChildren()) {
            if (actor instanceof TextButton b && b.getText().toString().equals(text)) {
                menu.stage.setKeyboardFocus(b);
                menu.stage.keyDown(Input.Keys.ENTER);
                return;
            }
        }
        throw new AssertionError("Missing action " + text + " on " + page);
    }

    public void render() {
        super.render();
        if (++frames == 40) {
            TripReplay.check(page.equals("title") && !Files.exists(directory),"Title created a world");
            menu.stage.keyDown(Input.Keys.DOWN);
            menu.stage.keyDown(Input.Keys.ENTER);
            TripReplay.check(page.equals("Multiplayer"),"Title keyboard navigation");
            menu.stage.keyDown(Input.Keys.ESCAPE);
            choose("Settings");
            choose("Back");
            TripReplay.check(page.equals("title"),"Return to title");
            Gdx.app.exit();
        }
    }
}
