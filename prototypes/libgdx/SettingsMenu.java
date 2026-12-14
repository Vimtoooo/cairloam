import com.badlogic.gdx.Gdx;
import java.io.IOException;
import java.nio.file.Path;

/** Preserve the entry point while navigating categories, confirmations and errors. */
final class SettingsMenu {
    private final HomeMenu menu;
    private final PlayerSettings prefs;
    private final Path path;
    private Runnable previous;
    private String warning="";

    SettingsMenu(HomeMenu menu,PlayerSettings prefs,Path path) {
        this.menu=menu;
        this.prefs=prefs;
        this.path=path;
    }

    void load() {
        try {
            warning=prefs.read(WorldLibrary.read(path));
            if (!applyDisplay()) warning=(warning+" Fullscreen is unavailable on this display.").strip();
        } catch (IOException | IllegalArgumentException ex) {
            warning="Could not load settings: "+ex.getMessage();
        }
    }

    void open(Runnable back) {
        previous=back;
        categories();
    }

    private void categories() {
        menu.page("Settings",previous);
        if (!warning.isEmpty()) menu.note(warning);
        for (var group:PlayerSettings.Group.values())
            menu.button(group.label,()->category(group));
        menu.button("Back",previous);
    }

    private void category(PlayerSettings.Group group) {
        menu.page(group.label,this::categories);
        if (!warning.isEmpty()) menu.note(warning);
        for (var option:PlayerSettings.Option.values()) {
            if (option.group!=group) continue;
            if (option.step==0) {
                boolean on=prefs.enabled(option);
                String state=option==PlayerSettings.Option.FULLSCREEN ? (on?"Fullscreen":"Windowed") : (on?"On":"Off");
                menu.button(option.label+": "+state,()->adjust(option,1));
            } else {
                boolean sensitivity=option==PlayerSettings.Option.SENSITIVITY;
                String name=sensitivity?"sensitivity":"field of view";
                String value=sensitivity?Math.round(prefs.value(option)*100)+"%":Math.round(prefs.value(option))+" degrees";
                menu.note(option.label+"   "+value);
                menu.button("Decrease "+name,()->adjust(option,-1));
                menu.button("Increase "+name,()->adjust(option,1));
            }
        }
        if (group==PlayerSettings.Group.ACCESSIBILITY)
            menu.note("Reduced motion suspends bobbing and softens swings. Mining progress stays visible.");
        menu.button("Restore defaults",()->confirm(group));
        menu.button("Back",this::categories);
    }

    private void confirm(PlayerSettings.Group group) {
        Runnable cancel=()->category(group);
        menu.page("Restore defaults?",cancel);
        menu.note("Reset only "+group.label+" settings?");
        menu.button("Cancel",cancel);
        menu.button("Restore defaults",()->{
            prefs.reset(group);
            save(group);
        });
    }

    private void adjust(PlayerSettings.Option option,int direction) {
        int index=menu.focusIndex();
        prefs.adjust(option,direction);
        save(option.group);
        menu.restoreFocus(index);
    }

    private boolean applyDisplay() {
        boolean fullscreen=prefs.enabled(PlayerSettings.Option.FULLSCREEN);
        if (fullscreen==Gdx.graphics.isFullscreen()) return true;
        boolean changed=fullscreen ? Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode())
            : Gdx.graphics.setWindowedMode(1280,720);
        if (!changed) prefs.adjust(PlayerSettings.Option.FULLSCREEN,1);
        return changed;
    }

    private void save(PlayerSettings.Group group) {
        boolean available=applyDisplay();
        try {
            WorldLibrary.write(path,prefs.properties());
            warning=available?"":"That display mode is unavailable.";
        } catch (IOException ex) {
            warning="Could not save settings. Changes apply to this session. "+ex.getMessage();
        }
        category(group);
    }
}
