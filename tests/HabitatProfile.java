import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import java.io.*;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.*;

/** Repeat the same desktop workload without reading physical controls or a player's saves. */
public class HabitatProfile extends ApplicationAdapter {
    private final Path folder;
    private TripDesktop game;
    private static final int WARMUP=120, SAMPLES=180;
    private static final String[] scenes={"village","pond","outlet","apart"};
    private final long[] timings=new long[SAMPLES*scenes.length];
    private int frame=-WARMUP;
    private long previous;
    private TripWorld w,other;
    private int tap=-1, hold=-1;

    HabitatProfile(Path folder) { this.folder=folder; }

    public static void main(String[] args) throws IOException {
        var path=java.nio.file.Files.createDirectory(Path.of(args[0]).toAbsolutePath());
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(1280,720);
        config.useVsync(true);
        new Lwjgl3Application(new HabitatProfile(path),config);
    }

    public void create() {
        game=new TripDesktop(new String[0],folder.resolve("world.save"));
        game.exploration=true;
        game.create();
        game.resize(1280,720);
        var input=Gdx.input;
        Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},
            (proxy,method,args)->switch (method.getName()) {
                case "isCursorCatched" -> true;
                case "isKeyJustPressed" -> args[0].equals(tap);
                case "isKeyPressed" -> args[0].equals(hold);
                case "isButtonPressed","justTouched","isButtonJustPressed" -> false;
                case "getDeltaX","getDeltaY" -> 0;
                default -> method.invoke(input,args);
            });
        w=game.world; other=VarietyCheck.start(41027,1); other.stage.land=w.stage.land; other.meadow=w.meadow;
        w.stage.land.rules=WorldRules.defaults(3,0);
        w.timeOfDay=22*TripWorld.HOUR;
        w.meadow.ticks=179; other.x=w.meadow.frontier.pasture.pool.x(); other.z=w.meadow.frontier.pasture.pool.z();
    }
    public void render() {
        long now=System.nanoTime();
        if(frame>0) timings[frame-1]=now-previous;
        previous=now;
        if(frame==timings.length) { report(); Gdx.app.exit(); return; }
        int n=Math.max(frame,0)/SAMPLES;
        if(frame==-WARMUP || frame%SAMPLES==0) {
            var p=w.meadow.frontier.pasture;
            var c=switch(n) {
                case 0 -> p.village.center;
                case 1 -> p.pool;
                default -> new TripWorld.Cell(381,10,-402);
            };
            w.x=c.x()+.5; w.y=c.y()+2; w.z=c.z()+.5; w.verticalSpeed=0;
            game.yaw=-2.08; game.pitch=-.46;
        }
        if(n==3) w.advanceClock(w,other);
        game.render();
        if(frame%SAMPLES==SAMPLES-1) {
            try {
                var out=new DataOutputStream(new ByteArrayOutputStream());
                w.stage.land.write(out); w.meadow.write(out); w.fishing.write(out); w.stage.land.habitat.write(out);
                System.out.println(scenes[n]+" wildlife="+w.stage.land.wildlife.actors.size()+
                    " otters="+w.stage.land.habitat.otters.size()+" schools="+w.stage.land.habitat.schools.size()+" bytes="+out.size());
            } catch(IOException e) { throw new UncheckedIOException(e); }
        }
        frame++;
    }
    private void report() {
        try (var out=new PrintWriter(folder.resolve("frames.csv").toFile())) {
            out.println("scene,interval_ns");
            for (int i=0;i<scenes.length;i++) {
                var values=Arrays.copyOfRange(timings,i*SAMPLES,(i+1)*SAMPLES);
                for (long value:values) out.println(scenes[i]+","+value);
                Arrays.sort(values);
                System.out.printf(Locale.ROOT,"%s p50 %.2f p95 %.2f p99 %.2f max %.2f ms%n",scenes[i],
                    values[89]/1e6,values[170]/1e6,values[178]/1e6,values[179]/1e6);
            }

            if (out.checkError()) throw new IOException("Could not write timings");
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    public void dispose() { game.release(); }
}
