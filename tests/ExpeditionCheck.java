import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.nio.file.*;
import java.util.*;

public class ExpeditionCheck {
    static void check(boolean ok,String why) { TripReplay.check(ok,why); }
    static TripWorld.Cell surface(TripWorld w,int x,int z) {
        return new TripWorld.Cell(x,w.height(x,z),z);
    }

    public static void main(String[] args) throws Exception {
        var fixture=new JsonReader().parse(Files.readString(Path.of(args[0])));
        Path root=Path.of(args[1]);
        minerals(fixture,root);
        trees(fixture,root);
        woodcraft(fixture);
        watch(fixture,root);
        System.out.println("Expedition checks passed.");
    }

    static void watch(JsonValue fixture,Path root) throws Exception {
        var w=new TripWorld(fixture,41027,TripWorld.CURRENT);
        var beetle=TripWorld.Patrol.BEETLE;
        var moth=TripWorld.Patrol.MOTH;
        for (var patrol : TripWorld.Patrol.values()) {
            w.timeOfDay=6*TripWorld.HOUR;
            check(!patrol.active(w),"Patrol in daylight");
            w.timeOfDay=19*TripWorld.HOUR;
            double before=patrol.x(w);
            w.x=before; w.z=2.5; w.y=w.standingY(TripWorld.floor(w.x),2);
            w.graceTicks=0;
            w.health=3;
            w.playerStep(0,0,0,false,false,false);
            check(w.health==2 && w.graceTicks==75 && w.lastContact.equals(patrol.name),"Missed High night contact");
            w.move(0,0,false);
            check(w.health==2,"Ignored immunity");
            // Test the deliberate jump and crouch after the hit hop lands.
            check(w.verticalSpeed>0 && w.recoilTicks==9,"Missing patrol impact");
            for(int i=0;i<35 && w.verticalSpeed!=0;i++) w.move(0,0,false);
            check(w.verticalSpeed==0 && w.recoilTicks==0 && Math.hypot(w.x-before,w.z-2.5)>.8,"Patrol landing");
            w.x=patrol.x(w); w.z=2.5;
            check(patrol.touches(w),"Patrol contact before dodge");
            if (patrol==beetle) {
                for (int i=0;i<15;i++) w.move(0,0,i==0);
                check(!beetle.touches(w),"Jump failed");
                w.verticalSpeed=0;
            } else {
                w.graceTicks=0;
                w.playerStep(0,0,0,false,true,false);
                check(w.health==2 && !moth.touches(w),"Crouch failed");
            }
        }
        w.bag.add(TripWorld.LAMP,2);
        w.health=1;
        w.playerStep(0,0,0,false,false,false);
        check(w.x<0 && w.health==TripWorld.MAX_HEALTH && w.bag.count(TripWorld.LAMP)==0 && w.stage.graves.size()==1,"Standard night respawn");
        double campX=w.x,campY=w.y,campZ=w.z;
        var grave=w.stage.graves.keySet().iterator().next();
        w.x=grave.x()+.5; w.y=grave.y(); w.z=grave.z()+.5;
        w.act(w.lastIntent+1,"collect",null);
        check(w.bag.count(TripWorld.LAMP)==2 && w.stage.graves.isEmpty(),"Recover ward lamps");
        w.x=campX; w.y=campY; w.z=campZ;
        w.timeOfDay=0;
        w.bag.add(TripWorld.RIDGEGLASS,1);
        check(ExpeditionGuide.expedition(w)==null,"Lamp objective hid return home");
        w.bag.take(TripWorld.RIDGEGLASS,1,0);
        var peer=new TripWorld(fixture,w.seed,w.version,w.edits,w.boxes);
        peer.timeOfDay=w.timeOfDay;
        check(w.place(beetle.beacon(w),TripWorld.LAMP) && !beetle.active(peer) && moth.active(peer),"Wrong ward");
        check(w.place(moth.beacon(w),TripWorld.LAMP) && !moth.active(peer),"Second ward");
        var path=root.resolve("watch.save");
        w.save(path,()->{});
        var copy=new TripWorld(fixture,w.seed,TripWorld.soloGenerator(path));
        copy.load(path);
        copy.x=24; copy.z=0;
        check(ExpeditionGuide.expedition(copy).contains("complete"),"Lost objective");
        copy.mine(beetle.beacon(copy));
        check(beetle.active(copy) && !moth.active(copy),"Patrol did not return");
    }

