final class MiningCheck {
    static void check(boolean ok,String reason) { if (!ok) throw new AssertionError(reason); }
    static void survey() throws Exception {
        var w=SettlementCheck.world();
        var f=w.meadow.frontier;
        var smith=f.targets(w).stream().filter(a->a.kind()==Frontier.SMITH).findFirst();
        if (smith.isEmpty()) {
            FrontierCheck.stand(w,f.villages.get(0).at(0,1,0));
            smith=f.targets(w).stream().filter(a->a.kind()==Frontier.SMITH).findFirst();
        }
        w.bag.add(TripWorld.AMBER,2); w.equip(TripWorld.AMBER);
        w.timeOfDay=22*TripWorld.HOUR;
        check(!f.use(w,smith.orElseThrow()) && w.bag.count(TripWorld.AMBER)==2,"closed smith");
        w.timeOfDay=10*TripWorld.HOUR;
        check(f.use(w,smith.get()) && !f.use(w,smith.get()) && w.bag.count(TripWorld.AMBER)==1,"survey cost");
        var other=SettlementCheck.world();
        var q=f.vaults.get(1);
        other.x=q.x-q.length+.5; other.z=q.z+.5; other.y=q.start+1;
        f.tick(w,w,other);
        check(SettlementCheck.reopen(w).meadow.frontier.survey==2,"discovery");
    }
    static void caves() throws Exception {
        var w=SettlementCheck.world();
        var q=w.meadow.frontier.vaults.get(1);
        for (int i=11;i<23;i++) {
            check(w.tile(q.at(i,1,0))==0 && w.tile(q.at(i,2,0))==0 && !w.water(q.x+i,-2,q.z),"dry trail");
        }
        check(w.water(q.x+15,-2,q.z+2),"pool");
        check(!StageGCheck.world(20).meadow.frontier.vaults.get(1).gallery,"legacy");
        var ore=q.at(23,2,0);
        check(w.tile(ore)==TripWorld.COBALT,"seam");
        w.enableTools(); w.giveGear(FieldBag.COPPER,128); w.equip(FieldBag.COPPER);
        w.mine(ore);
        check(SettlementCheck.reopen(w).tile(ore)==0,"mined seam");
    }
    public static void main(String[] args) throws Exception {
        survey();
        caves();
        System.out.println("Quarry checks passed");
    }
}
