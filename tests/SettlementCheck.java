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

    static void furnace() throws Exception {
        var w=line(TripWorld.CABINET,TripWorld.HOPPER,TripWorld.FURNACE,TripWorld.HOPPER,TripWorld.CABINET);
        w.chest(TOP).put(0,TripWorld.COPPER*256+2);
        w.chest(TOP).put(1,TripWorld.WOOD*256+1);
        for (int i=0;i<27;i++) w.chest(down(4)).put(i,TripWorld.STONE*256+32);
        w.x=250.5; w.z=250.5; w.y=w.standingY(250,250);
        advance(w,320);
        int remaining=w.stage.land.furnaces.get(down(2)).ticks;
        w=reopen(w);
        var kiln=w.stage.land.furnaces.get(down(2));
        check(remaining>0 && kiln.ticks==remaining && kiln.heat==1,"Mid-job recovery");
        advance(w,1200);
        check(kiln.slots[2]==TripWorld.CU_BAR*256+2 && kiln.heat==0 && w.chest(TOP).get(0)==0
            && w.chest(TOP).get(1)==0,"Two charges and blocked output");
        w.chest(down(4)).put(0,0);
        advance(w,180);
        check(kiln.empty() && reopen(w).chest(down(4)).totals[TripWorld.CU_BAR]==2,"Output collection");
    }

    static void sorting() throws Exception {
        var w=line(TripWorld.CABINET);
        for (int side:new int[]{-1,1}) {
            var c=StageE.offset(TOP,side,0,0);
            int kind=side<0?TripWorld.ORE_FILTER:TripWorld.HARVEST_FILTER;
            w.bag.add(kind,1); w.bag.add(TripWorld.CABINET,1);
            check(w.place(c,kind) && w.place(StageE.offset(c,0,-1,0),TripWorld.CABINET),"Place filters");
        }
        var ore=StageE.offset(TOP,-1,-1,0);
        var food=StageE.offset(TOP,1,-1,0);
        w.chest(TOP).put(0,TripWorld.SQUASH*256+1);
        w.chest(TOP).put(1,TripWorld.COBALT*256+1);
        for (int i=0;i<27;i++) w.chest(ore).put(i,TripWorld.STONE*256+32);
        advance(w,60);
        check(w.chest(food).totals[TripWorld.SQUASH]==1 && w.chest(food).totals[TripWorld.COBALT]==0
            && w.chest(TOP).totals[TripWorld.COBALT]==1,"Filter overflow");
        w=reopen(w); w.chest(ore).put(0,0); advance(w,60);
        check(w.chest(ore).totals[TripWorld.COBALT]==1 && w.chest(TOP).totals[TripWorld.COBALT]==0,"Sorted ore");
    }

    static void wind() throws Exception {
        var w=line(TripWorld.WIND_DRIVE);
        var next=StageE.offset(TOP,1,0,0);
        check(Workshop.powered(reopen(w),next),"Wind after restart");
        w.setTile(Pieces.above(TOP),TripWorld.STONE);
        check(!Workshop.powered(w,next),"Roof blocks wind");
        w.setTile(Pieces.above(TOP),0);
        check(Workshop.powered(w,next),"Roof removed");
        w.mine(TOP);
        check(!Workshop.powered(w,next),"Drive removed");
    }

    static void mill() throws Exception {
        var w=line(TripWorld.CABINET,TripWorld.MILL,TripWorld.CABINET);
        var drive=StageE.offset(down(1),1,0,0);
        w.setTile(drive,TripWorld.WIND_DRIVE);
        w.chest(TOP).put(0,TripWorld.STONE*256+1);
        advance(w,127); w.mine(down(1));
        w.setTile(drive,0); advance(w,400);
        w=reopen(w);
        check(w.meadow.workshop.jobs.get(down(1))==127 && w.chest(TOP).get(0)==0,"Pause and keep input");
        w.setTile(drive,TripWorld.WIND_DRIVE);
        advance(w,172);
        check(w.chest(down(2)).get(0)==0,"No early result");
        for (int i=0;i<27;i++) w.chest(down(2)).put(i,TripWorld.STONE*256+32);
        advance(w,20);
        w=reopen(w);
        w.chest(down(2)).put(0,0); advance(w,400);
        check(w.chest(down(2)).totals[TripWorld.SAND]==2 && w.meadow.workshop.jobs.isEmpty(),"Single delivery");
    }

    public static void main(String[] args) throws Exception {
        herd(); hopper(); furnace(); sorting(); mill(); wind();
        System.out.println("Settlement checks passed");
    }
}
