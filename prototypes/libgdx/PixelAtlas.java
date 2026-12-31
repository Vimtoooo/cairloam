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
        WHITE, GRASS, BANK, LOAM, STONE, SHALE, STONE_B, GRASS_B, AMBER, FLINT, COPPER, COBALT, VEIN, GLASS, COAL, IRON, GOLD, RUBY, STARSTEEL, LANTERN, FLOOR,
        BARK, RINGS, LEAF, PLANKS, CRATE, LID, BENCH, TABLE, LAMP, MASONRY, WICK, CAP, WATER, EMBERS, HOPPER, ORE_FILTER, HARVEST_FILTER, WIND_DRIVE, MILL, BLOOM, WEAVE, PENNANT,
        BRACKET, CRYSTAL, BASALT, FISSURE, SUPPLIES, SEAL_ONE, SEAL_TWO, SEAL_THREE, RELIQUARY, LAVA, POOL, DEEP, CASCADE, FOAM, EAST, WEST, SOUTH, NORTH, SE, SW, NE, NW,
        FAST_E, FAST_W, FAST_S, FAST_N, FAST_SE, FAST_SW, FAST_NE, FAST_NW
    }
    static final int ATTRIBUTES=VertexAttributes.Usage.Position | VertexAttributes.Usage.ColorUnpacked
        | VertexAttributes.Usage.TextureCoordinates;
    private static final int GRID=14;
    // Baked backgrounds keep the seams bright even where the rock is dark.
    record Matrix(Tile tile,int tint) {}
    static final Matrix[] matrices={
        new Matrix(Tile.SHALE,0xa5a1b6ff),new Matrix(Tile.SHALE,0xa25b43ff),
        new Matrix(Tile.SHALE,0xc47b52ff),new Matrix(Tile.SHALE,0xd79c66ff),
        new Matrix(Tile.WHITE,0xd9edffff),new Matrix(Tile.WHITE,0xf4fbffff),
        new Matrix(Tile.STONE,0xffdd98ff),new Matrix(Tile.STONE_B,0xffdd98ff),
        new Matrix(Tile.STONE,PlayerPack.MATERIAL[TripWorld.CLAY]),
        new Matrix(Tile.STONE_B,PlayerPack.MATERIAL[TripWorld.CLAY]),
        new Matrix(Tile.STONE,PlayerPack.MATERIAL[TripWorld.SLATE]),
        new Matrix(Tile.STONE_B,PlayerPack.MATERIAL[TripWorld.SLATE]),
        new Matrix(Tile.BANK,0xffffffff),new Matrix(Tile.LOAM,0xffffffff)
    };
    static final int[] grasses={0xa5ac52ff,0x819e54ff,0x478862ff,0x4c996cff,0x367f62ff,
        0x4c9881ff,0x668247ff,0x427757ff,0x95c658ff,0x75945cff};
    static final int HOSTS=matrices.length+2*grasses.length;
    static int host(WildTerrain.Column col,int y,int normal,boolean alt) {
        int variant=alt?1:0;
        if(col!=null) {
            if(y<col.height()) return col.height()>=17?0:13;
            switch(col.region()) {
                case "Sunstep Terraces": return 1+Math.min(2,Math.floorMod(y,4));
                case "Snowy Mountains": return normal==1?(alt?4:5):0;
                case "Desert","River","Lake": return 6+variant;
                case "Swamp","Reedfen": if(y<=6) return 8+variant; break;
                case "Windscar": return 10+variant;
                case "Pine Forest","Flowering Meadow","Moss Hollow": break;
                default: if(y>=17) return 0;
            }
        }
        if(normal<=0) return normal==0?12:13;
        int i=0;
        while(i<grasses.length-1 && (col==null || grasses[i]!=col.grass())) i++;
        return matrices.length+2*i+variant;
    }
    static int seamPixel(Tile ore,int index,int x,int y) {
        if(crystal(ore,x,y) || crystal(ore,x-1,y-1)) return mineral(ore,x,y,Tile.STONE);
        int grass=index-matrices.length;
        var tile=grass<0?matrices[index].tile:grass%2==0?Tile.GRASS:Tile.GRASS_B;
        int tint=grass<0?matrices[index].tint:grasses[grass/2];
        int base=pixel(tile,x,y);
        return tint==-1?base:Color.rgba8888(new Color(base).mul(new Color(tint)));
    }
    static int seamIndex(Tile ore,int index) {
        return variant(Tile.STARSTEEL,Tile.LOAM)+1+(ore==Tile.AMBER?0:HOSTS)+index;
    }
    void seam(MeshPartBuilder part,Tile ore,int index) {
        part.setUVRange(regions[seamIndex(ore,index)]);
    }
    private final TextureRegion[] regions=new TextureRegion[GRID*GRID];
    final Texture texture;
    final Material material;

    private Pixmap waterStrip;
    private int frame=-1, size;
    void animate(int tick) {
        int phase=(tick/5)&31;
        if(phase==frame) return;
        frame=phase;
        int edge=2*size;
        if(waterStrip==null) {
            waterStrip=new Pixmap(edge,edge,Pixmap.Format.RGBA8888);
            waterStrip.setBlending(Pixmap.Blending.None);
        }
        for(var tile:Tile.values()) if(tile.ordinal()>=Tile.LAVA.ordinal()) {
            for(int y=0;y<edge;y++) for(int x=0;x<edge;x++) {
                int u=Math.clamp(x-size/2,0,size-1)*16/size;
                int v=Math.clamp(y-size/2,0,size-1)*16/size;
                waterStrip.drawPixel(x,y,tile==Tile.LAVA?lava(u,v,phase):WaterArt.pixel(tile,u,v,phase));
            }
            texture.draw(waterStrip,tile.ordinal()%GRID*edge,tile.ordinal()/GRID*edge);
        }
        texture.bind();
        Gdx.gl.glGenerateMipmap(GL20.GL_TEXTURE_2D);
    }

    PixelAtlas() {
        size=Integer.getInteger("cairloam.tileSize",16);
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
            if(ore(tile)) for(Tile host:new Tile[]{Tile.GRASS,Tile.BANK,Tile.LOAM}) {
                int i=variant(tile,host);
                for(int y=0;y<2*size;y++) for(int x=0;x<2*size;x++) {
                    int u=Math.clamp(x-size/2,0,size-1),v=Math.clamp(y-size/2,0,size-1);
                    int color=art==null?mineral(tile,u*16/size,v*16/size,host):art.getPixel(u,v);
                    sheet.drawPixel(i%GRID*size*2+x,i/GRID*size*2+y,color);
                }
            }
            if(tile==Tile.AMBER || tile==Tile.FLINT) for(int host=0;host<HOSTS;host++) {
                int i=seamIndex(tile,host);
                for(int y=0;y<2*size;y++) for(int x=0;x<2*size;x++) {
                    int u=Math.clamp(x-size/2,0,size-1),v=Math.clamp(y-size/2,0,size-1);
                    int color=art==null?seamPixel(tile,host,u*16/size,v*16/size):art.getPixel(u,v);
                    sheet.drawPixel(i%GRID*size*2+x,i/GRID*size*2+y,color);
                }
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
        for(int i=0;i<regions.length;i++) {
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
    void dispose() { if(waterStrip!=null) waterStrip.dispose(); texture.dispose(); }

    // Integer marks repeat exactly at tile boundaries, including negative offsets.
    static int fleck(int x,int y) {
        int n=(x&15)*0x724be1+(y&15)*0x348ab3;
        n=(n^(n>>>9))*0x45d9f3b;
        return (n^(n>>>16))&255;
    }
    static int gray(int level) { return (level*0x01010100)|255; }

    static boolean ore(Tile tile) {
        return tile.ordinal()>=Tile.AMBER.ordinal() && tile.ordinal()<=Tile.STARSTEEL.ordinal();
    }
    private static int variant(Tile tile,Tile host) {
        return Tile.values().length+(tile.ordinal()-Tile.AMBER.ordinal())*3+host.ordinal()-Tile.GRASS.ordinal();
    }
    void surfaceOre(MeshPartBuilder part,Tile tile,Tile host) {
        part.setUVRange(regions[variant(tile,host)]);
    }

    private static boolean crystal(Tile t,int x,int y) {
        x&=15; y&=15;
        int u=(x+(y/8)*4)%8-3, v=y%8-3;
        return switch(t) {
            case COAL -> u*u+v*v<7 || u==3 && v==-3;
            case IRON -> Math.abs(u-v/2)<2 && Math.abs(v)<3;
            case GOLD -> Math.abs(u)+Math.abs(v)<3 || v==2 && u<0;
            case RUBY -> 3*Math.abs(u)+2*Math.abs(v)<=6;
            case STARSTEEL -> u*v==0 || Math.abs(u)==1 && Math.abs(v)==1;
            case AMBER -> Math.abs(x-8)+Math.abs(y-8)<4 || u*u+v*v<=((x+y<12) ? 8 : 6);
            case FLINT -> Math.abs(u+v/2)<=1 && Math.abs(v)<3 || u==2 && v==-3;
            case COPPER -> ((x+y/2+fleck(y/3,0)%2)&7)<2 || (y==10 && x<7);
            case COBALT -> Math.abs(u)+Math.abs(v)<3 || u==3 && v==2;
            case VEIN -> ((y+x/2)&7)<2 || ((y-x)&15)==3;
            case GLASS -> Math.abs(u)<2 && Math.abs(v)<=3 || Math.abs(u)==2 && Math.abs(v)<=1;
            default -> false;
        };
    }

    private static int mineral(Tile t,int x,int y,Tile host) {
        if (!crystal(t,x,y)) {
            if (crystal(t,x-1,y-1)) return 0x3c3842ff;
            int base=pixel(host,x,y);
            if(host==Tile.STONE || host==Tile.GRASS)
                return Color.rgba8888(new Color(base).mul(new Color(host==Tile.STONE?0x828d94ff:0x829a60ff)));
            return base;
        }
        boolean shine=!crystal(t,x,y-1) || !crystal(t,x-1,y);
        boolean deep=!crystal(t,x,y+1) || !crystal(t,x+1,y);
        return switch(t) {
            case COAL -> shine?0x45454fff:deep?0x10111cff:0x292933ff;
            case IRON -> shine?0xffebd9ff:deep?0x956253ff:0xd4a996ff;
            case GOLD -> shine?0xfff9adff:deep?0xbe6f24ff:0xffc332ff;
            case RUBY -> shine?0xff95a3ff:deep?0x8b1436ff:0xf4295aff;
            case STARSTEEL -> shine?0xe8ffffff:deep?0x235e6aff:0x50f3c4ff;
            case AMBER -> shine ? 0xffdb73ff : deep ? 0xcd6021ff : 0xffa632ff;
            case FLINT -> shine ? 0xfff7dbff : deep ? 0xc6ab88ff : 0xf5d697ff;
            case COPPER -> shine ? 0xffb16dff : deep ? 0xa74028ff : 0xe37235ff;
            case COBALT -> shine ? 0x92b8ffff : deep ? 0x1e3689ff : 0x395de9ff;
            case VEIN -> shine ? 0xeeabffff : deep ? 0x743ca1ff : 0xaf67dfff;
            default -> shine ? 0xb7ffffff : deep ? 0x127b9bff : 0x29d5eaff;
        };
    }

    static Tile face(int kind,int up) {
        return switch (kind) {
            case TripWorld.SOIL -> up>0 ? Tile.GRASS : up==0 ? Tile.BANK : Tile.LOAM;
            case TripWorld.STONE -> Tile.STONE;
            case TripWorld.SHALE -> Tile.SHALE;
            case TripWorld.AMBER -> Tile.AMBER;
            case TripWorld.FLINT -> Tile.FLINT;
            case TripWorld.COAL -> Tile.COAL;
            case TripWorld.IRON -> Tile.IRON;
            case TripWorld.GOLD -> Tile.GOLD;
            case TripWorld.RUBY -> Tile.RUBY;
            case TripWorld.STARSTEEL -> Tile.STARSTEEL;
            case TripWorld.LANTERN -> Tile.LANTERN;
            case TripWorld.CRYSTAL -> Tile.CRYSTAL;
            case TripWorld.BASALT -> Tile.BASALT;
            case TripWorld.FISSURE -> Tile.FISSURE;
            case TripWorld.SUPPLIES -> Tile.SUPPLIES;
            case TripWorld.SEAL_ONE -> Tile.SEAL_ONE;
            case TripWorld.SEAL_TWO -> Tile.SEAL_TWO;
            case TripWorld.SEAL_THREE -> Tile.SEAL_THREE;
            case TripWorld.RELIQUARY -> Tile.RELIQUARY;
            case TripWorld.COPPER -> Tile.COPPER;
            case TripWorld.COBALT -> Tile.COBALT;
            case TripWorld.VEINSTONE -> Tile.VEIN;
            case TripWorld.RIDGEGLASS -> Tile.GLASS;
            case TripWorld.FOUNDATION -> Tile.FLOOR;
            case TripWorld.WOOD -> up==0 ? Tile.BARK : Tile.RINGS;
            case TripWorld.LEAVES -> Tile.LEAF;
            case TripWorld.RUSH_PANEL -> Tile.WEAVE;
            case TripWorld.ROSE_PANEL,TripWorld.ROPE,TripWorld.PLANKS -> Tile.PLANKS;
            case TripWorld.CHAIR,TripWorld.LOW_TABLE,TripWorld.SHELF -> Tile.PLANKS;
            case TripWorld.CABINET,TripWorld.BOX -> up==0 ? Tile.CRATE : Tile.LID;
            case TripWorld.BENCH -> up==1 ? Tile.TABLE : Tile.BENCH;
            case TripWorld.ORE_FILTER -> Tile.ORE_FILTER;
            case TripWorld.HARVEST_FILTER -> Tile.HARVEST_FILTER;
            case TripWorld.WIND_DRIVE -> Tile.WIND_DRIVE;
            case TripWorld.FLOWER -> Tile.BLOOM;
            case TripWorld.RUG -> Tile.WEAVE;
            case TripWorld.BANNER -> Tile.PENNANT;
            case TripWorld.MILL -> Tile.MILL;
            case TripWorld.HOPPER -> Tile.HOPPER;
            case TripWorld.FURNACE -> up==0 ? Tile.EMBERS : Tile.STONE;
            case TripWorld.BED -> up==1 ? Tile.LEAF : Tile.PLANKS;
            case TripWorld.DOOR,TripWorld.FENCE -> Tile.PLANKS;
            case TripWorld.TILE,TripWorld.CLAY,TripWorld.SLATE,TripWorld.SAND,TripWorld.STAIRS,TripWorld.SLAB -> Tile.STONE;
            case TripWorld.GLASS,TripWorld.WINDOW -> Tile.WHITE;
            case TripWorld.CAMPFIRE -> Tile.EMBERS;
            case TripWorld.STAR,TripWorld.LAMP -> Tile.LAMP;
            case TripWorld.MASONRY -> Tile.MASONRY;
            case TripWorld.TORCH -> Tile.WICK;
            case TripWorld.TRAIL_MARKER -> Tile.CAP;
            default -> Tile.WHITE;
        };
    }

    private static int lava(int x,int y,int phase) {
        double wave=Math.sin((x+phase*.5)*Math.PI/4)+Math.cos((y-phase*.5)*Math.PI/4)
            +.4*Math.sin((x+y)*Math.PI/2);
        return wave>1.5?0xffed66ff:wave>.3?0xffab24ff:wave>-.8?0xf65913ff:0xb72c19ff;
    }
    static int pixel(Tile tile,int x,int y) {
        int n=fleck(x,y), patch=fleck(x/2,y/2);
        return switch (tile) {
            case ORE_FILTER,HARVEST_FILTER -> {
                int dx=Math.abs(2*x-15),dy=Math.abs(2*y-15);
                if (dx>=13 || dy>=13) yield (x+y)%2==0?0x904731ff:0xba714bff;
                if (tile==Tile.ORE_FILTER && dx+dy<=10) yield x<8?0xa9e0ffff:0x5181dfff;
                if (tile==Tile.HARVEST_FILTER && (dx==1 || dx<9 && y>=4 && y<=10 && (x+y)%4<2))
                    yield x<8?0xa9da64ff:0x62ad4aff;
                yield y%3==0?0x443b40ff:0x302931ff;
            }
            case WIND_DRIVE -> {
                int dx=2*x-15,dy=2*y-15;
                if (dx*dx+dy*dy<=12) yield 0xeb985aff;
                if (Math.abs(dx+dy)<=3 || Math.abs(dx-dy)<=3) yield 0xd5f4eaff;
                yield patch%2==0?0x37758aff:0x448698ff;
            }
            case BLOOM -> y<5?0x57924bff:patch%2==0?0xf094a5ff:0xd4516bff;
            case WEAVE,PENNANT -> {
                int r=Math.abs(x*2-15)+Math.abs(y*2-15);
                if (r<5 || r>=12 && r<16) yield 0xffdf87ff;
                if (x==1 || x==14 || y==1 || y==14) yield 0x683851ff;
                yield tile==Tile.WEAVE?(n%2==0?0xb95a3fff:0xcb6d47ff):(n%2==0?0x168783ff:0x1b716fff);
            }
            case MILL -> {
                int dx=2*x-15,dy=2*y-15,r=dx*dx+dy*dy;
                if (r<20) yield 0x353445ff;
                if (r<160) yield dx+dy<0?0xddd4c3ff:0x9290abff;
                yield y%4==0?0x3b3240ff:0x615667ff;
            }
            case HOPPER -> {
                int dx=Math.abs(2*x-15);
                if (y<3 || y==14) yield y==1 ? 0xf8ba76ff : 0x985137ff;
                if (dx<=3 && y<11 || y>=8 && y<=13 && dx<=27-2*y) yield 0xffcb84ff;
                yield dx<15-y/2 ? (patch%2==0?0x995839ff:0xad684aff) : 0x392f32ff;
            }
            case EMBERS -> {
                int d=Math.abs(x-8);
                if (y>=12 || d>6) yield (x/4+y/3)%2==0 ? 0x6e6460ff : 0x494349ff;
                if (y>=10) yield (x+y)%4==0 ? 0xc56a36ff : 0x713925ff;
                if (d>5 || y<2+Math.abs(x%5-2)*2) yield 0x37242aff;
                yield y>6 && d<3 ? 0xffec84ff : y>4 ? 0xff9a32ff : 0xe94d24ff;
            }
            case WATER,POOL,DEEP,CASCADE,FOAM,EAST,WEST,SOUTH,NORTH,SE,SW,NE,NW,
                FAST_E,FAST_W,FAST_S,FAST_N,FAST_SE,FAST_SW,FAST_NE,FAST_NW -> WaterArt.pixel(tile,x,y,0);
            case BRACKET -> gray(y==2 || y==13 ? 94 : x%5==1 ? 175 : 225+fleck(x,y)%30);
            case WHITE -> 0xffffffff;
            case BARK -> {
                int grain=(x+fleck(x/4,y/5)%2)&3;
                yield grain==0 ? 0x573327ff : grain==1 ? 0xa1693aff
                    : patch<110 ? 0x79432cff : n<25 ? 0xc48952ff : 0x905734ff;
            }
            case RINGS -> {
                int edge=Math.min(Math.min(x,y),Math.min(15-x,15-y));
                int ring=(int)Math.hypot(x-8,y-7);
                yield edge==0 ? 0x71452fff : ring%3==0 ? 0xb6753eff : n<100 ? 0xebb967ff : 0xd9a362ff;
            }
            case LEAF -> {
                if (patch<32 && n<180) yield 0x3c693600;
                yield n<36 ? 0x85ad53ff : fleck(x-1,y-1)<36 ? 0x315636ff
                    : patch<90 ? 0x416f39ff : patch<160 ? 0x568641ff : 0x639447ff;
            }
            case PLANKS -> {
                int joint=(x+y/4*5)&15;
                yield y%4==3 || joint==0 ? 0x784329ff : y%4==0 ? 0xe7b775ff
                    : fleck(x/4,y)<90 ? 0xb57945ff : n<55 ? 0xd69758ff : 0xc7864bff;
            }
            case MASONRY -> y%5==0 || (x+y/5*4)%8==0 ? 0x436477ff : y%5==1 ? 0x789fafff
                : patch<130 ? 0x608b9dff : 0x6996a8ff;
            case CRATE, LID, TABLE, BENCH -> {
                boolean rim=x<2 || x>13 || y<2 || y>13;
                if (rim) yield x==0 || y==15 ? 0x533627ff : 0x935735ff;
                if (tile==Tile.TABLE) yield (x-1)%4==0 || (y-1)%4==0 ? 0xe8bb68ff
                    : n<80 ? 0x61837bff : 0x47665fff;
                if (tile==Tile.CRATE && x>=6 && x<=9 && y>=4 && y<=9)
                    yield y==4 ? 0xffdf83ff : y>6 && x==7 ? 0x4c3725ff : 0xe59a3bff;
                if (tile==Tile.CRATE && y==6 || tile==Tile.LID && (x==3 || x==12)) yield 0x413533ff;
                if (tile==Tile.BENCH && y<6) yield y==5 ? 0x233938ff : 0x60827cff;
                if (tile==Tile.BENCH && Math.abs(x-y)<2) yield 0x875339ff;
                yield pixel(Tile.PLANKS,x,y);
            }
            case LAMP -> {
                int r=Math.abs(x*2-15)+Math.abs(y*2-15);
                yield x==0 || y==0 || x==15 || y==15 ? 0x554134ff : r>20 ? 0xb67d49ff
                    : r>15 ? 0x275787ff : r>10 ? 0x48c6e3ff : r>5 ? 0x94faffff : 0xeaffffff;
            }
            case WICK, CAP -> gray(patch<50 ? 192 : n<80 ? 230 : 255);
            case AMBER, FLINT, COPPER, COBALT, VEIN, GLASS, COAL, IRON, GOLD, RUBY, STARSTEEL -> mineral(tile,x,y,Tile.STONE);
            case LAVA -> lava(x,y,0);
            case CRYSTAL -> {
                int tip=Math.abs(2*x-15);
                if(tip<3 && y<4 || x==4 && y==7 || x==12 && y==11) yield 0xffffffff;
                if(y*2<tip) yield x<8?0x71bcffff:0x4686edff;
                if(y>11+tip/3) yield x<8?0x3478daff:0x3651aaff;
                yield x<3?0x63c6ffff:x<7?0xb5faffff:x<9?0x8fe8ffff:x<13?0x388cfaff:0x5762cfff;
            }
            case BASALT,FISSURE -> {
                boolean split=(x+y/5)%7==0 || (y+x/4)%11==0;
                yield split?(tile==Tile.FISSURE?n<128?0xff7b24ff:0xffd247ff:0x211d32ff)
                    :patch<75?0x48445bff:patch<155?0x363249ff:0x30293eff;
            }
            case SUPPLIES -> x<2 || x>13 || y<2 || y>13?0x603421ff:
                y==6 || y==7?((x+y)/3%2==0?0xffcc50ff:0x322532ff):pixel(Tile.PLANKS,x,y);
            case SEAL_ONE,SEAL_TWO,SEAL_THREE -> {
                int bars=1+tile.ordinal()-Tile.SEAL_ONE.ordinal();
                int dx=x-(9-2*bars);
                yield dx>=0 && dx<bars*4 && dx%4<2 && y>=4 && y<=11?0xffefabff:
                    x==1 || x==14 || y==1 || y==14?0xc67f38ff:patch<100?0x374053ff:0x27344aff;
            }
            case RELIQUARY -> Math.abs(x-8)+Math.abs(y-8)<4?0xff3271ff:
                y%7<2 || x%12<2?0xefad44ff:0x51304aff;
            case LANTERN -> x<2 || x>13 || y<2 || y>13?0x955120ff:
                x==2 || x==13 || y==2 || y==13?0xffbd32ff:Math.abs(x-7)+Math.abs(y-7)<6?0xfffee2ff:0xffda64ff;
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
                yield gray((ledge==0 && joint<6) || (joint==2 && ledge>4) ? 220
                    : ledge==1 && joint<6 ? 255 : patch<74 ? 229 : n<120 ? 235 : 245);
            }
            case SHALE -> {
                int line=(y+x/6+(x>12 ? -1:0))&3;
                yield gray(line==0 ? (n<64 ? 200 : 172) : line==1 ? 255 : patch<130 ? 226 : 240);
            }
        };
    }
}
