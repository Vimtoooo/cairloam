import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.*;

public class StageCCheck {
    static TripWorld world(int version) {
        return new TripWorld(new JsonReader().parse(StageCCheck.class.getResourceAsStream("/m1-trip.json")),41027,version);
    }
    static TripWorld world() { return world(TripWorld.CURRENT); }
    static void check(boolean ok,String reason) { if (!ok) throw new AssertionError(reason); }
    static TripWorld reopen(TripWorld w) throws Exception {
        var path=Files.createTempFile("meadow-", ".save");
        try {
            w.save(path,()->{});
            var restored=new TripWorld(new JsonReader().parse(StageCCheck.class.getResourceAsStream("/m1-trip.json")),w.seed,w.version);
            restored.load(path);
            return restored;
        } finally { Files.deleteIfExists(path); }
    }
    static void water() throws Exception {
        var w=world();
        int z=-32;
        while (w.water(15,6,z)) z++;
        z+=3;
        for (int i=0;i<=18;i++) {
            int x=15+i;
            for (int dz=-1;dz<=1;dz++) {
                w.setTile(new TripWorld.Cell(x,5,z+dz),TripWorld.STONE);
                w.setTile(new TripWorld.Cell(x,6,z+dz),dz==0 && i<18?0:TripWorld.STONE);
            }
        }
        for (int k=z;k>=z-6;k--) {
            w.setTile(new TripWorld.Cell(14,6,k),TripWorld.STONE);
            w.setTile(new TripWorld.Cell(16,6,k-1),TripWorld.STONE);
            w.setTile(new TripWorld.Cell(15,6,k),0);
            w.setTile(new TripWorld.Cell(15,5,k),TripWorld.STONE);
        }
        // Four steps from the last lake source to the corner, then twelve east.
        var level=reopen(w);
        for (int i=0;i<120;i++) level.advanceClock();
        check(level.water(19,6,z) && !level.water(20,6,z),"eight horizontal steps");
        for (int y=5;y>=-9;y--) w.setTile(new TripWorld.Cell(19,y,z),0);
        for (int i=0;i<6;i++) w.advanceClock();
        check(!w.water(19,6,z),"no instant fill");
        for (int i=0;i<200;i++) w.advanceClock();
        check(w.water(19,-9,z) && !w.water(32,6,z),"fall and range");
        var dam=new TripWorld.Cell(15,6,z);
        w.setTile(dam,TripWorld.STONE);
        w=reopen(w);
        check(w.water(19,-9,z),"persist transient water");
        for (int i=0;i<400;i++) w.advanceClock();
        check(!w.water(19,-9,z),"drain");
        w.setTile(dam,0);
        for (int i=0;i<200;i++) w.advanceClock();
        check(w.water(19,-9,z),"reopen across boundary");
    }

    static void weather() throws Exception {
        var w=world();
        var b=world();
        int x=TripWorld.floor(w.x),z=TripWorld.floor(w.z);
        b.setTile(new TripWorld.Cell(x,(int)b.y+3,z),TripWorld.PLANKS);
        w.storm.strike(w,x,z,w,b);
        check(w.health==TripWorld.MAX_HEALTH-1 && b.health==TripWorld.MAX_HEALTH,"roof protection");
        TripWorld.Cell wood=null;
        for (int i=-40;i<=40 && wood==null;i++) for (int k=4;k<45;k++) {
            var c=new TripWorld.Cell(i,w.height(i,k)+1,k);
            if (w.tile(c)==TripWorld.WOOD) { wood=c; break; }
        }
        check(wood!=null,"wild tree");
        w.storm.ignite(w,wood,0);
        w=reopen(w);
        check(w.storm.fires.containsKey(wood),"fire persisted");
        for (int t=0;t<90;t++) w.advanceClock();
        check(w.tile(wood)==0,"wild wood burns");
        w.setTile(wood,TripWorld.WOOD);
        w=reopen(w);
        check(!Storm.fuel(w,wood),"replaced wood protected");
        var c=w.meadow.patches.keySet().iterator().next();
        w.storm.ignite(w,c,0);
        w.timeOfDay=11*TripWorld.HOUR+Math.floorMod(w.seed,3*TripWorld.HOUR)+800;
        for (int i=0;i<60;i++) w.advanceClock();
        check(!w.storm.fires.containsKey(c),"rain");
        w.meadow.patches.put(c,new Meadow.Patch(TripWorld.GRAIN,0));
        check(!Storm.fuel(w,c),"planted grain");
    }

