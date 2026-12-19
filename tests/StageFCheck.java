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
        a.food=6;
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
        System.out.println("Stage F checks passed");
    }
}