    static void woodcraft(JsonValue fixture) {
        var w=new TripWorld(fixture,41027,TripWorld.CURRENT);
        var bench=new TripWorld.Cell(0,7,0);
        w.setTile(bench,TripWorld.BENCH);
        var recipes=TripWorld.Recipe.shared.stream().filter(r->r.woodcraft()).toList();
        check(recipes.size()==3,"Missing shared patterns");
        w.bag.add(TripWorld.WOOD,3);
        w.bag.add(TripWorld.PLANKS,31);
        int filler=w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(!w.applyRecipe(bench,recipes.get(0)) && w.bag.count(TripWorld.WOOD)==3
            && w.bag.count(TripWorld.PLANKS)==31,"Partial output took wood");
        w.bag.take(TripWorld.SOIL,filler,0);
        w.bag.take(TripWorld.PLANKS,31,0);
        for (int i=0;i<3;i++) check(w.applyRecipe(bench,recipes.get(0)),"Saw wood");
        check(w.applyRecipe(bench,recipes.get(1)) && w.bag.count(TripWorld.BOX)==1,"Timber box");
        w.bag.add(TripWorld.COBALT,1);
        check(w.applyRecipe(bench,recipes.get(2)) && w.bag.count(TripWorld.PLANKS)==1,"Lamp cost");
        var lamp=new TripWorld.Cell(3,7,0);
        check(w.place(lamp,TripWorld.LAMP),"Place lamp");
        check(new BlockLight(w,0,0,8,8).interior(0,0,8).sample(4,7,0)%BlockLight.RADIX==BlockLight.RANGE-1,"Dark lamp");
        w.mine(lamp);
        check(w.bag.count(TripWorld.LAMP)==1 && new BlockLight(w,0,0,8,8).interior(0,0,8).sample(4,7,0)%BlockLight.RADIX==0,
            "Residual lamp light");
    }

    static void trees(JsonValue fixture,Path root) throws Exception {
        var w=new TripWorld(fixture,-17,TripWorld.CURRENT);
        var old=new TripWorld(fixture,w.seed,TripWorld.ORES);
        var previous=new TripWorld(fixture,w.seed,TripWorld.RIVERS);
        check(previous.tile(new TripWorld.Cell(-14,previous.height(-14,5)+1,5))==TripWorld.WOOD,"Legacy tree moved");
        TripWorld.Cell trunk=null;
        for(int x=-18;x<-9;x++) for(int z=0;z<9;z++) {
            var cell=new TripWorld.Cell(x,w.height(x,z)+1,z);
            if(w.tile(cell)==TripWorld.WOOD) trunk=cell;
        }
        check(trunk!=null && old.tile(trunk)==0,"Starter tree generation");
        int crowns=0;
        for (int y=trunk.y();y<trunk.y()+9;y++) {
            if (w.tile(new TripWorld.Cell(trunk.x()-2,y,trunk.z()))==TripWorld.LEAVES) crowns++;
        }
        check(crowns>0,"Missing crown");
        w.mine(trunk);
        var placed=new TripWorld.Cell(-12,7,0);
        check(w.place(placed,TripWorld.WOOD),"Wood building");
        Path path=root.resolve("alder.save");
        w.save(path,()->{});
        var other=new TripWorld(fixture,w.seed,TripWorld.soloGenerator(path));
        other.load(path);
        check(other.tile(trunk)==0 && other.tile(placed)==TripWorld.WOOD,"Tree edits lost");
        int trees=0;
        for (int x=-80;x<80;x++) for (int z=-80;z<80;z++) {
            var c=new TripWorld.Cell(x,w.height(x,z)+1,z);
            check(w.tile(c)==other.tile(c),"Grove drift");
            if (!c.equals(placed) && w.tile(c)==TripWorld.WOOD) {
                trees++;
                check(Math.abs(z)>2,"Blocked teaching route");
            }
        }
        check(trees>10,"No wild groves");
    }

