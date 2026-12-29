import java.util.*;

/** A region owns an entrance, a continuous descent and two side galleries.
 * Samples never depend on edits, visibility or which region loaded first. */
final class DeepCaves {
    private final Region[] regions=new Region[64];
    private final TripWorld w;
    DeepCaves(TripWorld w) { this.w=w; }

    static final class Region {
        final BitSet[] cuts=new BitSet[64], floors=new BitSet[64];
        final List<TripWorld.Cell> path=new ArrayList<>();
        Underground site;
        Set<TripWorld.Cell> flow;
        final List<TripWorld.Cell> basins=new ArrayList<>();
        static int part(int x,int z) { return ((x&127)>>4)*8+((z&127)>>4); }
        static int bit(int x,int y,int z) { return (y+64)*256+(x&15)*16+(z&15); }
        boolean open(int x,int y,int z) {
            var mask=cuts[part(x,z)];
            return mask!=null && mask.get(bit(x,y,z));
        }
        boolean floor(int x,int y,int z) {
            var mask=floors[part(x,z)];
            return mask!=null && mask.get(bit(x,y,z));
        }
        void support(int x,int y,int z) {
            int p=part(x,z),i=bit(x,y,z);
            if(floors[p]==null) floors[p]=new BitSet();
            floors[p].set(i);
            cuts[p].clear(i);
        }
        void cut(int x,int y,int z) {
            if(y< -61) return;
            int p=part(x,z);
            if(cuts[p]==null) cuts[p]=new BitSet();
            cuts[p].set(bit(x,y,z));
        }
        void chamber(int x,int y,int z,int r,int height) {
            for(int i=-r;i<=r;i++) for(int j=-r;j<=r;j++) {
                double scale=1-(i*i+j*j)/(double)(r*r);
                if(scale<0) continue;
                int top=y+1+(int)(Math.sqrt(scale)*height);
                for(int k=y;k<=top;k++) cut(x+i,k,z+j);
            }
        }
    }

    Region region(int x,int z) {
        int rx=(x+512)>>7,rz=(z+512)>>7,index=rx*8+rz;
        if(regions[index]==null) regions[index]=generate(rx*128-512,rz*128-512);
        return regions[index];
    }
    boolean open(int x,int y,int z) {
        return y>=-61 && y<=w.maxY && Math.abs(z)>6 && region(x,z).open(x,y,z);
    }

    final List<TripWorld.Cell> cooled=new ArrayList<>();
    boolean hot(int x,int y,int z) {
        Region r=region(x,z);
        if(r.basins.isEmpty()) return false;
        if(r.flow==null) {
            r.flow=new HashSet<>();
            for(var spring:r.basins) fill(r.flow,spring);
        }
        return r.flow.contains(new TripWorld.Cell(x,y,z));
    }

    // Rebuild only after a terrain edit. A blocked spring stops feeding its entire pool.
    private void fill(Set<TripWorld.Cell> flow,TripWorld.Cell spring) {
        record Front(TripWorld.Cell cell,int left) {}
        var queue=new ArrayDeque<Front>();
        // One in eight upper springs has enough pressure for a small pool.
        int radius=spring.y()<=-48?6:Math.floorMod(spring.hashCode()^w.seed,8)==0?2:0;
        queue.add(new Front(spring,radius));
        while(!queue.isEmpty()) {
            var f=queue.remove();
            var c=f.cell();
            if(c.y()< -61 || w.tile(c)!=0 || !flow.add(c)) continue;
            var down=Runoff.shift(c,0,-1,0);
            if(w.tile(down)==0) queue.add(new Front(down,f.left()));
            else if(f.left()>0) for(var side:Runoff.sides)
                queue.add(new Front(Runoff.shift(c,side[0],0,side[1]),f.left()-1));
        }
    }

    void cool(TripWorld a,TripWorld b) {
        cooled.clear();
        if(w.runoff.wet.isEmpty() && w.runoff.placed.isEmpty()) return;
        var contact=new HashSet<TripWorld.Cell>();
        for(var set:List.of(w.runoff.wet,w.runoff.placed)) for(var c:set) if(c.y()<=0) {
            contact.add(c);
            contact.add(Runoff.shift(c,0,-1,0));
            for(var d:Runoff.sides) contact.add(Runoff.shift(c,d[0],0,d[1]));
        }
        for(var c:contact) if(w.lava(c.x(),c.y(),c.z()) && !occupies(a,c) && !occupies(b,c)) cooled.add(c);
        for(var c:cooled) w.setTile(c,TripWorld.STONE);
    }
    private static boolean occupies(TripWorld p,TripWorld.Cell c) {
        return p!=null && Math.abs(p.x-c.x()-.5)<.8 && Math.abs(p.z-c.z()-.5)<.8 &&
            p.y<c.y()+1 && p.y+p.bodyHeight()>c.y();
    }

