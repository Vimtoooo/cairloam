import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import java.io.*;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.*;

/** Repeat the same desktop workload without reading physical controls or a player's saves. */
public class ExpeditionProfile extends ApplicationAdapter {
    private final Path folder;
    private TripDesktop game;
    private static final int WARMUP=120, SAMPLES=180;
    private static final String[] scenes={"grove","rain","swim"};
    private final long[] timings=new long[SAMPLES*scenes.length];
    private int frame=-WARMUP;
    private long previous;
    private double highest;
    private boolean held, cracked, submerged;

    ExpeditionProfile(Path folder) { this.folder=folder; }

    public static void main(String[] args) throws IOException {
        var path=java.nio.file.Files.createDirectory(Path.of(args[0]).toAbsolutePath());
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(1280,720);
        config.useVsync(true);
        new Lwjgl3Application(new ExpeditionProfile(path),config);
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
                case "isButtonPressed" -> held && args[0].equals(Input.Buttons.LEFT);
                case "isKeyJustPressed" -> frame==SAMPLES+40 && args[0].equals(Input.Keys.G);
                case "isKeyPressed" -> frame>=SAMPLES*2 && args[0].equals(Input.Keys.SPACE);
                case "justTouched","isButtonJustPressed" -> false;
                case "getDeltaX","getDeltaY" -> 0;
                default -> method.invoke(input,args);
            });
        System.out.println("Audio "+Gdx.audio.getClass().getSimpleName());
        var w=game.world;
        w.x=-13.5; w.z=1.5; w.y=7;
        game.yaw=Math.PI/2;
        game.pitch=-.8;
    }

    public void render() {
        long now=System.nanoTime();
        if (frame>0) timings[frame-1]=now-previous;
        previous=now;
        if (frame==timings.length) {
            report();
            Gdx.app.exit();
            return;
        }
        var w=game.world;
        held=frame>=0 && frame<120 && frame%30<8;
        if (frame>=0 && frame<SAMPLES && frame%20==0)
            game.audio.edit(new TripWorld.Cell(-14,6,2),TripWorld.SOIL,0,w);
        if (frame==SAMPLES) {
            w.x=16.5; w.z=-21.5; w.y=7;
            w.timeOfDay=12*TripWorld.HOUR+Math.floorMod(w.seed,3*TripWorld.HOUR);
            w.food=3;
            w.bag.add(TripWorld.LEAVES,2);
            game.yaw=-Math.PI/2;
            game.pitch=-.27;
        }
        if (frame==2*SAMPLES) {
            if (w.food!=5 || w.rain()<=0) throw new AssertionError("Meal or rain missing");
            w.z=-31.5; w.y=4;
        }
        game.render();
        if (held && game.dig.progress>0) cracked=true;
        if (frame>=2*SAMPLES) {
            submerged|=w.water(TripWorld.floor(w.x),TripWorld.floor(w.y+1.6),TripWorld.floor(w.z));
            highest=Math.max(highest,w.y);
        }
        frame++;
    }

    private void report() {
        if (!cracked || !submerged || highest<6) throw new AssertionError("Incomplete mining or swim workload");
        try (var out=new PrintWriter(folder.resolve("frames.csv").toFile())) {
            out.println("scene,interval_ns");
            for (int i=0;i<scenes.length;i++) {
                var values=Arrays.copyOfRange(timings,i*SAMPLES,(i+1)*SAMPLES);
                for (long value:values) out.println(scenes[i]+","+value);
                Arrays.sort(values);
                System.out.printf(Locale.ROOT,"%s p50 %.2f p95 %.2f p99 %.2f max %.2f ms%n",scenes[i],
                    values[89]/1e6,values[170]/1e6,values[178]/1e6,values[179]/1e6);
            }
            System.out.println("Peak swimmer feet Y "+highest);
            if (out.checkError()) throw new IOException("Could not write timings");
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    public void dispose() { game.release(); }
}
