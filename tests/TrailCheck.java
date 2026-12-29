import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.*;

public class TrailCheck {
    static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }
    static TripWorld world() {
        return new TripWorld(new JsonReader().parse(TrailCheck.class.getResourceAsStream("/m1-trip.json")),41027,TripWorld.CURRENT);
    }
    static final TripWorld.Cell bench=new TripWorld.Cell(3,8,2);
    static void returnTrip() {
        var w=world();
        craft(w,TripWorld.Recipe.DIAL);
        var compass=new HomeCompass();
        int seam=0;
        while (seam<380 && w.landscape.at(seam,48).region().equals(w.landscape.at(seam+1,48).region())) seam++;
        check(seam<380,"No regional crossing");
        for (int x=seam-6;x<=seam+6;x++) w.setTile(new TripWorld.Cell(x,39,48),TripWorld.STONE);
        var bed=new TripWorld.Cell(seam-5,40,48);
        w.bag.add(TripWorld.BED,1);
        check(w.place(bed,TripWorld.BED),"Bed placement");
        w.stage.bed(w,bed);
        w.equip(TripWorld.COMPASS);
        w.x=seam+5.5; w.z=48.5; w.y=40;
        for (int i=0;i<130 && compass.resolve(w).distance(w)>2;i++)
            w.playerStep(1,0,compass.resolve(w).angle(w,0),false,false,false);
        check(w.x<seam && compass.resolve(w).distance(w)<=2,"Cross-region return");
        w.mine(bed);
        check(compass.resolve(w)==null,"Removed binding");
    }
    static void craft(TripWorld w,TripWorld.Recipe recipe) {
        w.setTile(bench,TripWorld.BENCH);
        for (int k=1;k<recipe.cost.length;k++) if (recipe.cost[k]>0) w.bag.add(k,recipe.cost[k]);
        check(w.applyRecipe(bench,recipe),recipe.title);
    }
    static void ladders() throws Exception {
        var w=world();
        craft(w,TripWorld.Recipe.LADDER);
        var wall=new TripWorld.Cell(15,32,0);
        var top=new TripWorld.Cell(16,32,0);
        check(!w.place(top,TripWorld.ROPE),"Floating anchor");
        w.setTile(wall,TripWorld.STONE);
        var edits=new ArrayList<SharedEdit>();
        edits.add(new SharedEdit(wall,TripWorld.STONE));
        var c=top;
        for (int i=0;i<3;i++) {
            check(w.place(c,TripWorld.ROPE),"Attach rung");
            edits.add(new SharedEdit(c,TripWorld.ROPE));
            c=w.placementCell(c,top,TripWorld.ROPE);
        }
        w.mine(wall); w.mine(top);
        check(w.tile(wall)!=0 && w.tile(top)!=0,"Anchor released");
        w.x=16.5; w.z=.5; w.y=30;
        for (int i=0;i<25;i++) w.move(0,0,true);
        check(w.y>31 && w.y<32,"Climb");
        var path=Files.createTempDirectory("rope").resolve("world.save");
        var restored=world();
        try (var storage=new SharedSave(path,n->{})) {
            storage.commit(new TripWorld[]{w,world()},new int[2],edits);
            storage.open(new TripWorld[]{restored,world()},new int[2],new ArrayList<>());
        }
        Files.delete(path); Files.delete(path.resolveSibling("world.save.lock")); Files.delete(path.getParent());
        restored.move(0,0,false);
        check(restored.y==w.y && restored.onRope(),"Lost grip after reconnect");
        check(restored.usingRung(edits.get(2).cell()),"Climber protection");
        var bottom=edits.get(3).cell();
        check(restored.usingRung(bottom),"Lower rung exposed");
        restored.mine(bottom);
        check(restored.tile(bottom)==TripWorld.ROPE,"Lower rung removed");
        for (int i=0;i<48;i++) restored.move(0,0,true);
        check(Math.abs(restored.y-33)<.01 && restored.usingRung(bottom),"Dismount height");
        restored.crouched=true;
        for (int i=0;i<16;i++) restored.move(0,0,false);
        check(restored.y<32.3 && restored.onRope(),"Controlled descent");
        restored.x=18;
        for (int i=3;i>0;i--) {
            restored.mine(edits.get(i).cell());
            restored.mine(edits.get(i).cell());
        }
        check(restored.bag.count(TripWorld.ROPE)==3,"Recover once");
    }
    static void defense() throws Exception {
        var w=world();
        craft(w,TripWorld.Recipe.SHIELD);
        w.x=14.5; w.z=18.5; w.y=w.standingY(14,18);
        var beast=new Wildlife.Actor(Wildlife.STONE,new TripWorld.Cell(15,(int)w.y,18));
        var wild=new Wildlife();
        wild.actors.add(beast);
        w.meadow.ticks=1;
        wild.tick(w,w,null);
        check(beast.charge>30 && w.stage.notice.contains("rush"),"No warning");
        while (beast.charge>30) wild.tick(w,w,null);
        w.raiseGuard(0);
        wild.tick(w,w,null);
        check(w.shield==7 && w.health==TripWorld.MAX_HEALTH && beast.charge< -120 && w.guardTicks==0,"Deflection");
        w.raiseGuard(0);
        check(w.shield==7 && w.guardTicks==0,"Cooldown");
        var file=Files.createTempFile("shield",".save");
        w.save(file,()->{});
        var loaded=world(); loaded.load(file); Files.delete(file);
        check(loaded.shield==7 && loaded.cooldown==72,"Guard persistence");
        check(!w.deflect("Stoneback",w.x+1,w.z) && w.health==TripWorld.MAX_HEALTH-1 && w.shield==7,"Late guard");
        var early=world(); craft(early,TripWorld.Recipe.SHIELD);
        early.raiseGuard(0);
        for (int i=0;i<18;i++) early.move(0,0,false);
        check(!early.deflect("Stoneback",early.x+1,early.z) && early.shield==8,"Expired guard");
        var rear=world(); craft(rear,TripWorld.Recipe.SHIELD); rear.raiseGuard(0);
        check(!rear.deflect("Stoneback",rear.x-1,rear.z) && rear.health==TripWorld.MAX_HEALTH-1,"Rear guard");
        var hungry=world(); craft(hungry,TripWorld.Recipe.SHIELD);
        hungry.raiseGuard(0); hungry.food=0; hungry.hungerTicks=TripWorld.STARVE_TICKS-1;
        hungry.hungerTick();
        check(hungry.health==TripWorld.MAX_HEALTH-1 && hungry.shield==8,"Guard stopped hunger");
        var storm=world(); craft(storm,TripWorld.Recipe.SHIELD);
        storm.startExpedition(0);
        check(!storm.sheltered(),"Lightning needs open sky");
        storm.raiseGuard(0);
        storm.storm.strike(storm,TripWorld.floor(storm.x),TripWorld.floor(storm.z),storm);
        check(storm.health==TripWorld.MAX_HEALTH-1 && storm.shield==8,"Guard stopped lightning");
    }
    static void restoration() throws Exception {
        var a=world(); var b=world();
        b.stage.land=a.stage.land;
        var ridge=b.stage.sites.keySet().stream().filter(b.stage::observatory).findFirst().orElseThrow();
        var edit=StageE.offset(ridge,1,0,0);
        check(a.tile(edit)==0,"Fixture occupied");
        a.setTile(edit,TripWorld.PLANKS);
        var changes=List.of(new SharedEdit(edit,TripWorld.PLANKS));
        b.x=ridge.x()-.5; b.y=ridge.y(); b.z=ridge.z()+.5;
        b.stage.visit(b);
        b.survey.add(ridge.x(),ridge.z(),"Personal",1);
        b.bag.add(TripWorld.CO_BAR,2); b.bag.add(TripWorld.GLASS,2);
        check(!b.stage.restore(b) && b.bag.count(TripWorld.CO_BAR)==2,"Partial debit");
        b.bag.add(TripWorld.TILE,2);
        var packed=new FieldBag();
        packed.copyFrom(b.bag);
        b.bag.add(TripWorld.STONE,FieldBag.SIZE*FieldBag.LIMIT);
        check(!b.stage.restore(b) && b.bag.count(TripWorld.GLASS)==2 && b.stage.land.restored.isEmpty(),"Full pack");
        b.bag.copyFrom(packed);
        var path=Files.createTempDirectory("observatory").resolve("world.save");
        try (var storage=new SharedSave(path,n->{})) {
            storage.commit(new TripWorld[]{a,b},new int[2],changes);
        }
        check(b.stage.restore(b),"Restore");
        try (var interrupted=new SharedSave(path,n->{throw new IllegalStateException("interrupt");})) {
            try { interrupted.commit(new TripWorld[]{a,b},new int[2],changes); throw new AssertionError("Published"); }
            catch (IllegalStateException e) { check("interrupt".equals(e.getMessage()),"Unexpected interruption"); }
        }
        var entry=new WorldLibrary.Entry(path,"Ridge",41027,true,0);
        for (int pass=0;pass<2;pass++) try (var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                second.prepare(); first.prepare();
                var guest=second.world;
                check(guest.bag.count(TripWorld.STAR)==pass,"Interrupted publication");
                for (int i=0;i<2;i++) {
                    second.requestRestoration(); second.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                first.exchange(0,SharedDesktop.Interaction.LOOK);
                check(guest.stage.land.restored.equals(Set.of(ridge)) && guest.bag.count(TripWorld.STAR)==1,"Reward count");
                check(guest.bag.count(TripWorld.TILE)==1 && guest.bag.count(TripWorld.CO_BAR)==1 &&
                    guest.bag.count(TripWorld.GLASS)==1,"Material count");
                check(guest.tile(edit)==TripWorld.PLANKS && guest.tile(ridge)==TripWorld.BOX,"Terrain changed");
                check(first.world.stage.land.restored.isEmpty() && first.world.survey.pins.isEmpty() &&
                    guest.survey.pins.size()==1 && first.world.bag.count(TripWorld.STAR)==0,"Discovery leaked");
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(path); Files.delete(path.resolveSibling("world.save.lock")); Files.delete(path.getParent());
        var display=StageE.offset(ridge,0,1,0);
        check(b.place(display,TripWorld.STAR),"Display decoration");
        var solo=Files.createTempFile("spindle",".save");
        b.save(solo,()->{});
        var loaded=world();
        loaded.load(solo); Files.delete(solo);
        check(loaded.tile(display)==TripWorld.STAR && loaded.stage.land.restored.contains(ridge),"Lost spindle");
    }
    public static void main(String[] args) throws Exception {
        var w=world();
        returnTrip();
        var dial=new HomeCompass();
        var c=new TripWorld.Cell(5,8,0);
        w.stage.home=9;
        w.stage.land.beds.put(c,9L);
        check(dial.resolve(w)==null,"Free compass");
        craft(w,TripWorld.Recipe.DIAL);
        w.x=250; w.z=.5;
        check(dial.resolve(w).distance(w)==245,"Long return");
        w.stage.land.beds.remove(c);
        check(dial.resolve(w)==null,"Broken bed");
        w.survey.add(4,2,"Bridge",1);
        dial.pin(1);
        check(dial.resolve(w).label().equals("Bridge") && dial.resolve(world())==null,"Pin privacy");
        w.stage.graves.put(c,new int[TripWorld.BLOCK_NAMES.length]);
        dial.cache(c);
        check(dial.resolve(w)!=null,"Cache target");
        w.stage.graves.clear();
        check(dial.resolve(w)==null,"Stale cache");
        ladders(); defense(); restoration();
        System.out.println("Trail checks passed");
    }
}
