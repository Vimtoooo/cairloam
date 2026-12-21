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

    static void mainChecks() throws Exception {
        var w=world(TripWorld.CURRENT);
        var old=world(TripWorld.SITES);
        check(w.meadow.patches.values().stream().anyMatch(p->p.kind()==TripWorld.SQUASH_SEED),"Wild seeds");
        check(old.meadow.patches.values().stream().noneMatch(p->p.kind()==TripWorld.SQUASH_SEED),"Legacy terrain");
        var c=new TripWorld.Cell(15,5,0);
        for (int i=0;i<=2;i++) {
            w.setTile(StageE.offset(c,i,0,0),i==2?0:TripWorld.SOIL);
            w.setTile(StageE.offset(c,i,1,0),0);
        }
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.SQUASH_SEED,1);
        w.selectSlot(0);
        check(w.meadow.gather(w,c),"Plant");
        check(w.bag.count(TripWorld.SQUASH_SEED)==0 && !w.meadow.gather(w,c),"Early harvest");
        long initial=w.meadow.patches.get(c).ready();
        var water=StageE.offset(c,2,0,0);
        w.runoff.wet.add(water);
        check(Meadow.irrigated(w,c),"Wet across section");
        w.meadow.tick(w,w,null);
        check(w.meadow.patches.get(c).ready()==initial-3,"Wet growth");
        w.setTile(StageE.offset(c,1,0,0),TripWorld.STONE);
        check(!Meadow.irrigated(w,c),"Blocked irrigation");
        w.meadow.tick(w,w,null);
        check(w.meadow.patches.get(c).ready()==initial-5,"Dry growth");
        w.setTile(StageE.offset(c,1,0,0),TripWorld.SOIL);
        w.runoff.wet.remove(water);
        w.meadow.patches.put(c,new Meadow.Patch(TripWorld.SQUASH,2));
        var file=Files.createTempFile("cairloam-stage-g",".save");
        try {
            w.save(file,()->{});
            var copy=world(TripWorld.CURRENT); copy.load(file);
            check(copy.meadow.patches.get(c).ready()==2,"Resume growth");
            copy.meadow.tick(copy,copy,null);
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
            check(!copy.craftAll(fire,TripWorld.Recipe.BOWL,false)
                && copy.bag.count(TripWorld.SQUASH)==2 && copy.bag.count(TripWorld.BEAN)==2,"Full cooking destination");
        } finally { Files.deleteIfExists(file); }
    }
    static void fixture(java.nio.file.Path path) throws Exception {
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
            w.bag.add(TripWorld.SQUASH,2); w.bag.add(TripWorld.BEAN,2);
        }
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],java.util.List.of(new SharedEdit(fire,TripWorld.CAMPFIRE)));
        }
    }
    public static void main(String[] args) throws Exception {
        if (args.length>0) { fixture(java.nio.file.Path.of(args[0])); return; }
        cacheWidth();
        mainChecks();
        System.out.println("Stage G crop, irrigation, persistence and cooking checks passed.");
    }
}
