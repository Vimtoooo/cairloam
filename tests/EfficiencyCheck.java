/** Instrument the same contact timer used by desktop and host. */
public class EfficiencyCheck extends StageCCheck {
    static final TripWorld.Cell TARGET=new TripWorld.Cell(2,24,2);

    static void loadout(TripWorld w,int... gear) {
        w.enableTools();
        w.bag.copyFrom(new FieldBag());
        for(int k:gear) w.giveGear(k,FieldBag.limit(k));
        w.selectSlot(0);
    }

    static void switches() {
        var w=world();
        w.setTile(TARGET,TripWorld.STONE);
        loadout(w,FieldBag.COPPER,TripWorld.IRON_PICK,FieldBag.COBALT,TripWorld.RUBY_PICK,
            TripWorld.STAR_PICK,FieldBag.BRACED,FieldBag.SWIFT,FieldBag.SWIFT);
        var d=new Dig();
        for(int slot=0;slot<8;slot++) {
            w.selectSlot(slot);
            long start=slot*200_000_000L;
            check(d.hold(w,TARGET,TripWorld.STONE,start)<.01,"ME1-AC2 carried progress into slot "+slot);
            float partial=d.hold(w,TARGET,TripWorld.STONE,start+140_000_000L);
            check(partial>.1 && partial<1,"ME1-AC2 continuous contact");
        }
    }

    public static void main(String[] args) throws Exception {
        switches();
        System.out.println("Mining efficiency checks passed");
    }
}
