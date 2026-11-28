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

    void recordFrameStart() {
        if (timingPath == null || !mode.equals("run")) return;
        long now = System.nanoTime();
        if (previousFrame != 0) timings.append(now - previousFrame).append('\n');
        previousFrame = now;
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
                boolean arrived = world.approach(route.getInt(stop));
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
                aim(game,first,1);
                expectedPixel = 2;
                checkedAmber = true;
                return;
            }
            if (step == 0) {
                var coords = TripReplay.array();
                for (var row : fixture.require("coordinates"))
                    coords.addChild(TripReplay.numbers(world.address(row.getDouble("position"))));
                report.addChild("coordinates",coords);
                report.addChild("inventory_checkpoints",TripReplay.array());
            }
            var instruction = fixture.require("steps").get(step++);
            int id = instruction.getInt("intent",0);
            switch (instruction.getString("action")) {
                case "mine" -> {
                    var target = world.surface(instruction.require("column"));
                    aim(game,target,1);
                    previous = game.edit(false,id);
                    TripReplay.check(target.equals(previous),"Mining ray missed resource");
                }
                case "retry_previous" -> world.act(id,"mine",previous);
                case "craft" -> world.act(id,"craft",null);
                case "place_inside_player" -> world.act(id,"place",new TripWorld.Cell(
                    TripWorld.floor(world.x),TripWorld.floor(world.y),TripWorld.floor(world.z)));
                case "place_in_first_mined_cell" -> {
                    aim(game,first,0);
                    TripReplay.check(first.equals(game.edit(true,id)),"Placement ray missed mined cell");
                }
                case "save_exit_and_reopen" -> {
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

    void finish() throws IOException {
        if (timingPath != null && mode.equals("run"))
            Files.writeString(Path.of(timingPath), timings);
        Files.writeString(output,report.toJson(JsonWriter.OutputType.json));
        Gdx.app.exit();
    }
}
