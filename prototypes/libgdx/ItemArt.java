import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;

/** One sixteen-pixel silhouette for belt, drops and held mineral pieces. */
final class ItemArt {
    static final int FLINT_PICK=-1, COPPER_PICK=-2, CHISEL=-3;

    static int tool(TripWorld w) {
        if(w.beltTools && w.selected>=TripWorld.IRON_PICK && w.selected<=TripWorld.STAR_PICK) return w.selected;
        if (w.stage.tool!=0) return -4-w.stage.tool;
        if (w.stage.cobalt && !w.chiselEquipped) return -4;
        return w.chiselEquipped ? CHISEL : w.copperPick ? COPPER_PICK : w.pick ? FLINT_PICK : 0;
    }

    // A hooked double bevel over a wrapped alder grip. Each row is a sprite row.
    private static final String[] PICK={
        "................", "....####........", "..##++++##......", ".#++=====##.....",
        ".##....#==##....", "......#o#==#....", ".....#oh##=#....", "....#oh#.#=#....",
        "...#oh#..#+#....", "..#oh#...##.....", ".#gh#...........", "#gg#............",
        "#gh#............", ".##.............", "................", "................"
    };
    private static final String[] CUTTER={
        "................","..........###...",".........#++#...","........#+==#...",
        ".......#+==#....","......#+==#.....",".....#ggg#......","....#ogg#.......",
        "...#ohg#........","..#ohh#.........",".#ghh#..........","#ggg#...........",
        "#gg#............",".##.............","................","................"
    };

    static int toolPixel(int k,int x,int y) {
        if(k<=-11) {
            int part=-11-k;
            int color=switch(part/3) {
                case 0 -> 0xb6c8cfff;
                case 1 -> 0x497eedff;
                case 2 -> 0xf4295aff;
                default -> 0x50f3c4ff;
            };
            return switch(toolPixel(-7-part%3,x,y)) {
                case 0 -> 0;
                case 0xffdbadff -> shade(color,1.5f);
                case 0x7d3924ff -> shade(color,.55f);
                default -> color;
            };
        }
        if (k==-10) {
            int d=Math.abs(2*x-15);
            if (y<1 || y>14 || d>Math.min(11,2*y+1)) return 0;
            return d>=Math.min(11,2*y+1)-1 || y==14 || d<=1?0xfbb572ff:0x48738bff;
        }
        if (k<=-7) {
            int d=Math.abs(2*x-15);
            boolean metal=switch(k) {
                case -7 -> y>=2 && y<12 && d<=Math.min(13,2*y+3) && (y<8 || d>8);
                case -8 -> y>=2 && y<14 && d<=(y<6?13:9) && (y>4 || d>=5);
                case -9 -> y>=4 && y<=13 && d>1 && d<=(y<10?9:13);
                default -> false;
            };
            return !metal?0:y==7 || x==4?0xffdbadff:y>=12 || x>10?0x7d3924ff:0xd88855ff;
        }
        if (k==-5 || k==-6) {
            if (k==-5 && x>=7 && x<=14 && y>1 && y<8 && x+y<21) return x>12?0xffdbadff:0xb56435ff;
            if (k==-6 && Math.abs(x-11)+Math.abs(y-4)<5) return y<4?0xffdbadff:0xb56435ff;
            return x+y>=14 && x+y<=16 && x>1 && x<=10 ? 0x9c6543ff : 0;
        }
        char mark=(k==CHISEL ? CUTTER : PICK)[y].charAt(x);
        if (k==-4 && (mark=='+' || mark=='=')) return mark=='+' ? 0x85deffff : 0x3e68caff;
        return switch(mark) {
            case '#' -> 0x392e32ff;
            case 'o' -> 0xd6934fff;
            case 'h' -> 0x845131ff;
            case 'g' -> 0x398c82ff;
            case '+' -> k==CHISEL ? 0xdbd8faff : k==COPPER_PICK ? 0xffc17fff : 0xfff1c7ff;
            case '=' -> k==CHISEL ? 0x897ba6ff : k==COPPER_PICK ? 0xe2703bff : 0xbda68aff;
            default -> 0;
        };
    }

