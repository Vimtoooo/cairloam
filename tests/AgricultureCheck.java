import java.util.List;

final class AgricultureCheck extends StageCCheck {
    static TripWorld.Cell plot(int x) { return new TripWorld.Cell(x,40,0); }
    static void advance(TripWorld w,int ticks) {
        for(int i=0;i<ticks;i++) w.meadow.tick(w,w,null);
    }
    static TripWorld field(int version) {
        var w=world(version);
        w.startExpedition(0);
        w.x=15.5; w.y=41; w.z=.5;
        for(int x=14;x<=18;x++) w.setTile(plot(x),TripWorld.SOIL);
        w.runoff.placed.add(plot(19));
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SEED,2); w.selectSlot(0);
        for(var c:List.of(plot(14),plot(15))) check(w.meadow.gather(w,c),"AH1 plant");
        return w;
    }
    static void fields() throws Exception {
        var w=field(TripWorld.CURRENT);
        var wet=plot(15); var dry=plot(14);
        check(w.meadow.prompt(w,0,-1.52).startsWith("Irrigated"),"AH1 water across boundary");
        advance(w,3599);
        check(!w.meadow.gather(w,wet),"AH1 premature harvest");
        advance(w,1);
        check(w.meadow.stage(w.meadow.patches.get(wet))==TripWorld.GRAIN &&
            w.meadow.prompt(w,0,-1.52).endsWith("Ripe"),"AH1 ripe display");
        check(w.meadow.gather(w,wet) && w.bag.count(TripWorld.GRAIN)==1 &&
            w.bag.count(TripWorld.SEED)==1 && !w.meadow.gather(w,wet),"AH1 harvest once");
        check(!w.meadow.gather(w,dry),"AH1 water reached five steps");
        advance(w,1800);
        check(w.meadow.gather(w,dry),"AH1 dry harvest");

        w=field(TripWorld.CURRENT);
        advance(w,100);
        w.setTile(plot(16),TripWorld.STONE);
        check(w.meadow.prompt(w,0,-1.52).startsWith("Dry"),"AH1 blocked channel");
        advance(w,50);
        w=reopen(w);
        check(w.meadow.patches.get(wet).ready()==Meadow.GROW-50,"AH1 deadline reload");
        w.setTile(plot(16),TripWorld.SOIL);
        advance(w,2);
        check(w.meadow.patches.get(wet).ready()==Meadow.GROW-51,"AH1 irrigation restored");
        var old=field(TripWorld.WILDS);
        advance(old,20);
        check(old.meadow.patches.get(wet).ready()==Meadow.GROW,"AH1 legacy field changed");
    }
    public static void main(String[] args) throws Exception {
        fields();
        System.out.println("Agriculture checks passed");
    }
}
