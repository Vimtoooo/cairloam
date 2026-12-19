import java.nio.file.*;
import com.badlogic.gdx.utils.JsonReader;

final class StageECheck {
    static void check(boolean ok,String what) { if (!ok) throw new AssertionError(what); }
    static TripWorld world() {
        try (var f=StageECheck.class.getResourceAsStream("/m1-trip.json")) {
            return new TripWorld(new JsonReader().parse(f),41027,TripWorld.CURRENT);
        } catch (Exception e) { throw new AssertionError(e); }
    }
    public static void main(String[] args) throws Exception {
        var w=world();
        var c=new TripWorld.Cell(-10,8,0);
        for (int i=-2;i<=6;i++) {
            w.setTile(StageE.offset(c,i,-1,0),1);
            for (int h=0;h<=2;h++) w.setTile(StageE.offset(c,i,h,0),0);
        }
        w.bag.add(TripWorld.BED,2);
        var d=StageE.offset(c,3,0,0);
        check(w.place(c,TripWorld.BED) && w.place(d,TripWorld.BED),"Bed placement");
        var guest=world();
        guest.stage.land=w.stage.land;
        w.stage.land.online=2;
        w.timeOfDay=guest.timeOfDay=20*TripWorld.HOUR;
        w.stage.bed(w,c);
        check(StageE.night(w),"Unanimous");
        guest.stage.bed(guest,d);
        check(guest.timeOfDay==6*TripWorld.HOUR,"Dawn");
        var file=Files.createTempFile("stage-e",".save");
        try {
            w.save(file,()->{});
            var copy=world(); copy.load(file);
            copy.health=1; copy.damage();
            check(Math.abs(copy.x-c.x())<3,"Personal spawn");
            copy.mine(c);
            check(copy.tile(StageE.end(c,0))==0 && copy.bag.count(TripWorld.BED)==1,"Single bed drop");
        } finally { Files.deleteIfExists(file); }
        var kiln=new StageE.Furnace();
        kiln.slots[0]=TripWorld.COPPER*256+2; kiln.slots[1]=TripWorld.WOOD*256+1;
        for (int i=0;i<599;i++) kiln.tick();
        check(kiln.slots[2]==0 && kiln.heat==1,"Batch too early");
        kiln.tick();
        check(kiln.slots[2]==TripWorld.CU_BAR*256+1,"Copper result");
        kiln.slots[2]+=31; kiln.tick();
        check(kiln.ticks==0 && kiln.heat==1,"Full output");
        var tools=world();
        tools.stage.uses[1]=64; tools.stage.cycle(tools);
        check(tools.miningMillis(TripWorld.WOOD)==250 && tools.miningMillis(TripWorld.SOIL)==300,"Axe timing");
        tools.setTile(c,TripWorld.WOOD); tools.mine(c); tools.mine(c);
        check(tools.stage.uses[1]==63,"Single wear");
        var protectedPlayer=world();
        var gear=protectedPlayer.stage;
        java.util.Arrays.fill(gear.armor,8); gear.worn=7;
        protectedPlayer.creatureHit(); protectedPlayer.creatureHit();
        check(protectedPlayer.health==2 && gear.guard==2 && gear.armor[1]==7,"Armor charge");
        gear.equip(0,gear.gearState(0)); check(gear.guard==0,"Remove guard");
        protectedPlayer.damage(); check(protectedPlayer.health==1,"Unguarded damage");
        boolean marsh=false,plateau=false;
        for (int x=-480;x<=480;x+=16) for (int z=-480;z<=480;z+=16) {
            String r=w.landscape.at(x,z).region();
            marsh|=r.equals("Reedfen"); plateau|=r.equals("Windscar");
        }
        check(marsh && plateau,"Districts");
        check(new java.util.HashSet<>(w.stage.sites.values()).size()==3,"Three site types");
        var cache=w.stage.sites.keySet().iterator().next();
        var chest=w.chest(cache);
        chest.put(2,0);
        var save=Files.createTempFile("site",".save");
        try {
            w.save(save,()->{});
            var restored=world(); restored.load(save);
            check(restored.chest(cache).totals[TripWorld.TILE]==0,"Regenerated cache");
        } finally { Files.deleteIfExists(save); }
        check(!w.rules().keep() && w.rules().local()==3 && !w.rules().roaming(),"Standard settings");
        var lost=world();
        lost.bag.copyFrom(new FieldBag());
        lost.bag.add(1,7); lost.bag.locks=1; lost.bag.move(0,true); lost.bag.cells[2]=258;
        lost.health=1; lost.damage();
        check(lost.bag.locks==1 && lost.bag.count(1)==0 && lost.stage.graves.size()==1,"Death cache");
        lost.stage.land.rules=lost.rules().cycle(0);
        lost.stage.recover(lost); lost.stage.recover(lost);
        check(lost.bag.count(1)==9 && lost.stage.graves.isEmpty(),"Recovery once after rule change");
        lost.health=1; lost.damage();
        check(lost.bag.count(1)==9,"Keep inventory");
        var hunt=world();
        hunt.z=70; hunt.timeOfDay=19*TripWorld.HOUR;
        hunt.stage.land.rules=WorldRules.defaults(3,0);
        var fauna=hunt.stage.land.wildlife;
        hunt.advanceClock();
        check(fauna.actors.stream().anyMatch(a->a.kind==4),"Night patrol");
        hunt.timeOfDay=6*TripWorld.HOUR-1; hunt.advanceClock();
        check(fauna.actors.stream().noneMatch(a->a.kind==4),"Dawn retreat");
        for (int k:new int[]{TripWorld.BEAN_SEED,TripWorld.ROOT_SEED})
            check(w.meadow.patches.values().stream().anyMatch(p->p.kind()==k),"Missing seeds "+k);
        var garden=world();
        var plot=garden.meadow.patches.keySet().stream().filter(pos->garden.tile(pos)==TripWorld.SOIL && pos.y()>6).findFirst().orElseThrow();
        garden.meadow.patches.put(plot,new Meadow.Patch(TripWorld.BEAN,2));
        check(!garden.meadow.gather(garden,plot),"Unripe beans");
        garden.meadow.tick(garden,garden,null);
        check(garden.meadow.gather(garden,plot) && garden.bag.count(TripWorld.BEAN)==2,"Bean harvest");
        var room=world();
        var spot=new TripWorld.Cell(10,room.standingY(10,0),0);
        room.bag.add(TripWorld.CABINET,1);
        check(room.place(spot,TripWorld.CABINET),"Place cabinet");
        var drawers=room.chest(spot);
        var label=new SharedMining.Move(0,0,0,false,SharedMining.RENAME,java.util.Map.of(),"Seed bank");
        new SharedMining.Page(0,drawers.id,label).apply(room,drawers,spot);
        check("Seed bank".equals(room.stage.land.labels.get(spot)),"Cabinet name");
        drawers.put(0,257); room.mine(spot);
        check(room.tile(spot)==TripWorld.CABINET,"Full cabinet mined");
        System.out.println("Stage E passed");
    }
}
