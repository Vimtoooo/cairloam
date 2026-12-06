import com.badlogic.gdx.utils.JsonValue;
import java.io.*;
import java.nio.file.*;
import java.util.*;

final class TripWorld {
    record Cell(int x, int y, int z) {}
    final int seed, version, edge, minX, maxX, minZ, maxZ, minY, maxY;
    final List<Cell> resources = new ArrayList<>();
    final Map<Cell, Integer> edits;
    static final int SOIL = 1, AMBER = 2, MASONRY = 3, SHALE = 4;
    static final int BOX = 7, BENCH = 8, VEINSTONE = 9, CHISEL_USES = 4;
    static final String[] BLOCK_NAMES = {"Air", "Soil", "Amber", "Masonry", "Shale", "Flint", "Ridgeglass", "Box", "Workbench", "Veinstone"};
    final Map<Cell,int[]> boxes = new HashMap<>(), piles = new HashMap<>();
    final int[] stacks = new int[BLOCK_NAMES.length];
    int selected = MASONRY;
    int milestone, lastIntent;
    static final int FLINT = 5, RIDGEGLASS = 6, MAX_HEALTH = 3;
    int health = MAX_HEALTH, graceTicks, grazerPhase;
    boolean pick;
    int chiselUses = -1; // -1 means uncrafted. Zero is a depleted, repairable tool.
    boolean chiselEquipped;
    final Cell flintCell, glassCell;
    double x, y, z, verticalSpeed;

    TripWorld(JsonValue fixture) {
        this(fixture, fixture.getInt("seed"), fixture.getInt("generator_version"));
    }

    TripWorld(JsonValue fixture, int seed, int version) {
        this(fixture, seed, version, new HashMap<>());
    }

    TripWorld(JsonValue fixture, int seed, int version, Map<Cell, Integer> edits) {
        this.edits = edits;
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
        stacks[AMBER] = setup.getInt("raw_units");
        stacks[MASONRY] = setup.getInt("crafted_blocks");
        x = fixture.require("route_x").getInt(0) + 0.5;
        z = bounds.getInt("route_z") + 0.5;
        y = height(floor(x), floor(z)) + 1;
        flintCell = new Cell(14, height(14, 1), 1);
        glassCell = new Cell(102, height(102, 2), 2);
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
        return generatedTile(c);
    }

    private int generatedTile(Cell c) {
        int surface = height(c.x, c.z);
        if (c.y > surface) return 0;
        if (resources.contains(c)) return 2;
        if (version == 2 && c.equals(flintCell)) return FLINT;
        if (version == 2 && c.equals(glassCell)) return RIDGEGLASS;
        if (version == 2 && c.x >= 104 && c.x <= 107 && c.z == 2 && c.y == surface) return VEINSTONE;
        return version == 2 && surface >= 11 ? 4 : 1;
    }

    private void setTile(Cell c, int kind) {
        if (kind == generatedTile(c)) edits.remove(c);
        else edits.put(c, kind);
    }
    record RayHit(Cell cell, Cell previous) {}

