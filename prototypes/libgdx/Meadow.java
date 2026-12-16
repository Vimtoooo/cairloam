import java.io.*;
import java.util.*;

/** One active-time clock and one set of resources per expedition, shared by both seats. */
final class Meadow {
    record Patch(int kind,long ready) {}
    final Map<TripWorld.Cell,Patch> patches=new LinkedHashMap<>();
    long ticks;
    final ReedHare[] hares=new ReedHare[ReedHare.COUNT];

    // The player selects a visible hare or dropped portion. Terrain limits the interaction ray.
    ReedHare target(TripWorld w,double yaw,double pitch) {
        if (w.version<TripWorld.HOMESTEAD) return null;
        double eye=w.y+(w.crouched?.78:1.6);
        double dx=Math.cos(yaw)*Math.cos(pitch),dy=Math.sin(pitch),dz=Math.sin(yaw)*Math.cos(pitch);
        double best=4;
        ReedHare nearest=null;
        for (var h:hares) {
            if (!h.alive() && !h.dropped) continue;
            double x=h.px()-w.x, y=h.y+(h.dropped?.16:.37+h.hop())-eye, z=h.pz()-w.z;
            double t=dx*x+dy*y+dz*z;
            if (t<=0 || t>best || x*x+y*y+z*z-t*t>.18) continue;
            if (w.trace((float)w.x,(float)eye,(float)w.z,(float)dx,(float)dy,(float)dz,(float)t)!=null) continue;
            nearest=h;
            best=t;
        }
        return nearest;
    }

    int targetId(TripWorld w,double yaw,double pitch) {
        var h=target(w,yaw,pitch);
        return h==null ? -1 : h.id;
    }

    String prompt(TripWorld w,double yaw,double pitch) {
        var h=target(w,yaw,pitch);
        if (h==null) return "";
        return h.dropped ? "H  Gather meat" : "H  Hunt reed hare";
    }

    boolean occupied(TripWorld.Cell cell) {
        for (var hare:hares) if (hare!=null && hare.occupies(cell)) return true;
        return false;
    }

    void tick(TripWorld world,TripWorld first,TripWorld second) {
        ticks++;
        for (var hare:hares) hare.tick(world,first,second,ticks);
    }

    private void populateHares(TripWorld w) {
        for (int i=0;i<hares.length;i++) {
            hares[i]=new ReedHare(i);
            hares[i].spawn(w);
        }
    }
    static final int LIMIT=256, GROW=5400;

    void populate(TripWorld w) {
        if (w.version<TripWorld.HOMESTEAD) return;
        populateHares(w);
        var rng=new Random(w.seed);
        int berries=0,caps=0;
        for (int i=0;i<1800 && (berries<18 || caps<12);i++) {
            int x=rng.nextInt(49)-24,z=(rng.nextBoolean()?1:-1)*(3+rng.nextInt(15));
            var c=new TripWorld.Cell(x,w.height(x,z),z);
            if (!clear(w,c) || patches.containsKey(c)) continue;
            boolean canopy=false;
            for (int dy=2;dy<=9;dy++)
                if (w.tile(new TripWorld.Cell(x,c.y()+dy,z))==TripWorld.LEAVES) canopy=true;
            if (canopy ? caps>=12 : berries>=18) continue;
            int kind=canopy ? TripWorld.MUSHROOM : berries%3==2 ? TripWorld.SEED : TripWorld.BERRIES;
            patches.put(c,new Patch(kind,0));
            if (canopy) caps++; else berries++;
        }
    }

    static boolean clear(TripWorld w,TripWorld.Cell c) {
        var above=new TripWorld.Cell(c.x(),c.y()+1,c.z());
        return w.tile(c)==TripWorld.SOIL && w.inside(above) && w.tile(above)==0
            && !w.water(c.x(),c.y()+1,c.z());
    }

    boolean handles(TripWorld w,TripWorld.Cell c) {
        return w.version>=TripWorld.HOMESTEAD && (patches.containsKey(c)
            || w.bag.kind[w.hand]==TripWorld.SEED && w.tile(c)==TripWorld.SOIL);
    }

    boolean gather(TripWorld w,TripWorld.Cell c) {
        if (!clear(w,c)) return false;
        var patch=patches.get(c);
        if (patch==null) {
            if (w.bag.kind[w.hand]!=TripWorld.SEED || patches.size()>=LIMIT) return false;
            w.bag.take(TripWorld.SEED,1,w.hand);
            patches.put(c,new Patch(TripWorld.GRAIN,ticks+GROW));
            w.selectSlot(w.hand);
            return true;
        }
        if (ticks<patch.ready) return false;
        if (patch.kind==TripWorld.GRAIN) {
            var trial=new FieldBag();
            trial.copyFrom(w.bag);
            if (trial.add(TripWorld.GRAIN,1)!=1 || trial.add(TripWorld.SEED,1)!=1) return false;
            w.bag.copyFrom(trial);
            w.selectSlot(w.hand);
            patches.remove(c);
            return true;
        }
        if (w.bag.add(patch.kind,1)!=1) return false;
        w.storm.fires.remove(c);
        patches.put(c,new Patch(patch.kind,ticks+7200));
        w.selectSlot(w.hand);
        return true;
    }

    int stage(Patch p) {
        if (ticks>=p.ready) return p.kind;
        if (p.kind!=TripWorld.GRAIN) return 0;
        return p.ready-ticks>GROW/2 ? -1 : -2;
    }

    void write(DataOutput out) throws IOException {
        out.writeByte(3);
        out.writeLong(ticks);
        out.writeShort(patches.size());
        for (var entry:patches.entrySet()) {
            var c=entry.getKey();
            out.writeInt(c.x()); out.writeInt(c.y()); out.writeInt(c.z());
            out.writeByte(entry.getValue().kind); out.writeLong(entry.getValue().ready);
        }
        for (var hare:hares) hare.write(out);
    }

    void read(DataInput in,TripWorld w) throws IOException {
        int format=in.readUnsignedByte();
        if (format<1 || format>3) throw new IOException("Unsupported meadow state");
        ticks=in.readLong();
        int count=in.readUnsignedShort();
        if (ticks<0 || count>LIMIT) throw new IOException("Invalid meadow");
        patches.clear();
        for (int i=0;i<count;i++) {
            var c=new TripWorld.Cell(in.readInt(),in.readInt(),in.readInt());
            int kind=in.readUnsignedByte();
            long ready=in.readLong();
            if (!w.inside(c) || ready<0 || (kind<TripWorld.BERRIES || kind>TripWorld.GRAIN)
                || patches.put(c,new Patch(kind,ready))!=null) throw new IOException("Invalid forage patch");
        }
        if (format==1) populateHares(w);
        else for (var hare:hares) hare.read(in,w,format);
    }
}
