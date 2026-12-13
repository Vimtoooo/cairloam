import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.Locale;

/** One GPU sheet per scene. The middle half of each cell is artwork. */
final class PixelAtlas {
    enum Tile {
        WHITE
    }
    static final int ATTRIBUTES=VertexAttributes.Usage.Position | VertexAttributes.Usage.ColorUnpacked
        | VertexAttributes.Usage.TextureCoordinates;
    private static final int GRID=8;
    private final TextureRegion[] regions=new TextureRegion[Tile.values().length];
    final Texture texture;
    final Material material;

    PixelAtlas() {
        int size=Integer.getInteger("cairloam.tileSize",16);
        if (size!=32 && size!=64) size=16;
        int edge=GRID*size*2;
        var sheet=new Pixmap(edge,edge,Pixmap.Format.RGBA8888);
        sheet.setBlending(Pixmap.Blending.None);
        String pack=System.getProperty("cairloam.textures");
        for (var tile:Tile.values()) {
            var art=override(pack,tile,size);
            int left=tile.ordinal()%GRID*size*2, top=tile.ordinal()/GRID*size*2;
            for (int y=0;y<2*size;y++) for (int x=0;x<2*size;x++) {
                int u=Math.clamp(x-size/2,0,size-1), v=Math.clamp(y-size/2,0,size-1);
                int color=art==null ? pixel(tile,u*16/size,v*16/size) : art.getPixel(u,v);
                sheet.drawPixel(left+x,top+y,color);
            }
            if (art!=null) art.dispose();
        }
        texture=new Texture(sheet,true);
        sheet.dispose();
        texture.setFilter(Texture.TextureFilter.MipMapNearestNearest,Texture.TextureFilter.Nearest);
        texture.bind();
        // Stop at one texel per artwork. Coarser levels would combine neighboring tiles.
        Gdx.gl.glTexParameteri(GL20.GL_TEXTURE_2D,0x813D,Integer.numberOfTrailingZeros(size));
        material=new Material(TextureAttribute.createDiffuse(texture));
        for (var tile:Tile.values()) {
            int i=tile.ordinal();
            regions[i]=new TextureRegion(texture,(i%GRID)*size*2+size/2,(i/GRID)*size*2+size/2,size,size);
        }
    }

    private static Pixmap override(String pack,Tile tile,int size) {
        if (pack==null || tile==Tile.WHITE) return null;
        var file=Gdx.files.absolute(pack).child(tile.name().toLowerCase(Locale.ROOT)+".png");
        if (file.exists()) {
            try {
                var p=new Pixmap(file);
                if (p.getWidth()==size && p.getHeight()==size) return p;
                p.dispose();
            } catch (RuntimeException ignored) { /* use the original tile */ }
            Gdx.app.log("Textures","Skipping invalid "+tile);
        }
        return null;
    }

    TextureRegion region(Tile tile) { return regions[tile.ordinal()]; }
    void use(MeshPartBuilder part,Tile tile) { part.setUVRange(region(tile)); }
    void dispose() { texture.dispose(); }

    static int pixel(Tile tile,int x,int y) {
        return 0xffffffff;
    }
}
