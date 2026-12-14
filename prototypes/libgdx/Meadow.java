import java.io.*;
import java.util.*;

/** One active-time clock and one set of resources per expedition, shared by both seats. */
final class Meadow {
    record Patch(int kind,long ready) {}
    final Map<TripWorld.Cell,Patch> patches=new LinkedHashMap<>();
    long ticks;
    static final int LIMIT=256;

    void populate(TripWorld w) {
        if (w.version<TripWorld.HOMESTEAD) return;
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
            patches.put(c,new Patch(canopy?TripWorld.MUSHROOM:TripWorld.BERRIES,0));
            if (canopy) caps++; else berries++;
        }
    }

    static boolean clear(TripWorld w,TripWorld.Cell c) {
        var above=new TripWorld.Cell(c.x(),c.y()+1,c.z());
        return w.tile(c)==TripWorld.SOIL && w.inside(above) && w.tile(above)==0
            && !w.water(c.x(),c.y()+1,c.z());
    }

    boolean handles(TripWorld w,TripWorld.Cell c) {
        return w.version>=TripWorld.HOMESTEAD && patches.containsKey(c);
    }

    boolean gather(TripWorld w,TripWorld.Cell c) {
        if (!clear(w,c)) return false;
        var patch=patches.get(c);
        if (patch==null || ticks<patch.ready) return false;
        if (w.bag.add(patch.kind,1)!=1) return false;
        patches.put(c,new Patch(patch.kind,ticks+7200));
        w.selectSlot(w.hand);
        return true;
    }

    void write(DataOutput out) throws IOException {
        out.writeByte(1);
        out.writeLong(ticks);
        out.writeShort(patches.size());
        for (var entry:patches.entrySet()) {
            var c=entry.getKey();
            out.writeInt(c.x()); out.writeInt(c.y()); out.writeInt(c.z());
            out.writeByte(entry.getValue().kind); out.writeLong(entry.getValue().ready);
        }
    }

    void read(DataInput in,TripWorld w) throws IOException {
        int format=in.readUnsignedByte();
        if (format!=1) throw new IOException("Unsupported meadow state");
        ticks=in.readLong();
        int count=in.readUnsignedShort();
        if (ticks<0 || count>LIMIT) throw new IOException("Invalid meadow");
        patches.clear();
        for (int i=0;i<count;i++) {
            var c=new TripWorld.Cell(in.readInt(),in.readInt(),in.readInt());
            int kind=in.readUnsignedByte();
            long ready=in.readLong();
            if (!w.inside(c) || ready<0 || (kind!=TripWorld.BERRIES && kind!=TripWorld.MUSHROOM)
                || patches.put(c,new Patch(kind,ready))!=null) throw new IOException("Invalid forage patch");
        }
    }
}
