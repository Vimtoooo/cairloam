import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.Files;

final class StageGCheck {
    static void check(boolean ok,String what) { if (!ok) throw new AssertionError(what); }
    static TripWorld world(int version) {
        try (var f=StageGCheck.class.getResourceAsStream("/m1-trip.json")) {
            return new TripWorld(new JsonReader().parse(f),41027,version);
        } catch (Exception e) { throw new AssertionError(e); }
    }
    static void cacheWidth() throws Exception {
        var w=world(TripWorld.SITES);
        var c=new TripWorld.Cell(1,7,0);
        var stock=new int[TripWorld.BLOCK_NAMES.length];
        stock[TripWorld.STAR]=3;
        w.stage.graves.put(c,stock);
        var bytes=new java.io.ByteArrayOutputStream();
        w.stage.write(new java.io.DataOutputStream(bytes));
        // A generator 14 reader accepts at most 53 counts, followed by home and journal.
        var in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()));
        in.skipNBytes(8);
        check(in.readInt()==0 && in.readInt()==1 && Runoff.get(in,w).equals(c),"Cache fixture");
        check(in.readUnsignedByte()==53,"Legacy recovery cache width");
        in.skipNBytes(52*4);
        check(in.readInt()==3 && in.available()==10,"Last legacy material and trailer");

        var garden=world(TripWorld.CURRENT);
        stock[TripWorld.SQUASH_MEAL]=4;
        garden.stage.graves.put(c,stock);
        bytes.reset();
        garden.stage.write(new java.io.DataOutputStream(bytes));
        var copy=world(TripWorld.CURRENT);
        copy.stage.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())),copy);
        check(java.util.Arrays.equals(stock,copy.stage.graves.get(c)),"New recovery items truncated");
    }

    static void cookingCapacity() {
        var w=world(TripWorld.CURRENT);
        var fire=new TripWorld.Cell(2,7,0);
        w.setTile(fire,TripWorld.CAMPFIRE);
        var bowl=TripWorld.Recipe.BOWL;
        var bag=w.bag;
        bag.copyFrom(new FieldBag());
        bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
        bag.cells[0]=TripWorld.SQUASH*256+2;
        bag.cells[1]=TripWorld.BEAN*256+2;
        var before=bag.cells.clone();
        check(!w.takeResult(fire,bowl,true) && !w.craftAll(fire,bowl,true)
            && java.util.Arrays.equals(before,bag.cells) && bag.pointer()==0,"Full pack spent staged ingredients");
        check(bowl.blockedReason(w,true).equals("Pack full"),"Campfire preview");
        bag.take(TripWorld.STONE,32,0);
        bag.add(TripWorld.SQUASH_MEAL,31);
        check(w.takeResult(fire,bowl,true) && bag.amount==1 && bag.held==TripWorld.SQUASH_MEAL,"Last stack space");
        check(!w.takeResult(fire,bowl,true) && bag.cells[0]==before[0]-1 && bag.cells[1]==before[1]-1
            && bag.amount==1,"Cursor exceeded remaining room");
        bag.recover();
        check(bag.amount==0 && bag.count(TripWorld.SQUASH_MEAL)==32,"Recover bowl");
        w.selectSlot(bag.first(TripWorld.SQUASH_MEAL));
        w.food=2;
        check(w.eat() && w.food==TripWorld.FULL && !w.eat() && bag.count(TripWorld.SQUASH_MEAL)==31,"Food cap");
        bag.copyFrom(new FieldBag());
        bag.add(TripWorld.SQUASH,3);
        bag.add(TripWorld.BEAN,3);
        bag.add(TripWorld.SQUASH_MEAL,31);
        bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
        check(w.takeResult(fire,bowl,false) && !w.takeResult(fire,bowl,false)
            && bag.count(TripWorld.SQUASH)==2 && bag.count(TripWorld.BEAN)==2 && bag.amount==1,
            "Recipe preview ignored cursor capacity");
    }

    static void mainChecks() throws Exception {
        var w=world(TripWorld.CURRENT);
        var old=world(TripWorld.SITES);
        check(w.meadow.patches.values().stream().anyMatch(p->p.kind()==TripWorld.SQUASH_SEED),"Wild seeds");
        check(old.meadow.patches.values().stream().noneMatch(p->p.kind()==TripWorld.SQUASH_SEED),"Legacy terrain");
        var c=new TripWorld.Cell(15,5,0);
        w.x=15.5; w.y=6; w.z=.5;
        for (int i=0;i<=2;i++) {
            w.setTile(StageE.offset(c,i,0,0),i==2?0:TripWorld.SOIL);
            for (int h=1;h<=3;h++) w.setTile(StageE.offset(c,i,h,0),0);
        }
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SQUASH_SEED,1);
        w.selectSlot(0);
        check(w.meadow.gather(w,c),"Plant");
        check(w.bag.count(TripWorld.SQUASH_SEED)==0 && !w.meadow.gather(w,c),"Early harvest");
        long initial=w.meadow.patches.get(c).ready();
        var water=StageE.offset(c,2,0,0);
        w.runoff.wet.add(water);
        check(w.meadow.prompt(w,0,-1.52).startsWith("Irrigated"),"Wet prompt across section");
        w.meadow.tick(w,w,null);
        check(w.meadow.patches.get(c).ready()==initial-3,"Wet growth");
        w.setTile(StageE.offset(c,1,0,0),TripWorld.STONE);
        check(w.meadow.prompt(w,0,-1.52).startsWith("Dry soil"),"Blocked irrigation prompt");
        w.meadow.tick(w,w,null);
        check(w.meadow.patches.get(c).ready()==initial-5,"Dry growth");
        w.setTile(StageE.offset(c,1,0,0),TripWorld.SOIL);
        w.runoff.wet.remove(water);
        w.meadow.tick(w,w,null);
        check(w.meadow.patches.get(c).ready()==initial-7,"Drained plot");

        w=world(TripWorld.CURRENT);
        var wild=w.meadow.patches.entrySet().stream().filter(e->e.getValue().kind()==TripWorld.SQUASH_SEED)
            .findFirst().orElseThrow().getKey();
        w.bag.copyFrom(new FieldBag());
        check(w.meadow.gather(w,wild),"Gather squash seed");
        w.selectSlot(w.bag.first(TripWorld.SQUASH_SEED));
        c=new TripWorld.Cell(15,10,0);
        var grain=StageE.offset(c,1,0,0);
        for (var plot:java.util.List.of(c,grain)) {
            w.setTile(plot,TripWorld.SOIL);
            w.setTile(Pieces.above(plot),0);
        }
        check(w.meadow.gather(w,c),"Plant gathered seed");
        w.bag.add(TripWorld.SEED,1);
        w.selectSlot(w.bag.first(TripWorld.SEED));
        check(w.meadow.gather(w,grain),"Plant neighboring grain");
        w.x=250.5; w.z=250.5; w.y=w.standingY(250,250);
        for (int i=0;i<4500;i++) w.advanceClock();
        var file=Files.createTempFile("cairloam-stage-g",".save");
        try {
            w.save(file,()->{});
            var copy=world(TripWorld.CURRENT); copy.load(file);
            check(copy.meadow.patches.get(c).ready()==9000,"Resume growth");
            for (int i=4500;i<8999;i++) copy.advanceClock();
            check(copy.meadow.patches.get(c).ready()==2,"Early ripening");
            copy.advanceClock();
            copy.x=15.5; copy.y=11; copy.z=.5;
            check(copy.meadow.prompt(copy,0,-1.52).contains("Ripe"),"Ripe prompt");
            check(copy.meadow.gather(copy,grain) && copy.bag.count(TripWorld.GRAIN)==1,"Neighbor grain");
            check(copy.meadow.patches.get(c).ready()==0,"World clock growth");
            copy.bag.copyFrom(new FieldBag());
            copy.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
            check(!copy.meadow.gather(copy,c) && copy.meadow.patches.containsKey(c),"Full pack");
            copy.bag.copyFrom(new FieldBag());
            check(copy.meadow.gather(copy,c) && !copy.meadow.gather(copy,c)
                && copy.bag.count(TripWorld.SQUASH)==2 && copy.bag.count(TripWorld.SQUASH_SEED)==1,"Single yield");
            var fire=StageE.offset(c,0,1,0);
            copy.setTile(fire,TripWorld.CAMPFIRE);
            copy.bag.add(TripWorld.BEAN,2);
            check(!copy.craftAll(null,TripWorld.Recipe.BOWL,false),"Station required");
            check(copy.craftAll(fire,TripWorld.Recipe.BOWL,false)
                && copy.bag.count(TripWorld.SQUASH_MEAL)==2 && TripWorld.nutrition(TripWorld.SQUASH_MEAL)==5,"Cook");
            copy.bag.copyFrom(new FieldBag());
            copy.bag.add(TripWorld.SQUASH,2); copy.bag.add(TripWorld.BEAN,2);
            copy.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
            check(!copy.takeResult(fire,TripWorld.Recipe.BOWL,false) && !copy.craftAll(fire,TripWorld.Recipe.BOWL,false)
                && copy.bag.count(TripWorld.SQUASH)==2 && copy.bag.count(TripWorld.BEAN)==2,"Full cooking destination");
        } finally { Files.deleteIfExists(file); }
    }
    static void sharedHarvest() throws Exception {
        var dir=Files.createTempDirectory("garden-harvest");
        var path=dir.resolve("shared.save");
        var a=world(TripWorld.CURRENT);
        var b=world(TripWorld.CURRENT);
        var ripe=new TripWorld.Cell(0,6,0);
        a.x=-.5; b.x=1.5; a.z=b.z=-1; a.y=b.y=7;
        a.meadow.patches.put(ripe,new Meadow.Patch(TripWorld.SQUASH,0));
        b.bag.add(TripWorld.SQUASH_SEED,1);
        b.selectSlot(b.bag.first(TripWorld.SQUASH_SEED));
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],java.util.List.of());
        }
        var entry=new WorldLibrary.Entry(path,"Garden",41027,true,0);
        for (int pass=0;pass<2;pass++) try (var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                second.prepare(); first.prepare();
                if (pass==0) for (var seat:java.util.List.of(first,second)) {
                    double dx=.5-seat.world.x;
                    seat.yaw=Math.atan2(1.5,dx);
                    seat.pitch=Math.atan2(-1.61,Math.hypot(1.5,dx));
                    seat.exchange(0,SharedDesktop.Interaction.PLACE);
                }
                check(first.world.bag.count(TripWorld.SQUASH)==2 && second.world.bag.count(TripWorld.SQUASH)==0
                    && first.world.bag.count(TripWorld.SQUASH_SEED)==1 && second.world.bag.count(TripWorld.SQUASH_SEED)==1
                    && !second.world.meadow.patches.containsKey(ripe),"Duplicate harvest or stale replant after pass "+pass);
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(path);
        Files.deleteIfExists(dir.resolve("shared.save.lock"));
        Files.delete(dir);
    }

    static void fixture(java.nio.file.Path path,String meal) throws Exception {
        var a=world(TripWorld.CURRENT); var b=world(TripWorld.CURRENT);
        var fire=new TripWorld.Cell(-1,7,0);
        for (var w:java.util.List.of(a,b)) {
            w.x=w==a?-1.5:.5; w.y=7; w.z=-.5;
            w.setTile(fire,TripWorld.CAMPFIRE);
            double dx=fire.x()+.5-w.x,dz=fire.z()+.5-w.z;
            double yaw=Math.atan2(dz,dx),pitch=Math.atan2(fire.y()+.99-8.6,Math.hypot(dx,dz));
            var hit=w.trace((float)w.x,8.6f,(float)w.z,(float)(Math.cos(yaw)*Math.cos(pitch)),
                (float)Math.sin(pitch),(float)(Math.sin(yaw)*Math.cos(pitch)));
            check(hit!=null && hit.cell().equals(fire),"Fixture aim "+hit);
            w.bag.copyFrom(new FieldBag());
            var recipe=switch(meal) {
                case "grain" -> TripWorld.Recipe.GRAIN_POT;
                case "pie" -> TripWorld.Recipe.SUPPER;
                default -> TripWorld.Recipe.BOWL;
            };
            for(int item:recipe.rows[0]) w.bag.add(item,2);
        }
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],java.util.List.of(new SharedEdit(fire,TripWorld.CAMPFIRE)));
        }
    }
    public static void main(String[] args) throws Exception {
        if (args.length>0) { fixture(java.nio.file.Path.of(args[0]),args.length>1?args[1]:"squash"); return; }
        cacheWidth();
        cookingCapacity();
        for (var recipes:java.util.List.of(TripWorld.Recipe.catalog,TripWorld.Recipe.shared))
            for (var meal:java.util.List.of(TripWorld.Recipe.GARDEN,TripWorld.Recipe.BOWL))
                check(recipes.stream().filter(r->r.id.equals(meal.id)).count()==1,"Recipe count for "+meal.title);
        mainChecks();
        sharedHarvest();
        System.out.println("Stage G crop, irrigation, persistence and cooking checks passed.");
    }
}
