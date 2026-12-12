import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import java.nio.file.Files;
import java.nio.file.Path;

public class HomeDesktopCheck extends HomeDesktop {
    int frames;
    boolean reopening;
    HomeDesktopCheck(Path directory) { super(directory); }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960,600);
        config.disableAudio(true);
        var game = new HomeDesktopCheck(Path.of(args[0]));
        game.reopening = args.length > 1;
        new Lwjgl3Application(game,config);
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

    void clickButton(String text) {
        for (Actor actor : menu.rows.getChildren()) {
            if (actor instanceof TextButton b && b.getText().toString().equals(text)) {
                var point = b.localToScreenCoordinates(new com.badlogic.gdx.math.Vector2(b.getWidth()/2,b.getHeight()/2));
                menu.stage.touchDown((int)point.x,(int)point.y,0,Input.Buttons.LEFT);
                menu.stage.touchUp((int)point.x,(int)point.y,0,Input.Buttons.LEFT);
                return;
            }
        }
        throw new AssertionError("Missing button " + text);
    }

    void soloTrip() throws Exception {
        choose("Singleplayer");
        choose("Create world");
        var fields = menu.rows.getChildren().select(a -> a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextField).iterator();
        ((com.badlogic.gdx.scenes.scene2d.ui.TextField)fields.next()).setText("Fern");
        ((com.badlogic.gdx.scenes.scene2d.ui.TextField)fields.next()).setText("19");
        choose("Create and play");
        TripReplay.check(solo.lookSensitivity == .002 * 1.25,"Solo sensitivity");
        TripReplay.check(solo.world.version==TripWorld.STRATA,"New solo world used old terrain");
        var landmark = solo.world.landscape.at(-151,93);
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
        TripReplay.check(solo.world.landscape.at(-151,93).equals(landmark),"Same seed changed terrain");
        TripReplay.check(!first.equals(solo.save) && solo.world.bag.count(TripWorld.AMBER)==0,"Same seed shared progress");
        pauseSolo(); choose("Save and return to title");
        try (var channel = java.nio.channels.FileChannel.open(first.resolveSibling("world.save.lock"),
                 java.nio.file.StandardOpenOption.WRITE); var lock = channel.lock()) {
            enterSolo(library.list(false).stream().filter(w -> w.save().equals(first)).findFirst().orElseThrow());
            TripReplay.check(solo == null && page.equals("Singleplayer"),"Locked world opened");
        }
        var legacy = directory.resolve("ridge-19.save");
        try (var stream = TripWorld.class.getResourceAsStream("/m1-trip.json")) {
            var old = new TripWorld(new com.badlogic.gdx.utils.JsonReader().parse(stream),19,2);
            old.mine(old.resources.get(0));
            old.save(legacy, () -> {});
        }
        soloMenu(); choose("Ridge 19");
        TripReplay.check(solo.world.version==2 && solo.world.bag.count(TripWorld.AMBER)==1,"Legacy progress missing");
        TripReplay.check(solo.survivalHint().contains("X 14"),"Legacy flint missing");
        solo.world.mine(solo.world.flintCell);
        solo.world.equip(TripWorld.FLINT);
        solo.world.act(solo.world.lastIntent+1,"drop",null);
        TripReplay.check(solo.survivalHint().contains("F collects") && !solo.survivalHint().contains("X 16"),
            "Legacy expedition advertised a nonexistent second seam");
        pauseSolo(); choose("Save and return to title");
    }

    void renderHome() { super.render(); }

    public void render() {
        renderHome();
        if (++frames == 120) {
            if (reopening) {
                TripReplay.check(lookScale == 1.25 && Gdx.graphics.isFullscreen(),"Settings lost on restart");
                choose("Settings"); choose("Display: Fullscreen");
                TripReplay.check(!Gdx.graphics.isFullscreen(),"Could not restore windowed mode");
                Gdx.app.exit();
                return;
            }
            String capture = System.getProperty("cairloam.titleCapture");
            if (capture != null) {
                var pix = com.badlogic.gdx.graphics.Pixmap.createFromFrameBuffer(0,0,
                    Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
                com.badlogic.gdx.graphics.PixmapIO.writePNG(Gdx.files.absolute(capture),pix,6,true);
                pix.dispose();
            }
            TripReplay.check(page.equals("title") && !Files.exists(directory),"Title created a world");
            clickButton("Singleplayer");
            TripReplay.check(page.equals("Singleplayer"),"Title mouse navigation");
            menu.stage.keyDown(Input.Keys.ESCAPE);
            menu.stage.keyDown(Input.Keys.DOWN);
            menu.stage.keyDown(Input.Keys.ENTER);
            TripReplay.check(page.equals("Multiplayer"),"Title keyboard navigation");
            menu.stage.keyDown(Input.Keys.ESCAPE);
            choose("Settings");
            choose("Increase sensitivity");
            choose("Display: Windowed");
            TripReplay.check(lookScale == 1.25 && Gdx.graphics.isFullscreen(),"Settings not applied");
            choose("Back");
            TripReplay.check(page.equals("title"),"Return to title");
            try { soloTrip(); }
            catch (Exception ex) { throw new RuntimeException(ex); }
            Gdx.app.exit();
        }
    }
}
