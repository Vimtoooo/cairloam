import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import java.nio.file.*;
import java.util.*;

/** Capture the real terrain shader and water atlas using a disposable world. */
public class WaterPreview extends ApplicationAdapter {
    final Path root;
    WaterPreview(Path root) { this.root=root; }
    public static void main(String[] args) throws Exception {
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(800,500);
        config.disableAudio(true);
        var root=java.nio.file.Files.createTempDirectory(Path.of(args[0]),"water-");
        System.out.println(root);
        new Lwjgl3Application(new WaterPreview(root),config);
    }
    void capture(TripDesktop game,String name) {
        game.updateCamera();
        do { game.terrain.stream(); } while(!game.terrain.incoming.isEmpty());
        long[] times=new long[60];
        for(int i=-10;i<times.length;i++) {
            long start=System.nanoTime();
            game.world.advanceClock();
            game.terrain.stream();
            game.drawScene();
            Gdx.gl.glFinish();
            if(i>=0) times[i]=System.nanoTime()-start;
        }
        Arrays.sort(times);
        var rt=Runtime.getRuntime();
        System.out.printf(Locale.ROOT,"%s p95 %.2f ms, used heap %d MiB%n",name,times[56]/1e6,
                (rt.totalMemory()-rt.freeMemory())>>20);
        var image=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.absolute(root.resolve(name+".png").toString()),image,6,true);
        image.dispose();
    }
    public void render() {
        var game=new TripDesktop(new String[0],root.resolve("preview.save"));
        game.exploration=true;
        game.create();
        game.resize(800,500);
        var w=game.world;
        w.timeOfDay=TripWorld.HOUR*12;
        w.x=16; w.y=10; w.z=-41;
        game.yaw=Math.PI/2; game.pitch=-.48;
        capture(game,"pond");
        w.y=5.1;
        game.pitch=.14;
        capture(game,"underwater");
        var map=w.landscape.rivers;
        var spring=map.springs.get(0);
        var r=spring;
        for(int i=0;i<70;i++) r=map.at(r.x()+r.dx(),r.z()+r.dz());
        w.x=r.x()+.5; w.z=r.z()+.5; w.y=r.level()+5;
        var upstream=map.at(r.x()-r.dx(),r.z()-r.dz());
        for(int i=0;i<7;i++) {
            var prev=map.at(upstream.x()-upstream.dx(),upstream.z()-upstream.dz());
            if(prev==null || prev.x()==upstream.x()) break;
            upstream=prev;
        }
        game.yaw=Math.atan2(upstream.z()-r.z(),upstream.x()-r.x());
        game.pitch=-.6;
        capture(game,"rapids");
        int noon=w.timeOfDay;
        w.timeOfDay=0;
        capture(game,"night");
        w.timeOfDay=noon;
        for(int i=-6;i<=6;i++) for(int y=r.level()-4;y<=r.level()+2;y++)
            w.setTile(new TripWorld.Cell(r.x()-3*r.dx(),y,r.z()+i),TripWorld.STONE);
        capture(game,"dam");
        for(int i=-8;i<=8;i+=2)
            w.runoff.placed.add(new TripWorld.Cell(r.x()-9*r.dx(),r.level()+7,r.z()+i));
        w.runoff.rebuild=true;
        capture(game,"falls");
        game.release();
        Gdx.app.exit();
    }
}
