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
        WHITE, GRASS, BANK, LOAM, STONE, SHALE, STONE_B, GRASS_B, AMBER, FLINT, COPPER, COBALT, VEIN, GLASS, FLOOR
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

    // Integer marks repeat exactly at tile boundaries, including negative offsets.
    static int fleck(int x,int y) {
        int n=(x&15)*0x724be1+(y&15)*0x348ab3;
        n=(n^(n>>>9))*0x45d9f3b;
        return (n^(n>>>16))&255;
    }
    static int gray(int level) { return (level*0x01010100)|255; }

    private static boolean crystal(Tile t,int x,int y) {
        x&=15; y&=15;
        int u=(x+(y/8)*4)%8-3, v=y%8-3;
        return switch(t) {
            case AMBER -> u*u+v*v<=((x+y<12) ? 8 : 6);
            case FLINT -> Math.abs(u+v/2)<=1 && Math.abs(v)<3 || u==2 && v==-3;
            case COPPER -> ((x+y/2+fleck(y/3,0)%2)&7)<2 || (y==10 && x<7);
            case COBALT -> Math.abs(u)+Math.abs(v)<3 || u==3 && v==2;
            case VEIN -> ((y+x/2)&7)<2 || ((y-x)&15)==3;
            case GLASS -> Math.abs(u)<2 && Math.abs(v)<=3 || Math.abs(u)==2 && Math.abs(v)<=1;
            default -> false;
        };
    }

    private static int mineral(Tile t,int x,int y) {
        if (!crystal(t,x,y)) {
            if (crystal(t,x-1,y-1)) return 0x3c3842ff;
            int n=fleck(x/2,y/2);
            if (t==Tile.AMBER) return n<65 ? 0x915331ff : 0xbb7635ff;
            return n<70 ? 0x5d636aff : n<170 ? 0x777d84ff : 0x878a8aff;
        }
        boolean shine=!crystal(t,x,y-1) || !crystal(t,x-1,y);
        boolean deep=!crystal(t,x,y+1) || !crystal(t,x+1,y);
        return switch(t) {
            case AMBER -> shine ? 0xffdb73ff : deep ? 0xcd6021ff : 0xffa632ff;
            case FLINT -> shine ? 0xfff7dbff : deep ? 0xc6ab88ff : 0xf5d697ff;
            case COPPER -> shine ? 0xffb16dff : deep ? 0xa74028ff : 0xe37235ff;
            case COBALT -> shine ? 0x92b8ffff : deep ? 0x1e3689ff : 0x395de9ff;
            case VEIN -> shine ? 0xeeabffff : deep ? 0x743ca1ff : 0xaf67dfff;
            default -> shine ? 0xb7ffffff : deep ? 0x127b9bff : 0x29d5eaff;
        };
    }

    static int pixel(Tile tile,int x,int y) {
        int n=fleck(x,y), patch=fleck(x/2,y/2);
        return switch (tile) {
            case WHITE -> 0xffffffff;
            case AMBER, FLINT, COPPER, COBALT, VEIN, GLASS -> mineral(tile,x,y);
            case FLOOR -> {
                int seam=(y+x/3+fleck(x/4,0)%3)&7;
                yield seam==0 ? 0x171b29ff : seam==1 ? 0x50566bff
                    : patch<100 ? 0x272b40ff : n<90 ? 0x383c50ff : 0x464960ff;
            }
            case GRASS, GRASS_B -> {
                int u=tile==Tile.GRASS ? x : 15-x;
                int tip=fleck(u,y);
                yield gray(tip<17 ? 255 : fleck(u,y-1)<17 ? 176 : patch<75 ? 206 : n<95 ? 225 : 239);
            }
            case LOAM, BANK -> {
                int fringe=2+fleck(x/2,4)%3;
                if (tile==Tile.BANK && y<=fringe)
                    yield y==fringe ? 0x556836ff : n<80 ? 0x708743ff : 0x82984fff;
                if (tile==Tile.BANK && y==fringe+1) yield 0x62452fff;
                yield n<10 ? 0xb99671ff : fleck(x-1,y-1)<10 ? 0x684433ff
                    : patch<50 ? 0x80543bff : n<110 ? 0x936346ff : 0xa27251ff;
            }
            case STONE, STONE_B -> {
                int u=tile==Tile.STONE ? x : 15-x;
                int ledge=(y+((u+3)/5)%2)&7;
                int joint=(u+(y/8)*4+y/4)&7;
                yield gray((ledge==0 && joint<6) || (joint==2 && ledge>4) ? 198
                    : ledge==1 && joint<6 ? 255 : patch<74 ? 221 : n<120 ? 235 : 245);
            }
            case SHALE -> {
                int line=(y+x/6+(x>12 ? -1:0))&3;
                yield gray(line==0 ? (n<64 ? 200 : 172) : line==1 ? 255 : patch<130 ? 226 : 240);
            }
        };
    }
}
