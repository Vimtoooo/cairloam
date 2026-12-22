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
        check(w.meadow.workshop.bars==0,"Blocked bars counted");
        w.chest(down(4)).put(0,0);
        advance(w,180);
        check(reopen(w).meadow.workshop.bars==2,"Delivered bars");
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
        check(w.meadow.workshop.batches==0,"Blocked sand counted");
        w.chest(down(2)).put(0,0); advance(w,400);
        check(w.meadow.workshop.batches==1,"Mill credit");
        check(w.chest(down(2)).totals[TripWorld.SAND]==2 && w.meadow.workshop.jobs.isEmpty(),"Single delivery");
    }

    static void recipes() throws Exception {
        var old=StageGCheck.world(TripWorld.GARDENS);
        for (int kind=TripWorld.HOPPER;kind<=TripWorld.MILL;kind++) {
            final int output=kind;
            var recipe=TripWorld.Recipe.catalog.stream().filter(r->r.output==output).findFirst().orElseThrow();
            check(Collections.frequency(TripWorld.Recipe.shared,recipe)==1 && !recipe.blockedReason(old,true).isEmpty(),
                "Matching catalogs and old world gate "+kind);
            var w=line(TripWorld.BENCH);
            w.bag.copyFrom(new FieldBag());
            for (int k=1;k<recipe.cost.length;k++) if (recipe.cost[k]>0) w.bag.add(k,recipe.cost[k]);
            check(!w.craftAll(null,recipe,false) && w.craftAll(TOP,recipe,false)
                && reopen(w).bag.count(kind)==1,"Craft at bench "+kind);
        }
    }

    static void objectives() throws Exception {
        var plan=new TripPlan();
        plan.track(StageGCheck.world(TripWorld.GARDENS),TripPlan.PRODUCTION);
        check(plan.goal==-1,"Legacy goals");
        var w=line(TripWorld.CABINET,TripWorld.MILL,TripWorld.CABINET);
        w.setTile(StageE.offset(down(1),1,0,0),TripWorld.WIND_DRIVE);
        plan.track(w,TripPlan.PRODUCTION);
        check(plan.hint(w).equals("Hopper bars   0 / 2"),"Track production");
        w.meadow.workshop.bars=2;
        check(plan.hint(w).equals("Mill batches   0 / 3"),"Next objective");
        w.chest(TOP).put(0,TripWorld.STONE*256+4);
        advance(w,1200);
        w=reopen(w);
        check(w.meadow.workshop.tier().equals("Trade post") && w.chest(down(2)).totals[TripWorld.SAND]==8
            && plan.hint(w).isEmpty() && plan.goal==-1,"Cap and finish");
    }

    static void reconnect() throws Exception {
        var dir=Files.createTempDirectory("works");
        var path=dir.resolve("shared.save");
        var a=line(TripWorld.FURNACE,TripWorld.HOPPER,TripWorld.CABINET,TripWorld.HOPPER,TripWorld.CABINET);
        a.stage.land.furnaces.get(TOP).slots[2]=TripWorld.CU_BAR*256+1;
        advance(a,120);
        check(a.chest(down(4)).totals[TripWorld.CU_BAR]==1 && a.meadow.workshop.bars==1,"No credit on second move");
        var edits=new ArrayList<SharedEdit>();
        var b=world();
        for (int i=0;i<5;i++) {
            if (b.tile(down(i))!=0) edits.add(new SharedEdit(down(i),0));
            edits.add(new SharedEdit(down(i),a.tile(down(i))));
        }
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],edits);
        }
        var entry=new WorldLibrary.Entry(path,"Works",41027,true,0);
        for (int pass=0;pass<2;pass++) try (var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                second.prepare(); first.prepare();
                for (var seat:List.of(first,second)) {
                    var plan=new TripPlan();
                    plan.track(seat.world,TripPlan.PRODUCTION);
                    check(plan.hint(seat.world).equals("Hopper bars   1 / 2"),"Shared progress after restart");
                }
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(path);
        Files.deleteIfExists(dir.resolve("shared.save.lock"));
        Files.delete(dir);
    }

    public static void main(String[] args) throws Exception {
        recipes(); objectives(); reconnect(); herd(); hopper(); furnace(); sorting(); mill(); wind();
        System.out.println("Settlement checks passed");
    }
}
