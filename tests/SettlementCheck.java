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

    static final TripWorld.Cell TOP=new TripWorld.Cell(15,15,0);
    static TripWorld.Cell down(int n) { return StageE.offset(TOP,0,-n,0); }
    static TripWorld line(int... blocks) {
        var w=world();
        for (int i=0;i<blocks.length;i++) {
            w.setTile(down(i),0);
            w.bag.add(blocks[i],1);
            check(w.place(down(i),blocks[i]),"Place "+blocks[i]);
        }
        return w;
    }
    static void advance(TripWorld w,int ticks) {
        for (int i=0;i<ticks;i++) w.advanceClock();
    }
    static void hopper() throws Exception {
        var w=line(TripWorld.CABINET,TripWorld.HOPPER,TripWorld.CABINET);
        w.chest(TOP).put(0,TripWorld.CLAY*256+2);
        for (int i=0;i<27;i++) w.chest(down(2)).put(i,TripWorld.STONE*256+32);
        advance(w,60);
        check(w.chest(TOP).totals[TripWorld.CLAY]==2,"Full page");
        w.chest(down(2)).put(4,0);
        w=reopen(w);
        advance(w,60);
        check(w.chest(down(2)).get(4)==TripWorld.CLAY*256+1 && w.chest(TOP).totals[TripWorld.CLAY]==1,"Transfer");
        w.mine(down(1));
        advance(w,60);
        check(w.chest(TOP).totals[TripWorld.CLAY]==1,"Removed hopper");
    }

    public static void main(String[] args) throws Exception {
        herd(); hopper();
        System.out.println("Settlement checks passed");
    }
}
