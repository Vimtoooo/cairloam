import java.io.*;

/** Casts are short lived. Only a successful catch changes saved inventory. */
final class Fishing {
    TripWorld.Cell floatAt;
    long bite;
    boolean atSchool;
    double x,z;
    static boolean held(TripWorld w) { return w.bag.kind[w.hand]==TripWorld.ROD; }
    boolean dipping(TripWorld w) { return floatAt!=null && w.meadow.ticks>=bite && w.meadow.ticks<bite+75; }
    boolean good(TripWorld w,TripWorld.Cell c) {
        var p=w.meadow.frontier.pasture;
        return p!=null && p.pond(c.x(),c.z()) && c.y()==p.pool.y();
    }
    boolean deep(TripWorld w,TripWorld.Cell c) {
        return c!=null && (w.depth(c)>=.75 || w.stage.land.habitat.refuges.contains(c) && w.depth(c)>=.4) && !w.water(c.x(),c.y()+1,c.z()) &&
            (good(w,c) || w.source(c) || w.water(c.x(),c.y()-1,c.z()));
    }
    void tick(TripWorld w) {
        if(floatAt!=null && (!held(w) || !deep(w,floatAt) ||
                atSchool && !w.stage.land.habitat.feeding(floatAt) || Math.hypot(w.x-x,w.z-z)>.4 ||
                Math.abs(w.y-floatAt.y())>6 || w.meadow.ticks>=bite+75)) floatAt=null;
    }
    int key(TripWorld w,double yaw,double pitch) {
        return floatAt==null?2+Bucket.targetKey(w,yaw,pitch):Integer.MIN_VALUE;
    }
    String prompt(TripWorld w,String use) {
        if(floatAt==null) return use+"  Cast into deep water from shore or a stopped skiff";
        return dipping(w)?use+"  Reel now!":"Wait for the float to dip   "+use+" to reel";
    }
    boolean use(TripWorld w,double yaw,double pitch) {
        if(!held(w)) return false;
        if(floatAt!=null) {
            tick(w);
            boolean caught=dipping(w);
            floatAt=null;
            if(!caught) { w.stage.notice="Missed the bite"; return false; }
            if(w.bag.add(TripWorld.FISH,1)!=1) { w.stage.notice="No space for fish"; return false; }
            w.stage.notice="Caught a fen fish";
            return true;
        }
        var c=Bucket.target(w,yaw,pitch);
        var h=Skiff.aboard(w);
        if(!deep(w,c) || (h==null?w.swimming() || !w.blocked(w.x,w.y-.05,w.z):
            w.meadow.ticks<h.movingUntil || Math.hypot(c.x()+.5-h.x,c.z()+.5-h.z)<1.1)) return false;
        x=w.x; z=w.z; floatAt=c;
        atSchool=w.stage.land.habitat.feeding(c);
        bite=w.meadow.ticks+(good(w,c) || atSchool?60:150+Math.floorMod(w.seed+31*c.x()+c.z(),91));
        return true;
    }
    void write(DataOutput out) throws IOException {
        out.writeBoolean(floatAt!=null);
        if(floatAt!=null) { Runoff.put(out,floatAt); out.writeLong(bite); }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        floatAt=in.readBoolean()?Runoff.get(in,w):null;
        if(floatAt!=null) bite=in.readLong();
    }
}
