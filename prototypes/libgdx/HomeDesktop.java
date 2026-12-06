import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import java.nio.file.Path;

/** Owns the main window and switches its input between the menu and the active world. */
class HomeDesktop extends ApplicationAdapter {
    final Path directory;
    HomeMenu menu;
    private MeadowView meadow;
    String page;

    HomeDesktop(Path directory) { this.directory = directory; }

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

    boolean closeRequested() { return true; }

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

    void soloMenu() { section("Singleplayer"); menu.button("Back",this::title); }
    void multiMenu() { section("Multiplayer"); menu.button("Back",this::title); }
    void settings() { section("Settings"); menu.button("Back",this::title); }

    public void render() { meadow.draw(); menu.draw(); }
    public void resize(int w,int h) {
        if (w > 0 && h > 0) menu.stage.getViewport().update(w,h,true);
    }
    public void dispose() { menu.dispose(); meadow.dispose(); }
}
