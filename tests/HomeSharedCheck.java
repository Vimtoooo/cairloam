import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import java.nio.file.Files;
import java.nio.file.Path;

/** Two real menu windows coordinate only through disposable test signals. */
public class HomeSharedCheck extends HomeDesktopCheck {
    final boolean owner;
    boolean randomWorld;
    int expectedSeed=-9123;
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
        var game=new HomeSharedCheck(Path.of(args[0]),args[1].equals("owner"),Integer.parseInt(args[2]));
        game.randomWorld=args.length>3 && args[3].equals("random");
        new Lwjgl3Application(game,config);
    }
    boolean seen(String name) { return Files.exists(signals.resolve(name)); }
    void signal(String name) throws Exception { Files.writeString(signals.resolve(name),"ok"); }
    void join(String seat) { choose("Multiplayer"); choose("Join local host"); choose("Player " + seat); }
    void hostNew() throws Exception {
        choose("Multiplayer"); choose("Host a world");
        var seed=nameWorld("Copper");
        if (!randomWorld) {
            seed.setText("invalid");
            choose("Create meadow");
            TripReplay.check(page.equals("host") && library.list(true).entries().isEmpty(),"Accepted malformed seed");
            seed.setText("-9123");
        }
        TripReplay.check(draws==0,"Seed drawn before hosting");
        choose("Create meadow");
        if (randomWorld) {
            expectedSeed=drawnSeed;
            Files.writeString(signals.resolve("host-seed.txt"),Integer.toString(expectedSeed));
        }
        expectNote("Copper    Seed "+expectedSeed);
        choose("Player A");
    }
    void playOwner() throws Exception {
        switch(step) {
            case 0 -> { if (!seen("unavailable")) return; hostNew(); }
            case 1 -> {
                if (shared == null) return;
                TripReplay.check(shared.player==1 && Math.abs(shared.world.z)>8,"Host seat or meadow");
                prefs.volume(PlayerSettings.Option.AMBIENCE,0);
                signal("hosted");
            }
            case 2 -> {
                if (!seen("guest")) return;
                pauseShared(); expectNote("Seed "+expectedSeed); choose("Leave session"); choose("Stop hosting"); choose("Keep hosting");
                signal("away");
            }
            case 3 -> { if (!seen("mined")) return; choose("Rejoin"); choose("Player A"); }
            case 4 -> {
                if (shared==null) return;
                TripReplay.check(shared.player==1 && shared.revision==1 && shared.peerAmber==0 && shared.world.edits.containsValue(0)
                    && shared.world.bag.count(TripWorld.SOIL)==0,"Live rejoin mismatch");
                pauseShared(); choose("Leave session"); choose("Stop hosting"); choose("Save and stop hosting");
            }
            case 5 -> {
                if (!seen("disconnected")) return;
                var copper=library.list(true).entries().getFirst();
                byte[] checkpoint=Files.readAllBytes(copper.save());
                library.relocate(copper,true,false);
                library.relocate(library.deleted(true).entries().getFirst(),true,true);
                TripReplay.check(java.util.Arrays.equals(checkpoint,Files.readAllBytes(copper.save())),"Hosted restore");
                var broken=library.create("Slate",37,true);
                var metadata=broken.save().resolveSibling("world.properties");
                Files.writeString(metadata,"name=Slate");
                choose("Multiplayer"); choose("Host a world");
                expectNote("1 world unavailable");
                expectNote("Seed "+expectedSeed+"   /");
                TripReplay.check(Files.readString(metadata).equals("name=Slate") && Files.notExists(broken.save()),
                    "Host picker rewrote the unavailable world");
                choose("Copper"); choose("Player B");
            }
            case 6 -> {
                if (shared==null) return;
                TripReplay.check(shared.player==2 && shared.revision==1 && shared.world.bag.count(TripWorld.SOIL)==1,
                    "B-first reopen mismatch");
                TripReplay.check(draws==(randomWorld ? 1 : 0),"Host redrew seed");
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
            case 2 -> {
                if (!seen("hosted")) return;
                if (randomWorld) expectedSeed=Integer.parseInt(Files.readString(signals.resolve("host-seed.txt")));
                choose("Join local host"); choose("Player A");
            }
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
            case 5 -> {
                if (shared==null) return;
                TripReplay.check(prefs.ambienceGain()==1,"Host volume leaked to guest");
                pauseShared();
                expectNote("Seed "+expectedSeed);
                var session=shared;
                choose("Controls guide"); choose("Back");
                choose("Settings"); choose("Controls"); choose("Increase sensitivity");
                shared.idleFrame();
                TripReplay.check(shared==session && shared.disconnected==null && shared.prefs.sensitivity()==.0025,
                    "Shared settings lost connection or sensitivity");
                choose("Invert Y: Off");
                choose("Back"); choose("Video"); choose("Decrease field of view");
                TripReplay.check(shared.prefs.fieldOfView()==65 && shared.prefs.verticalSensitivity()<0,"Shared camera preferences");
                choose("Back"); choose("Back");
                TripReplay.check(page.equals("shared pause"),"Shared return path");
                choose("Resume");
                signal("guest");
            }
            case 6 -> {
                if (!seen("away") || shared.peerPresent) return;
                // The guest can dig the soil beneath their own feet on any fresh meadow.
                shared.pitch=-1.5;
                do {
                    shared.exchange(0,SharedDesktop.Interaction.MINE);
                    java.util.concurrent.locks.LockSupport.parkNanos(35_000_000);
                } while (shared.dig.progress>0);
                TripReplay.check(shared.revision==1 && shared.world.bag.count(TripWorld.SOIL)==1,"Guest mine failed");
                signal("mined");
            }
            case 7 -> { if (!page.equals("title")) return; signal("disconnected"); }
            case 8 -> { if (!seen("reopened")) return; join("A"); }
            case 9 -> {
                if (shared==null) return;
                TripReplay.check(shared.player==1 && shared.revision==1 && shared.peerAmber==0 && shared.world.edits.containsValue(0)
                    && shared.world.bag.count(TripWorld.SOIL)==0,"Restored A mismatch");
                signal("complete"); Gdx.app.exit();
            }
        }
        step++;
    }
    public void render() {
        renderHome();
        if (shared != null) TripReplay.check(shared.world.seed == expectedSeed && shared.world.version == TripWorld.CURRENT && shared.world.minX == -512
            && shared.world.maxX == 511, "Seed or exploration bounds changed");
        if (System.nanoTime()>deadline) throw new AssertionError("Step " + step + " on " + page);
        try { if (owner) playOwner(); else playGuest(); }
        catch (Exception ex) { throw new RuntimeException(ex); }
    }
}
