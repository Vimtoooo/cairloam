import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;

/** Sixteen-pixel fabric and hide panels, multiplied by each part's base pigment. */
final class SkinSheet {
    enum Style { MINER, GRAZER, BEETLE, MOTH, MEADOW }
    private final Texture texture;
    private final int across;
    final Material material;

    SkinSheet(Style style) {
        across=style==Style.MINER ? 4 : 2;
        int size=16*across;
        var image=new Pixmap(size,size,Pixmap.Format.RGBA8888);
        for (int y=0;y<size;y++) for (int x=0;x<size;x++) {
            int panel=x/16+(y/16)*across;
            int value=pattern(style,panel,x%16,y%16);
            image.drawPixel(x,y,PixelAtlas.gray(value));
        }
        texture=new Texture(image,true);
        texture.setFilter(Texture.TextureFilter.MipMapNearestNearest,Texture.TextureFilter.Nearest);
        image.dispose();
        material=new Material(TextureAttribute.createDiffuse(texture));
    }

    void use(MeshPartBuilder p,int panel) {
        float u=panel%across, v=panel/across;
        p.setUVRange(u/across,v/across,(u+1)/across,(v+1)/across);
    }

    private static int pattern(Style style,int panel,int x,int y) {
        int n=PixelAtlas.fleck(x+panel*3,y+panel);
        int patch=PixelAtlas.fleck(x/2+panel,y/2);
        int seam=Math.min(x,15-x);
        return switch (style) {
            case MINER -> switch (panel%4) {
                case 0 -> seam<2 ? 169 : seam==2 && y%3!=0 ? 255
                    : y==12 || y==4 && x>8 ? 183 : patch<64 ? 210 : n<50 ? 223 : 242;
                case 1 -> y==2 || y==13 ? 159 : (x+2*y)%7==0 ? 254 : 213;
                case 2 -> seam==1 || y==14 ? 155 : seam==2 && (y&1)==0 ? 254 : n<45 ? 192 : 228;
                default -> y<2 ? 198 : n<15 ? 215 : 255;
            };
            case MEADOW -> switch (panel) {
                case 0 -> y>=12 ? 171 : patch<42 ? 184 : n<54 ? 211 : 247;
                case 1 -> y>12 ? 175 : patch<68 ? 197 : n<60 ? 223 : 255;
                case 2 -> seam<2 || y>=13 ? 179 : patch<48 ? 218 : 255;
                default -> y>=12 ? 204 : 255;
            };
            case GRAZER -> panel==0 ? (y>10 ? 151 : patch<100 ? 208 : 246)
                : panel==1 ? (y>11 ? 244 : (x+y/3)%6<2 && y<7 ? 159 : patch<65 ? 192 : 234)
                : panel==2 ? (y>9 ? 184 : n<40 ? 220 : 250) : (y<4 ? 187 : 255);
            case BEETLE -> seam==0 || y==15 ? 136 : (x+y/2)%7==0 ? 251 : patch<40 ? 174 : 226;
            case MOTH -> {
                int r=(x-8)*(x-8)+(y-8)*(y-8);
                yield r<6 ? 255 : r<18 ? 102 : r<28 ? 252
                    : seam<2 || (x+2*y)%9==0 ? 156 : n<60 ? 212 : 240;
            }
        };
    }
    void dispose() { texture.dispose(); }
}
