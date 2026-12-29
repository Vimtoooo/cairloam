/** A ferry route links two explored station plates. Boats are always manually steered. */
final class Ferry {
    static TripWorld.Cell station(TripWorld w,int x,int z) {
        for(var e:w.meadow.freight.rails.entrySet()) {
            var c=e.getKey();
            if(c.x()==x && c.z()==z && e.getValue().plate && Freight.pier(w,c) && w.survey.known(w,x,z)) return c;
        }
        return null;
    }
    static boolean near(Skiff h,TripWorld.Cell c) {
        return Math.abs(h.y-c.y()-1)<1.5 && Math.hypot(h.x-c.x()-.5,h.z-c.z()-.5)<=3;
    }
    static void pair(TripWorld w,int origin,int x,int z) {
        var f=w.meadow.freight;
        TripWorld.Cell a=null,b=station(w,x,z);
        for(var c:f.rails.keySet()) if(Freight.location(c)==origin && c.equals(station(w,c.x(),c.z()))) a=c;
        if(a==null || b==null || Math.hypot(a.x()-b.x(),a.z()-b.z())<7 ||
            f.rails.get(a).partner!=null || f.rails.get(b).partner!=null) {
            w.survey.notice="Choose two free pier stations at least 7 blocks apart"; return;
        }
        f.rails.get(a).partner=b; f.rails.get(b).partner=a;
        for(var h:w.meadow.skiffs) if(near(h,a) || near(h,b)) {
            h.dock=near(h,a)?a:b; h.moored=true;
        }
        f.revision++;
        w.survey.notice="Ferry linked. Board and paddle to the other landing.";
    }
    static void unlink(TripWorld w,TripWorld.Cell c) {
        var f=w.meadow.freight;
        var a=f.rails.get(c);
        var other=a.partner;
        if(other==null) return;
        var b=f.rails.get(other);
        if(b!=null) b.partner=null;
        a.partner=null;
        for(var h:w.meadow.skiffs) if(c.equals(h.dock) || other.equals(h.dock)) {
            h.dock=null; h.moored=false;
        }
        f.revision++;
    }
    static void tick(TripWorld w) {
        var f=w.meadow.freight;
        for(var e:f.rails.entrySet()) {
            var c=e.getKey();
            var t=e.getValue();
            if(t.partner==null) continue;
            if(!t.plate || !Freight.pier(w,c) || !f.rails.containsKey(t.partner)) { unlink(w,c); continue; }
            for(var h:w.meadow.skiffs) {
                if(!near(h,c)) {
                    if(c.equals(h.dock)) h.moored=false;
                    continue;
                }
                if(h.pilot==0 || h.moored && c.equals(h.dock)) continue;
                h.dock=c; h.moored=true;
                t.arrival=w.meadow.ticks;
            }
        }
    }
    static TripWorld.Cell destination(TripWorld w) {
        var h=Skiff.aboard(w);
        if(h==null || h.dock==null || h.pilot!=w.seat) return null;
        var t=w.meadow.freight.rails.get(h.dock);
        return t==null?null:t.partner;
    }
}
