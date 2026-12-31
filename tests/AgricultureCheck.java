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
    static TripWorld pen(int version) {
        var w=world(version);
        w.startExpedition(0);
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.ROOT,4); w.bag.add(TripWorld.GRAIN,3); w.selectSlot(0);
        w.x=.5; w.y=41; w.z=-2.5;
        for(int i=0;i<2;i++) {
            var h=w.meadow.hares[i];
            h.x=i*2; h.y=41; h.z=0; h.steps=0;
            w.setTile(plot(h.x),TripWorld.SOIL);
        }
        return w;
    }
    static void herd() throws Exception {
        var w=pen(TripWorld.CURRENT);
        var a=w.meadow.hares[0]; var b=w.meadow.hares[1];
        var aim=PlayActions.aim(w,Math.PI/2,Math.atan2(-1.23,3));
        check(aim.hare()==a && !aim.use(w) && !a.tame,"AH2 root tamed wild hare");
        w.equip(TripWorld.GRAIN);
        check(aim.use(w) && b.interact(w),"AH2 tame pair");
        w.equip(TripWorld.ROOT);
        check(aim.prompt(w).contains("60s") && aim.use(w) && !aim.use(w) &&
            a.fedUntil==3600 && w.bag.count(TripWorld.ROOT)==3,"AH2 repeated root");
        w.meadow.ticks=2100;
        w=reopen(w);
        a=w.meadow.hares[0]; b=w.meadow.hares[1];
        check(a.action(w).contains("25s") && !b.interact(w) && w.bag.count(TripWorld.ROOT)==3,"AH2 blocked birth");
        w.setTile(plot(3),TripWorld.SOIL);
        w.equip(TripWorld.GRAIN);
        check(b.interact(w) && w.meadow.hares.length==5 && w.bag.count(TripWorld.GRAIN)==0,"AH2 mixed feed");
        w.equip(TripWorld.ROOT);
        check(!b.interact(w) && !w.meadow.hares[4].interact(w) && w.bag.count(TripWorld.ROOT)==3,"AH2 resting or young");
        w.meadow.ticks=b.coolUntil;
        check(b.interact(w),"AH2 cooldown ended");
        w.meadow.ticks=b.fedUntil;
        check(a.interact(w) && w.meadow.hares.length==5 && a.fedUntil>w.meadow.ticks,"AH2 expired pairing");
        var old=pen(TripWorld.WILDS);
        old.meadow.hares[0].tame=true;
        check(!old.meadow.hares[0].interact(old),"AH2 legacy root");
    }
    static void cooking() {
        var stew=TripWorld.Recipe.GRAIN_POT;
        for(var catalog:List.of(TripWorld.Recipe.catalog,TripWorld.Recipe.shared))
            check(catalog.contains(TripWorld.Recipe.GARDEN) && java.util.Collections.frequency(catalog,stew)==1,"AH3 catalogs");
        var w=pen(TripWorld.CURRENT);
        var fire=plot(6);
        w.setTile(fire,TripWorld.BENCH);
        check(!w.applyRecipe(fire,stew) && w.bag.count(TripWorld.GRAIN)==3,"AH3 wrong station");
        w.setTile(fire,TripWorld.CAMPFIRE);
        w.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
        check(!w.applyRecipe(fire,stew) && w.bag.count(TripWorld.ROOT)==4 && w.bag.count(TripWorld.GRAIN)==3,"AH3 overflow");
        w.bag.take(TripWorld.STONE,FieldBag.LIMIT,0);
        check(w.applyRecipe(fire,stew) && w.bag.count(TripWorld.POT)==1 && w.bag.count(TripWorld.ROOT)==3 &&
            w.bag.count(TripWorld.GRAIN)==2,"AH3 recipe cost");
        w.equip(TripWorld.POT); w.food=0;
        check(w.eat() && w.food==4,"AH3 nutrition");
        w.bag.take(TripWorld.GRAIN,2,0);
        check(!w.applyRecipe(fire,stew) && w.bag.count(TripWorld.ROOT)==3,"AH3 missing grain");
        var old=pen(TripWorld.WILDS);
        old.setTile(fire,TripWorld.CAMPFIRE);
        check(!old.applyRecipe(fire,stew) && old.bag.count(TripWorld.ROOT)==4,"AH3 legacy cooking");
    }
    public static void main(String[] args) throws Exception {
        fields();
        herd();
        cooking();
        System.out.println("Agriculture checks passed");
    }
}
