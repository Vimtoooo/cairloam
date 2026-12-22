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
                check(first.world.bag.count(TripWorld.TORCH)==2 && second.world.bag.count(TripWorld.TORCH)==0
                    && first.world.bag.count(TripWorld.GRAIN)==0 && second.world.bag.count(TripWorld.GRAIN)==2
                    && f(second.world).villages.get(0).reputation==1,"Last offer after restart "+pass);
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(path); Files.deleteIfExists(dir.resolve("shared.save.lock")); Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        villages(); shared();
        System.out.println("Frontier checks passed");
    }
}
