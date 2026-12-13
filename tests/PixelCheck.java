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
        System.out.println("Pixel atlas passed: "+PixelAtlas.Tile.values().length+" tiles at "+size);
        Gdx.app.exit();
    }
}
