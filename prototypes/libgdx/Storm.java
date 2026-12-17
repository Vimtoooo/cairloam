import java.io.*;
import java.util.*;

/** Hosts resolve strikes and spread. Clients receive the last event and live embers. */
final class Storm {
    record Ember(int age,int depth) {}
    final Map<TripWorld.Cell,Ember> fires=new LinkedHashMap<>();
    final List<TripWorld.Cell> burned=new ArrayList<>();
    long struck=-1;
    TripWorld.Cell impact;

    static int phase(TripWorld w) {
        return Math.floorMod(w.timeOfDay-11*TripWorld.HOUR-Math.floorMod(w.seed,3*TripWorld.HOUR),TripWorld.DAY);
    }
    static float fog(TripWorld w) {
        if (w.version<TripWorld.EXPANSION) return 0;
        int t=phase(w)-17*TripWorld.HOUR;
        return Math.clamp(Math.min(t,2*TripWorld.HOUR-t)/600f,0,1);
    }
    static boolean heavy(TripWorld w) {
        return w.version>=TripWorld.EXPANSION && phase(w)>=TripWorld.DAY/2 && w.rain()>0;
    }

    static boolean fuel(TripWorld w,TripWorld.Cell c) {
        if (!w.inside(c) || w.edits.containsKey(c)) return false;
        int k=w.tile(c);
        var patch=w.meadow.patches.get(c);
        return k==TripWorld.WOOD || k==TripWorld.LEAVES ||
            patch!=null && patch.kind()!=TripWorld.GRAIN && w.meadow.stage(patch)>0;
    }
    void ignite(TripWorld w,TripWorld.Cell c,int depth) {
        if ((w.version<TripWorld.CAMP || w.rules().fires()) && depth<=2 && fires.size()<24 && fuel(w,c)) fires.putIfAbsent(c,new Ember(0,depth));
    }

    void strike(TripWorld w,int x,int z,TripWorld... players) {
        int y=w.maxY;
        while (y>w.minY && w.tile(new TripWorld.Cell(x,y,z))==0 && !w.water(x,y,z)) y--;
        impact=new TripWorld.Cell(x,y,z);
        struck=w.meadow.ticks;
        ignite(w,impact,0);
        for (var p:players) if ((w.version<TripWorld.CAMP || w.rules().lightning()) && p!=null && p.graceTicks==0 && !p.sheltered() &&
            Math.hypot(p.x-x-.5,p.z-z-.5)<2.5 && Math.abs(p.y-y)<4) {
            p.lastContact="Lightning";
            p.damage();
        }
    }

    static final int[][] offsets={{0,1,0},{0,-1,0},{1,0,0},{-1,0,0},{0,0,1},{0,0,-1}};
    void tick(TripWorld w,TripWorld first,TripWorld second) {
        burned.clear();
        if (heavy(w) && w.rain()>.9f && phase(w)%420==0) {
            var rng=new Random(w.seed*7919L+w.meadow.ticks);
            var p=first==null || second!=null && rng.nextBoolean()?second:first;
            if (p!=null) {
                int range=rng.nextInt(5)==0?1:14;
                int x=TripWorld.floor(p.x)+rng.nextInt(-range,range+1);
                int z=TripWorld.floor(p.z)+rng.nextInt(-range,range+1);
                if (w.inside(new TripWorld.Cell(x,6,z))) strike(w,x,z,first,second);
            }
        }
        if (w.version>=TripWorld.CAMP && !w.rules().fires()) fires.clear();
        if (fires.isEmpty()) return;
        for (var c:List.copyOf(fires.keySet())) {
            var e=fires.remove(c);
            if (!fuel(w,c)) continue;
            boolean soaked=w.rain()>.4f && e.age>=45 && (!heavy(w) || Math.floorMod(c.hashCode()+struck,4)!=0);
            for (var d:offsets) soaked|=w.water(c.x()+d[0],c.y()+d[1],c.z()+d[2]);
            if (soaked) continue;
            if (e.age==24 && fires.size()<18) for (var d:offsets)
                ignite(w,new TripWorld.Cell(c.x()+d[0],c.y()+d[1],c.z()+d[2]),e.depth+1);
            if (e.age<89 && fires.size()>=24) continue;
            if (e.age<89) fires.put(c,new Ember(e.age+1,e.depth));
            else if (w.meadow.patches.remove(c)==null) {
                w.setTile(c,0);
                burned.add(c);
            }
        }
    }
    void write(DataOutput out) throws IOException {
        out.writeLong(struck);
        if (struck>=0) Runoff.put(out,impact);
        out.writeByte(fires.size());
        for (var entry:fires.entrySet()) {
            Runoff.put(out,entry.getKey());
            out.writeByte(entry.getValue().age);
            out.writeByte(entry.getValue().depth);
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        struck=in.readLong();
        if (struck< -1 || struck>w.meadow.ticks) throw new IOException("Strike time");
        impact=struck>=0?Runoff.get(in,w):null;
        fires.clear();
        int count=in.readUnsignedByte();
        if (count>24) throw new IOException("Fire limit");
        for (int i=0;i<count;i++) {
            var c=Runoff.get(in,w);
            int age=in.readUnsignedByte(),depth=in.readUnsignedByte();
            if (age>89 || depth>2 || !fuel(w,c) || fires.put(c,new Ember(age,depth))!=null)
                throw new IOException("Invalid fire");
        }
    }
}
