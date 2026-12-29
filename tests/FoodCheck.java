import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.nio.file.*;
import java.net.*;
import java.util.concurrent.FutureTask;
import java.util.*;

public class FoodCheck {
    static TripWorld world() {
        return new TripWorld(new JsonReader().parse(FoodCheck.class.getResourceAsStream("/m1-trip.json")),41027,9);
    }

    static void checkSession(Path path,boolean stone) throws Exception {
        var a=world();
        var b=world();
        a.x=-1.5; b.x=.5; a.z=b.z=-.5;
        a.food=1;
        a.bag.add(TripWorld.LEAVES,4);
        try (var save=new SharedSave(path,n->{})) {
            var target=new TripWorld.Cell(-1,6,0);
            a.pick=b.pick=stone;
            var edits=stone ? List.of(new SharedEdit(target,0),new SharedEdit(target,TripWorld.STONE)) : List.<SharedEdit>of();
            save.commit(new TripWorld[]{a,b},new int[2],edits);
            var host=new SharedMining(save);
            var server=new ServerSocket(0,2,InetAddress.getLoopbackAddress());
            var running=new FutureTask<Void>(()->{host.host(server); return null;});
            Thread.startVirtualThread(running);
            var first=new SharedDesktop(server.getLocalPort(),1);
            var second=new SharedDesktop(server.getLocalPort(),2);
            var heardA=new ArrayList<String>();
            var heardB=new ArrayList<String>();
            first.audio.sink=(key,gain)->heardA.add(key);
            second.audio.sink=(key,gain)->heardB.add(key);
            try {
                first.prepare();
                second.prepare();
                first.exchange(0,SharedDesktop.Interaction.EAT);
                second.exchange(0,SharedDesktop.Interaction.LOOK);
                if (first.world.food!=3 || first.world.bag.count(TripWorld.LEAVES)!=2 || second.world.food!=6)
                    throw new AssertionError("Shared meal");
                for (var client:List.of(first,second)) {
                    double dx=-.5-client.world.x;
                    client.yaw=Math.atan2(1,dx);
                    client.pitch=Math.atan2(-1.61,Math.hypot(dx,1));
                }
                for (int i=0;i<50 && first.revision==edits.size() && second.revision==edits.size();i++) {
                    first.exchange(0,SharedDesktop.Interaction.MINE);
                    second.exchange(0,SharedDesktop.Interaction.MINE);
                    Thread.sleep(35);
                }
                for (var client:List.of(first,second)) client.exchange(0,SharedDesktop.Interaction.LOOK);
                int material=stone?TripWorld.STONE:TripWorld.SOIL;
                if (stone && (first.world.pickWear!=first.world.bag.count(material) ||
                              second.world.pickWear!=second.world.bag.count(material)))
                    throw new AssertionError("Wear charged to wrong seat");
                if (!heardA.equals(List.of(stone?"stone-break":"soil-break")) || !heardB.equals(heardA)
                        || first.world.bag.count(material)+second.world.bag.count(material)!=1)
                    throw new AssertionError("Contested sound or award "+heardA+heardB);
            } finally {
                first.closeSocket();
                second.closeSocket();
                server.close();
                running.get();
            }
        }
        try (var save=new SharedSave(path,n->{})) {
            var seats=new TripWorld[]{world(),world()};
            save.open(seats,new int[2],new ArrayList<>());
            if (seats[0].pickWear+seats[1].pickWear!=(stone?1:0)) throw new AssertionError("Lost seat wear");
            if (seats[0].food!=3 || seats[0].bag.count(TripWorld.LEAVES)!=2 || seats[1].food!=6)
                throw new AssertionError("Host meal restart");
        }
    }

    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]);
        var a=world();
        for (int y=7;y<=18 && a.bag.count(TripWorld.LEAVES)<4;y++)
            for (int x=-16;x<=-12;x++) {
                var cell=new TripWorld.Cell(x,y,5);
                if (a.tile(cell)==TripWorld.LEAVES) a.mine(cell);
            }
        int leaves=a.bag.count(TripWorld.LEAVES);
        if (leaves<4 || a.eat()) throw new AssertionError("Full player consumed leaves");
        for (int i=0;i<TripWorld.FULL*TripWorld.MEAL_TICKS+TripWorld.STARVE_TICKS-1;i++)
            a.playerStep(0,0,0,false,false,false);
        if (a.health!=TripWorld.MAX_HEALTH || a.food!=0) throw new AssertionError("Premature hunger damage");
        if (!a.foodLabel().contains("Starving (1s)") || !a.foodLabel().contains("G eat"))
            throw new AssertionError("Last second or available meal missing");
        var path=root.resolve("hungry.save");
        a.save(path,()->{});
        var b=world();
        b.load(path);
        b.playerStep(0,0,0,false,false,false);
        if (!b.foodLabel().contains("Starving (30s)")) throw new AssertionError("Stale hunger clock");
        if (b.health!=TripWorld.MAX_HEALTH-1 || !b.eat() || b.food!=2 || b.bag.count(TripWorld.LEAVES)!=leaves-2)
            throw new AssertionError("Hunger threshold or greens consumption");
        for (int i=0;i<TripWorld.STARVE_TICKS;i++) b.hungerTick();
        if (b.health!=TripWorld.MAX_HEALTH-1 || b.hungerTicks!=1800) throw new AssertionError("Eating did not stop damage");
        if (b.foodLabel().contains("Starving")) throw new AssertionError("Stale warning");
        var hungry=world();
        hungry.food=0;
        hungry.bag.add(TripWorld.LEAVES,1);
        if (hungry.eat() || hungry.bag.count(TripWorld.LEAVES)!=1 || !hungry.foodLabel().contains("Gather"))
            throw new AssertionError("Incomplete meal");
        for (int i=0;i<TripWorld.STARVE_TICKS*TripWorld.MAX_HEALTH;i++) hungry.playerStep(0,0,0,false,false,false);
        if (hungry.health!=TripWorld.MAX_HEALTH || hungry.food!=TripWorld.FULL || hungry.x!=-16.5)
            throw new AssertionError("Starvation did not respawn");
        var shared=root.resolve("food.shared");
        try (var save=new SharedSave(shared,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[]{1,2},List.of());
        }
        var seats=new TripWorld[]{world(),world()};
        try (var save=new SharedSave(shared,n->{})) {
            save.open(seats,new int[2],new ArrayList<>());
        }
        if (seats[0].food!=0 || seats[0].hungerTicks!=1799 || seats[1].food!=2 || seats[1].hungerTicks!=1800)
            throw new AssertionError("Food transferred between seats");
        checkSession(root.resolve("food-host.shared"),false);
        checkSession(root.resolve("stone-host.shared"),true);
        System.out.println("Food harvest, costs, hunger damage, respawn and both save formats passed.");
    }
}
