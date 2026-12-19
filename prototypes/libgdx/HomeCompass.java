/** Resolve only against this desktop player's authoritative inventory and survey. */
final class HomeCompass {
    record Target(String label,int x,int z) {
        int distance(TripWorld w) { return (int)Math.round(Math.hypot(x+.5-w.x,z+.5-w.z)); }
        double angle(TripWorld w,double yaw) { return Math.atan2(z+.5-w.z,x+.5-w.x)-yaw; }
    }
    private int pin;
    private TripWorld.Cell cache;
    private boolean enabled=true;

    void bed() { enabled=true; cache=null; pin=0; }
    void pin(int id) { bed(); pin=id; }
    void cache(TripWorld.Cell c) { bed(); cache=c; }
    void clear() { enabled=false; cache=null; pin=0; }

    Target resolve(TripWorld w) {
        if (!enabled || w.bag.count(TripWorld.COMPASS)==0) return null;
        if (pin!=0) {
            var p=w.survey.pins.get(pin);
            if (p!=null) return new Target(p.name(),p.x(),p.z());
            clear();
        } else if (cache!=null) {
            if (w.stage.graves.containsKey(cache)) return new Target("Recovery",cache.x(),cache.z());
            clear();
        } else if (w.stage.home!=0) {
            for (var e:w.stage.land.beds.entrySet()) if (e.getValue()==w.stage.home) {
                var c=e.getKey();
                return new Target("Home",c.x(),c.z());
            }
        }
        return null;
    }
}
