/** One use exchanges one item with the first visible surface, on the host in shared play. */
final class Bucket {
    static boolean held(TripWorld w) {
        int k=w.bag.kind[w.hand];
        return k==TripWorld.BUCKET || k==TripWorld.WATER_BUCKET;
    }
    static TripWorld.Cell target(TripWorld w,double yaw,double pitch) {
        double dx=Math.cos(yaw)*Math.cos(pitch), dy=Math.sin(pitch), dz=Math.sin(yaw)*Math.cos(pitch);
        double eye=w.y+(w.crouched?.78:1.6);
        var hit=w.trace((float)w.x,(float)eye,(float)w.z,(float)dx,(float)dy,(float)dz);
        if(w.bag.kind[w.hand]==TripWorld.WATER_BUCKET) return hit==null?null:hit.previous();
        for(int i=0;i<=160;i++) {
            double t=i/32d, x=w.x+t*dx, y=eye+t*dy, z=w.z+t*dz;
            var c=new TripWorld.Cell(TripWorld.floor(x),TripWorld.floor(y),TripWorld.floor(z));
            if(hit!=null && hit.cell().equals(c)) break;
            if(w.immersed(x,y,z)) return c;
        }
        return null;
    }
    static int targetKey(TripWorld w,double yaw,double pitch) {
        var c=target(w,yaw,pitch);
        return c==null?-1:RiverMap.key(c.x(),c.z())*256+c.y()-w.minY;
    }
    static boolean valid(TripWorld w,TripWorld.Cell c) {
        if(c==null || !w.inside(c) || w.tile(c)!=0 || !held(w)) return false;
        var f=w.runoff;
        if(w.bag.kind[w.hand]==TripWorld.WATER_BUCKET)
            return !w.water(c.x(),c.y(),c.z()) && !w.meadow.occupied(c) && !w.piles.containsKey(c);
        if(f.placed.contains(c)) return true;
        var flow=f.active.get(c);
        return (w.source(c) || flow!=null && flow.river()) &&
            !f.current(w,c).fall() && w.depth(c)>=.5;
    }
    static String prompt(TripWorld w,double yaw,double pitch,String key) {
        boolean fill=w.bag.kind[w.hand]==TripWorld.BUCKET;
        return valid(w,target(w,yaw,pitch))?key+(fill?"  Fill bucket":"  Pour water"):
            fill?"Aim at a source or deep water":"Aim at an open face";
    }
    static boolean use(TripWorld w,double yaw,double pitch) {
        var c=target(w,yaw,pitch);
        if(!valid(w,c)) return false;
        int kind=w.bag.kind[w.hand];
        boolean fill=kind==TripWorld.BUCKET;
        int result=fill?TripWorld.WATER_BUCKET:TripWorld.BUCKET;
        if(w.bag.quantity[w.hand]==1) w.bag.kind[w.hand]=result;
        else {
            if(w.bag.add(result,1)!=1) return false;
            w.bag.quantity[w.hand]--;
        }
        w.selectSlot(w.hand);
        var f=w.runoff;
        if(!fill) { f.placed.add(c); f.dry.remove(c); }
        else if(!f.placed.remove(c)) {
            if(!f.wet.remove(c)) f.dry.add(c);
            f.active.remove(c);
        }
        f.dirty.add(c);
        f.rebuild=true;
        w.meadow.invalidateIrrigation();
        return true;
    }
}
