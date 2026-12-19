import java.io.*;
import java.util.*;

/** Shared simulation and per-seat progress for new expeditions. */
final class StageE {
    Land land=new Land();
    static final class Land {
        final Map<TripWorld.Cell,Long> beds=new HashMap<>();
        final Set<Long> ready=new HashSet<>();
        int online=1;
        void write(DataOutput out) throws IOException {
            out.writeInt(beds.size());
            for (var e:beds.entrySet()) { Runoff.put(out,e.getKey()); out.writeLong(e.getValue()); }
        }
        void read(DataInput in,TripWorld w) throws IOException {
            beds.clear();
            for (int n=size(in);n>0;n--) {
                var c=Runoff.get(in,w);
                long id=in.readLong();
                if (id==0 || w.tile(c)!=TripWorld.BED || beds.put(c,id)!=null) throw new IOException("Invalid bed");
            }
        }
    }

    static int size(DataInput in) throws IOException {
        int n=in.readInt();
        if (n<0 || n>1000000) throw new IOException("Invalid world record count");
        return n;
    }

    long home;
    String notice="";
    void write(DataOutput out) throws IOException {
        out.writeLong(home);
    }
    void read(DataInput in,TripWorld w) throws IOException {
        home=in.readLong();
    }
    static TripWorld.Cell offset(TripWorld.Cell c,int x,int y,int z) {
        return new TripWorld.Cell(c.x()+x,c.y()+y,c.z()+z);
    }
    static TripWorld.Cell end(TripWorld.Cell c,double yaw) {
        int s=Math.floorMod((int)Math.round(yaw*2/Math.PI),4);
        return offset(c,s==0?1:s==2?-1:0,0,s==1?1:s==3?-1:0);
    }
    static boolean clear(TripWorld w,TripWorld.Cell c) {
        int k=w.tile(offset(c,0,-1,0));
        return w.inside(c) && w.inside(Pieces.above(c)) && k!=0 && !Pieces.shaped(k)
            && w.tile(c)==0 && w.tile(Pieces.above(c))==0 && !w.water(c.x(),c.y(),c.z())
            && !w.meadow.occupied(c) && !w.piles.containsKey(c);
    }
    TripWorld.Cell partner(TripWorld.Cell c) {
        Long id=land.beds.get(c);
        if (id!=null) for (var e:land.beds.entrySet())
            if (id.equals(e.getValue()) && !c.equals(e.getKey())) return e.getKey();
        return null;
    }
    boolean resting;
    void bed(TripWorld w,TripWorld.Cell c) {
        Long id=land.beds.get(c);
        if (id==null) return;
        if (resting && home==id) { wake(); notice="Got up"; return; }
        if (land.ready.contains(id)) { notice="Bed occupied"; return; }
        wake();
        home=id;
        notice="Return point set";
        if (!night(w)) return;
        land.ready.add(home); resting=true;
        if (land.ready.size()>=land.online) {
            w.timeOfDay=6*TripWorld.HOUR;
            land.ready.clear();
            resting=false;
            notice="Good morning";
        }
    }
    static boolean night(TripWorld w) {
        return w.timeOfDay>=19*TripWorld.HOUR || w.timeOfDay<6*TripWorld.HOUR;
    }
    void wake() {
        if (resting) land.ready.remove(home);
        resting=false;
    }
    void respawn(TripWorld w) {
        for (var e:land.beds.entrySet()) if (e.getValue()==home) {
            for (int[] d:Runoff.sides) {
                var c=offset(e.getKey(),d[0],0,d[1]);
                if (clear(w,c)) { w.x=c.x()+.5; w.y=c.y(); w.z=c.z()+.5; return; }
            }
        }
    }
    void tick(TripWorld w,TripWorld first,TripWorld second) {
        land.online=first!=null && second!=null ? 2 : 1;
        if (!night(w)) land.ready.clear();
        for (var p:new TripWorld[]{first,second}) if (p!=null && p.stage.resting && !land.ready.contains(p.stage.home))
            p.stage.resting=false;
    }
}
