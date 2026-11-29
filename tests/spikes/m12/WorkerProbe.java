import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.utils.JsonReader;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class WorkerProbe extends ApplicationAdapter {
    final String wav;
    com.badlogic.gdx.audio.Music music;
    TripTerrain terrain;
    long audioStart;

    WorkerProbe(String wav) { this.wav = wav; }

    static int[] snapshot(TripWorld world) {
        int[] heights = new int[256];
        for (int x = -16; x < 0; x++) {
            for (int z = 0; z < 16; z++) {
                int y = world.height(x, z);
                while (world.tile(new TripWorld.Cell(x, y, z)) == 0) y--;
                heights[(x+16)*16+z] = y+1;
            }
        }
        return heights;
    }

    static float[] generate(int[] heights) {
        float[] vertices = new float[256 * 6 * 3];
        int[][] corners = {{0,0}, {1,0}, {1,1}, {0,0}, {1,1}, {0,1}};
        int i = 0;
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++)
                for (int[] corner : corners) {
                    vertices[i++] = x-16+corner[0];
                    vertices[i++] = heights[x*16+z];
                    vertices[i++] = z+corner[1];
                }
        return vertices;
    }

    static TripTerrain.Build upload(TripTerrain.Build ticket, float[] vertices) {
        ticket.mesh().model.dispose();
        var builder = new ModelBuilder();
        builder.begin();
        MeshPartBuilder part = builder.part("surface", GL20.GL_TRIANGLES,
            VertexAttributes.Usage.Position, new Material());
        for (int i = 0; i < vertices.length; i += 3)
            part.index(part.vertex(vertices[i], vertices[i+1], vertices[i+2]));
        return new TripTerrain.Build(ticket.key(), ticket.revision(), new ModelInstance(builder.end()));
    }

    public void create() {
        var world = new TripWorld(new JsonReader().parse(Gdx.files.internal("m1-trip.json")));
        terrain = new TripTerrain(world, 4);
        var key = new TripTerrain.Column(-1, 0);
        var gate = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var old = terrain.prepare(key);
            var before = snapshot(world);
            var delayed = workers.submit(() -> {
                if (!gate.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Worker deadline");
                return generate(before);
            });
            try {
                world.act(1, "mine", new TripWorld.Cell(-1,6,1));
                var current = terrain.prepare(key);
                var after = snapshot(world);
                var fresh = workers.submit(() -> generate(after)).get(10, TimeUnit.SECONDS);
                var accepted = upload(current, fresh);
                TripReplay.check(terrain.publish(accepted), "Rejected current worker mesh");
                gate.countDown();
                var stale = delayed.get(10, TimeUnit.SECONDS);
                TripReplay.check(!terrain.publish(upload(old, stale)), "Installed obsolete worker mesh");
                int y = (15*16+1)*18+1;
                TripReplay.check(fresh[y] == 6 && stale[y] == 7 && terrain.loaded.get(key) == accepted.mesh(),
                    "Snapshot or visible model changed");
            } finally { gate.countDown(); }
        } catch (Exception e) { throw new IllegalStateException(e); }
        music = Gdx.audio.newMusic(Gdx.files.absolute(wav));
        music.setVolume(0);
        music.play();
        audioStart = System.nanoTime();
    }

    public void render() {
        if (System.nanoTime()-audioStart < 120_000_000L) return;
        TripReplay.check(music.isPlaying() && music.getPosition() > 0, "Audio clock failed to advance");
        System.out.println("Worker publication and audio playback passed. " + Gdx.gl.glGetString(GL20.GL_RENDERER));
        Gdx.app.exit();
    }

    public void dispose() { music.dispose(); terrain.dispose(); }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(320, 200);
        new Lwjgl3Application(new WorkerProbe(args[0]), config);
    }
}
