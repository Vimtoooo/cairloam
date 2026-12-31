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
    // The host can be in another region or offline. Resolve each event at the affected column.
    static String region(TripWorld w,int x,int z) {
        return w.version>=TripWorld.REGIONAL ? w.landscape.at(x,z).region() : "";
    }
    static float rainAt(TripWorld w,int x,int z) {
        float front=w.front();
        if(front==0) return 0;
        return switch(region(w,x,z)) {
            case "Desert","Snowy Mountains" -> 0;
            case "Pine Forest" -> front*(1-Seasons.winter(w));
            case "Flowering Meadow" -> front*.75f;
            default -> front;
        };
    }
    static float snowAt(TripWorld w,int x,int z) {
        if(w.front()==0) return 0;
        return switch(region(w,x,z)) {
            case "Snowy Mountains" -> w.front();
            case "Pine Forest" -> w.front()*Seasons.winter(w);
            default -> 0;
        };
    }
    static float fog(TripWorld w) {
        if (w.version<TripWorld.EXPANSION) return 0;
        int t=phase(w)-17*TripWorld.HOUR;
        float morning=Math.clamp(Math.min(t,2*TripWorld.HOUR-t)/600f,0,1);
        return switch(region(w,TripWorld.floor(w.x),TripWorld.floor(w.z))) {
            case "Desert" -> 0;
            case "Swamp" -> Math.max(morning,.72f*w.front());
            case "Pine Forest" -> Math.max(.85f*morning,.32f*w.front());
            case "Snowy Mountains" -> Math.max(.45f*morning,.55f*w.front());
            case "Flowering Meadow" -> .4f*morning;
            default -> morning;
        };
    }
    static boolean heavy(TripWorld w) {
        return thunderAt(w,TripWorld.floor(w.x),TripWorld.floor(w.z));
    }
    static boolean thunderAt(TripWorld w,int x,int z) {
        return w.version>=TripWorld.EXPANSION && phase(w)>=TripWorld.DAY/2 && rainAt(w,x,z)>0
            && !region(w,x,z).equals("Flowering Meadow");
    }

    static boolean fuel(TripWorld w,TripWorld.Cell c) {
        if (!w.inside(c)) return false;
        int k=w.tile(c);
        var patch=w.meadow.patches.get(c);
        // Preserve the expedition rule protecting rebuilt timber and occupied storage.
        if(w.edits.containsKey(c)) return w.version>=TripWorld.KARST && k==TripWorld.LEAVES;
        return k==TripWorld.WOOD || k==TripWorld.LEAVES ||
            patch!=null && patch.kind()!=TripWorld.GRAIN && w.meadow.stage(patch)>0;
    }
    void ignite(TripWorld w,TripWorld.Cell c,int depth) {
        if ((!w.hasRules() || w.rules().fires()) && depth<=2 && fires.size()<24 && fuel(w,c)) fires.putIfAbsent(c,new Ember(0,depth));
    }

    void strike(TripWorld w,int x,int z,TripWorld... players) {
        int y=w.maxY;
        while (y>w.minY && w.tile(new TripWorld.Cell(x,y,z))==0 && !w.water(x,y,z)) y--;
        impact=new TripWorld.Cell(x,y,z);
        struck=w.meadow.ticks;
        ignite(w,impact,0);
        for (var p:players) if ((!w.hasRules() || w.rules().lightning()) && p!=null && p.graceTicks==0 && !p.sheltered() &&
            Math.hypot(p.x-x-.5,p.z-z-.5)<2.5 && Math.abs(p.y-y)<4) {
            p.recordHit("Lightning",Float.NaN,false);
            p.damage();
        }
    }

    static final int[][] offsets={{0,1,0},{0,-1,0},{1,0,0},{-1,0,0},{0,0,1},{0,0,-1}};
    void tick(TripWorld w,TripWorld first,TripWorld second) {
        burned.clear();
        if (phase(w)%420==0 && phase(w)>=TripWorld.DAY/2 && w.front()>.9f) {
            var rng=new Random(w.seed*7919L+w.meadow.ticks);
            var p=first==null || second!=null && rng.nextBoolean()?second:first;
            if (p!=null) {
                int range=rng.nextInt(5)==0?1:14;
                int x=TripWorld.floor(p.x)+rng.nextInt(-range,range+1);
                int z=TripWorld.floor(p.z)+rng.nextInt(-range,range+1);
                if (w.inside(new TripWorld.Cell(x,6,z)) && thunderAt(w,x,z)) strike(w,x,z,first,second);
            }
        }
        if (w.hasRules() && !w.rules().fires()) fires.clear();
        if (fires.isEmpty()) return;
        for (var c:List.copyOf(fires.keySet())) {
            var e=fires.remove(c);
            if (!fuel(w,c)) continue;
            boolean soaked=w.version>=TripWorld.KARST ? rainAt(w,c.x(),c.z())>.4f || snowAt(w,c.x(),c.z())>.4f : e.age>=45 && (rainAt(w,c.x(),c.z())>.4f || snowAt(w,c.x(),c.z())>.4f)
                && (!thunderAt(w,c.x(),c.z()) || Math.floorMod(c.hashCode()+struck,4)!=0);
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
