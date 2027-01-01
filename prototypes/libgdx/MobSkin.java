import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/** Four original 16-pixel tiles per coat: flank, face, display feathers/trim and tintable details. */
enum MobSkin {
    HARE(0x67392e,0xbc7141,0xffdda0,0xef947b),
    TAME(0x834b34,0xde985b,0xffedbd,0x26cbb9),
    DUCK(0x103d46,0x178d83,0xb5f2d6,0xffab32),
    GOAT(0x694b40,0xdbc39c,0xfff2ce,0x9e7148),
    GLOW(0x185375,0x37c9be,0xe3ffac,0xfaff77),
    STONE(0x293043,0x636c80,0xb4bac0,0xffc047),
    PROWLER(0x211c36,0x51406a,0xa787ad,0xff7655),
    RAM(0x394535,0x879b54,0xd4dc92,0xfccc77),
    BEE(0x4b271b,0xf7a627,0xffea7b,0xc3f4f7),
    OTTER(0x452735,0x8d5040,0xffce89,0xf99758),
    YAK(0x392732,0x744135,0xd4925b,0xffda91),
    FINCH(0x782e33,0xf26b2e,0xffde5c,0xfff3b0),
    BURROW(0x382d36,0x706072,0xb79c9b,0xff914d),
    THORN(0x25442f,0x719744,0xd7e165,0xff5961),
    MIRE(0x133d3e,0x397863,0x93c780,0xffca3e),
    SENTINEL(0x283343,0x477479,0x8ae2ce,0xffbc4e),
    WING(0x291f39,0x674252,0xd96947,0xffbe56),
    GROWER(0x244940,0x57a66a,0xc2e085,0xf2bc55),
    SMITH(0x332838,0x754042,0xde8652,0x88c4c9),
    GRAZER(0x663325,0xc75d2f,0xffbf68,0xffe6a8),
    BEETLE(0x411d2e,0xb43626,0xff8033,0xffda59),
    MOTH(0x36254c,0x8963c4,0xecbbff,0x5dffea),
    CRAB(0x432333,0xa64635,0xf99244,0xffdd72),
    CAVE_MOTH(0x435674,0xc6d6e9,0xfffbea,0x76ffe2),
    KILN(0x231b30,0x574863,0xc9965a,0xff7d24),
    BEAR(0x392224,0x764534,0xd89e68,0xc68142),
    WOLF(0x303847,0x788699,0xd9e5de,0xf4bd52),
    DEER(0x684335,0xbb7446,0xffebc3,0x573425),
    FOX(0x442531,0xe45e22,0xffefd9,0x301f28),
    FROG(0x244933,0x69ac42,0xe0ee85,0xf2c34c),
    EAGLE(0x271e28,0x694630,0xfff6da,0xf9ad24),
    ELDER(0x241c37,0x536c39,0xb3dc59,0xffca58),
    HEN(0x633135,0xc46231,0xffdb91,0xffae38),
    COW(0x312434,0x633e3b,0xffefd3,0xd18e79);

    final int dark,base,light,accent;
    MobSkin(int d,int b,int l,int a) { dark=d; base=b; light=l; accent=a; }

    private int motif(int x,int y) {
        int u=Math.min(x,15-x), v=Math.min(y,15-y);
        int r=(u-4)*(u-4)+(y-7)*(y-7);
        int dot=PixelAtlas.fleck(x/3,y/3);
        return switch(this) {
            case HARE,TAME -> y>12-u/3 || dot<23 ? light : y<4 && x%5<2 ? dark : base;
            case DUCK -> y>11 ? light : y==5+u/3 ? dark : base;
            case GOAT -> y<3 || (u<3 && y>8) ? dark : dot<110 ? light : base;
            case KILN -> (u+y/3)%6==0?accent:y%5==0?dark:y%5==1?light:base;
            case CRAB -> (u+y/3)%5==0?dark:y<3?light:base;
            case CAVE_MOTH -> r<3?accent:r<7?dark:u+v<4?base:light;
            case GLOW,MOTH -> r<5 ? accent : r<12 ? dark : r<18 || u==1 ? light : base;
            case STONE,BURROW -> (x+(y/5)*4)%8==0 || y%5==4 ? dark : y%5==0 ? light : base;
            case PROWLER -> y<10 && (x+y/3)%5<2 ? dark : y>12 ? light : base;
            case RAM -> (x+y/3)%5==0 || (y%5==0 && x%5<3) ? light : dot<32 ? dark : base;
            case BEE -> (x+1)%6<3 ? dark : y<4 ? light : base;
            case OTTER -> y>10+u/3 ? light : y<3 || dot<30 ? dark : base;
            case YAK -> y>10+(x%4) ? dark : y<5 && dot<95 ? light : base;
            case FINCH,WING -> (y+u/2)%6==0 ? dark : (y+u/2)%6<3 ? light : base;
            case THORN -> u==y/2 ? light : (x+y)%7==0 ? dark : base;
            case MIRE -> r<4 || dot<36 ? dark : y>12 || r==5 ? light : base;
            case SENTINEL -> u==1 || v==1 ? dark : u+v==10 ? accent : u+v>10 ? light : base;
            case GROWER -> x%6==0 || y%7==1 ? dark : x%6==1 ? light : base;
            case SMITH -> u==2 && y%3==0 ? accent : u<2 || v<2 ? dark : base;
            case GRAZER -> y>12 || (y<8 && (x+y/4)%6<2) ? light : base;
            case BEAR -> y>9 && u>3 ? light : v<2 ? dark : base;
            case WOLF -> y<3+u ? dark : y>11 ? light : base;
            case DEER -> dot>185 && y<10 ? light : base;
            case FOX -> y>13-u/2 ? light : u<2 ? dark : base;
            case FROG -> r<6 || dot>205 ? dark : base;
            case ELDER -> (u+y/3)%4==0 ? dark : r<7 ? accent : base;
            case EAGLE -> x%4==0 ? dark : y>12 ? light : base;
            case HEN -> (x+y/3)%4==0?dark:y<5?light:base;
            case COW -> u>=5+(y/4)%2?light:dot>153?dark:base;
            case BEETLE -> r<7 ? dark : u==1 || v==1 ? light : base;
        };
    }

    int pixel(int x,int y) {
        int panel=x/16+2*(y/16);
        x%=16; y%=16;
        int n=PixelAtlas.fleck(x/2+ordinal(),y/2);
        int rgb=switch(panel) {
            case 0 -> motif(x,y);
            case 1 -> y>11 ? light : y<2 && n<85 ? dark : base;
            case 2 -> x==0 || y==15 ? dark : y==2 && x>2 && x<13 ? accent : motif(x,y);
            default -> 0xffffff;
        };
        int shade=(y>=14?212:y==0?255:n<57?222:n>175?255:241);
        return ((rgb>>16)*shade/255)<<24 | ((rgb>>8&255)*shade/255)<<16 | ((rgb&255)*shade/255)<<8 | 255;
    }

    Texture texture() {
        var image=new Pixmap(32,32,Pixmap.Format.RGBA8888);
        for(int y=0;y<32;y++) for(int x=0;x<32;x++) image.drawPixel(x,y,pixel(x,y));
        var texture=new Texture(image,true);
        image.dispose();
        texture.setFilter(Texture.TextureFilter.MipMapNearestNearest,Texture.TextureFilter.Nearest);
        return texture;
    }
}
