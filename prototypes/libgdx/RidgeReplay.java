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
    long previousFrame;
    int stop, frames;
    boolean arrived, spawnEvicted, mined;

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
            TripReplay.check(ore.equals(game.edit(false, 1)) && world.raw == 1, "Route mining ray missed");
            mined = true;
            game.updateCamera();
        }
        arrived = world.x == target && world.blocked(world.x, world.y - .001, world.z);
        if (arrived) {
            game.camera.direction.set(0,-1,0);
            game.camera.up.set(Vector3.X);
            game.camera.update();
        }
    }

    void observe(TripDesktop game) {
        var terrain = game.terrain;
        var world = game.world;
        var occupied = terrain.column(TripWorld.floor(world.x), TripWorld.floor(world.z));
        TripReplay.check(terrain.loaded.containsKey(occupied) && terrain.loaded.size() <= 81,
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
        TripReplay.check(shale ? b > r && r > g : g > r && r > b, "Unexpected terrain pixel " + r + "," + g + "," + b);
        if (shale) TripReplay.check(spawnEvicted && world.y >= 12, "Ridge failed elevation or eviction check");
        stop++;
        if (stop < stops.length) return;
        try {
            world.save(game.save, () -> {});
            var restored = new TripWorld(fixture, world.seed, 2);
            restored.load(game.save);
            TripReplay.check(restored.x == world.x && restored.y == world.y && restored.z == world.z
                && restored.raw == 1 && restored.tile(restored.resources.get(0)) == 0, "Ridge save mismatch");
            Files.writeString(report, intervals);
        } catch (IOException e) { throw new UncheckedIOException(e); }
        System.out.println("M2 ridge pixels, eviction, return and save passed in " + frames + " frames.");
        Gdx.app.exit();
    }
}
