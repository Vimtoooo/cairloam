import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.nio.file.*;

/** Run only with a disposable root. The preview comes from the uploaded atlas. */
public class PixelCheck extends ApplicationAdapter {
    final Path root;
    PixelCheck(Path root) { this.root=root; }

    public static void main(String[] args) {
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(768,576); config.disableAudio(true);
        new Lwjgl3Application(new PixelCheck(Path.of(args[0])),config);
    }

    void capture(String name) {
        var image=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.absolute(root.resolve(name+".png").toString()),image,6,true);
        image.dispose();
    }

    public void render() {
        var atlas=new PixelAtlas();
        var batch=new SpriteBatch();
        Gdx.gl.glClearColor(.1f,.15f,.17f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.begin();
        int size=Integer.getInteger("cairloam.tileSize",16);
        for (var tile:PixelAtlas.Tile.values()) {
            var region=atlas.region(tile);
            TripReplay.check(region.getRegionWidth()==size && region.getRegionHeight()==size,"Wrong resolution");
            var colors=new java.util.HashSet<Integer>();
            for (int x=0;x<16;x++) for (int y=0;y<16;y++) colors.add(PixelAtlas.pixel(tile,x,y));
            TripReplay.check(tile==PixelAtlas.Tile.WHITE || colors.size()>=3,"Flat tile "+tile);
            int i=tile.ordinal();
            batch.draw(region,8+i%10*76,504-i/10*80,64,64);
        }
        batch.end();
        capture("tiles");
        batch.dispose();
        atlas.dispose();
        var game=new TripDesktop(new String[0],root.resolve("survey.save"));
        game.exploration=true;
        game.create();
        game.resize(768,576);
        var w=game.world;
        w.x=-16.5; w.z=.5; w.y=7;
        w.timeOfDay=12*TripWorld.HOUR;
        game.yaw=1.05;
        game.pitch=-.18;
        game.updateCamera();
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
        game.drawScene();
        capture("meadow");
        var patch=Pixmap.createFromFrameBuffer(350,75,64,48);
        var tones=new java.util.HashSet<Integer>();
        for (int x=0;x<64;x++) for (int y=0;y<48;y++) tones.add(patch.getPixel(x,y));
        patch.dispose();
        TripReplay.check(tones.size()>2,"No grass texture on the ground");
        for (int kind=1;kind<TripWorld.BLOCK_NAMES.length;kind++) {
            int solid=0;
            for (int y=0;y<16;y++) for (int x=0;x<16;x++)
                if ((ItemArt.icon(kind,x,y)&255)!=0) solid++;
            TripReplay.check(solid>10 && solid<256,"Invalid icon "+kind);
            w.bag.add(kind,1);
        }
        game.pack.open=true;
        game.pack.draw(game.hud,game.font,w);
        capture("inventory");
        game.pack.open=false;
        for (int kind:new int[]{TripWorld.WOOD,TripWorld.COPPER}) {
            w.equip(kind);
            w.act(w.lastIntent+1,"drop",null);
        }
        game.drawScene();
        w.collectAtFeet();
        TripReplay.check(w.bag.count(TripWorld.COPPER)==1 && w.piles.isEmpty(),"Dropped material lost");
        for (int kind:new int[]{TripWorld.WOOD,TripWorld.COPPER,-1,-2,-3}) {
            if (kind>0) w.equip(kind);
            else {
                w.pick=true;
                w.copperPick=kind==-2;
                w.chiselEquipped=kind==-3;
                game.hands.swing(true);
            }
            game.drawScene();
            var original=Pixmap.createFromFrameBuffer(0,0,768,576);
            game.hands.draw(w,game.terrain.atlas());
            var drawn=Pixmap.createFromFrameBuffer(0,0,768,576);
            int pixels=0;
            for (int x=440;x<768;x++) for (int y=0;y<288;y++)
                if (original.getPixel(x,y)!=drawn.getPixel(x,y)) pixels++;
            TripReplay.check(pixels>500 && original.getPixel(384,288)==drawn.getPixel(384,288),"Hand or aim "+kind);
            original.dispose(); drawn.dispose();
            capture("held"+kind);
        }
        game.release();
        System.out.println("Pixel atlas passed: "+PixelAtlas.Tile.values().length+" tiles at "+size);
        Gdx.app.exit();
    }
}
