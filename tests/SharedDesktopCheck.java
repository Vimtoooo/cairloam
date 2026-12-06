import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.BufferUtils;
import java.io.*;
import java.nio.file.Path;
import java.lang.reflect.Proxy;
import java.nio.file.Files;

/** Two JVMs drive normal graphical inputs and inspect the displayed meadow independently. */
public class SharedDesktopCheck extends SharedDesktop {
    private final Path signals;
    private final long deadline = System.nanoTime() + 40_000_000_000L;
    private boolean click, back, westSent, eastSent;
    private int amberPixel;

    SharedDesktopCheck(int port, Path signals) { super(port); this.signals = signals; }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(640,480);
        config.disableAudio(true);
        config.setIdleFPS(30);
        new Lwjgl3Application(new SharedDesktopCheck(Integer.parseInt(args[0]),Path.of(args[1])),config);
    }

    public void create() {
        super.create();
        var original = Gdx.input;
        Gdx.input = (Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isCursorCatched" -> true;
                case "isButtonJustPressed" -> click && args[0].equals(Input.Buttons.LEFT);
                case "isKeyPressed" -> back && args[0].equals(Input.Keys.S);
                case "getDeltaX", "getDeltaY" -> 0;
                default -> method.invoke(original,args);
            });
    }

    private int terrainPixel() {
        var pixel = BufferUtils.newByteBuffer(4);
        Gdx.gl.glReadPixels(Gdx.graphics.getBackBufferWidth()/2+8, Gdx.graphics.getBackBufferHeight()/2,
            1,1,GL20.GL_RGBA,GL20.GL_UNSIGNED_BYTE,pixel);
        return (pixel.get(0)&255)<<16 | (pixel.get(1)&255)<<8 | pixel.get(2)&255;
    }

    private boolean seen(String event) { return Files.exists(signals.resolve(event)); }
    private void mark(String event) {
        try { Files.writeString(signals.resolve(event),""); }
        catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    public void render() {
        if (System.nanoTime() > deadline)
            throw new AssertionError("Player " + player + " timed out at revision " + revision);
        click = false;
        if (!westSent && seen("ready"+player)) {
            // Freeze each rendered view until both have seen the intact target.
            if (!seen("ready1") || !seen("ready2")) return;
            click = true; westSent = true;
        }
        if (revision == 1 && world.bag.count(TripWorld.AMBER) == 0 && !eastSent && seen("changed1") && seen("changed2")) {
            double dx = .5 - world.x, dz = 1.5 - world.z;
            yaw = Math.atan2(dz, dx);
            pitch = Math.atan2(-1.61, Math.hypot(dx,dz));
            click = true; eastSent = true;
        }
        back = player == 1 && revision == 2 && world.z > -1.5;
        super.render();
        int pixel = terrainPixel();
        if (revision == 0 && peerPresent && (pixel >> 16) > 180 && (pixel & 255) < 85) {
            amberPixel = pixel;
            if (!seen("ready"+player)) mark("ready"+player);
        }
        if (westSent && revision == 1 && !seen("changed"+player) && amberPixel != 0 && pixel != amberPixel) {
            TripReplay.check(world.tile(world.resources.get(0)) == 0 && world.tile(world.resources.get(1)) == TripWorld.AMBER,
                "Wrong seam edit");
            TripReplay.check((pixel >> 16) < 160 && (pixel & 255) < 140, "Unexpected exposed terrain pixel " + pixel);
            TripReplay.check(world.bag.count(TripWorld.AMBER) + peerAmber == 1 && world.bag.count(TripWorld.SOIL) == 0, "Incorrect authoritative awards");
            mark("changed"+player);
        }
        if (revision == 2) {
            TripReplay.check(world.tile(world.resources.get(1)) == 0 && world.bag.count(TripWorld.AMBER) == 1 && peerAmber == 1,
                "Second seam or pack mismatch");
            if (player == 2 && peerZ < -1.35 && world.z == -.5) {
                mark("moved"); Gdx.app.exit();
            }
            if (player == 1 && seen("moved") && !peerPresent) Gdx.app.exit();
        }
    }
}
