import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import java.nio.file.Path;
import java.io.*;
import java.util.concurrent.ThreadLocalRandom;

/** Owns the main window and switches its input between the menu and the active world. */
class HomeDesktop extends ApplicationAdapter {
    final Path directory;
    HomeMenu menu;
    private MeadowView meadow;
    String page;
    final WorldLibrary library;
    TripDesktop solo;
    private InputProcessor worldInput;

    HomeDesktop(Path directory) {
        this.directory = directory;
        library = new WorldLibrary(directory);
    }

    static void launch(Path directory) {
        var home = new HomeDesktop(directory);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Cairloam");
        config.setWindowedMode(1280,720);
        config.disableAudio(true);
        config.useVsync(true);
        config.setWindowListener(new Lwjgl3WindowAdapter() {
            public boolean closeRequested() { return home.closeRequested(); }
        });
        new Lwjgl3Application(home,config);
    }

    boolean closeRequested() {
        if (solo != null && !solo.persist()) {
            pauseSolo();
            menu.note(solo.message);
            return false;
        }
        return true;
    }

    public void create() {
        meadow = new MeadowView();
        menu = new HomeMenu();
        title();
    }

    void title() {
        page = "title";
        menu.page("CAIRLOAM",null);
        menu.button("Singleplayer",this::soloMenu);
        menu.button("Multiplayer",this::multiMenu);
        menu.button("Settings",this::settings);
        menu.button("Quit",() -> Gdx.app.exit());
    }

    void section(String heading) {
        page = heading;
        menu.page(heading,this::title);
    }

    void soloMenu() {
        section("Singleplayer");
        try {
            var worlds = library.list(false);
            var last = library.last(worlds);
            if (last != null) menu.button("Continue: " + last.name(),() -> enterSolo(last));
            menu.button("Create world",this::createSolo);
            for (var entry : worlds) {
                menu.button(entry.name(),() -> enterSolo(entry));
                menu.note(entry.detail());
            }
        } catch (IOException | IllegalArgumentException ex) { menu.note("Cannot list worlds: " + ex.getMessage()); }
        menu.button("Back",this::title);
    }

    void createSolo() {
        page = "create";
        menu.page("Create world",this::soloMenu);
        var name = menu.field("World name","");
        var seed = menu.field("Seed (optional)","");
        menu.button("Create and play",() -> {
            try {
                int value = seed.getText().isBlank() ? ThreadLocalRandom.current().nextInt()
                    : Integer.parseInt(seed.getText().strip());
                enterSolo(library.create(name.getText(),value,false));
            } catch (NumberFormatException ex) { menu.note("Enter a whole number between -2147483648 and 2147483647."); }
            catch (IOException ex) { menu.note(ex.getMessage()); }
        });
        menu.button("Back",this::soloMenu);
    }

    void enterSolo(WorldLibrary.Entry entry) {
        var game = new TripDesktop(new String[0],entry.save());
        game.exploration = entry.ridge();
        game.seed = entry.seed();
        try {
            game.create();
            game.resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
            if (!java.nio.file.Files.exists(entry.save()) && !game.persist()) throw new IOException(game.message);
            library.remember(entry);
            solo = game;
            worldInput = Gdx.input.getInputProcessor();
            page = "playing";
        } catch (IOException | RuntimeException ex) {
            game.release();
            soloMenu();
            menu.note("Could not open " + entry.name() + ": " + ex.getMessage());
        }
    }

    void pauseSolo() {
        page = "pause";
        menu.page("Paused",this::resumeSolo);
        menu.button("Resume",this::resumeSolo);
        menu.button("Save and return to title",() -> {
            if (!solo.persist()) { menu.note(solo.message); return; }
            solo.release();
            solo = null; worldInput = null;
            title();
        });
    }

    private void resumeSolo() {
        page = "playing";
        Gdx.input.setInputProcessor(worldInput);
        Gdx.input.setCursorCatched(true);
    }
    void multiMenu() { section("Multiplayer"); menu.button("Back",this::title); }
    void settings() { section("Settings"); menu.button("Back",this::title); }

    public void render() {
        if (page.equals("playing")) {
            if (!solo.pack.open && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) pauseSolo();
            else { solo.render(); return; }
        }
        meadow.draw(); menu.draw();
    }
    public void resize(int w,int h) {
        if (w > 0 && h > 0) {
            menu.stage.getViewport().update(w,h,true);
            if (solo != null) solo.resize(w,h);
        }
    }
    public void dispose() {
        if (solo != null) solo.dispose();
        menu.dispose(); meadow.dispose();
    }
}