    RayHit trace(float px, float py, float pz, float dx, float dy, float dz) {
        // Traverse crossed grid planes in order. The preceding voxel shares the hit face.
        int[] cell = {TripWorld.floor(px), TripWorld.floor(py), TripWorld.floor(pz)};
        float[] origin = {px,py,pz}, direction = {dx,dy,dz};
        double[] next = new double[3], stride = new double[3];
        for (int i=0;i<3;i++) {
            stride[i] = direction[i] == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / direction[i]);
            next[i] = direction[i] == 0 ? Double.POSITIVE_INFINITY :
                (cell[i] + (direction[i] > 0 ? 1 : 0) - origin[i]) / direction[i];
        }
        while (true) {
            int axis = next[0] < next[1] ? 0 : 1;
            if (next[2] < next[axis]) axis = 2;
            if (next[axis] > 5) return null;
            var previous = new TripWorld.Cell(cell[0],cell[1],cell[2]);
            cell[axis] += direction[axis] > 0 ? 1 : -1;
            next[axis] += stride[axis];
            var hit = new TripWorld.Cell(cell[0],cell[1],cell[2]);
            if (tile(hit) == 0) continue;
            return new RayHit(hit, previous);
        }
    }

    boolean crouched;
    double bodyHeight() { return crouched ? .95 : 1.8; }

    void playerStep(int forward, int right, double yaw, boolean sprint, boolean sneak, boolean jump) {
        crouched = sneak || blocked(x, y, z, 1.8);
        double speed = crouched ? 1.8 : sprint && forward > 0 ? 7.5 : 5;
        double step = speed / (60 * Math.max(1, Math.hypot(forward, right)));
        move(step * (forward*Math.cos(yaw) - right*Math.sin(yaw)),
            step * (forward*Math.sin(yaw) + right*Math.cos(yaw)), jump);
    }

    boolean overlaps(Cell c) {
        return x + 0.3 > c.x && x - 0.3 < c.x + 1 && z + 0.3 > c.z &&
               z - 0.3 < c.z + 1 && y + bodyHeight() > c.y && y < c.y + 1;
    }
    boolean blocked(double px, double py, double pz) {
        return blocked(px, py, pz, bodyHeight());
    }
    private boolean blocked(double px, double py, double pz, double height) {
        if (px - 0.3 < minX || px + 0.3 > maxX + 1 || pz - 0.3 < minZ || pz + 0.3 > maxZ + 1)
            return true;
        for (int bx = floor(px - 0.3); bx <= floor(px + 0.3 - 1e-8); bx++)
            for (int bz = floor(pz - 0.3); bz <= floor(pz + 0.3 - 1e-8); bz++)
                for (int by = floor(py); by <= floor(py + height - 1e-8); by++)
                    if (tile(new Cell(bx, by, bz)) != 0) return true;
        return false;
    }

    void move(double dx, double dz, boolean jump) {
        boolean guardEdge = crouched && !jump && blocked(x, y - .001, z);
        if (!blocked(x + dx, y, z) && (!guardEdge || blocked(x + dx, y - .001, z))) x += dx;
        if (!blocked(x, y, z + dz) && (!guardEdge || blocked(x, y - .001, z + dz))) z += dz;
        if (jump && blocked(x, y - 0.001, z)) verticalSpeed = 7;
        verticalSpeed = Math.max(-30, verticalSpeed - 18.0 / 60);
        double nextY = y + verticalSpeed / 60;
        if (blocked(x, nextY, z)) {
            y = verticalSpeed < 0 ? Math.floor(y) : Math.ceil(y + bodyHeight()) - bodyHeight();
            verticalSpeed = 0;
        } else {
            y = nextY;
        }
        if (version == 2) tickGrazer();
    }

    double grazerX() { return 98.5 + Math.min(grazerPhase, 480 - grazerPhase) / 40.0; }
    static final double GRAZER_Z = 2.5;

    int standingY(int bx, int bz) {
        int top = height(bx, bz);
        while (top >= minY && tile(new Cell(bx, top, bz)) == 0) top--;
        while (top < maxY && tile(new Cell(bx, top + 1, bz)) != 0) top++;
        return top + 1;
    }

    private void tickGrazer() {
        grazerPhase = (grazerPhase + 1) % 480;
        if (graceTicks > 0) graceTicks--;
        if (graceTicks > 0 || Math.abs(z - GRAZER_Z) >= .9 || Math.abs(x - grazerX()) >= 1) return;
        int feet = standingY(floor(grazerX()), floor(GRAZER_Z));
        if (y >= feet + 1 || y + bodyHeight() <= feet) return;
        graceTicks = 90;
        if (--health == 0) {
            x = -16.5;
            z = .5;
            y = standingY(floor(x), floor(z));
            while (blocked(x, y, z)) y++;
            verticalSpeed = 0;
            health = MAX_HEALTH;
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

    boolean needsPick(int kind) { return kind == SHALE || kind == RIDGEGLASS; }

    String toolName() {
        if (chiselEquipped) return "Shale chisel " + chiselUses + "/" + CHISEL_USES;
        return pick ? "Flint pick" : "Bare hands";
    }

    enum BenchRecipe {
        CHISEL("Make shale chisel", 2), REPAIR("Repair chisel", 1);
        final String title;
        final int shale;
        BenchRecipe(String title, int shale) { this.title = title; this.shale = shale; }
        String blockedReason(TripWorld w) {
            if (this == CHISEL && w.chiselUses >= 0) return "Already crafted";
            if (this == REPAIR && w.chiselUses < 0) return "Craft the chisel first";
            if (this == REPAIR && w.chiselUses == CHISEL_USES) return "Already at full condition";
            int missing = shale - w.stacks[SHALE];
            return missing > 0 ? "Need " + missing + " more shale" : "";
        }
    }

    void benchCraft(int id, Cell cell, BenchRecipe recipe) {
        if (id <= lastIntent) return;
        lastIntent = id;
        if (tile(cell) != BENCH || !recipe.blockedReason(this).isEmpty()) return;
        stacks[SHALE] -= recipe.shale;
        chiselUses = CHISEL_USES;
        chiselEquipped = true;
    }

    private boolean grazerOccupies(Cell c) {
        if (version != 2 || c.x + 1 <= grazerX() - .8 || c.x >= grazerX() + .8
            || c.z + 1 <= GRAZER_Z - .31 || c.z >= GRAZER_Z + .31) return false;
        return c.y == standingY(floor(grazerX()), floor(GRAZER_Z));
    }

    void mine(Cell cell, int[] inventory) {
        int kind = tile(cell);
        if (kind == 0 || cell.y == minY || (needsPick(kind) && (!pick || chiselEquipped))) return;
        if (kind == VEINSTONE) {
            if (!chiselEquipped || chiselUses <= 0) return;
            chiselUses--;
        }
        inventory[kind]++;
        setTile(cell, 0);
        spill(cell, boxes.remove(cell));
        spill(cell, piles.remove(new Cell(cell.x,cell.y+1,cell.z)));
    }

    void act(int id, String action, Cell cell) {
        if (id <= lastIntent) return;
        lastIntent = id;
        switch (action) {
            case "mine" -> mine(cell, stacks);
            case "craftBox" -> {
                if (stacks[MASONRY] > 0) { stacks[MASONRY]--; stacks[BOX]++; }
            }
            case "craftBench" -> {
                if (stacks[SOIL] >= 4) { stacks[SOIL] -= 4; stacks[BENCH]++; }
            }
            case "switchTool" -> {
                if (chiselUses >= 0) chiselEquipped = !chiselEquipped;
            }
            case "drop", "dropStack" -> {
                Cell feet = new Cell(floor(x),floor(y),floor(z));
                if (!inside(feet) || tile(feet) != 0 || stacks[selected] == 0) return;
                int[] items = new int[stacks.length];
                items[selected] = action.equals("drop") ? 1 : stacks[selected];
                stacks[selected] -= items[selected];
                spill(feet, items);
            }
            case "collect" -> {
                int[] items = piles.remove(new Cell(floor(x), floor(y), floor(z)));
                if (items != null) for (int i=1; i<items.length; i++) stacks[i] += items[i];
            }
            case "deposit", "depositHalf", "withdraw", "withdrawHalf" -> {
                int[] box = boxes.get(cell);
                if (box == null) return;
                boolean deposit = action.startsWith("deposit");
                int[] from = deposit ? stacks : box, to = deposit ? box : stacks;
                int amount = from[selected];
                if (action.endsWith("Half")) amount = amount/2 + amount%2;
                from[selected] -= amount;
                to[selected] += amount;
            }
            case "upgrade" -> {
                if (version == 2 && stacks[FLINT] > 0 && !pick) { stacks[FLINT]--; pick = true; }
            }
            case "craft" -> {
                if (stacks[AMBER] >= 2) { stacks[AMBER] -= 2; stacks[MASONRY]++; milestone = 1; }
            }
            case "place" -> {
                if (stacks[selected] > 0 && inside(cell) && tile(cell) == 0 && !piles.containsKey(cell) && !overlaps(cell) && !grazerOccupies(cell)) {
                    setTile(cell, selected);
                    if (selected == BOX) boxes.put(cell,new int[stacks.length]);
                    stacks[selected]--;
                }
            }
            default -> throw new IllegalArgumentException(action);
        }
    }
    int[] inventory() { return new int[]{stacks[AMBER], stacks[MASONRY], milestone}; }

    private void spill(Cell at, int[] items) {
        if (items == null || Arrays.stream(items).allMatch(n -> n == 0)) return;
        int h = at.y;
        while (h > minY && tile(new Cell(at.x,h-1,at.z)) == 0) h--;
        int[] pile = piles.computeIfAbsent(new Cell(at.x,h,at.z), ignored -> new int[stacks.length]);
        for (int i=1; i<items.length; i++) pile[i] += items[i];
    }

    private void writeStacks(DataOutputStream out, Map<Cell,int[]> locations) throws IOException {
        out.writeInt(locations.size());
        for (var entry : locations.entrySet()) {
            var c = entry.getKey();
            out.writeInt(c.x); out.writeInt(c.y); out.writeInt(c.z);
            for (int i=1; i<stacks.length; i++) out.writeInt(entry.getValue()[i]);
        }
    }

    private void readStacks(DataInputStream in, Map<Cell,int[]> locations, int expectedTile, int lastKind) throws IOException {
        int count = in.readInt();
        if (count < 0) throw new IOException("Invalid location count");
        for (int n=0; n<count; n++) {
            var c = new Cell(in.readInt(),in.readInt(),in.readInt());
            if (!inside(c) || tile(c) != expectedTile || locations.containsKey(c)) throw new IOException("Invalid storage location");
            int[] items = new int[stacks.length];
            for (int i=1; i<=lastKind; i++) {
                items[i] = in.readInt();
                if (items[i] < 0) throw new IOException("Negative item count");
            }
            locations.put(c,items);
        }
    }

    void save(Path path, Runnable beforeCommit) throws IOException {
        Path staged = path.resolveSibling(path.getFileName() + ".tmp");
        try (var file = new FileOutputStream(staged.toFile()); var out = new DataOutputStream(file)) {
            out.writeInt(5); out.writeInt(seed); out.writeInt(version);
            out.writeDouble(x); out.writeDouble(y); out.writeDouble(z);
            for (int n : inventory()) out.writeInt(n);
            out.writeInt(lastIntent);
            out.writeInt(edits.size());
            for (var edit : edits.entrySet()) {
                Cell c = edit.getKey();
                out.writeInt(c.x); out.writeInt(c.y); out.writeInt(c.z); out.writeInt(edit.getValue());
            }
            if (version == 2) {
                out.writeInt(health); out.writeInt(graceTicks); out.writeInt(grazerPhase);
                out.writeInt(stacks[FLINT]); out.writeBoolean(pick); out.writeInt(stacks[RIDGEGLASS]);
            }
            out.writeInt(stacks[SOIL]); out.writeInt(stacks[SHALE]); out.writeInt(selected);
            out.writeInt(stacks[BOX]);
            writeStacks(out,boxes); writeStacks(out,piles);
            out.writeInt(stacks[BENCH]); out.writeInt(stacks[VEINSTONE]);
            out.writeInt(chiselUses); out.writeBoolean(chiselEquipped);
            file.getFD().sync();
        }
        beforeCommit.run();
        Files.move(staged, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
    void load(Path path) throws IOException {
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            int format = in.readInt();
            if (format < 1 || format > 5 || (format == 2 && version != 2) || in.readInt() != seed || in.readInt() != version)
                throw new IOException("Save header differs from fixture");
            int lastKind = format == 5 ? VEINSTONE : format == 4 ? BOX : RIDGEGLASS;
            x = in.readDouble(); y = in.readDouble(); z = in.readDouble();
            stacks[AMBER] = in.readInt(); stacks[MASONRY] = in.readInt(); milestone = in.readInt();
            lastIntent = in.readInt();
            edits.clear();
            int count = in.readInt();
            if (count < 0) throw new IOException("Invalid edit count");
            for (int i = 0; i < count; i++) {
                var cell = new Cell(in.readInt(), in.readInt(), in.readInt());
                int kind = in.readInt();
                if (!inside(cell) || kind < 0 || kind > lastKind) throw new IOException("Invalid saved block");
                edits.put(cell, kind);
            }
            health = MAX_HEALTH;
            grazerPhase = graceTicks = stacks[FLINT] = stacks[RIDGEGLASS] = 0;
            pick = false;
            if (format >= 2 && version == 2) {
                health = in.readInt(); graceTicks = in.readInt(); grazerPhase = in.readInt();
                stacks[FLINT] = in.readInt(); pick = in.readBoolean(); stacks[RIDGEGLASS] = in.readInt();
                if (health < 1 || health > MAX_HEALTH || graceTicks < 0 || graceTicks > 90
                    || grazerPhase < 0 || grazerPhase >= 480 || stacks[FLINT] < 0 || stacks[RIDGEGLASS] < 0)
                    throw new IOException("Invalid survival state");
            }
            stacks[SOIL] = stacks[SHALE] = 0;
            selected = MASONRY;
            if (format >= 3) {
                stacks[SOIL] = in.readInt(); stacks[SHALE] = in.readInt(); selected = in.readInt();
                if (selected < SOIL || selected > lastKind || stacks[SOIL] < 0 || stacks[SHALE] < 0)
                    throw new IOException("Invalid building inventory");
            }
            boxes.clear(); piles.clear(); stacks[BOX] = 0;
            if (format >= 4) {
                stacks[BOX] = in.readInt();
                if (stacks[BOX] < 0) throw new IOException("Negative box count");
                readStacks(in,boxes,BOX,lastKind); readStacks(in,piles,0,lastKind);
                if (edits.values().stream().filter(k -> k == BOX).count() != boxes.size())
                    throw new IOException("Missing box inventory");
            }
            stacks[BENCH] = stacks[VEINSTONE] = 0; chiselUses = -1; chiselEquipped = false;
            if (format == 5) {
                stacks[BENCH] = in.readInt(); stacks[VEINSTONE] = in.readInt();
                chiselUses = in.readInt(); chiselEquipped = in.readBoolean();
                if (stacks[BENCH]<0 || stacks[VEINSTONE]<0 || chiselUses < -1 || chiselUses > CHISEL_USES
                    || (chiselEquipped && chiselUses < 0)) throw new IOException("Invalid workbench inventory");
            }
            if (in.read() != -1) throw new IOException("Unexpected trailing data");
            crouched = blocked(x, y, z, 1.8);
        }
    }
}