    static boolean sprite(int kind) {
        if(kind>=TripWorld.COAL && kind<=TripWorld.STAR_BAR && kind!=TripWorld.LANTERN || kind>=TripWorld.CORE) return true;
        if(kind==TripWorld.BELL || kind==TripWorld.ROD || kind==TripWorld.SKIFF || kind==TripWorld.STICK || kind==TripWorld.BUCKET || kind==TripWorld.WATER_BUCKET) return true;
        if (FieldBag.gear(kind)) return true;
        if (kind>=TripWorld.SPEAR && kind<=TripWorld.FISH) return true;
        if (kind>=TripWorld.SQUASH_SEED && kind<=TripWorld.SQUASH_MEAL) return true;
        if (kind==TripWorld.STAR || kind==TripWorld.ROPE || kind==TripWorld.COMPASS || kind==TripWorld.CU_BAR || kind==TripWorld.CO_BAR || kind>=TripWorld.BEAN_SEED && kind<=TripWorld.POT) return true;
        if (kind<0 || kind>=TripWorld.BERRIES && kind<=TripWorld.ROAST && kind!=TripWorld.CAMPFIRE) return true;
        return switch(kind) {
            case TripWorld.FLINT, TripWorld.AMBER, TripWorld.COPPER, TripWorld.COBALT,
                 TripWorld.RIDGEGLASS, TripWorld.VEINSTONE, TripWorld.TORCH, TripWorld.TRAIL_MARKER -> true;
            default -> false;
        };
    }

    static int shade(int rgba,float f) {
        return Color.rgba8888(new Color(rgba).mul(f,f,f,1));
    }

