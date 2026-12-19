import com.badlogic.gdx.Gdx;
import java.io.IOException;
import java.nio.file.Path;

/** Preserve the entry point while navigating categories, confirmations and errors. */
final class SettingsMenu {
    private final HomeMenu menu;
    private final PlayerSettings prefs;
    private final Path path;
    private final Runnable refreshAudio;
    private Runnable previous;
    private String warning="";

    SettingsMenu(HomeMenu menu,PlayerSettings prefs,Path path,Runnable refreshAudio) {
        this.menu=menu;
        this.prefs=prefs;
        this.path=path;
        prefs.settingsPath=path;
        this.refreshAudio=refreshAudio;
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
        if (group==PlayerSettings.Group.INTERFACE) {
            menu.note("F3   Toggle corner details during play");
            menu.note("J   Field journal    /    Pause for path details");
        }
        if (!warning.isEmpty()) menu.note(warning);
        var status=new com.badlogic.gdx.scenes.scene2d.ui.Label("",menu.skin);
        for (var option:PlayerSettings.Option.values()) {
            if (option.group!=group) continue;
            if (group==PlayerSettings.Group.AUDIO) {
                menu.volume(option.label,option.key,(int)Math.round(prefs.value(option)),percent->{
                    prefs.volume(option,percent);
                    refreshAudio.run();
                    try {
                        WorldLibrary.write(path,prefs.properties());
                        warning="";
                    } catch (IOException ex) {
                        warning="Could not save settings. Changes apply to this session.";
                    }
                    status.setText(warning);
                });
            } else if (option.step==0) {
                boolean on=prefs.enabled(option);
                String state=option==PlayerSettings.Option.FULLSCREEN ? (on?"Fullscreen":"Windowed") : (on?"On":"Off");
                menu.button(option.label+": "+state,()->adjust(option,1));
            } else {
                boolean sensitivity=option==PlayerSettings.Option.SENSITIVITY;
                boolean volume=option==PlayerSettings.Option.FLASH;
                String name=sensitivity?"sensitivity":option.label.toLowerCase(java.util.Locale.ROOT);
                String value=sensitivity?Math.round(prefs.value(option)*100)+"%":Math.round(prefs.value(option))+(volume?"%":" degrees");
                menu.note(option.label+"   "+value);
                menu.button("Decrease "+name,()->adjust(option,-1),volume?32:43);
                menu.button("Increase "+name,()->adjust(option,1),volume?32:43);
            }
        }
        if (group==PlayerSettings.Group.AUDIO) {
            menu.note("Left and right adjust the focused volume by 10%.");
            status.setWrap(true);
            menu.rows.add(status).width(302).row();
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
        if (group==PlayerSettings.Group.AUDIO) refreshAudio.run();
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
