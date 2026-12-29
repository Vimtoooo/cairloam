import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.util.*;

public class StageFCheck {
    static TripWorld world() {
        return new TripWorld(new JsonReader().parse(StageFCheck.class.getResourceAsStream("/m1-trip.json")),41027,TripWorld.CURRENT);
    }
    static void check(boolean ok,String reason) {
        if (!ok) throw new AssertionError(reason);
    }
    static void step(TripWorld w,int n) {
        for (int i=0;i<n;i++) w.playerStep(0,0,0,false,false,false);
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]);
        var a=world();
        a.health=2;
        a.food=5;
        step(a,1199);
        check(a.health==2 && a.food==5,"Early recovery");
        step(a,1);
        check(a.health==3 && a.food==4,"One heart for one food");
        a.health=TripWorld.MAX_HEALTH; a.food=6;
        step(a,1200);
        check(a.food==6 && a.recoveryTicks==0,"Full health");
        a.health=2;
        a.food=5;
        a.hungerTicks=2400;
        step(a,1200);
        check(a.food==4 && a.health==2 && a.recoveryTicks==0,"Natural drain first");
        a.food=6;
        step(a,1199);
        a.damage();
        step(a,1200);
        check(a.health==1 && a.recoveryTicks==1199,"Damage reset");
        a.stage.worn=1;
        a.stage.armor[0]=2;
        a.stage.guard=3;
        a.creatureHit();
        step(a,1);
        check(a.health==2 && a.food==5,"Blocked attack reset recovery");
        a.stage.land.rules=WorldRules.defaults(0,1);
        a.food=0;
        step(a,1200);
        check(a.health==3 && a.food==0,"Hunger Off");
        a.stage.land.rules=WorldRules.defaults(1,2);
        a.food=5;
        a.health=1;
        a.hungerTicks=0;
        step(a,600);
        var file=root.resolve("recovery.save");
        a.save(file,()->{});
        step(a,10);
        try { a.save(file,()->{throw new IllegalStateException();}); }
        catch (IllegalStateException expected) {}
        var b=world();
        b.load(file);
        check(b.recoveryTicks==600,"Interrupted solo save");
        var shared=root.resolve("recovery.shared");
        try (var save=new SharedSave(shared,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],List.of());
        }
        var seats=new TripWorld[]{world(),world()};
        try (var save=new SharedSave(shared,n->{})) {
            save.open(seats,new int[2],new ArrayList<>());
        }
        step(seats[1],600);
        check(seats[1].health==2 && seats[0].recoveryTicks==610,"Slow hunger and seat isolation");
        try {
            a.readRecovery(new java.io.DataInputStream(new java.io.ByteArrayInputStream(new byte[]{4,(byte)176})));
            throw new AssertionError("Accepted invalid recovery");
        } catch (java.io.IOException expected) {}
        var hit=world();
        hit.creatureHit("Prowler",hit.x,hit.z+1);
        check(hit.hit.direction(0).equals("Right") && hit.hit.direction(Math.PI/2).equals("Front"),"Hit direction");
        hit.stage.worn=1;
        hit.stage.armor[0]=2;
        hit.stage.guard=3;
        hit.creatureHit("Stoneback",hit.x-1,hit.z);
        check(hit.hit.blocked() && hit.hit.sequence()==2 && hit.health==TripWorld.MAX_HEALTH-1,"Blocked hit");
        var events=new java.io.ByteArrayOutputStream();
        var output=new java.io.DataOutputStream(events);
        hit.hit.write(output);
        hit.hit.write(output);
        hit.food=0;
        hit.graceTicks=0;
        hit.hungerTicks=1799;
        hit.health=1;
        step(hit,1);
        check(hit.health==TripWorld.MAX_HEALTH && hit.hit.source().equals("Hunger"),"Fatal starvation");
        hit.hit.write(output);
        var input=new java.io.DataInputStream(new java.io.ByteArrayInputStream(events.toByteArray()));
        b.readHit(input,false);
        b.readHit(input,true);
        check(b.hitUntil==0,"Reconnect replayed a hit");
        b.readHit(input,true);
        check(b.hitUntil>System.nanoTime() && b.hit.source().equals("Hunger"),"Missed fresh event");
        hit.food=1;
        hit.bag.add(TripWorld.LEAVES,2);
        check(hit.mealHint("G").contains("+2"),"Greens prompt");
        var prefs=new PlayerSettings();
        var keys=prefs.keys;
        check(keys.conflicts(Bind.EAT,keys.code(Bind.JOURNAL)).contains(Bind.JOURNAL),"Missing conflict");
        keys.assign(Bind.EAT,keys.code(Bind.JOURNAL));
        check(keys.name(Bind.EAT).equals("J") && keys.name(Bind.JOURNAL).equals("G"),"Swap");
        var copy=new PlayerSettings();
        copy.read(prefs.properties());
        check(copy.keys.name(Bind.EAT).equals("J"),"Restart lost keys");
        copy.reset(PlayerSettings.Group.CONTROLS);
        check(copy.keys.name(Bind.EAT).equals("G") && keys.name(Bind.EAT).equals("J"),"Device isolation");
        var broken=prefs.properties();
        broken.setProperty("key.JOURNAL","broken");
        broken.setProperty("key.LEFT","99999");
        broken.setProperty("iconSize","115");
        broken.setProperty("foodNumber","true");
        check(!copy.read(broken).isEmpty() && copy.keys.code(Bind.EAT)==Bind.EAT.initial
            && copy.value(PlayerSettings.Option.ICON_SIZE)==100 && copy.enabled(PlayerSettings.Option.FOOD_NUMBER),"Independent recovery");
        check(keys.conflicts(Bind.EAT,Bind.LABEL.initial).isEmpty(),"Unrelated map shortcut");
        for (var action:Bind.values()) {
            check(KeyBindings.valid(action.initial),"Invalid default "+action);
            var changed=new PlayerSettings();
            changed.keys.assign(action,com.badlogic.gdx.Input.Keys.K);
            check(copy.read(changed.properties()).isEmpty() && copy.keys.name(action).equals("K"),"Round trip "+action);
        }
        var sleeper=world();
        sleeper.timeOfDay=22*TripWorld.HOUR;
        sleeper.health=1;
        sleeper.recoveryTicks=1199;
        var bed=new TripWorld.Cell(1,1,1);
        sleeper.stage.land.beds.put(bed,1L);
        sleeper.stage.land.online=1;
        sleeper.stage.bed(sleeper,bed);
        check(sleeper.timeOfDay==6*TripWorld.HOUR && sleeper.recoveryTicks==1199 && sleeper.health==1,"Sleep jump healed");
        var owner=world();
        var visitor=world();
        owner.health=2;
        owner.food=5;
        owner.recoveryTicks=600;
        visitor.health=2;
        visitor.food=5;
        visitor.recoveryTicks=1199;
        var path=root.resolve("rejoin.shared");
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{owner,visitor},new int[2],List.of());
        }
        try (var host=new MenuHost(new WorldLibrary.Entry(path,"Ridge",41027,true,0),0)) {
            var guest=new SharedDesktop(host.port(),2);
            var first=new SharedDesktop(host.port(),1);
            try {
                guest.prepare();
                long end=System.nanoTime()+3_000_000_000L;
                while (guest.world.health<3 && System.nanoTime()<end) {
                    Thread.sleep(25);
                    guest.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                check(guest.world.health==3 && guest.world.food==4,"B did not resume recovery");
                first.prepare();
                check(first.world.health==2 && first.world.food==5,"A inherited B recovery");
            } finally { first.closeSocket(); guest.closeSocket(); }
        }
        System.out.println("Stage F checks passed");
    }
}
