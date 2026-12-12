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
    private boolean click, rightClick, back, westSent, eastSent;
    private int amberPixel, inventoryFrames;
    private boolean centered;

    private final String mode;
    private long stoppedAt;

    SharedDesktopCheck(int port, Path signals, int seat, String mode) {
        super(port, seat);
        this.signals = signals;
        this.mode = mode;
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(640,480);
        config.disableAudio(true);
        config.setIdleFPS(30);
        new Lwjgl3Application(new SharedDesktopCheck(Integer.parseInt(args[0]),Path.of(args[1]),
            Integer.parseInt(args[2]), args[3]),config);
    }

    public void create() {
        super.create();
        var original = Gdx.input;
        Gdx.input = (Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isCursorCatched" -> true;
                case "isButtonJustPressed" -> click && args[0].equals(Input.Buttons.LEFT)
                    || rightClick && args[0].equals(Input.Buttons.RIGHT);
                case "setCursorPosition" -> { centered = args[0].equals(Gdx.graphics.getWidth()/2)
                    && args[1].equals(Gdx.graphics.getHeight()/2); yield null; }
                case "isKeyJustPressed" -> (inventoryFrames < 2 && args[0].equals(Input.Keys.E)) || mode.equals("play") && revision >= 2
                    && args[0].equals(Input.Keys.NUM_1 + player + 2);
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

    private String playerState() {
        return world.x + "/" + world.y + "/" + world.z + "/" + world.hand + "/"
            + java.util.Arrays.toString(world.bag.kind) + "/" + java.util.Arrays.toString(world.bag.quantity);
    }

    private void recordOrCheck(boolean record) {
        var path = signals.resolve("state" + player);
        try {
            if (record) Files.writeString(path, playerState());
            else TripReplay.check(Files.readString(path).equals(playerState()), "Wrong recovered miner: " + playerState());
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    private void aimAtSoil(int x) {
        double dx = x + .5 - world.x, dz = .5 - world.z;
        yaw = Math.atan2(dz, dx);
        pitch = Math.atan2(-1.61, Math.hypot(dx, dz));
        click = true;
    }

    private void buildAtCamp() {
        var support = world.resources.get(0);
        var target = new TripWorld.Cell(support.x(), support.y()+1, support.z());
        click = rightClick = false;
        if (player == 1 && revision == 0 && seen("camp-ready1") && seen("camp-ready2")) aimAtSoil(-2);
        if (player == 1 && revision == 1) {
            TripReplay.check(world.bag.kind[0] == TripWorld.SOIL && world.bag.quantity[0] == 1,
                "Soil missing from the selected stack");
            double dx = target.x()+.5-world.x, dz = target.z()+.5-world.z;
            yaw = Math.atan2(dz,dx);
            pitch = Math.atan2(-1.61,Math.hypot(dx,dz));
            rightClick = true;
        }
        super.render();
        int pixel = terrainPixel();
        if (revision == 0 && peerPresent && (pixel >> 16) > 180 && (pixel & 255) < 85) {
            amberPixel = pixel;
            if (!seen("camp-ready"+player)) mark("camp-ready"+player);
        }
        if (revision != 2) return;
        TripReplay.check(world.tile(target) == TripWorld.SOIL && world.tile(support) == TripWorld.AMBER
            && world.bag.count(TripWorld.SOIL) == 0 && !world.overlaps(target),
            "Incorrect camp placement or pack");
        int red = pixel >> 16, green = (pixel >> 8) & 255, blue = pixel & 255;
        // Wait for the brown soil face, including on the first frame after rejoining.
        if (pixel == amberPixel || red < 50 || red >= 160 || red <= green || green <= blue) return;
        if (player == 2) { mark(mode.equals("visit") ? "visited" : "built"); Gdx.app.exit(); }
        else if (seen("visited")) Gdx.app.exit();
    }

    public void render() {
        if (inventoryFrames < 2) {
            super.render();
            TripReplay.check(centered && pack.open == (inventoryFrames == 0),"Shared inventory pointer");
            inventoryFrames++;
            return;
        }
        if (System.nanoTime() > deadline)
            throw new AssertionError("Player " + player + " timed out at revision " + revision);
        if (mode.equals("build") || mode.equals("visit")) { buildAtCamp(); return; }
        if (!mode.equals("play")) {
            super.render();
            recordOrCheck(false);
            TripReplay.check(revision == 4 && world.tile(world.resources.get(0)) == 0
                && world.tile(world.resources.get(1)) == 0 && world.tile(new TripWorld.Cell(1,6,0)) == 0
                && world.tile(new TripWorld.Cell(2,6,0)) == 0, "Incomplete recovered terrain");
            mark(mode + player);
            if (seen("restart1") && seen("restart2") || mode.equals("live")) Gdx.app.exit();
            return;
        }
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
        back = player == 1 && revision >= 2 && world.z > -1.5;
        if (player == 2 && revision == 2 && seen("moved")) aimAtSoil(1);
        if (player == 2 && revision == 3 && !peerPresent) aimAtSoil(2);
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
                mark("moved");
            }
        }
        if (player == 1 && revision == 3 && !back && world.hand == 3) {
            if (stoppedAt == 0) stoppedAt = System.nanoTime();
            if (System.nanoTime() - stoppedAt > 500_000_000L) {
                recordOrCheck(true);
                Gdx.app.exit();
            }
        }
        if (player == 2 && revision == 4) {
            TripReplay.check(world.hand == 4 && world.bag.kind[0] == TripWorld.AMBER
                && world.bag.kind[1] == TripWorld.SOIL && world.bag.quantity[1] == 2, "Wrong ordered pack");
            if (!seen("away")) { recordOrCheck(true); mark("away"); }
            if (seen("live1")) Gdx.app.exit();
        }
    }
}