    static int icon(int kind,int x,int y) {
        if(kind>=TripWorld.COAL && kind<=TripWorld.STAR_BAR && kind!=TripWorld.LANTERN || kind>=TripWorld.CORE) {
            int color=PlayerPack.MATERIAL[kind];
            if(kind>=TripWorld.MAIZE) {
                int u=Math.abs(x-8),v=y-8;
                return switch(kind) {
                    case TripWorld.MAIZE -> y>=2 && y<=14 && u<=3-Math.abs(v)/4 ?
                        y>10-u?0x63973aff:(x+y)%3==0?0xffe594ff:color:0;
                    case TripWorld.CLOVER -> u*u+(y-5)*(y-5)<17?((x+y)%2==0?color:0xff7894ff):
                        y>6 && y<15 && (x==8 || u+Math.abs(y-11)<4)?0x5ead47ff:0;
                    case TripWorld.COMPOST -> y>=6 && y<=13 && u<=y-5 && u<7 ?
                        (x*3+y)%5==0?0xb1b14aff:shade(color,y>11?.7f:1):0;
                    case TripWorld.EGG -> u*u*2+v*v<36+v*2?shade(color,x<7?1.25f:x>10?.8f:1):0;
                    case TripWorld.MILK -> y>=1 && y<=14 && u<=(y<5?2:4)?
                        y<3?0x965533ff:y==5 || u==4 || y==14?0x74c6d8ff:color:0;
                    default -> y>=5 && y<=12 && u<=6-Math.max(0,y-10)?
                        y>10?0xa6532eff:(x+y)%4==0?0xffdc83ff:color:0;
                };
            }
            if(kind==TripWorld.BLOSSOM) {
                int d=(x-8)*(x-8)+(y-7)*(y-7);
                return d<6?0xffda65ff:d<32 && (Math.abs(x-8)>2 || Math.abs(y-7)>2)?color:
                    x==8 && y>7?0x549a44ff:0;
            }
            if(kind==TripWorld.RUSH) return y>=2 && y<=14 && Math.abs(x-8-(y-8)/4)<=3
                ? (x+y)%3==0?shade(color,.7f):color : 0;
            if(kind==TripWorld.PINE || kind==TripWorld.WILLOW)
                return x>=4 && x<=12 && y>=2 && y<=13?shade(color,y<5?1.35f:x%3==0?.65f:1):0;
            if(kind==TripWorld.ROSE_PANEL || kind==TripWorld.RUSH_PANEL)
                return x>=2 && x<=13 && y>=2 && y<=13?shade(color,y%4==1?.55f:1):0;
            if(kind==TripWorld.CORE) {
                int r=Math.abs(x-8)+Math.abs(y-8);
                return r>7?0:r<3?0xffeb70ff:r<5?0xff7924ff:0x612638ff;
            }
            if(kind==TripWorld.CHALK) return (Math.abs(x-8)<=1 && y>=2 && y<=14 ||
                y<9 && Math.abs(x-8)==y-2)?color:0;
            if(FieldBag.gear(kind)) {
                char mark=PICK[y].charAt(x);
                return mark=='+'?shade(color,1.5f):mark=='='?color:toolPixel(-2,x,y);
            }
            int d=Math.abs(x+y-15);
            if(kind>=TripWorld.MACE && kind<=TripWorld.STAR_BLADE || kind==TripWorld.CINDER_BLADE) {
                if(kind==TripWorld.MACE?Math.max(Math.abs(x-11),Math.abs(y-4))<=3:
                    x>=6 && d<=Math.min(2,15-x) || x-y==-3 && x>=3 && x<=9)
                    return shade(color,x+y<=14?1.4f:x+y>=16?.65f:1);
                return x>=1 && x<=8 && d<=1?0xa56840ff:0;
            }
            int dx=Math.abs(x-8),dy=Math.abs(y-8);
            boolean shape=kind>=TripWorld.IRON_BAR?dy<=3 && dx<=6-dy/2:
                kind==TripWorld.RUBY?dx*3+dy*2<14:dx*dx+dy*dy<31+(x*3+y*7)%9;
            return shape?shade(color,x+y<12?1.55f:y>10 || x>11?.55f:1):0;
        }
        if(kind==TripWorld.BELL) {
            int d=Math.abs(2*x-15);
            if(y<1 || y>14 || d>(y<4?3:y<6?7:y<10?9:y<13?13:3)) return 0;
            return y<3 || y>=12?0x71391aff:y==10 || x==5?0xffec8fff:x>8?0xbd6522ff:0xf8ac32ff;
        }
        if(kind==TripWorld.ROD) {
            if(x==13 && y>=2 && y<=10) return y>=9?0xf65232ff:0xece5c9ff;
            if(Math.abs(x+y-14)>1 || x>13 || x<1) return 0;
            return x<5?0x704025ff:x+y==14?0xffcc74ff:0x97562cff;
        }
        if(kind==TripWorld.SKIFF) {
            int d=Math.abs(2*x-15);
            if(y<4 || y>12 || d>15-Math.max(0,y-8)*2) return 0;
            if(y<7) return d>11?0xffd083ff:y==4?0:0x653621ff;
            if(y==7) return 0xffcf78ff;
            if(y==12 || d>=15-Math.max(0,y-8)*2) return 0x50271cff;
            return y==10?0x156563ff:y<10?0xc27034ff:0x8d4322ff;
        }
        if(kind==TripWorld.STICK) {
            int edge=x+y-15;
            if(Math.abs(edge)>2 || x-y>12 || y-x>12) return 0;
            if(Math.abs(edge)==2 || Math.abs(x-y)>=11) return 0x542e21ff;
            if(x-y>=9) return 0xffdb92ff;
            return edge<0?0xefae59ff:edge==0 && x!=6?0xba7039ff:0x864224ff;
        }
        if(kind==TripWorld.BUCKET || kind==TripWorld.WATER_BUCKET) {
            int d=Math.abs(2*x-15);
            if(y<5) return (y==1 && d<=5 || y>=2 && d==2*y+1)?0xffcc91ff:0;
            if(y>14 || d>=(y>10?10:12)) return 0;
            if(y==5 || y==14) return 0xffb779ff;
            if(y<=8 && d<9) return kind==TripWorld.BUCKET?0x573029ff:y==6?0x97f4edff:0x309bccff;
            return x<5?0xffcd98ff:x<10?0xc36842ff:0x884337ff;
        }
        if (kind==FieldBag.BRACED || kind==FieldBag.SWIFT) {
            int pixel=toolPixel(COPPER_PICK,x,y);
            if (pixel==0xe2703bff || pixel==0xffc17fff) return kind==FieldBag.BRACED?0x9f92eaff:0x59e8e2ff;
            return pixel;
        }
        if (FieldBag.gear(kind)) kind=kind==FieldBag.SHIELD?-10:FieldBag.PICK-1-kind;
        if (kind<0) return toolPixel(kind,x,y);
        int dx=Math.abs(2*x-15), dy=Math.abs(2*y-15);
        if (kind==TripWorld.STAR) {
            int h=Math.abs(y-9);
            if (dx<=1 && y>2 || h==0 && dx<15) return 0xffcc67ff;
            if (dx+2*h<9) return 0x70e5ffff;
            return y<=2 && dx<11?0x4689caff:0;
        }
        if (kind==TripWorld.ROPE) {
            if (dx<=11 && (y%5==2 || y%5==3)) return y%5==2?0xf9cf83ff:0xad6038ff;
            return dx==9 || dx==7?0xd49d61ff:0;
        }
        if (kind==TripWorld.COMPASS) {
            int r=dx*dx+dy*dy;
            if (r>196) return 0;
            if (r>120) return x+y<15?0xffda85ff:0xb26239ff;
            if (Math.abs(x+y-15)<=1) return y<8?0xff6850ff:0x9ad9deff;
            return 0x21343fff;
        }
        if (kind==TripWorld.TORCH) {
            if (y<7 && dx<=Math.min(5,2*y+1)) return dx<3 && y>1 ? 0xffed87ff : 0xff8824ff;
            return dx<=2 && y<15 ? (x==7 ? 0xcd8647ff : 0x78402aff) : 0;
        }
        if (kind==TripWorld.TRAIL_MARKER) {
            if (y<2 || y>14 || dx>(y<7 ? 5 : y<11 ? 9 : 13)) return 0;
            return y<7 ? (y==2 ? 0xe2ffffff : 0x46ddf6ff) : y<11 ? 0x95a3a1ff : 0x536876ff;
        }
        if (sprite(kind)) {
            boolean inside=switch(kind) {
                case TripWorld.SPEAR -> Math.abs(x+y-15)<=1 || x>9 && y<6 && x+y>=12 && x+y<=18;
                case TripWorld.SWORD -> Math.abs(x+y-15)<=(x>5?2:1) || Math.abs(x-y+4)<=1 && dx<12 && dy<12;
                case TripWorld.BOW -> x==4 && dy<15 || Math.abs(x+dy/2-11)<=1;
                case TripWorld.PUMP -> dx*dx+dy*dy<170 && (dx<3 || dy<3 || dx*dx+dy*dy>88);
                case TripWorld.SHEARS -> Math.abs(x-y)<2 || Math.abs(x+y-15)<2 || y>9 && dy<14 && dx>8 && dx<14;
                case TripWorld.WOOL -> dx*dx+dy*dy<140 || (dx-6)*(dx-6)+(dy-6)*(dy-6)<22;
                case TripWorld.PANNIERS -> dx>=3 && dx<=13 && dy<=9 || y==4 && dx<=9;
                case TripWorld.FLOWER -> dx*dx+(2*y-9)*(2*y-9)<75 || dx==1 && y>=5;
                case TripWorld.HONEY -> y>1 && y<14 && dx<=Math.min(11,y);
                case TripWorld.FISH -> (x-6)*(x-6)+dy*dy/2<30 || x>=11 && dy<=2*(x-11);
                case TripWorld.CU_BAR,TripWorld.CO_BAR -> y>=5 && y<=11 && dx<=Math.min(13,y*2-3);
                case TripWorld.SQUASH_SEED -> dx+dy<10 && dx<=5;
                case TripWorld.SQUASH -> dx*dx+dy*dy<145 && y>3;
                case TripWorld.SQUASH_MEAL -> y>=5 && y<=13 && dx<=17-y/2;
                case TripWorld.BEAN -> dx*dx+dy*dy<138 && (x<9 || dy>=5);
                case TripWorld.ROOT -> y>=2 && y<=14 && dx<=14-y;
                case TripWorld.BEAN_SEED,TripWorld.ROOT_SEED,TripWorld.SEED -> dx+dy<10 && dx<=5;
                case TripWorld.GRAIN -> y>=1 && y<15 && (dx<=1 || dx<8 && (x+y)%4<2);
                case TripWorld.POT,TripWorld.STEW -> y>=5 && y<=13 && dx<=17-y/2;
                case TripWorld.RAW_MEAT -> dx*dx+dy*dy<136 && y>3;
                case TripWorld.ROAST -> dx*dx+dy*dy<136 && y>3 && (x+y)%6!=0;
                case TripWorld.BERRIES -> (dx-5)*(dx-5)+(dy-4)*(dy-4)<32;
                case TripWorld.MUSHROOM -> y>=2 && (y<=8 && dx<=y+5 || y<14 && dx<=3);
                case TripWorld.FLINT -> Math.abs(x+y/2-11)<Math.min(4,y/2+1) && y>=1 && y<15;
                case TripWorld.AMBER -> dx*dx+dy*dy<145;
                case TripWorld.COPPER -> Math.abs(x+y/3-10)<6 && y>=4 && y<=11;
                case TripWorld.COBALT -> dx+dy<=12;
                case TripWorld.RIDGEGLASS -> dx<=7 && dx+dy<=15;
                default -> (x+y/3)%6<4 && dx+dy<17 && dy<12;
            };
            if (!inside) return 0;
            int color=PlayerPack.MATERIAL[kind];
            if (x+y<10 || x==6 && y<7) return Color.rgba8888(new Color(color).lerp(Color.WHITE,.55f));
            return shade(color,x+y>=19 ? .56f : x>8 ? .78f : 1);
        }
        int offset=dx/4;
        if (dx>13 || y<offset || y>15-offset) return 0;
        boolean top=y<7-offset;
        var tile=PixelAtlas.face(kind,top ? 1 : 0);
        int rgb=PixelAtlas.pixel(tile,(x*2)&15,(y*2+offset)&15);
        if (tile==PixelAtlas.Tile.GRASS || tile==PixelAtlas.Tile.STONE || tile==PixelAtlas.Tile.SHALE)
            rgb=Color.rgba8888(new Color(rgb).mul(new Color(PlayerPack.MATERIAL[kind])));
        return shade(rgb,top ? 1 : x<8 ? .86f : .64f);
    }

