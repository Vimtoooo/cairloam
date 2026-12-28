import java.util.*;
public class RiverCheck {
    static void check(boolean ok,String msg) { if(!ok) throw new AssertionError(msg); }
    static void fishing() throws Exception {
        var w=SkiffCheck.launch();
        w.bag.add(TripWorld.ROD,1); w.equip(TripWorld.ROD);
        var f=w.fishing;
        check(Skiff.use(w,0,-.69) && !Skiff.use(w,0,-.69) && f.floatAt==null,"early reel");
        check(f.use(w,0,-.69),"cast");
        check(StageCCheck.reopen(w).fishing.floatAt==null,"saved line");
        w.meadow.ticks=f.bite;
        check(f.dipping(w) && f.use(w,0,-.69) && w.bag.count(TripWorld.FISH)==1,"bite");
        w.bag.take(TripWorld.FISH,1,0);
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(f.use(w,0,-.69),"recast");
        w.meadow.ticks=f.bite;
        check(!f.use(w,0,-.69) && f.floatAt==null && w.bag.count(TripWorld.FISH)==0,"full");
        w=SkiffCheck.launch();
        check(Skiff.use(w,0,-.69),"board");
        w.bag.add(TripWorld.ROD,1); w.equip(TripWorld.ROD);
        check(w.fishing.use(w,0,-.69),"boat cast");
        for(int i=0;i<6;i++) w.playerStep(1,0,0,false,false,false);
        w.fishing.tick(w);
        check(w.fishing.floatAt==null && !w.fishing.use(w,0,-.69),"moving skiff");
    }
    public static void main(String[] args) throws Exception {
        fishing();
        System.out.println("River expedition checks passed");
    }
}
