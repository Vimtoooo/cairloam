import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class ExplorationCheck {
    static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    // Include complete columns on and off the flat walking strip.
    static byte[][] generate(JsonValue fixture, boolean reverse) {
        var world = new TripWorld(fixture);
        byte[][] columns = new byte[8][];
        for (int i = 0; i < columns.length; i++) {
            int index = reverse ? columns.length - 1 - i : i;
            int startX = (index / 2 - 2) * world.edge;
            int startZ = (index % 2 - 1) * world.edge;
            byte[] blocks = new byte[world.edge * world.edge * (world.maxY - world.minY + 1)];
            int cursor = 0;
            for (int x = startX; x < startX + world.edge; x++)
                for (int z = startZ; z < startZ + world.edge; z++)
                    for (int y = world.minY; y <= world.maxY; y++)
                        blocks[cursor++] = (byte) world.tile(new TripWorld.Cell(x, y, z));
            columns[index] = blocks;
        }
        return columns;
    }

    public static void main(String[] args) throws Exception {
        String source = Files.readString(Path.of(args[0]));
        var fixture = new JsonReader().parse(source);
        var forward = generate(fixture, false);
        require(Arrays.deepEquals(forward, generate(fixture, true)), "Chunk order changed terrain");
        var alternate = new JsonReader().parse(source);
        alternate.remove("seed");
        alternate.addChild("seed", new JsonValue(fixture.getInt("seed") + 1L));
        require(!Arrays.deepEquals(forward, generate(alternate, false)), "Seed change had no effect");

        var world = new TripWorld(fixture);
        double surface = world.y;
        require(!world.blocked(world.x, surface, world.z)
                && world.blocked(world.x, surface - 0.001, world.z), "Spawn lacks solid footing");
        world.move(0, 0, true);
        require(world.y > surface, "Jump did not leave the surface");
        for (int tick = 0; tick < 120; tick++) world.move(0, 0, false);
        require(world.y == surface && world.verticalSpeed == 0, "Gravity did not return player to ground");
        for (var stop : fixture.require("route_x")) {
            int target = stop.asInt();
            boolean reached = false;
            for (int tick = 0; tick < 600 && !reached; tick++) {
                reached = world.approach(target);
                require(world.y == surface && world.blocked(world.x, surface - 0.001, world.z),
                        "Lost support approaching " + target);
            }
            require(reached && world.x == target + 0.5, "Missed route stop " + target);
        }
        System.out.println("M1.3 passed: grounded spawn, jump and landing, supported route and seeded chunk order.");
    }
}