    static void minerals(JsonValue fixture,Path root) throws Exception {
        var w=new TripWorld(fixture,41027,TripWorld.CURRENT);
        var copper=surface(w,24,2);
        var cobalt=surface(w,36,2);
        w.mine(copper);
        check(w.tile(copper)==TripWorld.COPPER,"Bare copper harvest");
        w.mine(w.flintCell);
        w.craft(1,null,TripWorld.Recipe.PICK);
        w.mine(cobalt);
        check(w.tile(cobalt)==TripWorld.COBALT,"Flint bypassed cobalt");
        w.mine(copper);
        w.mine(surface(w,25,2));
        var bench=new TripWorld.Cell(1,7,0);
        w.setTile(bench,TripWorld.BENCH);
        var upgrade=TripWorld.Recipe.UPGRADE;
        check(!w.applyRecipe(bench,upgrade) && w.bag.count(TripWorld.COPPER)==2,"Short upgrade consumed copper");
        w.mine(new TripWorld.Cell(1,2,0));
        check(!w.applyRecipe(null,upgrade) && w.applyRecipe(bench,upgrade),"Upgrade station");
        check(w.copperPick && !w.applyRecipe(bench,upgrade) && w.bag.count(TripWorld.COPPER)==0,"Upgrade cost");
        w.mine(cobalt);
        check(w.tile(cobalt)==TripWorld.COBALT,"Copper bypassed iron");
        w.enableTools();
        w.giveGear(TripWorld.IRON_PICK,128);
        w.equip(TripWorld.IRON_PICK);
        w.mine(cobalt);
        w.mine(surface(w,26,2));
        var box=new TripWorld.Cell(2,7,0);
        w.bag.add(TripWorld.BOX,1);
        check(w.place(box,TripWorld.BOX),"Box placement");
        w.depositSlot(3,box,w.bag.first(TripWorld.COPPER),false);
        var path=root.resolve("metals.save");
        w.save(path,()->{});
        var copy=new TripWorld(fixture,w.seed,TripWorld.soloGenerator(path));
        copy.load(path);
        check(copy.copperPick && copy.tile(cobalt)==0 && copy.bag.count(TripWorld.COBALT)==1
            && copy.boxes.get(box)[TripWorld.COPPER]==1,"Solo ore restart");
        var legacy=new TripWorld(fixture,w.seed,TripWorld.STRATA);
        check(legacy.tile(copper)!=TripWorld.COPPER,"Retroactive copper");
        boolean found=false;
        for (int x=-100;x<100;x++) {
            var cell=new TripWorld.Cell(x,-11,10);
            check(legacy.tile(cell)==TripWorld.STONE,"Retroactive cobalt");
            if (w.tile(cell)==TripWorld.COBALT) found=true;
        }
        check(found,"Missing underground cobalt");
        try (var save=new SharedSave(root.resolve("metals.shared"),n->{})) {
            var second=new TripWorld(fixture,w.seed,w.version);
            save.commit(new TripWorld[]{w,second},new int[2],
                List.of(new SharedEdit(cobalt,0),new SharedEdit(box,TripWorld.BOX)));
            var a=new TripWorld(fixture,w.seed,w.version);
            var b=new TripWorld(fixture,w.seed,w.version,a.edits,a.boxes);
            save.open(new TripWorld[]{a,b},new int[2],new ArrayList<>());
            check(a.copperPick && !b.copperPick && b.tile(cobalt)==0 && b.boxes.get(box)[TripWorld.COPPER]==1,
                "Shared tools or storage leaked");
        }
    }
}
