import com.badlogic.gdx.utils.*;
import java.nio.file.*;
import java.util.Arrays;

public class TripReplay {
    static JsonValue array() { return new JsonValue(JsonValue.ValueType.array); }
    static JsonValue numbers(int[] values) {
        var result = array();
        for (int value : values) result.addChild(new JsonValue(value));
        return result;
    }
    static void check(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }
    public static void main(String[] args) throws Exception {
        var reader = new JsonReader();
        var fixture = reader.parse(Files.readString(Path.of(args[1])));
        var world = new TripWorld(fixture);
        Path save = Path.of(args[2]), output = Path.of(args[3]);
        var first = world.resources.get(0);
        var second = world.resources.get(1);
        switch (args[0]) {
            case "interrupt" -> {
                world.save(save, () -> {});
                world.act(1, "mine", first);
                check(world.tile(first) == 0 && world.bag.count(TripWorld.AMBER) == 1, "Missing staged edit");
                world.save(save, () -> Runtime.getRuntime().halt(73));
            }
            case "recover" -> {
                world.load(save);
                check(world.tile(first) == 2 && world.bag.count(TripWorld.AMBER) == 0 && world.lastIntent == 0,
                      "Interrupted commit did not preserve the baseline");
            }
            case "run" -> {
                var report = new JsonValue(JsonValue.ValueType.object);
                var coordinates = array();
                for (var row : fixture.require("coordinates"))
                    coordinates.addChild(numbers(world.address(row.getDouble("position"))));
                report.addChild("coordinates", coordinates);
                for (var stop : fixture.require("route_x")) world.walkTo(stop.asInt());
                var checkpoints = array();
                TripWorld.Cell previous = null;
                for (var step : fixture.require("steps")) {
                    String action = step.getString("action");
                    if (action.equals("save_exit_and_reopen")) {
                        world.save(save, () -> {});
                        break;
                    }
                    int id = step.getInt("intent");
                    switch (action) {
                        case "mine" -> {
                            previous = world.surface(step.require("column"));
                            world.act(id, "mine", previous);
                        }
                        case "retry_previous" -> world.act(id, "mine", previous);
                        case "craft" -> world.act(id, "craft", null);
                        case "place_inside_player" -> world.act(id, "place", new TripWorld.Cell(
                            TripWorld.floor(world.x), TripWorld.floor(world.y), TripWorld.floor(world.z)));
                        case "place_in_first_mined_cell" -> world.act(id, "place", first);
                        default -> throw new IllegalArgumentException(action);
                    }
                    checkpoints.addChild(numbers(world.inventory()));
                }
                report.addChild("inventory_checkpoints", checkpoints);
                var position = array();
                for (double n : new double[]{world.x, world.y, world.z}) position.addChild(new JsonValue(n));
                report.addChild("position", position);
                Files.writeString(output, report.toJson(JsonWriter.OutputType.json));
            }
            case "reopen" -> {
                world.load(save);
                var report = reader.parse(Files.readString(output));
                check(world.tile(first) == 3 && world.tile(second) == 0, "Restored cells differ");
                check(Arrays.equals(report.require("position").asDoubleArray(),
                    new double[]{world.x, world.y, world.z}), "Restored position differs");
                report.require("inventory_checkpoints").addChild(numbers(world.inventory()));
                Files.writeString(output, report.toJson(JsonWriter.OutputType.json));
            }
            default -> throw new IllegalArgumentException(args[0]);
        }
    }
}
