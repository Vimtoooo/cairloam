import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.RandomAccessFile;
import java.util.Arrays;

public class BlockInteractionCheck {
    static void act(TripWorld world, String action, TripWorld.Cell cell) {
        world.act(world.lastIntent + 1, action, cell);
    }

    public static void main(String[] args) throws Exception {
        var fixture = new JsonReader().parse(Files.readString(Path.of(args[0])));
        var world = new TripWorld(fixture, 41027, 2);
        var soil = new TripWorld.Cell(3,6,1);
        var shale = new TripWorld.Cell(102,world.height(102,0),0);
        var floor = new TripWorld.Cell(3,world.minY,1);
        act(world, "mine", floor);
        act(world, "mine", shale);
        TripReplay.check(world.tile(floor) == TripWorld.SOIL && world.tile(shale) == TripWorld.SHALE
            && world.bag.count(TripWorld.SOIL) == 0 && world.bag.count(TripWorld.SHALE) == 0, "Protection failed");
        act(world, "mine", soil);
        world.act(world.lastIntent, "mine", soil);
        world.selected = TripWorld.SOIL;
        var occupied = new TripWorld.Cell(TripWorld.floor(world.x), (int)world.y, TripWorld.floor(world.z));
        for (var target : new TripWorld.Cell[]{occupied, floor, new TripWorld.Cell(world.maxX+1,8,0),
                new TripWorld.Cell(98,world.standingY(98,2),2)}) {
            int before = world.tile(target);
            act(world, "place", target);
            TripReplay.check(world.tile(target) == before && world.bag.count(TripWorld.SOIL) == 1, "Invalid placement spent soil");
        }
        for (var ore : world.resources) act(world, "mine", ore);
        act(world, "craft", null);
        act(world, "mine", world.flintCell);
        // Exercise flint placement before the upgrade consumes the only flint.
        cycle(world, TripWorld.FLINT, soil);
        act(world, "upgrade", null);
        act(world, "mine", shale);
        act(world, "mine", world.glassCell);
        for (int kind : new int[]{TripWorld.SOIL, TripWorld.MASONRY, TripWorld.SHALE, TripWorld.RIDGEGLASS})
            cycle(world, kind, soil);
        var fresh = new TripWorld(fixture);
        act(fresh, "mine", fresh.resources.get(0));
        cycle(fresh, TripWorld.AMBER, fresh.resources.get(0));
        world.selected = TripWorld.SHALE;
        act(world, "place", soil);
        Path save = Path.of(args[1]);
        world.save(save, () -> {});
        var restored = new TripWorld(fixture, 41027, 2);
        restored.load(save);
        TripReplay.check(Arrays.equals(restored.bag.totals(), world.bag.totals()) && restored.selected == TripWorld.SHALE
            && restored.tile(soil) == TripWorld.SHALE, "Building inventory or terrain failed to restore");
        SurvivalCheck.legacySave(save, world);
        try (var old = new RandomAccessFile(save.toFile(), "rw")) {
            old.writeInt(2);
            old.seek(old.length());
            old.writeInt(2); old.writeInt(30); old.writeInt(15);
            old.writeInt(0); old.writeBoolean(true); old.writeInt(1);
        }
        restored.load(save);
        TripReplay.check(restored.health == 2 && restored.pick && restored.bag.count(TripWorld.AMBER) == 1
            && restored.bag.count(TripWorld.RIDGEGLASS) == 1 && restored.selected == TripWorld.MASONRY
            && restored.bag.count(TripWorld.SOIL) == 0 && restored.bag.count(TripWorld.SHALE) == 0,
            "M3 save migration lost progress or retained unrelated slots");
        System.out.println("B1 six block types, tool and placement restrictions, retry and save passed.");
    }

    static void cycle(TripWorld world, int kind, TripWorld.Cell target) {
        world.selected = kind;
        int initial = world.bag.count(kind);
        TripReplay.check(initial > 0, "Missing material for test");
        act(world, "place", target);
        world.act(world.lastIntent, "place", target);
        TripReplay.check(world.tile(target) == kind && world.bag.count(kind) == initial-1, "Wrong placement");
        act(world, "mine", target);
        world.act(world.lastIntent, "mine", target);
        TripReplay.check(world.tile(target) == 0 && world.bag.count(kind) == initial, "Wrong recovery");
    }
}
