import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

final class DesktopReplay {
    final JsonValue fixture, report;
    final String mode;
    final Path output;
    int stop, ticks, step;
    TripWorld.Cell previous;
    boolean checkedAmber;
    int expectedPixel;
    // Optional benchmark output. Keep file I/O outside the measured route.
    final String timingPath = System.getProperty("cairloam.frameTimes");
    final StringBuilder timings = new StringBuilder();
    long previousFrame;
    final boolean profile = Boolean.getBoolean("cairloam.profile");
    final boolean meshOrder;
    final JsonValue tickNs = TripReplay.array(), editSamples = TripReplay.array();
    long acceptedNs;
    boolean captureBefore, primed;
    TripTerrain.Build followup;
    int beforeRgb;
    java.nio.ByteBuffer profilePixels;

    void recordFrameStart() {
        if (timingPath == null || !mode.equals("run")) return;
        long now = System.nanoTime();
        if (previousFrame != 0) timings.append(now - previousFrame).append('\n');
        previousFrame = now;
    }

    int profilePixel() {
        int width = Gdx.graphics.getBackBufferWidth(), height = Gdx.graphics.getBackBufferHeight();
        if (profilePixels == null || profilePixels.capacity() != width * height * 4)
            profilePixels = com.badlogic.gdx.utils.BufferUtils.newByteBuffer(width * height * 4);
        Gdx.gl.glReadPixels(0, 0, width, height, com.badlogic.gdx.graphics.GL20.GL_RGBA,
            com.badlogic.gdx.graphics.GL20.GL_UNSIGNED_BYTE, profilePixels);
        int offset = ((height / 2 - 1) * width + width / 2 + 8) * 4;
        return (Byte.toUnsignedInt(profilePixels.get(offset)) << 16)
            | (Byte.toUnsignedInt(profilePixels.get(offset + 1)) << 8)
            | Byte.toUnsignedInt(profilePixels.get(offset + 2));
    }

    void measureVisibleEdit(TripTerrain terrain) {
        if (captureBefore) {
            beforeRgb = profilePixel();
            captureBefore = false;
        } else if (followup != null) {
            TripReplay.check(beforeRgb != profilePixel(), "Mine failed to stay visible");
            TripReplay.check(terrain.publish(followup), "Late completion invalidated the current request");
            followup = null;
        } else if (acceptedNs != 0) {
            int after = profilePixel();
            long elapsed = System.nanoTime() - acceptedNs;
            TripReplay.check(beforeRgb != after, "Accepted edit left the terrain pixel unchanged");
            var sample = new JsonValue(JsonValue.ValueType.object);
            sample.addChild("ns", new JsonValue(elapsed));
            sample.addChild("before", new JsonValue(String.format("%06x", beforeRgb)));
            sample.addChild("after", new JsonValue(String.format("%06x", after)));
            editSamples.addChild(sample);
            acceptedNs = 0;
        }
    }

    void verifyTerrainPixel() {
        if (expectedPixel == 0) return;
        var rgba = com.badlogic.gdx.utils.BufferUtils.newByteBuffer(4);
        Gdx.gl.glReadPixels(Gdx.graphics.getBackBufferWidth()/2, Gdx.graphics.getBackBufferHeight()/2,
            1, 1, com.badlogic.gdx.graphics.GL20.GL_RGBA, com.badlogic.gdx.graphics.GL20.GL_UNSIGNED_BYTE, rgba);
        int red = Byte.toUnsignedInt(rgba.get(0)), green = Byte.toUnsignedInt(rgba.get(1));
        int blue = Byte.toUnsignedInt(rgba.get(2));
        boolean visible = expectedPixel == 2 ? red > green && green > blue :
            blue > green && green > red && red < 125;
        TripReplay.check(visible, "Unexpected terrain pixel for block " + expectedPixel +
            ": " + red + "," + green + "," + blue);
        expectedPixel = 0;
    }

    DesktopReplay(JsonValue fixture, String mode, Path output) throws IOException {
        this.fixture = fixture;
        this.mode = mode;
        meshOrder = mode.equals("mesh-order");
        this.output = output;
        report = mode.equals("reopen") ? new JsonReader().parse(Files.readString(output)) :
            new JsonValue(JsonValue.ValueType.object);
    }

