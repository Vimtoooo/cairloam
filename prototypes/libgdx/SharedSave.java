import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.List;
import java.util.function.IntConsumer;

/** One versioned commit contains both fixed seats and their common ordered edit history. */
final class SharedSave implements AutoCloseable {
    private static final int MINING_ONLY = 0x434D3501, TYPED_EDITS = 0x434D3502, STORAGE = 0x434D3503, TOOLS = 0x434D3504, STRATA = 0x434D3505, CLOCK = 0x434D3506, LIGHT = 0x434D3507, ORES = 0x434D3508, FOOD = 0x434D3509, WEAR = 0x434D350A, PACK = 0x434D350B, POINTER = 0x434D350C, CHESTS = 0x434D350D, GRID = 0x434D350E, LOCKS = 0x434D350F, CAMP=0x434D3510;
    private static final int RECOVERY=0x434D3511, CAMP_RECOVERY=0x434D3512, GUARD=0x434D3513, RESTORED=0x434D3514;
    private final Path path;
    private final FileChannel lock;
    private final IntConsumer beforePublish;

    SharedSave(Path path, IntConsumer beforePublish) throws IOException {
        this.path = path.toAbsolutePath();
        this.beforePublish = beforePublish;
        lock=WorldLibrary.openSession(this.path);
    }

    private Path sibling(String suffix) { return path.resolveSibling(path.getFileName() + suffix); }

    record Settings(int seed, int generator) {}

