import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import java.nio.file.*;

/** Two real menu windows coordinate only through disposable test signals. */
public class HomeSharedCheck extends HomeDesktopCheck {
    final boolean owner;
    final Path signals;
    int step;
    final long deadline = System.nanoTime() + 85_000_000_000L;
    HomeSharedCheck(Path signals,boolean owner,int port) {
        super(signals.resolve(owner ? "host-data" : "guest-data"));
        this.signals=signals; this.owner=owner; this.port=port;
    }
    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(800,600); config.disableAudio(true);
        config.setIdleFPS(30);
        new Lwjgl3Application(new HomeSharedCheck(Path.of(args[0]),args[1].equals("owner"),
            Integer.parseInt(args[2])),config);
    }
    boolean seen(String name) { return java.nio.file.Files.exists(signals.resolve(name)); }
    void signal(String name) throws Exception { java.nio.file.Files.writeString(signals.resolve(name),"ok"); }
    void join(String seat) { choose("Multiplayer"); choose("Join local host"); choose("Player " + seat); }
    void hostNew() {
        choose("Multiplayer"); choose("Host a world");
        TextField seed = null;
        for (var actor : menu.rows.getChildren()) if (actor instanceof TextField field) {
            field.setText(seed == null ? "Copper" : "invalid");
            seed = field;
        }
        choose("Create meadow");
        TripReplay.check(page.equals("host"),"Accepted malformed seed");
        seed.setText("-9123");
        choose("Create meadow"); choose("Player A");
    }
    void playOwner() throws Exception {
        switch(step) {
            case 0 -> { if (!seen("unavailable")) return; hostNew(); }
            case 1 -> {
                if (shared == null) return;
                TripReplay.check(shared.player==1,"Wrong host seat");
                signal("hosted");
            }
            case 2 -> {
                if (!seen("guest")) return;
                pauseShared(); choose("Leave session"); choose("Stop hosting"); choose("Keep hosting");
                signal("away");
            }
            case 3 -> { if (!seen("mined")) return; choose("Rejoin"); choose("Player A"); }
            case 4 -> {
                if (shared==null) return;
                TripReplay.check(shared.player==1 && shared.revision==1 && shared.peerAmber==1
                    && shared.world.bag.count(TripWorld.AMBER)==0,"Live rejoin mismatch");
                pauseShared(); choose("Leave session"); choose("Stop hosting"); choose("Save and stop hosting");
            }
            case 5 -> {
                if (!seen("disconnected")) return;
                choose("Multiplayer"); choose("Host a world"); choose("Copper"); choose("Player B");
            }
            case 6 -> {
                if (shared==null) return;
                TripReplay.check(shared.player==2 && shared.revision==1 && shared.world.bag.count(TripWorld.AMBER)==1,
                    "B-first reopen mismatch");
                signal("reopened");
            }
            case 7 -> { if (!seen("complete")) return; Gdx.app.exit(); }
        }
        step++;
    }
    void playGuest() throws Exception {
        switch(step) {
            case 0 -> join("A");
            case 1 -> { if (!page.equals("Multiplayer")) return; signal("unavailable"); }
            case 2 -> { if (!seen("hosted")) return; choose("Join local host"); choose("Player A"); }
            case 3 -> {
                if (!page.equals("Multiplayer")) return;
                choose("Host a world");
                for (var actor : menu.rows.getChildren()) if (actor instanceof TextField field) {
                    field.setText("Busy port");
                    break;
                }
                choose("Create meadow"); choose("Player B");
            }
            case 4 -> { if (!page.equals("Multiplayer")) return; choose("Join local host"); choose("Player B"); }
            case 5 -> { if (shared==null) return; signal("guest"); }
            case 6 -> {
                if (!seen("away") || shared.peerPresent) return;
                shared.exchange(0,SharedDesktop.Interaction.MINE);
                TripReplay.check(shared.revision==1 && shared.world.bag.count(TripWorld.AMBER)==1,"Guest mine failed");
                signal("mined");
            }
            case 7 -> { if (!page.equals("title")) return; signal("disconnected"); }
            case 8 -> { if (!seen("reopened")) return; join("A"); }
            case 9 -> {
                if (shared==null) return;
                TripReplay.check(shared.player==1 && shared.revision==1 && shared.peerAmber==1
                    && shared.world.bag.count(TripWorld.AMBER)==0,"Restored A mismatch");
                signal("complete"); Gdx.app.exit();
            }
        }
        step++;
    }
    public void render() {
        renderHome();
        if (shared != null) TripReplay.check(shared.world.seed == -9123 && shared.world.version == TripWorld.STRATA && shared.world.minX == -512
            && shared.world.maxX == 511, "Seed or exploration bounds changed");
        if (System.nanoTime()>deadline) throw new AssertionError("Step " + step + " on " + page);
        try { if (owner) playOwner(); else playGuest(); }
        catch (Exception ex) { throw new RuntimeException(ex); }
    }
}
