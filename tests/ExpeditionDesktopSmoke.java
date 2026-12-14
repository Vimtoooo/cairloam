import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** Optional audio-enabled smoke test. Writes only to a fresh disposable directory. */
public class ExpeditionDesktopSmoke extends ApplicationAdapter {
    private TripDesktop game;
    private int frame;

    public static void main(String[] args) {
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960,600);
        new Lwjgl3Application(new ExpeditionDesktopSmoke(),config);
    }

    public void create() {
        try {
            Path root=Files.createTempDirectory("cairloam-smoke");
            System.out.println("Smoke directory "+root);
            game=new TripDesktop(new String[0],root.resolve("test.save"));
            game.exploration=true;
            game.create();
            game.resize(960,600);
            game.world.x=16.5;
            game.world.y=7;
            game.world.z=-21.5;
            game.yaw=-Math.PI/2;
            game.pitch=-.27;
            game.world.timeOfDay=12*TripWorld.HOUR+Math.floorMod(game.world.seed,3*TripWorld.HOUR);
            game.world.food=3;
            game.world.bag.add(TripWorld.LEAVES,2);
            System.out.println("Desktop audio "+Gdx.audio.getClass().getSimpleName());
        } catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
    }

    public void render() {
        if (frame==25) game.audio.edit(new TripWorld.Cell(16,6,-22),TripWorld.SOIL,0,game.world);
        if (frame==85) {
            if (!game.world.eat()) throw new AssertionError("Meal failed");
            game.world.z=-32;
            game.world.y=4;
        }
        game.render();
        if (frame==84 || frame==86) {
            var image=Pixmap.createFromFrameBuffer(0,0,960,600);
            PixmapIO.writePNG(Gdx.files.absolute(game.save.resolveSibling(frame+".png").toString()),image,6,true);
            image.dispose();
        }
        if (++frame==110) Gdx.app.exit();
    }

    public void dispose() { game.release(); }
}
