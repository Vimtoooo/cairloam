import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class CraftingCheck {
    static void expect(TripWorld world, int raw, int blocks, int awards) {
        TripReplay.check(Arrays.equals(world.inventory(), new int[]{raw, blocks, awards}),
                "Unexpected inventory: " + Arrays.toString(world.inventory()));
    }

    public static void main(String[] args) throws Exception {
        var fixture = new JsonReader().parse(Files.readString(Path.of(args[0])));
        // Keep the shared benchmark unchanged while supplying enough ore for two crafts.
        var setup = fixture.require("setup");
        setup.remove("raw_units");
        setup.addChild("raw_units", new JsonValue(3L));
        var world = new TripWorld(fixture);
        world.act(1, "craft", null);
        expect(world, 1, 1, 1);
        world.act(2, "craft", null);
        expect(world, 1, 1, 1);
        world.act(3, "mine", world.resources.get(0));
        world.walkTo(16);
        Path save = Path.of(args[1]);
        world.save(save, () -> {});
        var restored = new TripWorld(fixture);
        restored.load(save);
        expect(restored, 2, 1, 1);
        TripReplay.check(restored.x == world.x && restored.y == world.y && restored.z == world.z
                && restored.tile(world.resources.get(0)) == 0, "Lost position or edit");
        restored.act(3, "craft", null);
        expect(restored, 2, 1, 1);
        restored.act(4, "craft", null);
        expect(restored, 0, 2, 1);
        System.out.println("Repeat craft, nonempty inventory restore, and single milestone award passed.");
    }
}
