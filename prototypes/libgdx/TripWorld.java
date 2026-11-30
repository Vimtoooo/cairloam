import com.badlogic.gdx.utils.JsonValue;
import java.io.*;
import java.nio.file.*;
import java.util.*;

final class TripWorld {
    record Cell(int x, int y, int z) {}
    final int seed, version, edge, minX, maxX, minZ, maxZ, minY, maxY;
    final List<Cell> resources = new ArrayList<>();
    final Map<Cell, Integer> edits = new HashMap<>();
    int raw, crafted, milestone, lastIntent;
    double x, y, z, verticalSpeed;

    TripWorld(JsonValue fixture) {
        this(fixture, fixture.getInt("seed"), fixture.getInt("generator_version"));
    }

    TripWorld(JsonValue fixture, int seed, int version) {
        this.seed = seed;
        this.version = version;
        if (version != 1 && version != 2) throw new IllegalArgumentException("Unsupported generator " + version);
        edge = fixture.getInt("section_size");
        var bounds = fixture.require("benchmark_world");
        var min = bounds.require("min_chunk_xz");
        var max = bounds.require("max_chunk_xz_inclusive");
        minX = min.getInt(0) * edge;
        minZ = min.getInt(1) * edge;
        maxX = (max.getInt(0) + 1) * edge - 1;
        maxZ = (max.getInt(1) + 1) * edge - 1;
        minY = bounds.getInt("min_y");
        maxY = bounds.getInt("max_y_inclusive");
        var setup = fixture.require("setup");
        for (var column : setup.require("surface_resource_columns_xz"))
            resources.add(surface(column));
        raw = setup.getInt("raw_units");
        crafted = setup.getInt("crafted_blocks");
        x = fixture.require("route_x").getInt(0) + 0.5;
        z = bounds.getInt("route_z") + 0.5;
        y = height(floor(x), floor(z)) + 1;
    }

    static int floor(double n) { return (int)Math.floor(n); }
    int[] address(double n) {
        int block = floor(n);
        return new int[]{block, Math.floorDiv(block, edge), Math.floorMod(block, edge)};
    }
    int height(int x, int z) {
        if (Math.abs(x) <= 20 && Math.abs(z) <= 2) return 6;
        if (version == 2) {
            double ridge = ridge(x, z);
            return 6 + floor(9 * ridge + (1 - ridge) *
                (Math.sin(x * .09 + seed * .47) + Math.cos(z * .12 + seed * .21)));
        }
        return 6 + floor(2 * Math.sin((x + seed % 47) * 0.12) + 2 * Math.cos(z * 0.16));
    }
    private double ridge(int x, int z) {
        double crest = 102 + 6 * Math.sin(z * .06 + seed * .37);
        return Math.max(0, 1 - Math.abs(x - crest) / 44);
    }
    Cell surface(JsonValue column) {
        int cx = column.getInt(0), cz = column.getInt(1);
        return new Cell(cx, height(cx, cz), cz);
    }
    boolean inside(Cell c) {
        return c.x >= minX && c.x <= maxX && c.z >= minZ && c.z <= maxZ && c.y >= minY && c.y <= maxY;
    }
    int tile(Cell c) {
        if (!inside(c)) return 0;
        Integer edited = edits.get(c);
        if (edited != null) return edited;
        int surface = height(c.x, c.z);
        if (c.y > surface) return 0;
        if (resources.contains(c)) return 2;
        return version == 2 && surface >= 11 ? 4 : 1;
    }
    boolean overlaps(Cell c) {
        return x + 0.3 > c.x && x - 0.3 < c.x + 1 && z + 0.3 > c.z &&
               z - 0.3 < c.z + 1 && y + 1.8 > c.y && y < c.y + 1;
    }
    boolean blocked(double px, double py, double pz) {
        if (px - 0.3 < minX || px + 0.3 > maxX + 1 || pz - 0.3 < minZ || pz + 0.3 > maxZ + 1)
            return true;
        for (int bx = floor(px - 0.3); bx <= floor(px + 0.3 - 1e-8); bx++)
            for (int bz = floor(pz - 0.3); bz <= floor(pz + 0.3 - 1e-8); bz++)
                for (int by = floor(py); by <= floor(py + 1.8 - 1e-8); by++)
                    if (tile(new Cell(bx, by, bz)) != 0) return true;
        return false;
    }

    void move(double dx, double dz, boolean jump) {
        if (!blocked(x + dx, y, z)) x += dx;
        if (!blocked(x, y, z + dz)) z += dz;
        if (jump && blocked(x, y - 0.001, z)) verticalSpeed = 7;
        verticalSpeed = Math.max(-30, verticalSpeed - 18.0 / 60);
        double nextY = y + verticalSpeed / 60;
        if (blocked(x, nextY, z)) {
            y = verticalSpeed < 0 ? Math.floor(y) : Math.ceil(y + 1.8) - 1.8;
            verticalSpeed = 0;
        } else {
            y = nextY;
        }
    }

    boolean approach(int block) {
        double target = block + 0.5;
        move(Math.clamp(target - x, -5.0 / 60, 5.0 / 60), 0, false);
        return x == target && blocked(x, y - 0.001, z);
    }
    void walkTo(int block) {
        for (int tick = 0; tick < 600; tick++)
            if (approach(block)) return;
        throw new IllegalStateException("Could not reach route stop " + block);
    }

    void act(int id, String action, Cell cell) {
        if (id <= lastIntent) return;
        lastIntent = id;
        switch (action) {
            case "mine" -> {
                if (tile(cell) == 2) { edits.put(cell, 0); raw++; }
            }
            case "craft" -> {
                if (raw >= 2) { raw -= 2; crafted++; milestone = 1; }
            }
            case "place" -> {
                if (crafted > 0 && inside(cell) && tile(cell) == 0 && !overlaps(cell)) {
                    edits.put(cell, 3);
                    crafted--;
                }
            }
            default -> throw new IllegalArgumentException(action);
        }
    }
    int[] inventory() { return new int[]{raw, crafted, milestone}; }

    void save(Path path, Runnable beforeCommit) throws IOException {
        Path staged = path.resolveSibling(path.getFileName() + ".tmp");
        try (var file = new FileOutputStream(staged.toFile()); var out = new DataOutputStream(file)) {
            out.writeInt(1); out.writeInt(seed); out.writeInt(version);
            out.writeDouble(x); out.writeDouble(y); out.writeDouble(z);
            for (int n : inventory()) out.writeInt(n);
            out.writeInt(lastIntent);
            out.writeInt(edits.size());
            for (var edit : edits.entrySet()) {
                Cell c = edit.getKey();
                out.writeInt(c.x); out.writeInt(c.y); out.writeInt(c.z); out.writeInt(edit.getValue());
            }
            file.getFD().sync();
        }
        beforeCommit.run();
        Files.move(staged, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
    void load(Path path) throws IOException {
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            if (in.readInt() != 1 || in.readInt() != seed || in.readInt() != version)
                throw new IOException("Save header differs from fixture");
            x = in.readDouble(); y = in.readDouble(); z = in.readDouble();
            raw = in.readInt(); crafted = in.readInt(); milestone = in.readInt();
            lastIntent = in.readInt();
            edits.clear();
            int count = in.readInt();
            if (count < 0) throw new IOException("Invalid edit count");
            for (int i = 0; i < count; i++)
                edits.put(new Cell(in.readInt(), in.readInt(), in.readInt()), in.readInt());
            if (in.read() != -1) throw new IOException("Unexpected trailing data");
        }
    }
}
