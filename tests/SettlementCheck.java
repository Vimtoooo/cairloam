import java.nio.file.*;
import java.util.*;

final class SettlementCheck {
    static void check(boolean ok,String why) { if (!ok) throw new AssertionError(why); }
    static TripWorld world() { return StageGCheck.world(TripWorld.CURRENT); }
    static TripWorld reopen(TripWorld w) throws Exception {
        var path=Files.createTempFile("settlement",".save");
        try {
            w.save(path,()->{});
            var copy=world();
            copy.load(path);
            return copy;
        } finally { Files.deleteIfExists(path); }
    }

    static void herd() throws Exception {
        var w=world();
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.GRAIN,6); w.selectSlot(0);
        var a=w.meadow.hares[0]; var b=w.meadow.hares[1];
        a.x=0; b.x=2; a.y=b.y=7; a.z=b.z=0;
        check(a.interact(w) && b.interact(w) && a.interact(w) && !a.interact(w),"Feed once");
        for (var side:Runoff.sides) w.setTile(new TripWorld.Cell(2+side[0],7,side[1]),TripWorld.STONE);
        check(!b.interact(w) && w.bag.count(TripWorld.GRAIN)==3,"Blocked birth");
        w.setTile(new TripWorld.Cell(3,7,0),0);
        w.setTile(new TripWorld.Cell(3,6,0),TripWorld.SOIL);
        check(b.interact(w) && !b.interact(w),"Cooldown");
        var copy=reopen(w);
        var herd=copy.meadow.hares;
        check(herd.length==5 && herd[0].tame && herd[1].tame && herd[4].adultAt==7200
            && !herd[4].interact(copy) && !herd[0].interact(copy) && !herd[1].claim(copy)
            && copy.bag.count(TripWorld.GRAIN)==2,"Herd persistence");
    }

    public static void main(String[] args) throws Exception {
        herd();
        System.out.println("Settlement checks passed");
    }
}
