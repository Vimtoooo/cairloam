import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** Compare three freshly created worlds from exactly the same survey camera. */
public class LandscapeDesktopCheck extends ApplicationAdapter {
    private final Path folder;
    private int index;
    private final int[] seeds = {41027,41028,41027};
    private int[] reference;

    LandscapeDesktopCheck(Path folder) { this.folder=folder; }

    public static void main(String[] args) throws Exception {
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(800,450);
        config.disableAudio(true);
        new Lwjgl3Application(new LandscapeDesktopCheck(Files.createTempDirectory(Path.of(args[0]),"vista-")),config);
    }

    private void checkShaft(TripDesktop game) {
        var w=game.world;
        w.pick=true;
        for (int y=6;y>w.minY;y--) w.mine(new TripWorld.Cell(3,y,0));
        game.terrain.refresh(new TripWorld.Cell(3,0,0));
        game.camera.position.set(3.5f,-14f,.5f);
        game.camera.direction.set(0,-1,0);
        game.camera.up.set(1,0,0);
        game.camera.update();
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        game.models.begin(game.camera);
        for (var mesh : game.terrain.loaded.values()) game.models.render(mesh);
        game.models.end();
        var pix=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        var tones=new java.util.HashSet<Integer>();
        for (int i=4;i<=6;i++) for (int j=4;j<=6;j++) {
            int color=pix.getPixel(pix.getWidth()*i/10,pix.getHeight()*j/10);
            TripReplay.check((color>>>24)<90,"Expected dark foundation");
            tones.add(color);
        }
        int wall=pix.getPixel(pix.getWidth()/10,pix.getHeight()/2);
        int red=wall>>>24, blue=(wall>>>8)&255;
        TripReplay.check(tones.size()>=2 && red>=64 && red<=102 && blue>red && blue-red<20,"Expected patterned floor and gray stone "+tones+" "+Integer.toHexString(wall));
        pix.dispose();
    }

    public void render() {
        var game=new TripDesktop(new String[0],folder.resolve(index+".save"));
        game.seed=seeds[index];
        game.exploration=true;
        game.create();
        game.resize(800,450);
        var w=game.world;
        TripReplay.check(w.version==TripWorld.STRATA,"Unexpected generator");
        w.x=8.5; w.z=12.5; w.y=35;
        game.yaw=.92; game.pitch=-.57;
        game.updateCamera();
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
        Gdx.gl.glClearColor(.57f,.76f,.87f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        game.models.begin(game.camera);
        for (var mesh : game.terrain.loaded.values()) game.models.render(mesh);
        game.models.end();
        var pix=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        int[] pixels=new int[pix.getWidth()*pix.getHeight()];
        int different=0;
        for (int i=0;i<pixels.length;i++) {
            pixels[i]=pix.getPixel(i%pix.getWidth(),i/pix.getWidth());
            if (reference!=null && pixels[i]!=reference[i]) different++;
        }
        PixmapIO.writePNG(new FileHandle(folder.resolve(index+".png").toFile()),pix,6,true);
        pix.dispose();
        if (index==0) checkShaft(game);
        game.release();
        if (index==0) reference=pixels;
        else if (index==1) TripReplay.check(different>pixels.length/4,"Neighboring seeds look too similar");
        else TripReplay.check(different==0,"Repeated seed changed rendered terrain");
        System.out.println("Seed "+seeds[index]+" changed "+different+" of "+pixels.length+" pixels in "+folder);
        if (++index==seeds.length) Gdx.app.exit();
    }
}
