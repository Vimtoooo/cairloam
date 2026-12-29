import java.nio.file.*;
import java.util.*;

final class FrontierCheck {
    static void check(boolean b,String s) { if (!b) throw new AssertionError(s); }
    static TripWorld world() { return SettlementCheck.world(); }
    static TripWorld reopen(TripWorld w) throws Exception { return SettlementCheck.reopen(w); }
    static Frontier f(TripWorld w) { return w.meadow.frontier; }
    static void stand(TripWorld w,TripWorld.Cell c) {
        w.x=c.x()+.5; w.y=c.y(); w.z=c.z()+.5;
    }
    static void villages() throws Exception {
        var w=world();
        check(f(StageGCheck.world(16)).villages.isEmpty(),"Old terrain");
        var v=f(w).villages.get(0);
        var baseline=StageGCheck.world(TripWorld.SETTLEMENT);
        var previous=StageGCheck.world(TripWorld.RIVERS);
        for (int z=-39;z<=-22;z++) for (int x=14;x<=16;x++) {
            if (baseline.water(x,6,z)) check(previous.water(x,6,z),"Legacy bridge filled lake at "+x+","+z);
            var col=w.landscape.at(x,z);
            if(col.region().equals("Lake") && col.height()<6)
                check(w.water(x,6,z),"Bridge filled generated lake at "+x+","+z);
        }
        try (var input=FrontierCheck.class.getResourceAsStream("/m1-trip.json")) {
            var other=new TripWorld(new com.badlogic.gdx.utils.JsonReader().parse(input),7,TripWorld.CURRENT);
            check(!v.center.equals(f(other).villages.get(0).center),"Seed variation");
            for (int seed:new int[]{0,1,-1,41027,41028,Integer.MIN_VALUE,Integer.MAX_VALUE}) {
                var sample=new TripWorld(new com.badlogic.gdx.utils.JsonReader().parse(
                    FrontierCheck.class.getResourceAsStream("/m1-trip.json")),seed,TripWorld.CURRENT);
                for (var town:f(sample).villages) {
                    for (int role=0;role<2;role++) {
                        var home=town.post(role,true);
                        check(sample.tile(StageE.offset(home,0,5,0))==(role==0?TripWorld.CLAY:TripWorld.TILE)
                            && StageE.clear(sample,home) && sample.tile(StageE.offset(home,0,0,-2))==0,"Distinct accessible houses");
                    }
                    int level=town.center.y();
                    for (int z=0;z<=25;z++) {
                        int y=sample.maxY;
                        while (y>sample.minY && sample.tile(town.at(0,y-town.center.y(),-Integer.signum(town.center.z())*z))==0) y--;
                        check(Math.abs(y-level)<=1,"Road slope on seed "+seed);
                        level=y;
                    }
                }
            }
        }
        int prev=v.center.y()+1;
        for (int j=0;j<=25;j++) {
            int x=v.center.x(),z=v.center.z()+j;
            int y=w.maxY;
            while (y>w.minY && w.tile(new TripWorld.Cell(x,y-1,z))==0) y--;
            check(Math.abs(y-prev)<=1 && !w.water(x,y,z),"Walkable path "+j);
            prev=y;
        }
        stand(w,v.post(0,false));
        w.z-=2;
        var a=f(w).aim(w,Math.PI/2,Math.atan2(-.75,2));
        check(a!=null && !f(w).use(w,a),"Missing grain");
        w.bag.add(TripWorld.GRAIN,6);
        w.bag.add(TripWorld.STONE,FieldBag.SIZE*32);
        check(!f(w).use(w,a) && v.left[0]==2 && w.bag.count(TripWorld.GRAIN)==6,"Overflow");
        w.bag.take(TripWorld.STONE,w.bag.count(TripWorld.STONE),0);
        check(f(w).use(w,a) && f(w).use(w,a) && !f(w).use(w,a),"Limited offers");
        w.bag.add(TripWorld.CU_BAR,1);
        check(f(w).use(w,f(w).targets(w).get(1)) && w.bag.count(TripWorld.TILE)==4,"Trust reward");
        w.timeOfDay=22*TripWorld.HOUR;
        check(!f(w).use(w,a),"Night trade closed");
        SettlementCheck.advance(w,180);
        check(f(w).aim(w,Math.PI/2,Math.atan2(-.75,2))==null && v.people[0].cell.equals(v.post(0,true)),"Home at night");
        w.setTile(v.at(5,3,5),0);
        w=reopen(w);
        check(f(w).villages.get(0).reputation==3 && w.tile(v.at(5,3,5))==0,"Village restart");
        w.meadow.ticks=TripWorld.DAY-1; w.advanceClock();
        check(f(w).villages.get(0).left[0]==2,"Restock");
    }
    static void shared() throws Exception {
        var dir=Files.createTempDirectory("hamlet");
        var path=dir.resolve("shared.save");
        var a=world(); var b=world();
        var v=f(a).villages.get(0);
        v.left[0]=1;
        a.stage.sightings=1<<8;
        var yak=f(a).pasture;
        yak.yak=StageE.offset(v.post(0,false),-2,0,-2);
        yak.fitted=true; yak.cargo=TripWorld.WOOL*256+7;
        f(a).vaults.get(0).drain(a);
        f(a).vaults.get(0).claimed=true;
        f(a).vaults.get(0).repaired=true;
        for (var w:List.of(a,b)) {
            stand(w,v.post(0,false));
            w.z-=2; w.x+=w==a?-.5:.5;
            w.bag.add(TripWorld.GRAIN,2);
        }
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],List.of());
        }
        var entry=new WorldLibrary.Entry(path,"Village",41027,true,0);
        for (int pass=0;pass<2;pass++) try (var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                second.prepare(); first.prepare();
                for (var seat:List.of(first,second)) {
                    seat.yaw=Math.atan2(2,seat==first?.5:-.5);
                    seat.pitch=Math.atan2(-.75,Math.hypot(2,.5));
                    seat.exchange(0,SharedDesktop.Interaction.USE);
                }
                for (var seat:List.of(first,second)) {
                    var farm=f(seat.world);
                    check(farm.pasture.cargo==TripWorld.WOOL*256+7 && farm.vaults.get(0).repaired
                        && farm.vaults.get(0).claimed && farm.vaults.get(0).drained,"Shared repairs and cargo");
                }
                check((first.world.stage.sightings&256)!=0 && (second.world.stage.sightings&256)==0,"Private guide");
                check(first.world.bag.count(TripWorld.TORCH)==2 && second.world.bag.count(TripWorld.TORCH)==0
                    && first.world.bag.count(TripWorld.GRAIN)==0 && second.world.bag.count(TripWorld.GRAIN)==2
                    && f(second.world).villages.get(0).reputation==1,"Last offer after restart "+pass);
                if (pass==1) {
                    for (var seat:List.of(first,second)) {
                        seat.yaw=Math.PI; seat.pitch=0;
                        for (int i=0;i<40 && !seat.world.crouched;i++) {
                            seat.exchange(32,SharedDesktop.Interaction.LOOK);
                            Thread.sleep(5);
                        }
                        check(seat.world.crouched,"Host acknowledged crouch");
                    }
                    first.exchange(32,SharedDesktop.Interaction.USE);
                    second.exchange(32,SharedDesktop.Interaction.USE);
                    check(first.world.bag.count(TripWorld.WOOL)==7 && second.world.bag.count(TripWorld.WOOL)==0 &&
                        f(second.world).pasture.cargo==0,"One cargo withdrawal");
                }
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(path); Files.deleteIfExists(dir.resolve("shared.save.lock")); Files.delete(dir);
    }
    static void vaults() throws Exception {
        var w=world();
        var v=f(w).vaults.get(0);
        check(w.water(v.x+8,-2,v.z) && !v.use(w,Vault.CACHE),"Flooded rotor");
        for (int i=-v.length;i<=8;i++) {
            int y=i<-3?Math.max(-3,v.start-(i+v.length)):-3;
            check(w.tile(new TripWorld.Cell(v.x+i,y,v.z))!=0 && w.tile(new TripWorld.Cell(v.x+i,y+1,v.z))==0
                && w.tile(new TripWorld.Cell(v.x+i,y+2,v.z))==0,"Stair clearance "+i);
        }
        check(v.use(w,Vault.VALVE) && !w.water(v.x+8,-2,v.z),"Drain");
        w=reopen(w); v=f(w).vaults.get(0);
        w.bag.add(TripWorld.STONE,1152);
        check(!v.use(w,Vault.CACHE) && !v.claimed,"Full pack");
        w.bag.copyFrom(new FieldBag());
        check(v.use(w,Vault.CACHE) && !v.use(w,Vault.CACHE),"One rotor");
        w=reopen(w); v=f(w).vaults.get(0);
        check(v.use(w,Vault.PUMP) && !v.use(w,Vault.PUMP) && w.bag.count(TripWorld.TILE)==6,"Repair once");
        check(f(reopen(w)).vaults.get(0).repaired && f(w).vaults.get(1).use(w,Vault.CACHE)
            && w.bag.count(TripWorld.CO_BAR)==1,"Quarry reward");
    }
    static void weapons() throws Exception {
        for (int k:new int[]{TripWorld.SPEAR,TripWorld.SWORD,TripWorld.BOW}) {
            var w=SettlementCheck.line(TripWorld.BENCH);
            var recipe=TripWorld.Recipe.shared.stream().filter(r->r.output==k).findFirst().orElseThrow();
            w.bag.copyFrom(new FieldBag());
            for (int i=1;i<recipe.cost.length;i++) if (recipe.cost[i]>0) w.bag.add(i,recipe.cost[i]);
            check(w.craftAll(SettlementCheck.TOP,recipe,false),"Craft weapon");
            w.equip(k);
            stand(w,new TripWorld.Cell(0,7,0));
            var mob=new Wildlife.Actor(Wildlife.PROWLER,new TripWorld.Cell(2,7,0));
            w.stage.land.wildlife.actors.add(mob);
            mob.x=Frontier.reach(w)+1.5;
            check(f(w).aim(w,0,0)==null,"Outside reach");
            mob.x=2.5;
            var a=f(w).aim(w,0,Math.atan2(-.75,2));
            check(a!=null,"Aim "+k);
            w.setTile(new TripWorld.Cell(1,8,0),TripWorld.STONE);
            check(f(w).aim(w,0,Math.atan2(-.75,2))==null,"Wall");
            w.setTile(new TripWorld.Cell(1,8,0),0);
            if (k==TripWorld.BOW) {
                check(!f(w).use(w,a),"No free shot");
                w.bag.add(TripWorld.FLINT,1);
            }
            check(f(w).use(w,a) && !f(w).use(w,a) && w.bag.count(TripWorld.FLINT)==0,"Hit once");
        }
    }
    static void pasture() throws Exception {
        var w=world(); var p=f(w).pasture;
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SHEARS,1); w.equip(TripWorld.SHEARS);
        check(p.use(w,Pasture.RAM) && !p.use(w,Pasture.RAM) && w.bag.count(TripWorld.WOOL)==2,"One fleece");
        w=reopen(w); p=f(w).pasture;
        check(!p.use(w,Pasture.RAM),"Regrowth survives reload");
        w.meadow.ticks=p.woolAt;
        check(p.use(w,Pasture.RAM),"Regrowth");
        check(w.water(p.pool.x(),p.pool.y(),p.pool.z()),"Fishing pool");
        w.bag.add(TripWorld.SEED,2);
        check(p.use(w,Pasture.OTTER) && !p.use(w,Pasture.OTTER) && w.bag.count(TripWorld.FISH)==1,"Fishing");
        var flower=p.village.at(3,1,-3);
        var soil=p.village.at(4,0,-3);
        w.bag.add(TripWorld.FLOWER,1);
        check(w.place(flower,TripWorld.FLOWER),"Plant flower");
        w.meadow.patches.put(soil,new Meadow.Patch(TripWorld.SQUASH,600));
        w.advanceClock();
        check(w.meadow.patches.get(soil).ready()==597 && p.use(w,Pasture.BEE) && !p.use(w,Pasture.BEE),"Bee bonus");
        w=reopen(w); p=f(w).pasture;
        check(p.pollinated(soil),"Flower index rebuilt");
        w.mine(flower); w.advanceClock();
        check(w.meadow.patches.get(soil).ready()==595,"Removed flower");
        w.bag.add(TripWorld.PANNIERS,1); w.equip(TripWorld.PANNIERS);
        check(p.pack(w),"Fit panniers");
        w.equip(TripWorld.WOOL);
        check(p.pack(w) && w.bag.count(TripWorld.WOOL)==0,"Load fleece");
        var old=p.yak;
        stand(w,StageE.offset(old,-3,0,0));
        w.bag.add(TripWorld.GRAIN,1); w.equip(TripWorld.GRAIN);
        SettlementCheck.advance(w,20);
        check(!p.yak.equals(old),"Follow grain");
        w=reopen(w); p=f(w).pasture;
        w.crouched=true; w.bag.add(TripWorld.STONE,1152);
        check(!p.pack(w) && (p.cargo&255)==4,"Full pack preserves cargo");
        w.bag.copyFrom(new FieldBag());
        check(p.pack(w) && !p.pack(w) && w.bag.count(TripWorld.WOOL)==4,"Recover once");
        for (int k:new int[]{TripWorld.SHEARS,TripWorld.PANNIERS,TripWorld.FLOWER,TripWorld.RUG,TripWorld.BANNER}) {
            w=SettlementCheck.line(TripWorld.BENCH);
            var r=TripWorld.Recipe.shared.stream().filter(q->q.output==k).findFirst().orElseThrow();
            for (int i=1;i<r.cost.length;i++) if (r.cost[i]>0) w.bag.add(i,r.cost[i]);
            if (k==TripWorld.BANNER) {
                check(!w.craftAll(SettlementCheck.TOP,r,false),"Pattern locked");
                f(w).vaults.get(0).repaired=true;
            }
            check(w.craftAll(SettlementCheck.TOP,r,false) && reopen(w).bag.count(k)==1,"Weave or craft "+k);
        }
    }
    static TripWorld arena() {
        var w=world();
        w.stage.land.rules=WorldRules.defaults(3,1);
        w.timeOfDay=21*TripWorld.HOUR;
        for (int i=-2;i<=10;i++) for (int j=-2;j<=2;j++) {
            for (int k=0;k<=5;k++) w.setTile(new TripWorld.Cell(200+i,35+k,200+j),0);
            w.setTile(new TripWorld.Cell(200+i,34,200+j),TripWorld.SHALE);
        }
        stand(w,new TripWorld.Cell(200,35,200));
        w.graceTicks=0;
        return w;
    }

    static void encounters() throws Exception {
        for (int k=20;k<=24;k++) for (boolean counter:new boolean[]{true,false}) {
            var w=arena();
            var h=new TripWorld.Cell(205,35,200);
            if (k==Encounters.MIRE) {
                var pool=f(w).pasture.pool;
                stand(w,StageE.offset(pool,-2,0,0));
                h=StageE.offset(pool,2,0,0);
            }
            var e=f(w).encounters;
            var m=new Encounters.Mob(1000,k,h);
            e.next++; e.mobs.add(m);
            e.observe(w);
            check((w.stage.sightings&(1<<Encounters.page(k)))!=0,"Observed "+k);
            e.attack(m,w,null);
            check(m.timer==60 && w.health==TripWorld.MAX_HEALTH && !w.stage.notice.isEmpty(),"Warning "+k);
            if (k==Encounters.SENTINEL) {
                w.bag.add(TripWorld.BOW,1); w.equip(TripWorld.BOW); w.bag.add(TripWorld.FLINT,1);
                check(!e.strike(w,m.id) && w.bag.count(TripWorld.FLINT)==1,"Armored");
            }
            w=reopen(w);
            e=f(w).encounters; m=e.mobs.get(0);
            check(m.timer==60 && w.stage.sightings!=0,"Mid-warning restart");
            for (int i=0;i<59;i++) e.attack(m,w,null);
            check(w.health==TripWorld.MAX_HEALTH,"Early attack");
            if (counter) switch (k) {
                case Encounters.BURROW -> w.setTile(new TripWorld.Cell(200,34,200),TripWorld.STONE);
                case Encounters.THORN -> { w.shield=4; w.raiseGuard(0); }
                case Encounters.MIRE -> w.y++;
                case Encounters.SENTINEL -> w.z+=2;
                case Encounters.WING -> w.setTile(new TripWorld.Cell(200,37,200),TripWorld.WOOD);
            }
            e.attack(m,w,null);
            check(w.health==(counter?TripWorld.MAX_HEALTH:TripWorld.MAX_HEALTH-1) && m.timer==-120,"Response "+k+" "+counter);
            if (counter && k==Encounters.THORN) check(w.shield==3,"Guard debit");
            if (k==Encounters.SENTINEL) check(e.strike(w,m.id) && !e.strike(w,m.id),"Strike during recovery");
        }
        var w=arena(); var e=f(w).encounters;
        var c=new TripWorld.Cell(205,35,200);
        check(Encounters.habitat(w,Encounters.WING,c),"Highland");
        check(Encounters.enabled(w,Encounters.WING),"Roaming night");
        w.timeOfDay=TripWorld.MORNING;
        check(!Encounters.enabled(w,Encounters.WING),"Daylight");
        w.stage.land.beds.put(StageE.offset(c,1,0,0),12L);
        check(!Encounters.habitat(w,Encounters.WING,c),"Bed protection");
        w.stage.land.beds.clear();
        var cave=new TripWorld.Cell(201,0,200);
        w.setTile(cave,0); w.setTile(Pieces.above(cave),0);
        w.setTile(StageE.offset(cave,0,-1,0),TripWorld.STONE);
        check(Encounters.habitat(w,Encounters.BURROW,cave),"Cave habitat");
        w.setTile(StageE.offset(c,0,3,0),TripWorld.LEAVES);
        check(Encounters.habitat(w,Encounters.THORN,c),"Canopy");
        w.setTile(StageE.offset(c,1,0,0),TripWorld.TORCH);
        check(!Encounters.habitat(w,Encounters.THORN,c),"Torch safety");
        check(Encounters.habitat(w,Encounters.MIRE,f(w).pasture.pool),"Wet habitat");
        var v=f(w).vaults.get(0);
        check(Encounters.habitat(w,Encounters.SENTINEL,v.at(1,1,0)),"Vault habitat");
        check(!Encounters.habitat(w,Encounters.THORN,new TripWorld.Cell(0,7,0)),"Spawn safety");
        stand(w,v.at(2,1,0));
        e.spawn(w,w,null);
        check(e.mobs.isEmpty(),"Too close for a vault spawn");
        var peer=world(); stand(peer,v.at(3,1,0));
        stand(w,v.at(-10,1,0));
        e.spawn(w,w,peer);
        check(e.mobs.isEmpty(),"Other seat shields gallery");
        for (int i=0;i<10;i++) { w.meadow.ticks+=300; e.spawn(w,w,null); }
        check(e.mobs.size()==1 && e.mobs.get(0).kind==Encounters.SENTINEL,"Local cap");
        w.stage.land.rules=WorldRules.defaults(0,2);
        e.tick(w,w,null);
        check(e.mobs.isEmpty(),"Peaceful retirement");
    }
    static void sharedFight() throws Exception {
        var dir=Files.createTempDirectory("guard");
        var path=dir.resolve("shared.save");
        var a=world(); var b=world();
        var v=f(a).villages.get(0);
        for (var w:List.of(a,b)) {
            stand(w,v.at(0,1,-3)); w.x+=w==a?-.5:.5;
            w.bag.add(TripWorld.BOW,1); w.equip(TripWorld.BOW); w.bag.add(TripWorld.FLINT,2);
        }
        var e=f(a).encounters;
        a.meadow.combat.wounds.put(e.next,new Combat.Health(3,0));
        e.mobs.add(new Encounters.Mob(e.next++,Encounters.THORN,v.at(0,1,0)));
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],List.of());
        }
        var entry=new WorldLibrary.Entry(path,"Guard",41027,true,0);
        for (int pass=0;pass<2;pass++) try (var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                second.prepare(); first.prepare();
                for (var seat:List.of(first,second)) {
                    seat.yaw=Math.atan2(3,seat==first?.5:-.5);
                    seat.pitch=Math.atan2(-.75,Math.hypot(3,.5));
                    seat.exchange(0,SharedDesktop.Interaction.ATTACK);
                    check(f(seat.world).encounters.mobs.isEmpty(),"No duplicate enemy");
                }
                check(first.world.bag.count(TripWorld.FLINT)==1 && second.world.bag.count(TripWorld.FLINT)==2,
                    "One charged arrow after restart "+pass);
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(path); Files.deleteIfExists(dir.resolve("shared.save.lock")); Files.delete(dir);
    }

    static void versions() throws Exception {
        var path=Files.createTempFile("frontier-version",".save");
        try {
            for (int version=16;version<=TripWorld.CURRENT;version++) {
                var w=StageGCheck.world(version);
                w.save(path,()->{});
                long baseline=Files.size(path);
                var copy=StageGCheck.world(version); copy.load(path);
                check(w.materialLimit()==copy.materialLimit() && (f(copy).pasture!=null)==(version>=19)
                    && (f(copy).encounters!=null)==(version>=20),"Version "+version);
                if (version==TripWorld.ENCOUNTERS) {
                    var e=f(copy).encounters;
                    for (int i=0;i<4;i++) e.mobs.add(new Encounters.Mob(e.next++,20+i,new TripWorld.Cell(90+i,12,35)));
                    copy.save(path,()->{});
                    System.out.println("Save bytes empty "+baseline+" with four threats "+Files.size(path));
                    check(Files.size(path)-baseline==128,"Bounded payload");
                    w.load(path);
                    check(f(w).encounters.mobs.size()==4,"Population restart");
                }
            }
        } finally { Files.deleteIfExists(path); }
    }
    static void crossing() throws Exception {
        var w=world();
        var p=f(w).pasture;
        int x=-300;
        while (x<300 && w.landscape.at(x,200).region().equals(w.landscape.at(x+1,200).region())) x++;
        check(x<300,"Biome boundary");
        for (int i=x-2;i<=x+4;i++) w.setTile(new TripWorld.Cell(i,42,200),TripWorld.MASONRY);
        p.yak=new TripWorld.Cell(x-2,43,200);
        String origin=w.landscape.at(x-2,200).region();
        p.fitted=true; p.cargo=TripWorld.CU_BAR*256+8;
        stand(w,new TripWorld.Cell(x+4,43,200));
        w.bag.add(TripWorld.GRAIN,1); w.equip(TripWorld.GRAIN);
        SettlementCheck.advance(w,100);
        w=reopen(w); p=f(w).pasture;
        check(!w.landscape.at(p.yak.x(),p.yak.z()).region().equals(origin) && p.cargo==TripWorld.CU_BAR*256+8,
            "Cross-region delivery");
    }
    static void aimedRepairs() throws Exception {
        var w=world();
        w.stage.land.rules=WorldRules.defaults(0,0);
        var v=f(w).vaults.get(0);
        stand(w,v.at(0,1,4*v.turn));
        var valve=f(w).aim(w,v.turn*Math.PI/2,Math.atan2(-.75,2));
        check(valve!=null && valve.kind()==Vault.VALVE && f(w).use(w,valve),"Aimed sluice");
        w=reopen(w); v=f(w).vaults.get(0);
        stand(w,v.at(6,1,0));
        var chest=f(w).aim(w,0,Math.atan2(-.75,2));
        check(chest!=null && chest.kind()==Vault.CACHE && f(w).use(w,chest),"Aimed rotor");
        stand(w,v.village.at(5*v.village.side,1,-6));
        var pump=f(w).aim(w,Math.PI/2,Math.atan2(-.75,2));
        check(pump!=null && pump.kind()==Vault.PUMP && f(w).use(w,pump),"Aimed pump");
        var p=f(w).pasture;
        w.timeOfDay=18*TripWorld.HOUR;
        check(p.dusk(w),"Finch at dusk");
        stand(w,p.entry);
        f(w).encounters.observe(w);
        check((w.stage.sightings&16)!=0,"Finch guide");
        stand(w,p.pool);
        f(w).encounters.observe(w);
        check((w.stage.sightings&4)!=0,"Otter guide");
        stand(w,p.village.at(-5,1,-1));
        f(w).encounters.observe(w);
        check((w.stage.sightings&3)==3,"Ram and bee guide");
        stand(w,StageE.offset(p.yak,-2,0,0));
        f(w).encounters.observe(w);
        check((reopen(w).stage.sightings&31)==31,"All five peaceful entries");
    }
    static void spawnRing() {
        var w=world(); var peer=world();
        stand(w,new TripWorld.Cell(-21,7,-10));
        stand(peer,new TripWorld.Cell(-1,44,-10));
        check(w.mobRange==64,"Terrain-derived range");
        for (int dx:new int[]{0,9,10,11,63,64,65}) {
            var c=new TripWorld.Cell(-21+dx,7,-10);
            check(Wildlife.hostileSpawn(w,null,c)==(dx>=10 && dx<=64),"Boundary "+dx);
            if (dx==10 || dx==11) check(Wildlife.hostileSpawn(w,peer,c)==(dx==10),"Other seat "+dx);
        }
        w.x+=.01;
        check(!Wildlife.hostileSpawn(w,null,new TripWorld.Cell(-11,7,-10)),"Final center");
        w.stage.land.rules=WorldRules.defaults(3,1); w.timeOfDay=21*TripWorld.HOUR;
        stand(w,new TripWorld.Cell(15,6,-32)); stand(peer,new TripWorld.Cell(28,6,-32));
        int count=0; double farthest=0;
        for (int i=0;i<60;i++) {
            w.meadow.ticks=i*300;
            var e=f(w).encounters;
            e.mobs.clear(); e.spawn(w,w,peer);
            for (var m:e.mobs) {
                check(m.distance(w)>=10 && m.distance(peer)>=10 && m.distance(w)<=64,"Generated ring");
                farthest=Math.max(farthest,m.distance(w)); count++;
            }
        }
        check(count>0 && farthest>24,"Outer habitat sampling");
    }
    static void residents() throws Exception {
        var w=world();
        var v=f(w).villages.get(0);
        var grower=v.people[0];
        var wall=StageE.offset(grower.cell,0,0,-1);
        w.setTile(wall,TripWorld.STONE);
        var soil=v.at(-5*v.side,0,-5);
        w.meadow.patches.put(soil,new Meadow.Patch(TripWorld.GRAIN,8000));
        var row=v.at(-4*v.side,0,-4);
        var vacant=v.at(-3*v.side,0,-4);
        w.meadow.patches.remove(vacant);
        w.meadow.patches.put(row,new Meadow.Patch(TripWorld.SQUASH,8000));
        v.left[1]=0;
        w.timeOfDay=11*TripWorld.HOUR;
        SettlementCheck.advance(w,20);
        check(grower.progress>0 && !grower.next.equals(wall),"Detour");
        var copy=reopen(w);
        var town=f(copy).villages.get(0);
        check(town.people[0].x()==grower.x() && town.people[0].z()==grower.z(),"Mid-step resume");
        SettlementCheck.advance(copy,360);
        check(town.people[0].cell.equals(town.people[0].goal(copy)) && town.left[1]==1,"Work posts");
        check(copy.meadow.patches.get(vacant).kind()==TripWorld.GRAIN && copy.meadow.patches.get(soil).ready()==7100
            && copy.meadow.patches.get(row).ready()==8000-760-1800,"Grower tends crops once");
        copy=reopen(copy); town=f(copy).villages.get(0);
        SettlementCheck.advance(copy,60);
        check(town.left[1]==1 && copy.meadow.patches.get(soil).ready()==7100 && copy.meadow.patches.get(row).ready()==8000-880-1800,"No repeat work");
        copy.timeOfDay=13*TripWorld.HOUR;
        SettlementCheck.advance(copy,360);
        for (var r:town.people) check(r.cell.equals(r.goal(copy)),"Meet in square");
        copy.timeOfDay=19*TripWorld.HOUR;
        var door=StageE.offset(town.post(0,true),0,0,-2);
        copy.setTile(door,TripWorld.STONE);
        SettlementCheck.advance(copy,400);
        check(!town.people[0].cell.equals(town.post(0,true)) && town.people[1].cell.equals(town.post(1,true)),"Blocked door");
        copy.setTile(door,0);
        SettlementCheck.advance(copy,400);
        check(town.people[0].cell.equals(town.post(0,true)),"Return home after opening");
    }
    static void upgradeResidents() throws Exception {
        for (int version=17;version<=20;version++) {
            var w=StageGCheck.world(version);
            f(w).villages.get(1).left[1]=0;
            f(w).villages.get(0).reputation=3;
            var bytes=new java.io.ByteArrayOutputStream();
            w.meadow.write(new java.io.DataOutputStream(bytes));
            // Format 8 ended with two three-byte ledgers. Drop the format 9 movement records.
            byte[] data=bytes.toByteArray();
            check(data[0]==9,"Resident format");
            int end=data.length-58;
            data[0]=8;
            System.arraycopy(data,end+29,data,end+3,3);
            var copy=StageGCheck.world(version);
            copy.meadow.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(data,0,end+6)),copy);
            check(f(copy).villages.get(1).left[1]==0 && f(copy).villages.get(0).reputation==3,"Ledger migration");
            data[0]=9; data[end+3]=127;
            try {
                copy.meadow.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(data)),copy);
                throw new AssertionError("Out-of-town resident accepted");
            } catch (java.io.IOException expected) { check(expected.getMessage().contains("resident"),"Invalid resident"); }
        }
    }
    public static void main(String[] args) throws Exception {
        upgradeResidents(); residents(); spawnRing(); villages(); shared(); vaults(); weapons(); pasture(); encounters(); sharedFight(); versions(); crossing(); aimedRepairs();
        System.out.println("Frontier checks passed");
    }
}
