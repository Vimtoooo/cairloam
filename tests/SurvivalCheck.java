import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class SurvivalCheck {
    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static void contact(TripWorld world) {
        world.x = world.grazerX();
        world.z = TripWorld.GRAZER_Z;
        world.y = world.standingY(TripWorld.floor(world.x), TripWorld.floor(world.z));
        world.move(0, 0, false);
    }

    static void legacySave(Path path, TripWorld world) throws Exception {
        try (var out = new DataOutputStream(Files.newOutputStream(path))) {
            out.writeInt(1); out.writeInt(world.seed); out.writeInt(2);
            out.writeDouble(world.x); out.writeDouble(world.y); out.writeDouble(world.z);
            out.writeInt(1); out.writeInt(0); out.writeInt(0); out.writeInt(1);
            var mined = world.resources.get(0);
            out.writeInt(1);
            out.writeInt(mined.x()); out.writeInt(mined.y()); out.writeInt(mined.z()); out.writeInt(0);
        }
    }

    public static void main(String[] args) throws Exception {
        JsonValue fixture = new JsonReader().parse(Files.readString(Path.of(args[0])));
        Path save = Path.of(args[1]);
        var world = new TripWorld(fixture, -81, 2);
        legacySave(save, world);
        world.load(save);
        check(world.health == TripWorld.MAX_HEALTH && world.bag.count(TripWorld.AMBER) == 1 && world.tile(world.resources.get(0)) == 0
            && !world.pick && world.bag.count(TripWorld.RIDGEGLASS) == 0, "Old exploration save lost progress");
        world.act(2, "upgrade", null);
        check(!world.pick && world.bag.count(TripWorld.AMBER) == 1, "Unearned upgrade");
        world.act(3, "mine", world.flintCell);
        world.act(4, "upgrade", null);
        world.act(5, "upgrade", null);
        world.act(6, "mine", world.glassCell);
        world.act(6, "mine", world.glassCell);
        check(world.pick && world.bag.count(TripWorld.FLINT) == 0 && world.bag.count(TripWorld.RIDGEGLASS) == 1, "Duplicate tool or mineral");
        contact(world);
        check(world.health == TripWorld.MAX_HEALTH-1 && world.graceTicks == 90, "Initial contact missed");
        world.save(save, () -> {});
        var reopened = new TripWorld(fixture, -81, 2);
        reopened.load(save);
        check(reopened.health == TripWorld.MAX_HEALTH-1 && reopened.graceTicks == 90 && reopened.grazerPhase == world.grazerPhase,
            "Reopen reset the encounter");
        for (int i = 0; i < 89; i++) contact(reopened);
        check(reopened.health == TripWorld.MAX_HEALTH-1, "Repeated damage during grace");
        reopened.z = -4.5;
        for (int i = 0; i < 120; i++) reopened.move(0, 0, false);
        check(reopened.health == TripWorld.MAX_HEALTH-1, "Retreat failed");
        contact(reopened);
        check(reopened.health == TripWorld.MAX_HEALTH-2, "Contact after retreat missed");
        reopened.health = 1;
        for (int i = 0; i < 120 && reopened.health == 1; i++) contact(reopened);
        check(reopened.health == TripWorld.MAX_HEALTH && reopened.x == -16.5 && reopened.z == .5
            && reopened.blocked(reopened.x, reopened.y - .001, reopened.z)
            && reopened.bag.count(TripWorld.RIDGEGLASS) == 1 && reopened.pick, "Respawn lost progress or safe footing");
        System.out.println("M3 legacy save, upgrade, repeated mine, encounter, retreat and respawn passed.");
    }
}
