import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;

public final class TripDesktop extends ApplicationAdapter {
    TripWorld world;
    TripTerrain terrain;
    PerspectiveCamera camera;
    ModelBatch models;
    SpriteBatch hud;
    BitmapFont font;
    final Path save;
    final String[] args;
    DesktopReplay replay;
    RidgeReplay ridgeReplay;
    RidgeGrazer grazer;
    boolean exploration;
    int seed = 41027;
    FileChannel lockChannel;
    FileLock lock;
    String message = "";
    boolean ready;
    double yaw, pitch = -0.12, accumulator;

    TripDesktop(String[] args, Path save) { this.args = args; this.save = save; }

    public static void main(String[] args) {
        boolean seeded = args.length == 2 && args[0].equals("--seed");
        boolean interactive = args.length == 0 || seeded;
        if (!interactive && (args.length != 3 || !(args[0].equals("run") || args[0].equals("reopen")
                || args[0].equals("ridge") || args[0].equals("mesh-order"))))
            throw new IllegalArgumentException("Expected [--seed INTEGER] or run|mesh-order|ridge|reopen SAVE REPORT");
        String local = System.getenv("LOCALAPPDATA");
        Path directory = Path.of(local == null ? System.getProperty("user.home") : local, "Cairloam");
        int seed = seeded ? Integer.parseInt(args[1]) : 41027;
        Path legacy = directory.resolve("first-trip.save");
        boolean exploration = interactive ? seeded || !Files.exists(legacy) : args[0].equals("ridge");
        Path save = interactive ? (exploration ? directory.resolve("ridge-" + seed + ".save") : legacy)
            : Path.of(args[1]).toAbsolutePath();
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Cairloam");
        config.setWindowedMode(1280,720);
        config.disableAudio(true);
        config.useVsync(true);
        var game = new TripDesktop(args, save);
        game.exploration = exploration;
        game.seed = seed;
        new Lwjgl3Application(game, config);
    }