    static void build() throws Exception {
        var legacy=reopen(world(TripWorld.HOMESTEAD));
        check(legacy.materialLimit()==TripWorld.ROAST && legacy.survey.seen.isEmpty(),"generator 10 catalog");
        var stairs=world();
        stairs.x=13.5; stairs.y=7; stairs.z=.5;
        stairs.bag.add(TripWorld.STAIRS,1);
        check(stairs.place(new TripWorld.Cell(14,7,0),TripWorld.STAIRS),"stair placement");
        for (int i=0;i<15;i++) stairs.playerStep(1,0,0,false,false,false);
        check(stairs.y==8 && stairs.x>14.5,"climb without jumping");
        var w=world();
        var c=new TripWorld.Cell(15,17,1);
        w.bag.add(TripWorld.DOOR,1);
        check(w.place(c,TripWorld.DOOR),"door");
        check(w.blocked(15.25,17,1.5),"closed");
        check(w.pieces.interact(w,c,null) && !w.blocked(15.25,17,1.5),"hinge");
        var slab=new TripWorld.Cell(16,17,1);
        w.bag.add(TripWorld.SLAB,2);
        w.equip(TripWorld.SLAB);
        check(w.place(slab,TripWorld.SLAB) && !w.blocked(16.5,17.5,1.5),"half step");
        check(w.pieces.interact(w,slab,null),"combine");
        w=reopen(w);
        check(w.blocked(16.5,17.5,1.5) && !w.blocked(15.25,17,1.5),"reopened structure");
        w.mine(Pieces.above(c));
        check(w.tile(c)==0 && w.bag.count(TripWorld.DOOR)==1,"paired removal");
        w.mine(slab);
        check(w.bag.count(TripWorld.SLAB)==2,"recover slabs");
        w.bag.add(TripWorld.STAIRS,1);
        check(w.place(c,TripWorld.STAIRS,Math.PI/2,false) && w.pieces.at(c)==1,"stair orientation");
        w.bag.add(TripWorld.FENCE,2);
        check(w.place(slab,TripWorld.FENCE) && w.pieces.boxes(w,slab,TripWorld.FENCE).size()>1,"rail");
        w.setTile(new TripWorld.Cell(14,17,1),TripWorld.CAMPFIRE);
        w.bag.add(TripWorld.SAND,1);
        check(w.applyRecipe(new TripWorld.Cell(14,17,1),TripWorld.Recipe.SMELT),"glass");
    }

    static void shared() throws Exception {
        var dir=Files.createTempDirectory("canal-session-");
        var path=dir.resolve("game.shared");
        var a=world(); var b=world();
        var door=new TripWorld.Cell(15,a.height(15,0)+1,0);
        a.x=13.5; a.y=door.y(); a.z=.5;
        b.x=-12.5; b.y=b.standingY(-13,0); b.z=.5;
        a.bag.add(TripWorld.DOOR,1);
        check(a.place(door,TripWorld.DOOR),"shared doorway");
        int z=-32;
        while (a.water(16,6,z)) z++;
        var inlet=new TripWorld.Cell(16,6,z);
        a.setTile(inlet,0);
        for (int i=0;i<12;i++) a.advanceClock();
        check(a.water(16,6,z),"inlet");
        a.storm.strike(a,13,0,a);
        var changes=List.of(new SharedEdit(door,TripWorld.DOOR),new SharedEdit(Pieces.above(door),TripWorld.DOOR),
            new SharedEdit(inlet,0));
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],changes);
        }
        var entry=new WorldLibrary.Entry(path,"Canal",41027,true,0);
        for (int pass=0;pass<2;pass++) {
            try (var host=new MenuHost(entry,0)) {
                var first=new SharedDesktop(host.port(),1);
                var second=new SharedDesktop(host.port(),2);
                try {
                    if (pass==0) { first.prepare(); second.prepare(); }
                    else { second.prepare(); first.prepare(); }
                    first.yaw=first.pitch=0;
                    first.exchange(0,pass==0?SharedDesktop.Interaction.PLACE:SharedDesktop.Interaction.LOOK);
                    second.exchange(0,SharedDesktop.Interaction.LOOK);
                    if (pass==0) {
                        first.command=new Survey.Command(Survey.ADD,0,13,0,"");
                        first.exchange(0,SharedDesktop.Interaction.LOOK);
                        second.exchange(0,SharedDesktop.Interaction.LOOK);
                        check(second.world.survey.pins.isEmpty(),"private pin");
                        first.command=new Survey.Command(Survey.SHARE,1,0,0,"");
                        first.exchange(0,SharedDesktop.Interaction.LOOK);
                        second.exchange(0,SharedDesktop.Interaction.LOOK);
                    }
                    check(second.world.survey.pins.size()==1 && !second.world.survey.known(second.world,13,0),
                        "share only the pin");
                    for (var seat:List.of(first,second)) {
                        check(seat.world.water(16,6,z),"shared stream");
                        check(seat.world.storm.struck==a.storm.struck,"shared strike");
                        check(seat.world.pieces.at(door)==Pieces.OPEN,"shared hinge");
                    }
                } finally { first.closeSocket(); second.closeSocket(); }
            }
        }
        Files.deleteIfExists(path);
        Files.deleteIfExists(dir.resolve("game.shared.lock"));
        Files.delete(dir);
    }

    static void survey() throws Exception {
        var w=world();
        w.advanceClock();
        int x=TripWorld.floor(w.x);
        w.survey.apply(w,new Survey.Command(Survey.ADD,0,400,400,""),null);
        check(w.survey.pins.isEmpty(),"unknown region");
        w.survey.apply(w,new Survey.Command(Survey.ADD,0,x,0,""),null);
        for (int op:new int[]{Survey.RENAME,Survey.COLOR,Survey.TRACK})
            w.survey.apply(w,new Survey.Command(op,1,0,0,"Camp"),null);
        w=reopen(w);
        var p=w.survey.pins.get(1);
        check(p.name().equals("Camp") && p.track() && p.color()==1 && w.survey.known(w,x,0),"saved pin");
        w.survey.apply(w,new Survey.Command(Survey.DELETE,1,0,0,""),null);
        check(w.survey.pins.isEmpty(),"remove pin");
    }

    public static void main(String[] args) throws Exception {
        water();
        weather();
        build();
        shared();
        survey();
        System.out.println("Stage C passed");
    }
}
