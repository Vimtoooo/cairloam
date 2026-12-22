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
        for (int z=-39;z<=-22;z++) for (int x=14;x<=16;x++)
            if (baseline.water(x,6,z)) check(w.water(x,6,z),"Bridge filled lake at "+x+","+z);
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
        check(f(w).aim(w,Math.PI/2,Math.atan2(-.75,2))==null,"Home at night");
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
        var yak=f(a).pasture;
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
                    seat.exchange(0,SharedDesktop.Interaction.HUNT);
                }
                for (var seat:List.of(first,second)) {
                    var farm=f(seat.world);
                    check(farm.pasture.cargo==TripWorld.WOOL*256+7 && farm.vaults.get(0).repaired
                        && farm.vaults.get(0).claimed && farm.vaults.get(0).drained,"Shared repairs and cargo");
                }
                check(first.world.bag.count(TripWorld.TORCH)==2 && second.world.bag.count(TripWorld.TORCH)==0
                    && first.world.bag.count(TripWorld.GRAIN)==0 && second.world.bag.count(TripWorld.GRAIN)==2
                    && f(second.world).villages.get(0).reputation==1,"Last offer after restart "+pass);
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
    public static void main(String[] args) throws Exception {
        villages(); shared(); vaults(); weapons(); pasture();
        System.out.println("Frontier checks passed");
    }
}