    static Texture texture(int kind) {
        var p=new Pixmap(16,16,Pixmap.Format.RGBA8888);
        p.setBlending(Pixmap.Blending.None);
        for (int y=0;y<16;y++) for (int x=0;x<16;x++) p.drawPixel(x,y,icon(kind,x,y));
        var texture=new Texture(p);
        p.dispose();
        return texture;
    }

    static ModelInstance model(int kind,PixelAtlas atlas) {
        var builder=new ModelBuilder();
        builder.begin();
        if (sprite(kind)) {
            var part=builder.part("item",GL20.GL_TRIANGLES,
                VertexAttributes.Usage.Position|VertexAttributes.Usage.ColorUnpacked,new Material());
            for (int y=0;y<16;y++) for (int x=0;x<16;x++) {
                int color=icon(kind,x,y);
                if ((color&255)==0) continue;
                part.setColor(new Color(color));
                part.box((x-7.5f)/16,(7.5f-y)/16,0,1f/16,1f/16,1f/16);
            }
        } else {
            var part=builder.part("block",GL20.GL_TRIANGLES,PixelAtlas.ATTRIBUTES,atlas.material);
            for (var n:TripTerrain.NORMALS) {
                var tile=PixelAtlas.face(kind,n[1]);
                atlas.use(part,tile);
                int tint=switch(tile) {
                    case GRASS, STONE, SHALE -> PlayerPack.MATERIAL[kind];
                    default -> 0xffffffff;
                };
                float light=n[1]==1 ? 1 : n[0]!=0 ? .74f : .87f;
                part.setColor(new Color(tint).mul(light,light,light,1));
                var normal=new Vector3(n[0],n[1],n[2]);
                var u=n[1]!=0 ? new Vector3(Vector3.X) : new Vector3(n[2],0,-n[0]);
                var v=new Vector3(normal).crs(u);
                var a=new Vector3(normal).scl(.5f).mulAdd(u,-.5f).mulAdd(v,-.5f);
                var b=new Vector3(a).add(u);
                part.rect(a,b,new Vector3(b).add(v),new Vector3(a).add(v),normal);
            }
        }
        return new ModelInstance(builder.end());
    }
}