    Settings settings(Integer requested) throws IOException {
        if (Files.notExists(path)) return new Settings(requested == null ? 41027 : requested,TripWorld.CURRENT);
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            in.readInt(); // open validates the format and full contents before hosting
            int seed = in.readInt(), generator = in.readInt();
            if (requested != null && seed != requested) throw new IOException("Seed differs from the saved meadow");
            if (generator != 2 && generator != TripWorld.EXPEDITION && (generator < TripWorld.WILD || generator > TripWorld.CURRENT)) throw new IOException("Unknown shared generator");
            return new Settings(seed,generator);
        }
    }

    void commit(TripWorld[] players, int[] intents, List<SharedEdit> changes) throws IOException {
        for (var seat:players) seat.preserveEquipmentSave(path);
        Path stage = sibling(".tmp");
        try (var file = new FileOutputStream(stage.toFile());
             var out = new DataOutputStream(new BufferedOutputStream(file))) {
            out.writeInt(players[0].version<TripWorld.WATERWAYS ? (players[0].hasRules()?CAMP:LOCKS)
                : (players[0].hasRules()?RESTORED:RECOVERY));
            out.writeInt(players[0].seed);
            out.writeInt(players[0].version);
            if (players[0].hasRules()) players[0].rules().write(out);
            for (int i = 0; i < players.length; i++) {
                var w = players[i];
                out.writeInt(intents[i]);
                out.writeDouble(w.x); out.writeDouble(w.y); out.writeDouble(w.z);
                out.writeDouble(w.verticalSpeed); out.writeBoolean(w.crouched);
                out.writeInt(w.health); out.writeInt(w.graceTicks); out.writeInt(w.grazerPhase);
                out.writeByte(w.hand);
                w.bag.write(out); w.bag.writePointer(out); w.bag.writeGrid(out); out.writeLong(w.bag.locks);
                out.writeBoolean(w.pick);
                if (w.version>=TripWorld.ORES) out.writeBoolean(w.copperPick);
                if (w.version>=TripWorld.CAMP) out.writeBoolean(w.stage.cobalt);
                out.writeByte(w.pickWear);
            }
            out.writeInt(players[0].timeOfDay);
            if (players[0].version>=TripWorld.ORES) out.writeByte(players[0].storageLimit());
            out.writeInt(changes.size());
            for (var edit : changes) edit.write(out,true);
            players[0].writeStacks(out,players[0].boxes);
            players[0].writeChests(out);
            if (players[0].version>=TripWorld.WATERWAYS) for (var w:players) { w.writeFood(out); out.writeShort(w.recoveryTicks); }
            if (players[0].version>=TripWorld.HOMESTEAD) players[0].meadow.write(out);
            if (players[0].version>=TripWorld.EXPANSION) { players[0].pieces.write(out); players[0].runoff.write(out); players[0].storm.write(out); if(players[0].version>=TripWorld.WILDS) players[0].caves.write(out);
                for (var seat:players) seat.survey.write(out); }
            if (players[0].hasRules()) {
                players[0].stage.land.write(out);
                for (var seat:players) seat.stage.write(out);
                if (players[0].version>=TripWorld.WATERWAYS) {
                    for (var seat:players) seat.writeGuard(out);
                    players[0].stage.writeRestored(out,false);
                }
            }
            if(players[0].version>=TripWorld.WATERWAYS && players[0].version<TripWorld.EXPANSION) players[0].runoff.write(out);
            out.flush();
            file.getFD().sync();
        }
        beforePublish.accept(changes.size());
        Files.move(stage, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    void open(TripWorld[] players, int[] intents, List<SharedEdit> changes) throws IOException {
        if (Files.notExists(path)) {
            if (players[0].hasRules()) players[0].stage.land.rules=WorldLibrary.rules(path);
            commit(players, intents, changes);
            return;
        }
        var world = players[0];
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            int format = in.readInt();
            boolean restored=format==RESTORED;
            boolean guard=restored || format==GUARD;
            boolean recovery=guard || format==RECOVERY || format==CAMP_RECOVERY;
            boolean withRules=guard || format==CAMP || format==CAMP_RECOVERY;
            for (var seat:players) seat.managedRules=withRules || path.endsWith("world.save");
            boolean locks=recovery || format==CAMP || format==LOCKS, grid=locks || format==GRID, ordered=grid || format==CHESTS, pointer=ordered || format==POINTER, wide=pointer || format==PACK, hasWear=wide || format==WEAR;
            if (hasWear) format=world.version>=TripWorld.WATERWAYS ? FOOD : world.version>=TripWorld.ORES ? ORES : LIGHT;
            if ((format != MINING_ONLY && format != TYPED_EDITS && format != STORAGE && format != TOOLS && format != STRATA && format != CLOCK && format != LIGHT && format != ORES && format != FOOD) || in.readInt() != world.seed || in.readInt() != world.version)
                throw new IOException("Incompatible shared session");
            if (withRules) world.stage.land.rules=WorldRules.read(in);
            for (int i = 0; i < players.length; i++) {
                var w = players[i];
                intents[i] = in.readInt();
                w.x = in.readDouble(); w.y = in.readDouble(); w.z = in.readDouble();
                w.verticalSpeed = in.readDouble(); w.crouched = in.readBoolean();
                w.health = in.readInt(); w.graceTicks = in.readInt(); w.grazerPhase = in.readInt();
                int belt = in.readUnsignedByte();
                if (belt >= FieldBag.QUICK || intents[i] < 0 || !Double.isFinite(w.x)
                        || !Double.isFinite(w.y) || !Double.isFinite(w.z) || !Double.isFinite(w.verticalSpeed))
                    throw new IOException("Invalid player in shared session");
                w.bag.read(in,wide ? FieldBag.SIZE : FieldBag.LEGACY);
                if (pointer) w.bag.readPointer(in);
                if (grid) w.bag.readGrid(in);
                if (locks) w.bag.readLocks(in);
                w.bag.closeGrid();
                w.pick = format >= TOOLS && in.readBoolean();
                w.copperPick = format>=ORES && in.readBoolean();
                if (w.copperPick && !w.pick) throw new IOException("Missing base pick");
                if (hasWear) w.readWear(in); else w.pickWear=0;
                w.selectSlot(belt);
            }
            if (format >= CLOCK) world.timeOfDay = TripWorld.readTime(in);
            int limit=format>=ORES ? TripWorld.readLimit(in) : TripWorld.TORCH;
            int count = in.readInt();
            if (count < 0) throw new IOException("Invalid shared edit count");
            for (int i = 0; i < count; i++) {
                var edit = SharedEdit.read(in,format != MINING_ONLY);
                if (!world.inside(edit.cell()) || edit.cell().y()==world.minY || edit.kind() > limit
                        || (format < LIGHT && edit.kind() == TripWorld.TORCH)
                        || (world.tile(edit.cell()) == 0) == (edit.kind() == 0))
                    throw new IOException("Invalid shared terrain change");
                world.setTile(edit.cell(),edit.kind());
                changes.add(edit);
            }
            world.boxes.clear();
            if (format >= STORAGE)
                world.readStacks(in,world.boxes,TripWorld.BOX,format >= LIGHT ? limit : format >= STRATA ? TripWorld.STONE : TripWorld.TRAIL_MARKER);
            if (ordered) world.readChests(in);
            if (!world.completeStorage()) throw new IOException("Missing shared box contents");
            if (format>=FOOD) for (var w:players) {
                w.readFood(in);
                if (recovery) w.readRecovery(in); else w.recoveryTicks=0;
            }
            if (world.version>=TripWorld.HOMESTEAD) world.meadow.read(in,world);
            if (world.version>=TripWorld.EXPANSION) { world.pieces.read(in,world); world.runoff.read(in,world); world.storm.read(in,world); if(world.version>=TripWorld.WILDS) world.caves.read(in);
                for (var seat:players) seat.survey.read(in,seat); }
            if (withRules) {
                world.stage.land.read(in,world);
                for (var seat:players) { seat.stage.land=world.stage.land; seat.stage.read(in,seat); }
                if (guard) for (var seat:players) { seat.readGuard(in); if (seat.beltTools) seat.selectSlot(seat.hand); }
                if (restored) world.stage.readRestored(in,world);
            }
            if(world.version>=TripWorld.WATERWAYS && world.version<TripWorld.EXPANSION && in.available()>0) world.runoff.read(in,world);
            if (in.read() != -1) throw new IOException("Trailing shared session data");
            for (var seat:players) seat.recoverBedPosition();
        }
    }

    public void close() throws IOException { lock.close(); }
}