    void tick(TripDesktop game) {
        var world = game.world;
        var first = world.resources.get(0);
        try {
            if (mode.equals("reopen")) {
                // Render the restored scene once before completing the report.
                if (ticks++ == 0) {
                    aim(game,first,1);
                    expectedPixel = 3;
                    return;
                }
                TripReplay.check(world.tile(first) == 3 && world.tile(world.resources.get(1)) == 0,
                    "Restored rendered cells differ");
                TripReplay.check(Arrays.equals(report.require("position").asDoubleArray(),
                    new double[]{world.x,world.y,world.z}), "Restored rendered position differs");
                report.require("inventory_checkpoints").addChild(TripReplay.numbers(world.inventory()));
                finish();
                return;
            }
            var route = fixture.require("route_x");
            if (stop < route.size) {
                if (++ticks > 600) throw new IllegalStateException("Failed route stop " + stop);
                int target = route.getInt(stop);
                long start = profile ? System.nanoTime() : 0;
                boolean arrived = world.approach(target);
                if (profile) tickNs.addChild(new JsonValue(System.nanoTime() - start));
                game.updateCamera();
                game.terrain.stream();
                if (arrived) {
                    TripReplay.check(game.terrain.loaded.size() == 81, "Expected 81 visible columns");
                    ticks = 0;
                    stop++;
                }
                return;
            }
            if (!checkedAmber) {
                if (meshOrder) BoundaryReplay.verify(game, true, true);
                aim(game,first,1);
                expectedPixel = 2;
                checkedAmber = true;
                return;
            }
            if (step == 0 && report.get("coordinates") == null) {
                var coords = TripReplay.array();
                for (var row : fixture.require("coordinates"))
                    coords.addChild(TripReplay.numbers(world.address(row.getDouble("position"))));
                report.addChild("coordinates",coords);
                report.addChild("inventory_checkpoints",TripReplay.array());
            }
            var instruction = fixture.require("steps").get(step++);
            int id = instruction.getInt("intent",0);
            String action = instruction.getString("action");
            if ((profile && (action.equals("mine") || action.equals("place_in_first_mined_cell")))
                    || (meshOrder && action.equals("mine"))) {
                if (!primed) {
                    boolean mine = action.equals("mine");
                    aim(game, mine ? world.surface(instruction.require("column")) : first, mine ? 1 : 0);
                    step--;
                    primed = captureBefore = true;
                    return;
                }
                primed = false;
            }
            switch (instruction.getString("action")) {
                case "mine" -> {
                    var target = world.surface(instruction.require("column"));
                    aim(game,target,1);
                    previous = meshOrder ? checkDelayedMine(game, target, id) : game.edit(false,id);
                    TripReplay.check(target.equals(previous),"Mining ray missed resource");
                    if (meshOrder) BoundaryReplay.verify(game, false, target.equals(first));
                }
                case "retry_previous" -> world.act(id,"mine",previous);
                case "craft" -> world.act(id,"craft",null);
                case "place_inside_player" -> {
                    var occupied = new TripWorld.Cell(TripWorld.floor(world.x), TripWorld.floor(world.y),
                            TripWorld.floor(world.z));
                    world.act(id,"place",occupied);
                    TripReplay.check(world.tile(occupied) == 0 && world.bag.count(TripWorld.MASONRY) == 1,
                            "Placement inside player changed the world or inventory");
                }
                case "place_in_first_mined_cell" -> {
                    aim(game,first,0);
                    TripReplay.check(first.equals(game.edit(true,id)),"Placement ray missed mined cell");
                    if (meshOrder) {
                        BoundaryReplay.verify(game, true, false);
                        BoundaryReplay.reload(game);
                        BoundaryReplay.verify(game, true, false);
                        System.out.println("M1.4 boundary geometry and collision passed after placement and reload.");
                    }
                }
                case "save_exit_and_reopen" -> {
                    if (profile) {
                        TripReplay.check(editSamples.size == 3, "Expected three visible edits");
                        report.addChild("tick_ns", tickNs);
                        report.addChild("edits", editSamples);
                    }
                    world.save(game.save, () -> {});
                    var position = TripReplay.array();
                    for (double n : new double[]{world.x,world.y,world.z}) position.addChild(new JsonValue(n));
                    report.addChild("position",position);
                    finish();
                    return;
                }
                default -> throw new IllegalArgumentException(instruction.toString());
            }
            report.require("inventory_checkpoints").addChild(TripReplay.numbers(world.inventory()));
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    void aim(TripDesktop game, TripWorld.Cell cell, int faceHeight) {
        var camera = game.camera;
        camera.lookAt(cell.x()+.5f,cell.y()+faceHeight,cell.z()+.5f);
        camera.update();
    }

    TripWorld.Cell checkDelayedMine(TripDesktop game, TripWorld.Cell target, int id) {
        var terrain = game.terrain;
        var world = game.world;
        var key = terrain.column(target.x(), target.z());
        var delayed = terrain.prepare(key);
        if (target.equals(world.resources.get(1))) {
            double savedX = world.x;
            world.x = 112;
            terrain.stream();
            TripReplay.check(!terrain.loaded.containsKey(key), "Target column stayed loaded");
            world.act(id, "mine", target);
            world.x = savedX;
            terrain.stream();
        } else {
            TripReplay.check(target.equals(game.edit(false, id)), "Mining ray missed resource");
        }
        var current = terrain.loaded.get(key);
        followup = terrain.prepare(key);
        TripReplay.check(!terrain.publish(delayed), "Accepted an obsolete mesh");
        TripReplay.check(current != null && terrain.loaded.get(key) == current && world.tile(target) == 0,
            "Replaced current terrain or lost edit");
        return target;
    }

    void finish() throws IOException {
        if (timingPath != null && mode.equals("run"))
            Files.writeString(Path.of(timingPath), timings);
        Files.writeString(output,report.toJson(JsonWriter.OutputType.json));
        Gdx.app.exit();
    }
}
