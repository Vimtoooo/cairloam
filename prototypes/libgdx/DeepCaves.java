import java.util.*;
import java.io.*;

/** A region owns an entrance, a continuous descent and two side galleries.
 * Samples never depend on edits, visibility or which region loaded first. */
final class DeepCaves {
    private final Region[] regions=new Region[64];
    private final TripWorld w;
    DeepCaves(TripWorld w) { this.w=w; }

    static final class Region {
        final BitSet[] cuts=new BitSet[64], floors=new BitSet[64];
        final List<TripWorld.Cell> path=new ArrayList<>();
        int layout;
        boolean transverse;
        final Set<TripWorld.Cell> water=new HashSet<>();
        TripWorld.Cell world(TripWorld.Cell c) {
            return transverse?new TripWorld.Cell(c.z(),c.y(),c.x()):c;
        }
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
            if(transverse) { int t=x; x=z; z=t; }
            int p=part(x,z),i=bit(x,y,z);
            if(floors[p]==null) floors[p]=new BitSet();
            floors[p].set(i);
            cuts[p].clear(i);
        }
        void cut(int x,int y,int z) {
            if(y< -61) return;
            if(transverse) { int t=x; x=z; z=t; }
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
    // Existing natural pools start full. An edit exposes one new cell per two water pulses.
    final Map<TripWorld.Cell,Long> arrivals=new HashMap<>();

    private long opened;
    private static long mask(int x,int z) {
        return 1L<<(((x+512)>>7)*8+((z+512)>>7));
    }
    void explore(TripWorld p) {
        if(p==null || p.y>4) return;
        int x=(int)Math.floor(p.x),z=(int)Math.floor(p.z);
        if(x<w.minX || x>w.maxX || z<w.minZ || z>w.maxZ || (opened&mask(x,z))!=0) return;
        var r=region(x,z);
        hot(x,-1,z);
        opened|=mask(x,z);
        if(!r.basins.isEmpty()) {
            changed(r.basins.getFirst());
            if(w.version>=TripWorld.KARST) for(var c:r.flow) if(!arrivals.containsKey(c)) w.pieces.dynamics.heat(w,c);
        }
        for(var c:r.water) if(w.tile(c)==0) w.runoff.inspect(w,c);
    }

    void changed(TripWorld.Cell c) {
        var r=region(c.x(),c.z());
        var old=r.flow;
        r.flow=null;
        if(w.version<TripWorld.WILDS || old==null) return;
        hot(c.x(),c.y(),c.z());
        if(r.flow==null) return;
        if(old.equals(r.flow)) return;
        // An edit in another arm must not restart the clock on a moving front.
        var pending=new HashMap<TripWorld.Cell,Long>();
        for(var cell:old) if(arrivals.containsKey(cell)) pending.put(cell,arrivals.get(cell));
        for(var before:old) if(!r.flow.contains(before)) {
            arrivals.remove(before);
            w.runoff.dirty.add(before);
        }
        var queue=new ArrayDeque<TripWorld.Cell>();
        for(var cell:r.flow) {
            if(!old.contains(cell) || arrivals.getOrDefault(cell,0L)>w.meadow.ticks)
                arrivals.put(cell,Long.MAX_VALUE);
            else arrivals.remove(cell);
            if(r.basins.contains(cell)) arrivals.remove(cell);
            if(!arrivals.containsKey(cell)) queue.add(cell);
        }
        while(!queue.isEmpty()) {
            var from=queue.remove();
            long when=arrivals.getOrDefault(from,w.meadow.ticks)+12;
            var down=Runoff.shift(from,0,-1,0);
            if(w.tile(down)==0) offer(queue,down,when,pending);
            else for(var side:Runoff.sides) offer(queue,Runoff.side(from,side),when,pending);
        }
    }
    private void offer(ArrayDeque<TripWorld.Cell> queue,TripWorld.Cell c,long when,Map<TripWorld.Cell,Long> pending) {
        long due=pending.getOrDefault(c,when);
        if(due>when-12) when=Math.min(when,due);
        if(arrivals.getOrDefault(c,0L)>when) {
            arrivals.put(c,when);
            queue.add(c);
        }
    }
    void pulse() {
        arrivals.entrySet().removeIf(e->{
            if(e.getValue()>w.meadow.ticks) return false;
            if(w.version>=TripWorld.KARST) w.pieces.dynamics.heat(w,e.getKey());
            w.runoff.dirty.add(e.getKey());
            return true;
        });
    }
    void write(DataOutput out) throws IOException {
        out.writeInt(~arrivals.size());
        out.writeLong(opened);
        for(var e:arrivals.entrySet()) {
            Runoff.put(out,e.getKey());
            out.writeLong(e.getValue());
        }
    }
    void read(DataInput in) throws IOException {
        var previous=new HashSet<>(arrivals.keySet());
        arrivals.clear();
        int n=in.readInt();
        long active=n<0?in.readLong():0;
        if(n<0) n=~n;
        if(n>1000000) throw new IOException("Invalid lava count");
        for(int i=0;i<64;i++) if(((active^opened)&(1L<<i))!=0 && regions[i]!=null)
            regions[i].flow=null;
        opened=active;
        while(n-->0) {
            var c=Runoff.get(in,w);
            long tick=in.readLong();
            if(c.y()>=0 || tick<0 || arrivals.put(c,tick)!=null) throw new IOException("Invalid lava front");
        }
        for(var c:arrivals.keySet()) if(!previous.contains(c)) w.runoff.dirty.add(c);
        previous.removeAll(arrivals.keySet());
        w.runoff.dirty.addAll(previous);
    }

    boolean hot(int x,int y,int z) {
        Region r=region(x,z);
        if(r.basins.isEmpty()) return false;
        if(r.flow==null) {
            r.flow=new HashSet<>();
            for(var spring:r.basins) fill(r.flow,spring);
        }
        var cell=new TripWorld.Cell(x,y,z);
        return r.flow.contains(cell) && arrivals.getOrDefault(cell,0L)<=w.meadow.ticks;
    }

    // Rebuild only after a terrain edit. A blocked spring stops feeding its entire pool.
    private void fill(Set<TripWorld.Cell> flow,TripWorld.Cell spring) {
        record Front(TripWorld.Cell cell,int left) {}
        var queue=new ArrayDeque<Front>();
        // Preserve isolated legacy springs. New shallow pools can feed short channels.
        int radius=spring.y()<=-48?6:w.version>=TripWorld.WILDS?3:
            Math.floorMod(spring.hashCode()^w.seed,8)==0?2:0;
        boolean active=(opened&mask(spring.x(),spring.z()))!=0;
        if(active) radius+=8;
        var reach=new HashMap<TripWorld.Cell,Integer>();
        queue.add(new Front(spring,radius));
        while(!queue.isEmpty()) {
            var f=queue.remove();
            var c=f.cell();
            if(c.y()< -61 || !w.inside(c) || w.tile(c)!=0 ||
                mask(c.x(),c.z())!=mask(spring.x(),spring.z()) ||
                reach.getOrDefault(c,-1)>=f.left()) continue;
            reach.put(c,f.left());
            flow.add(c);
            var down=Runoff.shift(c,0,-1,0);
            if(w.tile(down)==0) queue.add(new Front(down,active?8:f.left()));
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
        for(var c:cooled) {
            boolean source=region(c.x(),c.z()).basins.contains(c);
            int rock=TripWorld.STONE;
            if(w.version>=TripWorld.KARST) {
                if(source) rock=TripWorld.BASALT;
                else if(w.water(c.x(),c.y(),c.z()) && !w.water(c.x(),c.y()+1,c.z())) rock=TripWorld.RIDGEGLASS;
            }
            w.setTile(c,rock);
        }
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
        if(w.version>=TripWorld.WILDS && ((h>>>12)&1)!=0) return 0;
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
        // Keep the teaching mine. Other regions roll independently for ruins.
        boolean natural=w.version>=TripWorld.KARST && !(ox==-128 && oz==0) && rand.nextInt(5)!=0;
        if(natural && rand.nextBoolean()) {
            r.transverse=true;
            int t=ox; ox=oz; oz=t;
        }
        int dir=rand.nextBoolean()?1:-1;
        int x=ox+(dir==1?11:116),z=oz+64;
        int best=Integer.MIN_VALUE;
        for(int j=32;j<=95;j++) {
            int h=r.transverse?w.height(oz+j,x):w.height(x,oz+j);
            if(h<8 || h>28 || (r.transverse?w.landscape.waterLevel(oz+j,x):w.landscape.waterLevel(x,oz+j))>=h) continue;
            int score=rand.nextInt(12)-Math.abs(h-12);
            if(score>best) { best=score; z=oz+j; }
        }
        if(best==Integer.MIN_VALUE) return r;
        int start=r.transverse?w.height(z,x):w.height(x,z),phase=rand.nextInt(100);
        boolean varied=w.version>=TripWorld.WILDS;
        if(varied) r.layout=1+rand.nextInt(4);
        double bend=varied?3+rand.nextInt(6):5;
        if(natural) bend=7+rand.nextInt(6);
        double frequency=varied?.84/bend:.14;
        int terrace=varied?rand.nextInt(18,81):0;
        int lastZ=z;
        for(int i=0;i<=104;i++) {
            int bx=x+dir*i;
            int bz=z+(int)Math.round(bend*(Math.sin((i+phase)*frequency)-Math.sin(phase*frequency)));
            int grade=varied?i-Math.clamp(i-terrace,0,6):i;
            int y=start-(start+60)*grade/(varied?98:104);
            int width=1+(int)(1.6+1.55*Math.sin(i*.21+phase));
            int high=3+(int)(1.6+1.5*Math.cos(i*.18+phase));
            // Include both sides of every turn so the player can take cardinal steps.
            for(int j=Math.min(bz,lastZ)-width;j<=Math.max(bz,lastZ)+width;j++)
                for(int k=y;k<=y+high-Math.abs(j-bz)/2;k++) r.cut(bx,k,j);
            r.path.add(new TripWorld.Cell(bx,y,bz));
            if(i<4) for(int j=-1;j<=1;j++)
                for(int k=y;k<=(r.transverse?w.height(bz+j,bx):w.height(bx,bz+j))+2;k++) r.cut(bx,k,bz+j);
            lastZ=bz;
            if(varied && (i==terrace || r.layout>=3 && i==62)) {
                int side=bz<oz+64?1:-1;
                for(int j=0;j<12+r.layout*2;j++)
                    r.chamber(bx+j/4,y,bz+side*j,2,3);
                r.chamber(bx+4,y,bz+side*(12+r.layout*2),3+r.layout,3+r.layout);
            }
            if(i==44 || i==75) {
                int sign=bz<oz+64?1:-1;
                for(int j=1;j<=25;j++) r.chamber(bx+(int)(3*Math.sin(j*.2)),y,bz+sign*j,2,2);
                int cx=bx-2,cz=bz+sign*25;
                r.chamber(cx,y,cz,6+rand.nextInt(4),6+r.layout);
                if(varied) for(int arm=0;arm<r.layout;arm++)
                    r.chamber(cx+(arm%2==0?6:-6),y,cz+(arm<2?3:-3),4,4);
                if(natural && i==44) {
                    // Sink a water lens below the gallery lip so the ramp stays dry.
                    for(int a=-4;a<=4;a++) for(int b=-4;b<=4;b++) {
                        int d=a*a+b*b;
                        if(d>16) continue;
                        for(int depth=1;depth<=(d<=6?2:1);depth++) {
                            r.cut(cx+a,y-depth,cz+b);
                            r.water.add(r.world(new TripWorld.Cell(cx+a,y-depth,cz+b)));
                        }
                    }
                } else if(rand.nextInt(4)==0) {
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
        if(!natural && w.version>=TripWorld.UNDERGROUND) r.site=new Underground(r,oz);
        // Keep a walkable spine where a wider chamber intersects a later step.
        lastZ=z;
        for(var c:r.path) {
            for(int j=Math.min(c.z(),lastZ);j<=Math.max(c.z(),lastZ);j++)
                r.support(c.x(),c.y()-1,j);
            lastZ=c.z();
        }
        r.path.replaceAll(r::world);
        r.basins.replaceAll(r::world);
        return r;
    }
}
