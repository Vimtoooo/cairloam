import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.JsonValue;
import java.io.*;
import java.nio.file.*;

/** Packaged M2 out-and-back check. Inputs advance four fixed simulation ticks per frame. */
final class RidgeReplay {
    final JsonValue fixture;
    final Path report;
    final StringBuilder intervals = new StringBuilder();
    final int[] stops = {-17, 102, -17};
    final boolean cull = Boolean.getBoolean("cairloam.cull");
    long previousFrame, skipped;
    int stop, frames;
    boolean arrived, spawnEvicted, mined, inspectGrazer;

    RidgeReplay(JsonValue fixture, Path report) {
        this.fixture = fixture;
        this.report = report;
    }

    void move(TripDesktop game) {
        long now = System.nanoTime();
        if (previousFrame != 0) intervals.append(now - previousFrame).append('\n');
        previousFrame = now;
        if (++frames > 1600) throw new IllegalStateException("Route stalled at " + game.world.x);
        var world = game.world;
        double target = stops[stop] + .5;
        for (int i = 0; i < 4; i++) {
            double dx = Math.clamp(target - world.x, -5.0/60, 5.0/60);
            world.move(dx, 0, dx != 0 && world.blocked(world.x + dx, world.y, world.z));
        }
        game.yaw = stop == 2 ? Math.PI : 0;
        game.updateCamera();
        if (!mined && stop == 1 && world.x >= -2) {
            var ore = world.resources.get(0);
            game.camera.lookAt(ore.x()+.5f, ore.y()+1, ore.z()+.5f);
            game.camera.update();
            TripReplay.check(ore.equals(game.edit(false, world.lastIntent+1)) && world.bag.count(TripWorld.AMBER) == 1, "Route mining ray missed");
            mined = true;
            game.updateCamera();
        }
        if (stop == 1 && world.x >= 13 && world.bag.count(TripWorld.FLINT) == 0 && !world.pick) {
            mine(game, world.flintCell);
            TripReplay.check(world.bag.count(TripWorld.FLINT) == 1, "Flint collection failed");
        }
        if (stop == 1 && world.x >= 102 && !world.pick) {
            mine(game, world.glassCell);
            TripReplay.check(world.bag.count(TripWorld.RIDGEGLASS) == 0 && world.tile(world.glassCell) == TripWorld.RIDGEGLASS,
                "Bare hands removed the ridgeglass");
            world.act(world.lastIntent+1, "upgrade", null);
            mine(game, world.glassCell);
            TripReplay.check(world.pick && world.bag.count(TripWorld.RIDGEGLASS) == 1, "Pick failed to collect ridgeglass");
        }
        arrived = world.x == target && world.blocked(world.x, world.y - .001, world.z);
        if (arrived) {
            game.camera.direction.set(0,-1,0);
            game.camera.up.set(Vector3.X);
            if (inspectGrazer) {
                float gx = (float)world.grazerX();
                game.camera.up.set(Vector3.Y);
                game.camera.lookAt(gx, world.standingY(TripWorld.floor(gx), 2) + .64f, (float)TripWorld.GRAZER_Z);
            }
            game.camera.update();
        }
    }

    private void mine(TripDesktop game, TripWorld.Cell cell) {
        game.camera.lookAt(cell.x()+.5f, cell.y()+1, cell.z()+.5f);
        game.camera.update();
        TripReplay.check(cell.equals(game.edit(false, game.world.lastIntent+1)), "Mining ray missed " + cell);
        game.updateCamera();
    }

    void observe(TripDesktop game) {
        var terrain = game.terrain;
        var world = game.world;
        var occupied = terrain.column(TripWorld.floor(world.x), TripWorld.floor(world.z));
        TripReplay.check(terrain.loaded.containsKey(occupied) && terrain.loaded.size() <= Math.pow((2 * terrain.radius + 1) * world.edge / terrain.meshEdge, 2),
            "Occupied column missing or resident budget exceeded");
        if (frames == 1) {
            TripReplay.check(terrain.loaded.size() == 1, "Initial stream exceeded budget");
            TripReplay.check(TripTerrain.daylight(new int[]{1,0,0}) > TripTerrain.daylight(new int[]{-1,0,0}),
                "Opposite ridge faces received equal or reversed daylight");
        }
        var spawn = terrain.column(stops[0], 0);
        if (!terrain.loaded.containsKey(spawn)) spawnEvicted = true;
        if (!arrived) return;
        var pixel = BufferUtils.newByteBuffer(4);
        Gdx.gl.glReadPixels(Gdx.graphics.getBackBufferWidth()/2, Gdx.graphics.getBackBufferHeight()/2,
            1, 1, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, pixel);
        int r = Byte.toUnsignedInt(pixel.get(0)), g = Byte.toUnsignedInt(pixel.get(1)), b = Byte.toUnsignedInt(pixel.get(2));
        boolean shale = stop == 1;
        if (inspectGrazer) {
            TripReplay.check(r > g * 1.7 && g > b, "Grazer body missing from ridge view: " + r + "," + g + "," + b);
            inspectGrazer = false;
        } else {
            TripReplay.check(shale ? b > r && r > g : g > r && r > b, "Unexpected terrain pixel " + r + "," + g + "," + b);
            if (shale) {
                inspectGrazer = true;
                return;
            }
        }
        if (shale) TripReplay.check(spawnEvicted && world.y >= 12, "Ridge failed elevation or eviction check");
        if (stop == 0) {
            mine(game, new TripWorld.Cell(-17,6,1));
            world.selected = TripWorld.SOIL;
            game.camera.lookAt(-15.5f, 7f, 1.5f);
            game.camera.update();
            var placed = new TripWorld.Cell(-16,7,1);
            TripReplay.check(placed.equals(game.edit(true, world.lastIntent+1)) && world.tile(placed) == TripWorld.SOIL
                && world.bag.count(TripWorld.SOIL) == 0, "Failed to build across the column boundary");
        }
        stop++;
        if (stop < stops.length) return;
        try {
            world.save(game.save, () -> {});
            var restored = new TripWorld(fixture, world.seed, world.version);
            restored.load(game.save);
            TripReplay.check(restored.selected == TripWorld.SOIL && restored.tile(new TripWorld.Cell(-17,6,1)) == 0
                && restored.blocked(-15.5, 7, 1.5), "Built terrain or selected slot lost on restart");
            TripReplay.check(restored.x == world.x && restored.y == world.y && restored.z == world.z
                && restored.bag.count(TripWorld.AMBER) == 1 && restored.tile(restored.resources.get(0)) == 0, "Ridge save mismatch");
            TripReplay.check(restored.pick && restored.bag.count(TripWorld.RIDGEGLASS) == 1 && restored.tile(restored.glassCell) == 0
                && restored.health == world.health && restored.grazerPhase == world.grazerPhase, "Survival save mismatch");
            Files.writeString(report, intervals);
        } catch (IOException e) { throw new UncheckedIOException(e); }
        TripReplay.check(!cull || skipped > 0, "Culling skipped no terrain");
        System.out.println("Terrain submissions skipped: " + skipped);
        System.out.println("M2 ridge pixels, eviction, return and save passed in " + frames + " frames.");
        Gdx.app.exit();
    }
}
