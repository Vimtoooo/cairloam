/** Clock-driven 16px tiles. Local UV motion uses the same downstream vector as the swimmer. */
final class WaterArt {
    static final int[] X={1,-1,0,0,1,-1,1,-1}, Z={0,0,1,-1,1,1,-1,-1};
    static final PixelAtlas.Tile[] tiles=PixelAtlas.Tile.values();
    static boolean landing(TripWorld w,TripWorld.Cell c) {
        var map=w.landscape==null?null:w.landscape.rivers;
        if(w.runoff.disconnected.contains(c)) return false;
        if(w.runoff.active.containsKey(Runoff.shift(c,0,1,0)) && w.source(c)) return true;
        if(map==null) return false;
        var reach=map.at(c.x(),c.z());
        if(reach==null || reach.level()!=c.y()) return false;
        for(var d:Runoff.sides) {
            var n=map.at(c.x()+d[0],c.z()+d[1]);
            if(n!=null && n.level()>c.y() && w.water(c.x()+d[0],c.y()+1,c.z()+d[1])) return true;
        }
        return false;
    }
    static PixelAtlas.Tile tile(TripWorld w,TripWorld.Cell c,int normalY) {
        var flow=w.runoff.current(w,c);
        var path=w.runoff.active.get(c);
        if(flow.fall() && normalY==0) return PixelAtlas.Tile.CASCADE;
        if(landing(w,c) || path!=null && path.parent().y()>c.y() && !flow.fall()) return PixelAtlas.Tile.FOAM;
        if(flow.x()==0 && flow.z()==0)
            return w.water(c.x(),c.y()-2,c.z())?PixelAtlas.Tile.DEEP:PixelAtlas.Tile.POOL;
        int dx=(int)Math.signum(flow.x()), dz=(int)Math.signum(flow.z());
        int i=0;
        while(i<7 && (dx!=X[i] || dz!=Z[i])) i++;
        return tiles[PixelAtlas.Tile.EAST.ordinal()+i+(Math.hypot(flow.x(),flow.z())>.03?8:0)];
    }
    static int pixel(PixelAtlas.Tile tile,int x,int y,int t) {
        int dir=tile.ordinal()-PixelAtlas.Tile.EAST.ordinal();
        if(dir>=0 || tile==PixelAtlas.Tile.CASCADE) {
            boolean fall=dir<0, fast=fall || dir>=8;
            int u=fall?0:X[dir&7], v=fall?1:Z[dir&7];
            int shift=fast?t*2:t/2;
            int a=(x-u*shift)&15,b=(y-v*shift)&15;
            int lane=(a*v-b*u)&15, along=(u==0?b:a);
            int phase=(along+((lane*37+lane*lane*13)>>2))&15;
            if(fast && (phase<3 && lane%3==0 || phase==7 && lane%4==1)) return 0xd9fff6ff;
            if(phase<5 && lane%3==1) return 0x84e3dcff;
            if(phase<9 && lane%3==2) return 0x238aa2ff;
            return phase<8?0x349eb0ff:0x41b6bcff;
        }
        if(tile==PixelAtlas.Tile.FOAM) {
            int grain=PixelAtlas.fleck(x,(y+t)&15);
            return grain<98?0xe3fffbff:grain<169?0x97ebdfff:0x46aeb9ff;
        }
        boolean deep=tile==PixelAtlas.Tile.DEEP;
        int pulse=Math.abs(((t+y*7)&31)-16);
        int wave=(x+y*5+(y*y>>2)+pulse/4)&15;
        if((y==2 || y==7 || y==13) && wave<2+(pulse<6?2:0) && pulse<12) return deep?0x65b6caff:0xa6eee4ff;
        if(wave<5 && (y==3 || y==8 || y==14)) return deep?0x207397ff:0x50bfbfff;
        return wave<10?(deep?0x1b618cff:0x39aab4ff):(deep?0x236991ff:0x3eb2b7ff);
    }
}
