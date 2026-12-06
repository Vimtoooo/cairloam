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

    void soloTrip() throws Exception {
        choose("Singleplayer");
        choose("Create world");
        var fields = menu.rows.getChildren().select(a -> a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextField).iterator();
        ((com.badlogic.gdx.scenes.scene2d.ui.TextField)fields.next()).setText("Fern");
        ((com.badlogic.gdx.scenes.scene2d.ui.TextField)fields.next()).setText("19");
        choose("Create and play");
        solo.world.mine(solo.world.resources.get(0));
        Path first = solo.save;
        pauseSolo();
        Path stage = first.resolveSibling("world.save.tmp");
        Files.createDirectory(stage);
        choose("Save and return to title");
        TripReplay.check(solo != null && page.equals("pause"),"Save failure lost world");
        Files.delete(stage);
        choose("Save and return to title");
        choose("Singleplayer");
        choose("Continue: Fern");
        TripReplay.check(solo.world.bag.count(TripWorld.AMBER)==1 && solo.world.tile(solo.world.resources.get(0))==0,"Continue lost edit");
        pauseSolo(); choose("Save and return to title");
        var second = library.create("Fern",19,false);
        enterSolo(second);
        TripReplay.check(!first.equals(solo.save) && solo.world.bag.count(TripWorld.AMBER)==0,"Same seed shared progress");
        pauseSolo(); choose("Save and return to title");
        try (var channel = java.nio.channels.FileChannel.open(first.resolveSibling("world.save.lock"),
                 java.nio.file.StandardOpenOption.WRITE); var lock = channel.lock()) {
            enterSolo(library.list(false).stream().filter(w -> w.save().equals(first)).findFirst().orElseThrow());
            TripReplay.check(solo == null && page.equals("Singleplayer"),"Locked world opened");
        }
        var legacy = directory.resolve("ridge-19.save");
        Files.copy(first,legacy);
        soloMenu(); choose("Ridge 19");
        TripReplay.check(solo.world.bag.count(TripWorld.AMBER)==1,"Legacy progress missing");
        pauseSolo(); choose("Save and return to title");
    }

    void renderHome() { super.render(); }

    public void render() {
        renderHome();
        if (++frames == 40) {
            TripReplay.check(page.equals("title") && !Files.exists(directory),"Title created a world");
            menu.stage.keyDown(Input.Keys.DOWN);
            menu.stage.keyDown(Input.Keys.ENTER);
            TripReplay.check(page.equals("Multiplayer"),"Title keyboard navigation");
            menu.stage.keyDown(Input.Keys.ESCAPE);
            choose("Settings");
            choose("Back");
            TripReplay.check(page.equals("title"),"Return to title");
            try { soloTrip(); }
            catch (Exception ex) { throw new RuntimeException(ex); }
            Gdx.app.exit();
        }
    }
}