    public void create() {
        try (var source = TripDesktop.class.getResourceAsStream("/m1-trip.json")) {
            var fixture = new JsonReader().parse(source);
            world = exploration ? new TripWorld(fixture, seed, 2) : new TripWorld(fixture);
            Files.createDirectories(save.getParent());
            lockChannel = FileChannel.open(save.resolveSibling(save.getFileName()+".lock"),
                StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = lockChannel.tryLock();
            if (lock == null) throw new IOException("Another Cairloam window has this world open.");
            if (Files.exists(save)) world.load(save);
            terrain = new TripTerrain(world, fixture.require("benchmark_world").getInt("visible_radius_chunks"));
            models = new ModelBatch();
            if (exploration) grazer = new RidgeGrazer();
            hud = new SpriteBatch();
            font = new BitmapFont();
            camera = new PerspectiveCamera(70, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            camera.near = .05f;
            camera.far = 180;
            if (args.length < 3) Gdx.input.setCursorCatched(true);
            else if (exploration) ridgeReplay = new RidgeReplay(fixture, Path.of(args[2]));
            else replay = new DesktopReplay(fixture, args[0], Path.of(args[2]));
            ready = true;
            System.out.println("Graphics: " + Gdx.gl.glGetString(GL20.GL_RENDERER) + " / " + Gdx.gl.glGetString(GL20.GL_VERSION));
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    void updateCamera() {
        camera.position.set((float)world.x,(float)world.y+1.6f,(float)world.z);
        camera.direction.set((float)(Math.cos(yaw)*Math.cos(pitch)),(float)Math.sin(pitch),
            (float)(Math.sin(yaw)*Math.cos(pitch))).nor();
        camera.up.set(Vector3.Y);
        camera.normalizeUp();
        camera.update();
    }

    TripWorld.Cell edit(boolean place, int intent) {
        // Traverse crossed grid planes in order. The preceding voxel shares the hit face.
        Vector3 p = camera.position, dir = camera.direction;
        int[] cell = {TripWorld.floor(p.x), TripWorld.floor(p.y), TripWorld.floor(p.z)};
        float[] origin = {p.x,p.y,p.z}, direction = {dir.x,dir.y,dir.z};
        double[] next = new double[3], stride = new double[3];
        for (int i=0;i<3;i++) {
            stride[i] = direction[i] == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / direction[i]);
            next[i] = direction[i] == 0 ? Double.POSITIVE_INFINITY :
                (cell[i] + (direction[i] > 0 ? 1 : 0) - origin[i]) / direction[i];
        }
        while (true) {
            int axis = next[0] < next[1] ? 0 : 1;
            if (next[2] < next[axis]) axis = 2;
            if (next[axis] > 5) return null;
            var previous = new TripWorld.Cell(cell[0],cell[1],cell[2]);
            cell[axis] += direction[axis] > 0 ? 1 : -1;
            next[axis] += stride[axis];
            var hit = new TripWorld.Cell(cell[0],cell[1],cell[2]);
            if (world.tile(hit) == 0) continue;
            var target = place ? previous : hit;
            int before = world.tile(target);
            world.act(intent, place ? "place" : "mine", target);
            if (world.tile(target) != before) {
                message = "";
                if (replay != null && replay.profile) replay.acceptedNs = System.nanoTime();
                terrain.refresh(target);
            } else if (!place && target.y() == world.minY) message = "Solid foundation.";
            else if (!place && world.needsPick(before) && !world.pick) message = "A flint pick is required.";
            else if (place) message = world.stacks[world.selected] == 0 ? "Selected stack is empty." : "No room to place here.";
            return target;
        }
    }

    private boolean key(int k) { return Gdx.input.isKeyPressed(k); }
    void play() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) Gdx.input.setCursorCatched(false);
        boolean captured = Gdx.input.isCursorCatched();
        if (captured) {
            yaw += Gdx.input.getDeltaX() * .002;
            pitch = Math.clamp(pitch - Gdx.input.getDeltaY() * .002, -1.52, 1.52);
        }
        int forward = (key(Input.Keys.W)?1:0) - (key(Input.Keys.S)?1:0);
        int right = (key(Input.Keys.D)?1:0) - (key(Input.Keys.A)?1:0);
        double speed = 5.0 / (60 * Math.max(1, Math.hypot(forward,right)));
        accumulator += Math.min(.1, Gdx.graphics.getDeltaTime());
        int previousHealth = world.health;
        while (accumulator >= 1.0/60) {
            world.move(speed*(forward*Math.cos(yaw)-right*Math.sin(yaw)),
                       speed*(forward*Math.sin(yaw)+right*Math.cos(yaw)),key(Input.Keys.SPACE));
            accumulator -= 1.0/60;
        }
        if (world.health < previousHealth) message = "Grazer hit! Step away.";
        if (world.health > previousHealth) message = "Back in the meadow. You kept your pack.";
        updateCamera();
        for (int slot = 1; slot < world.stacks.length; slot++)
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + slot - 1)) world.selected = slot;
        if (Gdx.input.justTouched() && !captured) Gdx.input.setCursorCatched(true);
        else if (captured) {
            if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) edit(false,world.lastIntent+1);
            if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) edit(true,world.lastIntent+1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.C)) world.act(world.lastIntent+1,"craft",null);
        if (exploration && Gdx.input.isKeyJustPressed(Input.Keys.U)) {
            world.act(world.lastIntent+1,"upgrade",null);
            message = world.pick ? "Flint pick equipped." : "Find pale flint in the meadow.";
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) persist();
    }

    void persist() {
        try { world.save(save, () -> {}); message = "Saved."; }
        catch (IOException ex) { message = "Save failed: " + ex.getMessage(); System.err.println(message); }
    }
    public void render() {
        if (replay != null) replay.recordFrameStart();
        updateCamera();
        if (ridgeReplay != null) ridgeReplay.move(this);
        else if (replay == null) play();
        else replay.tick(this);
        terrain.stream();
        Gdx.gl.glClearColor(.57f,.76f,.87f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        models.begin(camera);
        for (var model : terrain.loaded.values()) models.render(model);
        if (grazer != null && terrain.loaded.containsKey(terrain.column(TripWorld.floor(world.grazerX()), 2))) {
            grazer.position(world);
            models.render(grazer.model);
        }
        models.end();
        if (ridgeReplay != null) ridgeReplay.observe(this);
        if (replay != null) replay.verifyTerrainPixel();
        hud.begin();
        String objective = exploration ? survivalHint()
            : "Mine the two amber blocks near x = 0, craft once, then place the block.";
        font.draw(hud,objective,14,Gdx.graphics.getHeight()-12);
        font.draw(hud,"Ore " + world.stacks[TripWorld.AMBER] + "   Blocks " + world.stacks[TripWorld.MASONRY] + "   Milestone " + world.milestone
            + "     x " + TripWorld.floor(world.x) + "     " + message,14,Gdx.graphics.getHeight()-35);
        font.draw(hud,"WASD walk   Mouse look   Space jump   Left mine   C craft   Right place   F5 save   Esc release",14,28);
        var bar = new StringBuilder();
        for (int slot = 1; slot < world.stacks.length; slot++) {
            String label = slot + " " + TripWorld.BLOCK_NAMES[slot] + " " + world.stacks[slot];
            bar.append(slot == world.selected ? "[" + label + "]" : label).append("    ");
        }
        font.draw(hud,bar,14,52);
        if (exploration) font.draw(hud,"Health " + world.health + "/3   Flint " + world.stacks[TripWorld.FLINT]
            + "   Pick " + (world.pick ? "equipped" : "none") + "   Ridgeglass " + world.stacks[TripWorld.RIDGEGLASS]
            + "   z " + TripWorld.floor(world.z) + (world.graceTicks > 0 ? "   Recovering" : ""),
            14,Gdx.graphics.getHeight()-58);
        font.draw(hud,"+",Gdx.graphics.getWidth()/2f-4,Gdx.graphics.getHeight()/2f+5);
        hud.end();
        if (replay != null && (replay.profile || replay.meshOrder)) replay.measureVisibleEdit(terrain);
    }
    String survivalHint() {
        if (world.stacks[TripWorld.RIDGEGLASS] > 0) return world.x < 0 ? "Ridgeglass brought home." : "Bring your ridgeglass home to the meadow, west of x = 0.";
        if (world.pick) return world.tile(world.glassCell) == TripWorld.RIDGEGLASS
            ? "East ridge: mine blue ridgeglass at x = 102, z = 2. Give the grazer room."
            : "Build with ridgeglass, or mine it again with your pick.";
        if (world.stacks[TripWorld.FLINT] > 0) return "Press U to knap your flint into a pick.";
        return world.tile(world.flintCell) == TripWorld.FLINT
            ? "A pale flint seam lies east at x = 14, z = 1. Left-click it to gather flint."
            : "Mine your placed flint, then press U to make a pick.";
    }
    public void resize(int width,int height) {
        if (height < 1 || width < 1) return;
        camera.viewportWidth=width; camera.viewportHeight=height;
        hud.getProjectionMatrix().setToOrtho2D(0,0,width,height);
    }
    public void dispose() {
        if (ready && replay == null && ridgeReplay == null) persist();
        terrain.dispose(); models.dispose(); hud.dispose(); font.dispose();
        if (grazer != null) grazer.model.model.dispose();
        try { lock.release(); lockChannel.close(); }
        catch (IOException ex) { throw new UncheckedIOException(ex); }
    }
}