    // Two-block clusters, staggered by depth. Keep the legacy copper and cobalt seams.
    int ore(int x,int y,int z) {
        if(y==-4 || y==-11) return 0;
        int h=(int)w.seed ^ (x>>1)*73856093 ^ (y>>1)*19349663 ^ (z>>1)*83492791;
        h=(h^(h>>>16))*0x45d9f3b;
        int roll=(h^(h>>>16))&255;
        if(y>=-18 && roll<14) return TripWorld.COAL;
        if(y<=-7 && y>=-30 && roll>=14 && roll<26) return TripWorld.IRON;
        if(y<=-16 && y>=-38 && roll>=26 && roll<34) return TripWorld.COBALT;
        if(y<=-18 && y>=-42 && roll>=34 && roll<42) return TripWorld.GOLD;
        if(y<=-29 && y>=-52 && roll>=42 && roll<48) return TripWorld.RUBY;
        if(y<=-49 && roll>=48 && roll<52) return TripWorld.STARSTEEL;
        return 0;
    }

    private Region generate(int ox,int oz) {
        var r=new Region();
        var rand=new Random(w.seed*1000003L+ox*739391L+oz*193939L);
        int dir=rand.nextBoolean()?1:-1;
        int x=ox+(dir==1?11:116),z=oz+64;
        int best=Integer.MIN_VALUE;
        for(int j=32;j<=95;j++) {
            int h=w.height(x,oz+j);
            if(h<8 || h>28 || w.landscape.waterLevel(x,oz+j)>=h) continue;
            int score=rand.nextInt(12)-Math.abs(h-12);
            if(score>best) { best=score; z=oz+j; }
        }
        if(best==Integer.MIN_VALUE) return r;
        int start=w.height(x,z),phase=rand.nextInt(100);
        int lastZ=z;
        for(int i=0;i<=104;i++) {
            int bx=x+dir*i;
            int bz=z+(int)Math.round(5*(Math.sin((i+phase)*.14)-Math.sin(phase*.14)));
            int y=start-(start+60)*i/104;
            int width=1+(int)(1.6+1.55*Math.sin(i*.21+phase));
            int high=3+(int)(1.6+1.5*Math.cos(i*.18+phase));
            // Include both sides of every turn so the player can take cardinal steps.
            for(int j=Math.min(bz,lastZ)-width;j<=Math.max(bz,lastZ)+width;j++)
                for(int k=y;k<=y+high-Math.abs(j-bz)/2;k++) r.cut(bx,k,j);
            r.path.add(new TripWorld.Cell(bx,y,bz));
            if(i<4) for(int j=-1;j<=1;j++)
                for(int k=y;k<=w.height(bx,bz+j)+2;k++) r.cut(bx,k,bz+j);
            lastZ=bz;
            if(i==44 || i==75) {
                int sign=bz<oz+64?1:-1;
                for(int j=1;j<=25;j++) r.chamber(bx+(int)(3*Math.sin(j*.2)),y,bz+sign*j,2,2);
                int cx=bx-2,cz=bz+sign*25;
                r.chamber(cx,y,cz,6+rand.nextInt(4),6);
                if(rand.nextInt(4)==0) {
                    // Keep the guardian pedestal clear of upper springs.
                    // The two offsets sum to eight, preserving the spring pressure hash.
                    boolean ruin=i==75 && w.version>=TripWorld.UNDERGROUND;
                    r.basins.add(ruin?new TripWorld.Cell(cx-5,y,cz-3):new TripWorld.Cell(cx,y,cz));
                }
            }
            if(i==96) {
                int sign=bz<oz+64?1:-1;
                r.chamber(bx,y,bz+sign*6,10,10);
                r.basins.add(new TripWorld.Cell(bx,y,bz+sign*9));
            }
        }
        if(w.version>=TripWorld.UNDERGROUND) r.site=new Underground(r,oz);
        // Keep a walkable spine where a wider chamber intersects a later step.
        lastZ=z;
        for(var c:r.path) {
            for(int j=Math.min(c.z(),lastZ);j<=Math.max(c.z(),lastZ);j++)
                r.support(c.x(),c.y()-1,j);
            lastZ=c.z();
        }
        return r;
    }
}
