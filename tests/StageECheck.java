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
        for (var half:java.util.List.of(c,StageE.end(c,0))) {
            w.x=half.x()+.5; w.y=half.y()+.5; w.z=half.z()+.5;
            for (int n=0;n<15;n++) w.playerStep(0,0,0,false,true,false);
            check(!w.blocked(w.x,w.y,w.z) && w.y==half.y()+.5,"Crouched into bed");
            w.playerStep(0,0,0,false,false,true);
            check(w.verticalSpeed>0,"Jump from bed");
            for (int n=0;n<60;n++) w.playerStep(0,0,0,false,false,false);
            check(!w.blocked(w.x,w.y,w.z) && w.y==half.y()+.5,"Landed inside bed");
            w.setTile(StageE.offset(half,0,-1,1),TripWorld.SOIL);
            for (int n=0;n<14;n++) w.playerStep(1,0,Math.PI/2,false,false,false);
            for (int n=0;n<18;n++) w.playerStep(0,0,0,false,false,false);
            check(w.z>half.z()+1.5 && w.y==half.y(),"Walk off bed");
        }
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
            w.x=c.x()+.5; w.y=c.y(); w.z=c.z()+.5;
            w.save(file,()->{});
            var copy=world(); copy.load(file);
            check(copy.y==c.y()+.5 && !copy.blocked(copy.x,copy.y,copy.z),"Saved inside bed");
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
        var quiet=world();
        quiet.z=70; quiet.timeOfDay=19*TripWorld.HOUR;
        quiet.advanceClock();
        check(quiet.stage.land.wildlife.actors.stream().noneMatch(actor->actor.kind==Wildlife.PROWLER),"Standard roaming");
        quiet.stage.land.rules=WorldRules.defaults(3,0);
        quiet.advanceClock();
        check(quiet.stage.land.wildlife.actors.stream().noneMatch(actor->actor.kind==Wildlife.PROWLER),"Early roaming check");
        quiet.meadow.ticks=600; quiet.timeOfDay=6*TripWorld.HOUR;
        quiet.advanceClock();
        check(quiet.stage.land.wildlife.actors.stream().noneMatch(actor->actor.kind==Wildlife.PROWLER),"Day patrol");
        var hunt=world();
        hunt.z=70; hunt.timeOfDay=19*TripWorld.HOUR;
        hunt.stage.land.rules=WorldRules.defaults(3,0);
        var fauna=hunt.stage.land.wildlife;
        hunt.advanceClock();
        check(fauna.actors.stream().anyMatch(a->a.kind==4),"Night patrol");
        var patrol=fauna.actors.stream().filter(actor->actor.kind==Wildlife.PROWLER).findFirst().orElseThrow();
        check(patrol.range(hunt)>=16 && patrol.range(hunt)<=32 && !Wildlife.safe(hunt,patrol.x,patrol.z),"Protected spawn");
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
        var longest=new SharedMining.Move(0,0,0,false,SharedMining.RENAME,java.util.Map.of(),"W".repeat(32));
        new SharedMining.Page(0,drawers.id,longest).apply(room,drawers,spot);
        check(longest.label().equals(room.stage.land.labels.get(spot)),"Maximum label");
        var label=new SharedMining.Move(0,0,0,false,SharedMining.RENAME,java.util.Map.of(),"Expedition supplies");
        new SharedMining.Page(0,drawers.id,label).apply(room,drawers,spot);
        check("Expedition supplies".equals(room.stage.land.labels.get(spot)),"Cabinet name");
        for (var bad:java.util.List.of("W".repeat(33),"broken\nname")) {
            var op=new SharedMining.Move(0,0,0,false,SharedMining.RENAME,java.util.Map.of(),bad);
            new SharedMining.Page(0,drawers.id,op).apply(room,drawers,spot);
            check("Expedition supplies".equals(room.stage.land.labels.get(spot)),"Invalid cabinet rename");
        }
        drawers.put(0,257); room.mine(spot);
        check(room.tile(spot)==TripWorld.CABINET,"Full cabinet mined");
        check(room.stage.journal==8 && garden.stage.journal==4,"Personal journals");
        room.stage.credit(0); room.stage.credit(1); room.stage.credit(2); room.stage.credit(2);
        check(room.stage.complete(0) && !garden.stage.complete(0),"Unique path reward");
        var journalFile=Files.createTempFile("journal",".save");
        try {
            room.save(journalFile,()->{});
            var restored=world(); restored.load(journalFile);
            check(restored.stage.complete(0) && restored.chest(spot).get(0)==257
                && "Expedition supplies".equals(restored.stage.land.labels.get(spot)),"Journal and cabinet persistence");
        } finally { Files.deleteIfExists(journalFile); }
        check(StageE.Furnace.output(TripWorld.CLAY)==TripWorld.TILE,"Clay firing");
        var libraryDir=Files.createTempDirectory("e-rules");
        var oldPath=libraryDir.resolve("world.save");
        try (var fixture=StageECheck.class.getResourceAsStream("/m1-trip.json")) {
            var data=new JsonReader().parse(fixture);
            var old=new TripWorld(data,41027,11);
            old.save(oldPath,()->{});
            old.load(oldPath);
            check(old.hasRules() && old.version==11 && !old.rules().keep(),"Old Standard");
            old.bag.add(1,2); old.health=1; old.damage();
            old.save(oldPath,()->{});
            var reloaded=new TripWorld(data,41027,11); reloaded.load(oldPath);
            check(reloaded.stage.graves.size()==1 && reloaded.version==11,"Old generator recovery");
        } finally { Files.deleteIfExists(oldPath); Files.deleteIfExists(libraryDir); }
        var hostPath=Files.createTempDirectory("e-host").resolve("shared.save");
        try (var storage=new SharedSave(hostPath,n->{})) {
            var server=new SharedMining(storage,41027);
            var custom=WorldRules.defaults(3,0).cycle(0);
            server.applyRules(custom);
            try { server.applyRules(custom); throw new AssertionError("Stale rules accepted"); }
            catch (java.io.IOException expected) { check(expected.getMessage().contains("changed"),"Wrong error"); }
            check(WorldLibrary.rules(hostPath).equals(custom.next()),"Shared custom settings");
            new SharedMining(storage,41027);
        }
        Files.deleteIfExists(hostPath);
        Files.deleteIfExists(hostPath.resolveSibling("shared.save.lock"));
        Files.delete(hostPath.getParent());
        for (int preset=0;preset<4;preset++) {
            var rules=WorldRules.defaults(preset,0);
            check(rules.keep()==(preset<2) && rules.roaming()==(preset==3) && rules.local()==new int[]{0,1,3,3}[preset]
                && rules.hunger()==Math.min(2,preset) && rules.lightning()==(preset>=2) && rules.fires()==(preset>=2),
                "Difficulty preset "+preset);
            for (int row=0;row<6;row++) {
                var draft=rules.cycle(row);
                for (int other=0;other<6;other++)
                    check((rules.values()[other]!=draft.values()[other])==(row==other),"Independent rule edit");
            }
        }
        var soil=new TripWorld.Cell(15,5,0);
        var water=StageE.offset(soil,2,0,0);
        for (int i=0;i<3;i++) {
            garden.setTile(StageE.offset(soil,i,0,0),i==2?0:TripWorld.SOIL);
            garden.setTile(StageE.offset(soil,i,1,0),0);
        }
        garden.runoff.wet.add(water);
        garden.meadow.patches.put(soil,new Meadow.Patch(TripWorld.ROOT,5));
        garden.meadow.tick(garden,garden,null);
        check(garden.meadow.patches.get(soil).ready()==2,"Wet growth across chunk");
        garden.runoff.wet.remove(water);
        check(!Meadow.irrigated(garden,soil),"Drainage");
        garden.meadow.tick(garden,garden,null);
        garden.bag.add(TripWorld.STONE,FieldBag.SIZE*32);
        check(!garden.meadow.gather(garden,soil) && garden.meadow.patches.containsKey(soil),"Full pack harvest");
        garden.bag.take(TripWorld.STONE,64,0);
        check(garden.meadow.gather(garden,soil) && garden.bag.count(TripWorld.ROOT)==2
            && garden.bag.count(TripWorld.ROOT_SEED)==1,"Single root crop");
        var smelter=new StageE.Furnace();
        smelter.slots[2]=TripWorld.TILE*256+1;
        var a=world(); var b=world();
        b.stage.land=a.stage.land;
        a.stage.land.furnaces.put(spot,smelter);
        var lift=new SharedMining.Move(smelter.id,smelter.slots[2],0,false,SharedMining.FURNACE,
            java.util.Map.of(38,smelter.slots[2]));
        lift.furnace(a,spot); lift.furnace(b,spot);
        check(a.bag.held==TripWorld.TILE && b.bag.amount==0 && a.stage.journal==2 && b.stage.journal==0,
            "Furnace claimed twice");
        var batch=world();
        var boards=TripWorld.Recipe.catalog.stream().filter(r->r.output==TripWorld.PLANKS).findFirst().orElseThrow();
        var bench=new TripWorld.Cell(1,8,0); batch.setTile(bench,TripWorld.BENCH);
        batch.bag.add(TripWorld.PLANKS,29);
        batch.bag.add(TripWorld.STONE,FieldBag.SIZE*32);
        batch.bag.cells[0]=TripWorld.WOOD*256+12;
        check(!batch.craftAll(null,boards,true),"Craft without station");
        check(batch.craftAll(bench,boards,true) && batch.bag.count(TripWorld.PLANKS)==31
            && batch.bag.cells[0]==TripWorld.WOOD*256+11,"Partial yield consumed materials");
        check(!batch.craftAll(bench,boards,true) && batch.bag.cells[0]==TripWorld.WOOD*256+11,"Full destination");
        batch.bag.copyFrom(new FieldBag());
        batch.bag.add(TripWorld.WOOD,15);
        batch.bag.cells[0]=TripWorld.WOOD*256+2;
        check(!batch.craftAll(bench,boards,false),"Changed source");
        check(batch.craftAll(bench,boards,true) && batch.bag.count(TripWorld.WOOD)==15
            && batch.bag.count(TripWorld.PLANKS)==4,"Staged craft used reserve");
        batch.bag.move(0,false);
        check(!batch.craftAll(bench,boards,false),"Batch with occupied pointer");
        sharedCamp(room,spot);
        System.out.println("Stage E passed");
    }

    private static void sharedCamp(TripWorld camp,TripWorld.Cell cabinet) throws Exception {
        var guest=world();
        guest.stage.land=camp.stage.land;
        guest.bag.add(TripWorld.PLANKS,4);
        guest.health=1; guest.damage();
        guest.stage.credit(8);
        var kilnCell=new TripWorld.Cell(13,camp.standingY(13,0),0);
        camp.bag.add(TripWorld.FURNACE,1);
        check(camp.place(kilnCell,TripWorld.FURNACE),"Place shared furnace");
        var job=camp.stage.land.furnaces.get(kilnCell);
        job.slots[0]=TripWorld.CLAY*256+1;
        job.slots[1]=TripWorld.PLANKS*256+1;
        job.tick();
        var path=Files.createTempDirectory("stage-e-camp").resolve("world.save");
        var bed=new TripWorld.Cell(5,7,0);
        camp.bag.add(TripWorld.BED,1);
        check(camp.place(bed,TripWorld.BED),"Shared bed");
        guest.x=6.5; guest.y=7; guest.z=.5;
        var changes=java.util.List.of(new SharedEdit(cabinet,TripWorld.CABINET),new SharedEdit(kilnCell,TripWorld.FURNACE),
            new SharedEdit(bed,TripWorld.BED),new SharedEdit(StageE.end(bed,0),TripWorld.BED));
        try (var storage=new SharedSave(path,n->{})) {
            storage.commit(new TripWorld[]{camp,guest},new int[2],changes);
        }
        try (var interrupted=new SharedSave(path,n->{ throw new IllegalStateException("Interrupted"); })) {
            camp.stage.land.labels.put(cabinet,"Unpublished");
            try {
                interrupted.commit(new TripWorld[]{camp,guest},new int[2],changes);
                throw new AssertionError("Checkpoint published");
            } catch (IllegalStateException expected) { check("Interrupted".equals(expected.getMessage()),"Checkpoint failure"); }
        }
        var entry=new WorldLibrary.Entry(path,"Terrace",41027,true,0);
        try (var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                second.prepare(); first.prepare();
                check(second.world.y==7.5,"Guest embedded on reconnect");
                host.session.applyRules(WorldRules.defaults(3,0).cycle(0));
                for (var client:java.util.List.of(second,first)) {
                    client.exchange(0,SharedDesktop.Interaction.LOOK);
                    var w=client.world;
                    check("Expedition supplies".equals(w.stage.land.labels.get(cabinet)),"Unpublished label leaked");
                    check(w.rules().keep() && w.rules().roaming() && w.rules().revision()==1,"Rule broadcast");
                    check(w.stage.land.furnaces.get(kilnCell).product==TripWorld.TILE,"Lost furnace job");
                }
                check(first.world.stage.complete(0) && first.world.stage.graves.isEmpty(),"Host privacy");
                check(!second.world.stage.complete(0) && second.world.stage.graves.size()==1,"Guest privacy");
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.deleteIfExists(path);
        Files.deleteIfExists(path.resolveSibling("world.save.lock"));
        Files.delete(path.getParent());
    }
}
