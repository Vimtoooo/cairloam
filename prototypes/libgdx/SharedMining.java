import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.net.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

/** First shared-world slice: two miners at the amber seam on the meadow boundary. */
final class SharedMining {
    // Seat 3 was invalid in the single-byte handshake. Reserve 0xff for versioned clients.
    static final int EXTENDED=0xff, PACK_VERSION=2, WEAR_VERSION=45, WEAR=0x100;
    static final int AUDIO = 0x80, EXPLORER = 0x40, CHARACTERS = 0x20, CLOCK = 0x10, LIGHT = 0x08, ORES = 0x04;
    private final double[] lookPitch = new double[2];
    private final int[] gestures = new int[2];
    private static final int STATUS = 0, WEST = 1, EAST = 2;
    static final int FRAME = 3, SLOT_FRAME = 4, EDIT_FRAME = 5, PLACE_FRAME = 6, CRAFT_FRAME = 7, SWAP_FRAME = 8, BOX_FRAME = 9, HOLD_FRAME = 10, EAT_FRAME = 11, GATHER_FRAME = 12, PLANT_FRAME = 13, HUNT_FRAME = 14, MAP_FRAME = 15;
    private final Dig[] digging={new Dig(),new Dig()};
    private int lastPlacementRevision;

    private record Pattern(int edge, int[] grid,int mode) {
        static Pattern read(DataInput in, boolean bench,boolean extended) throws IOException {
            int mode=extended?in.readUnsignedByte():0;
            if (mode>3) throw new IOException("Unknown craft mode");
            int edge = bench ? 3 : 2;
            int[] grid = new int[edge*edge];
            for (int i=0; i<grid.length; i++) grid[i] = in.readUnsignedByte();
            return new Pattern(edge,grid,mode);
        }

        boolean craft(TripWorld world, TripWorld.Cell station,boolean pickup) {
            boolean manual=world.bag.staged();
            if (manual!=((mode&1)!=0)) return false;
            if (manual && (!pickup || !Arrays.equals(grid,world.bag.pattern(edge)))) return false;
            for (var recipe : TripWorld.Recipe.shared)
                if (!recipe.smelting() && recipe.matches(grid,edge)) {
                    if ((mode&2)!=0) return pickup && world.craftAll(station,recipe,manual);
                    return pickup ? world.takeResult(station,recipe,manual) : world.applyRecipe(station,recipe);
                }
            return false;
        }
    }

    // A negative-one slot takes from the box. Other slots identify the source in the pack.
    record Transfer(int slot, int kind, int observed, boolean half) {
        static Transfer read(DataInput in) throws IOException {
            return new Transfer(in.readByte(),in.readUnsignedByte(),in.readInt(),in.readBoolean());
        }

        void write(DataOutput out) throws IOException {
            out.writeByte(slot); out.writeByte(kind); out.writeInt(observed); out.writeBoolean(half);
        }

        void apply(TripWorld w, TripWorld.Cell cell, int[] box) {
            if (kind <= 0 || kind >= box.length || observed <= 0) return;
            if (slot == -1) {
                if (box[kind] == observed) w.withdraw(cell,kind,half);
            } else if (slot >= 0 && slot < FieldBag.SIZE && w.bag.kind[slot] == kind
                    && w.bag.quantity[slot] == observed) {
                w.deposit(cell,slot,half);
            }
        }
    }

    static final int LOCK=-3, SORT=-4, COLLECT=-5, DISTRIBUTE=-6, DEPOSIT=-7, FURNACE=-8, POUR=-9, TOOL=-10, ARMOR=-11, RECOVER=-12, RENAME=-13, ROWS=-14, GUARD=-15, RESTORE=-16, OFFHAND=-17, SECONDARY=-18, ENABLE=-19, DROP=-20, RAIL=-21, BUCKET=-22, SKIFF=-23;
    record Move(int slot,int observed,int pointer,boolean right,int shortcut,Map<Integer,Integer> targets,String label) {
        Move(int slot,int observed,int pointer,boolean right,int shortcut,Map<Integer,Integer> targets) {
            this(slot,observed,pointer,right,shortcut,targets,"");
        }
        Move(int slot,int observed,int pointer,boolean right,int shortcut) {
            this(slot,observed,pointer,right,shortcut,Map.of());
        }
        Move(int slot,int observed,int pointer,boolean right) { this(slot,observed,pointer,right,-1); }
        static Move read(DataInput in) throws IOException {
            int slot=in.readInt(), observed=in.readUnsignedShort(), pointer=in.readUnsignedShort();
            boolean right=in.readBoolean();
            int shortcut=in.readByte();
            if (shortcut==RENAME) return new Move(slot,observed,pointer,right,shortcut,Map.of(),in.readUTF());
            if (shortcut!=DISTRIBUTE && shortcut!=FURNACE && shortcut!=POUR) return new Move(slot,observed,pointer,right,shortcut);
            int n=in.readUnsignedByte();
            if (n==0 || n>FieldBag.LIMIT) throw new IOException("Invalid distribution size");
            var targets=new LinkedHashMap<Integer,Integer>();
            for (int j=0;j<n;j++)
                if (targets.put(in.readUnsignedByte(),in.readUnsignedShort())!=null)
                    throw new IOException("Repeated distribution slot");
            return new Move(slot,observed,pointer,right,shortcut,targets);
        }
        void write(DataOutput out) throws IOException {
            out.writeInt(slot); out.writeShort(observed); out.writeShort(pointer); out.writeBoolean(right); out.writeByte(shortcut);
            if (shortcut==RENAME) out.writeUTF(label);
            if (shortcut==DISTRIBUTE || shortcut==FURNACE || shortcut==POUR) {
                out.writeByte(targets.size());
                for (var e:targets.entrySet()) { out.writeByte(e.getKey()); out.writeShort(e.getValue()); }
            }
        }

        void furnace(TripWorld w,TripWorld.Cell c) {
            var f=w.stage.land.furnaces.get(c);
            var b=w.bag;
            if (f==null || slot!=f.id || pointer!=b.pointer() || targets.isEmpty()) return;
            if (shortcut==FURNACE && targets.size()==1) {
                int i=targets.keySet().iterator().next()-FieldBag.SIZE;
                if (i==3 && f.empty() && b.amount==0) f.heat=0;
                if (i<0 || i>2 || f.slots[i]!=observed) return;
                if (b.amount==0 || f.accepts(i,b.held)) f.slots[i]=b.exchange(FieldBag.SIZE+i,observed,right);
                else if (i==2 && observed>>>8==b.held && (observed&255)+b.amount<=32) {
                    b.amount+=observed&255; f.slots[i]=0;
                }
                if (i==2 && f.slots[i]!=observed) w.stage.credit(1);
                return;
            }
            if (shortcut!=POUR || targets.size()>b.amount) return;
            for (var e:targets.entrySet()) {
                int i=e.getKey(), t=e.getValue();
                if (i<0 || i>=38 || portion(t)<=0 || t!=0 && t>>>8!=b.held) return;
                if (i<36 ? b.token(i)!=t : !f.accepts(i-36,b.held) || f.slots[i-36]!=t) return;
            }
            for (var e:targets.entrySet()) {
                int i=e.getKey(), t=e.getValue(), n=portion(t), q=(t&255)+n;
                if (i<36) { b.kind[i]=b.held; b.quantity[i]=q; }
                else f.slots[i-36]=b.held*256+q;
                b.amount-=n;
            }
            if (b.amount==0) { b.held=0; b.source=-1; }
        }

        int portion(int token) {
            return Math.min(FieldBag.LIMIT-(token&255),right ? 1 : (pointer&255)/targets.size());
        }

        void distribute(TripWorld w,TripWorld.Chest chest,int page) {
            var b=w.bag;
            if (FieldBag.gear(b.held) || b.pointer()!=pointer || targets.isEmpty() || targets.size()>b.amount) return;
            int chestCount=0;
            // Validate the entire gesture against this snapshot before writing any slot.
            for (var e:targets.entrySet()) {
                int i=e.getKey(), token=e.getValue();
                if (i<0 || token!=0 && token>>>8!=b.held || portion(token)<=0) return;
                if (i<FieldBag.SIZE) {
                    if (b.token(i)!=token) return;
                } else if (chest!=null) {
                    if (i>=FieldBag.SIZE+27 || chest.get(page*27L+i-FieldBag.SIZE)!=token) return;
                    chestCount+=portion(token);
                } else if (i<FieldBag.GRID || i>=FieldBag.GRID+b.cells.length || b.cells[i-FieldBag.GRID]!=token) return;
            }
            if (chest!=null && chest.totals[b.held]>Integer.MAX_VALUE-chestCount) return;
            for (var e:targets.entrySet()) {
                int i=e.getKey(), token=e.getValue(), add=portion(token);
                int result=b.held*256+(token&255)+add;
                if (i<FieldBag.SIZE) { b.kind[i]=b.held; b.quantity[i]=result&255; }
                else if (chest!=null) chest.put(page*27L+i-FieldBag.SIZE,result);
                else b.cells[i-FieldBag.GRID]=result;
                b.amount-=add;
            }
            if (b.amount==0) { b.held=0; b.source=-1; }
            w.selectSlot(w.hand);
        }
        void apply(TripWorld w) {
            var bag=w.bag;
            if (bag.pointer()!=pointer) return;
            if (shortcut==ENABLE) w.enableTools();
            else if (shortcut==OFFHAND && observed==w.offhand) w.offhandClick();
            else if (shortcut==DROP && observed==bag.token(w.hand)) w.dropHeld(right);
            else if (shortcut==RECOVER) w.stage.recover(w);
            else if (shortcut==ARMOR && w.version>=TripWorld.CAMP) w.stage.equip(slot,observed);
            else if (shortcut==TOOL && w.beltTools) w.cycleBelt();
            else if (shortcut==TOOL && w.version>=TripWorld.CAMP) w.stage.cycle(w);
            else if (shortcut==DISTRIBUTE) distribute(w,null,0);
            else if (shortcut==SORT) bag.sortReserve();
            else if (slot==-2) bag.closeGrid();
            else if (slot==-1) bag.recover();
            else if (slot>=FieldBag.GRID && slot<FieldBag.GRID+bag.cells.length) {
                int i=slot-FieldBag.GRID;
                if (FieldBag.gear(bag.held) || bag.cells[i]!=observed) return;
                if (shortcut==-2 && pointer==0) bag.returnCell(i);
                else if (shortcut==-1) bag.cells[i]=bag.exchange(slot,observed,right);
            }
            else if (slot>=0 && slot<FieldBag.SIZE && bag.token(slot)==observed) {
                if (shortcut==COLLECT) bag.collect(slot);
                else if (shortcut==LOCK) bag.locks^=1L<<slot;
                else if (shortcut==-1) bag.move(slot,right);
                else if (pointer==0 && (shortcut==-2 || shortcut==ROWS)) bag.shift(slot);
                else if (pointer==0 && shortcut>=0 && shortcut<FieldBag.QUICK) bag.swap(slot,shortcut);
            }
            w.selectSlot(w.hand);
        }
    }

    record Page(int index,long identity,Move move) {
        static Page read(DataInput in,boolean moving) throws IOException {
            return new Page(in.readInt(),in.readLong(),moving ? Move.read(in) : null);
        }
        // Negative page numbers are read-only material lookups on a known container.
        int displayIndex(TripWorld.Chest chest) {
            if (index>=0) return Math.min(index,chest.pages()-1);
            if (move!=null || identity!=chest.id || index<=-TripWorld.BLOCK_NAMES.length) return 0;
            for (var run:chest.runs.entrySet())
                if ((run.getValue()>>>8)==-index) return (int)(run.getKey()/27);
            return 0;
        }
        void apply(TripWorld w,TripWorld.Chest chest) { apply(w,chest,null); }
        void apply(TripWorld w,TripWorld.Chest chest,TripWorld.Cell cell) {
            if (identity!=chest.id || index<0 || index>=chest.pages() || move==null) return;
            if (move.shortcut==RENAME) {
                if (cell!=null && w.tile(cell)==TripWorld.CABINET && StageE.validCabinetName(move.label)) {
                    if (move.label.isBlank()) w.stage.land.labels.remove(cell);
                    else w.stage.land.labels.put(cell,move.label.strip());
                }
                return;
            }
            if (move.shortcut==DEPOSIT) {
                if (move.pointer==0) chest.depositMatching(w.bag);
                return;
            }
            if (move.shortcut==DISTRIBUTE) { move.distribute(w,chest,index); return; }
            if (move.slot<FieldBag.SIZE) {
                if (move.slot>=0 && move.shortcut==-2) {
                    if (move.pointer==0 && w.bag.token(move.slot)==move.observed) chest.store(w.bag,move.slot);
                    w.selectSlot(w.hand);
                } else move.apply(w);
                return;
            }
            long i=index*27L+move.slot-FieldBag.SIZE;
            if (move.slot>=FieldBag.SIZE+27 || chest.get(i)!=move.observed || w.bag.pointer()!=move.pointer) return;
            if (move.shortcut==COLLECT) chest.collect(w.bag);
            else if (move.shortcut==-1) chest.move(w.bag,i,move.right);
            else if (move.pointer==0 && move.shortcut==-2 && move.observed!=0) {
                int kind=move.observed>>>8, count=move.observed&255;
                int left=count-w.bag.add(kind,count);
                chest.put(i,left==0 ? 0 : kind*256+left);
            } else if (move.pointer==0 && move.shortcut>=0 && move.shortcut<FieldBag.QUICK) {
                int belt=move.shortcut, k=w.bag.kind[belt];
                if (chest.totals[k]>Integer.MAX_VALUE-w.bag.quantity[belt]) return;
                chest.put(i,w.bag.token(belt));
                w.bag.kind[belt]=move.observed>>>8; w.bag.quantity[belt]=move.observed&255;
            }
            w.selectSlot(w.hand);
        }
    }

    private record Placement(TripWorld.Cell destination, int supportKind, int material) {}
    private final TripWorld[] players = new TripWorld[2];
    private final boolean[] present = new boolean[2];
    private final int[] movement = new int[2], lastIntent = new int[2];
    private final double[] heading = new double[2];
    private final long[] lastInput = new long[2];
    private final List<SharedEdit> changes = new ArrayList<>();

    private final SharedSave save;
    private boolean failed;
    private int ticks;

    SharedMining(SharedSave save) throws IOException { this(save,null); }

    SharedMining(SharedSave save, Integer seed) throws IOException { this(save,seed,false); }

    SharedMining(SharedSave save,Integer seed,boolean expedition) throws IOException {
        this.save = save;
        var settings = save == null ? new SharedSave.Settings(seed == null ? 41027 : seed,TripWorld.CURRENT)
            : save.settings(seed);
        try (var source = SharedMining.class.getResourceAsStream("/m1-trip.json")) {
            if (source == null) throw new IOException("Missing world fixture");
            var fixture = new JsonReader().parse(source);
            var edits = new HashMap<TripWorld.Cell,Integer>();
            var boxes = new HashMap<TripWorld.Cell,int[]>();
            for (int i = 0; i < players.length; i++) {
                var w = new TripWorld(fixture, settings.seed(), settings.generator(), edits, boxes);
                w.x = i == 0 ? -1.5 : .5;
                w.z = -.5;
                w.y = w.standingY(TripWorld.floor(w.x), TripWorld.floor(w.z));
                if(expedition) w.startExpedition(i);
                players[i] = w;
            }
        }
        players[1].seat=2;
        for(var w:players) w.sharedCrew=true;
        players[1].stage.land=players[0].stage.land;
        players[1].chests=players[0].chests;
        players[1].pieces=players[0].pieces;
        players[1].storm=players[0].storm;
        players[1].runoff=players[0].runoff;
        players[1].caves=players[0].caves;
        players[1].meadow=players[0].meadow;
        if (save != null) save.open(players, lastIntent, changes);
        for (int i=0; i<changes.size(); i++)
            if (changes.get(i).kind()!=0) lastPlacementRevision=i+1;
    }

    private void checkpoint() throws IOException {
        if (failed) throw new IOException("Shared save failed. Restart the host.");
        if (save == null) return;
        try { save.commit(players, lastIntent, changes); }
        catch (IOException ex) {
            failed = true;
            System.err.println("Shared save failed. Stop and reopen the session: " + ex.getMessage());
            throw ex;
        }
    }

    synchronized void applyRules(WorldRules draft) throws IOException {
        var w=players[0];
        if (w.rules().revision()!=draft.revision()) throw new IOException("Settings changed. Reopen World Settings.");
        if (save==null || failed) throw new IOException("World unavailable");
        var old=w.rules();
        var fire=new HashMap<>(w.storm.fires);
        w.stage.land.rules=draft.next();
        if (!draft.fires()) w.storm.fires.clear();
        try { save.commit(players,lastIntent,changes); }
        catch (IOException ex) {
            w.stage.land.rules=old; w.storm.fires.putAll(fire); throw ex;
        }
        for (var seat:players) seat.stage.notice=draft.title()+"   "+draft.death();
    }

    private synchronized void checkpointQuietly() {
        try { checkpoint(); } catch (IOException ignored) { /* checkpoint reports the failure */ }
    }

    private synchronized void tick() {
        if (failed || (!present[0] && !present[1])) return;
        // One world tick regardless of seat count or client frame rate.
        players[0].advanceClock(present[0]?players[0]:null,present[1]?players[1]:null);
        for(var change:players[0].pieces.dynamics.changes) {
            changes.add(new SharedEdit(change.cell(),change.kind()));
            if(change.kind()!=0) lastPlacementRevision=changes.size();
        }
        if(players[0].caves!=null) for(var c:players[0].caves.cooled) {
            changes.add(new SharedEdit(c,players[0].tile(c)));
            lastPlacementRevision=changes.size();
        }
        if(players[0].caves!=null) players[0].caves.cooled.clear();
        for (var c:players[0].storm.burned) changes.add(new SharedEdit(c,0));
        // Use one patrol clock even if a seat was offline. Only active miners take damage.
        int phase = players[0].grazerPhase;
        for (int i = 0; i < players.length; i++) {
            players[i].grazerPhase = phase;
            players[i].timeOfDay = players[0].timeOfDay;
            if (!present[i]) {
                players[i].grazerPhase = (phase+1)%480;
                continue;
            }
            int keys = System.nanoTime() - lastInput[i] < 300_000_000L ? movement[i] : 0;
            int forward = (keys & 1) - ((keys >> 1) & 1);
            int right = ((keys >> 2) & 1) - ((keys >> 3) & 1);
            players[i].playerStep(forward, right, heading[i], (keys & 16) != 0,
                (keys & 32) != 0, (keys & 64) != 0);
        }
        for(var w:players) {
            var hull=Skiff.aboard(w);
            if(hull!=null) hull.seat(w);
        }
        if (++ticks == 60) {
            ticks = 0;
            checkpointQuietly();
        }
    }

    private void mine(int player, int intent, TripWorld.Cell cell) {
        if (intent <= lastIntent[player]) return;
        lastIntent[player] = intent;
        if (cell == null) return;
        var w = players[player];
        int before = w.tile(cell);
        if (before==TripWorld.ROPE && players[1-player].usingRung(cell)) return;
        // Shared sessions have no loose-pile pickup. Keep stored items recoverable.
        if (TripWorld.storage(before) && Arrays.stream(w.boxes.get(cell)).anyMatch(n -> n > 0)) return;
        var partner=before==TripWorld.DOOR?w.pieces.other(cell):w.stage.partner(cell);
        w.mine(cell);
        if (partner!=null && w.tile(cell)==0) changes.add(new SharedEdit(partner,0));
        if (w.tile(cell) != before) changes.add(new SharedEdit(cell,w.tile(cell)));
    }

    private synchronized int[] apply(int player, int action, int intent) throws IOException {
        var w = players[player];
        if (action != STATUS && action != WEST && action != EAST) throw new IOException("Unknown action");
        if (failed) throw new IOException("Shared session unavailable");
        if (action != STATUS && intent > lastIntent[player]) {
            mine(player, intent, w.resources.get(action - 1));
            checkpoint();
        }
        return new int[]{w.tile(w.resources.get(0)), w.tile(w.resources.get(1)),
            players[0].bag.count(TripWorld.AMBER), players[1].bag.count(TripWorld.AMBER)};
    }

    private synchronized void frame(DataOutputStream snapshot, int player, int intent,
            int keys, double yaw, double pitch, int since, TripWorld.Cell expected, int action, int belt, Placement placement,
            Pattern pattern, int swap, Move move, Page page, Transfer transfer, int capabilities,int animalId,Survey.Command command) throws IOException {
        boolean typed = action >= EDIT_FRAME;
        if (!typed && since < lastPlacementRevision) throw new IOException("Rejoin with a placement-capable client");
        if (!Double.isFinite(yaw) || !Double.isFinite(pitch) || since < 0 || since > changes.size())
            throw new IOException("Invalid frame");
        var w = players[player];
        if (belt < -1 || belt >= FieldBag.QUICK) throw new IOException("Invalid belt slot");
        if (failed) throw new IOException("Shared session unavailable");
        boolean commit = intent > lastIntent[player] || (belt >= 0 && belt != w.hand);
        if (belt>=0 && belt!=w.hand) digging[player].cancel();
        if (belt >= 0) w.selectSlot(belt);
        movement[player] = keys;
        heading[player] = yaw;
        lookPitch[player] = pitch;
        int beforeEdit = changes.size();
        lastInput[player] = System.nanoTime();
        boolean crafted = false;
        int[] box = null;
        var dig=digging[player];
        if (action!=HOLD_FRAME) dig.cancel();
        if (intent > lastIntent[player] || action == BOX_FRAME) {
            var ray = w.trace((float)w.x, (float)w.y + (w.crouched ? .78f : 1.6f), (float)w.z,
                (float)(Math.cos(yaw)*Math.cos(pitch)), (float)Math.sin(pitch),
                (float)(Math.sin(yaw)*Math.cos(pitch)));
            boolean hit = ray != null && ray.cell().equals(expected);
            if (action==MAP_FRAME) {
                lastIntent[player]=intent;
                if(command.op()>=Joinery.BUILD) {
                    var builds=w.pieces.builds;
                    w.survey.notice=builds.action(w,players[1-player],ray,command,yaw)?"Done":"Check target, space and materials";
                    for(var c:builds.changes) changes.add(new SharedEdit(c,w.tile(c)));
                    if(!builds.changes.isEmpty()) lastPlacementRevision=changes.size();
                    builds.changes.clear();
                } else if (w.version>=TripWorld.EXPANSION) w.survey.apply(w,command,players[1-player].survey);
            } else if (action==HUNT_FRAME) {
                lastIntent[player]=intent;
                var aim=PlayActions.aim(w,yaw,pitch);
                if (animalId==Integer.MIN_VALUE) {
                    if (present[1-player] && aim.id()<0 && Combat.duel(w,players[1-player],yaw,pitch)) gestures[player]++;
                } else if (animalId<=-2 || animalId>=10000000) {
                    boolean attack=animalId<0;
                    var towns=w.meadow.frontier.villages;
                    var unfinished=towns.stream().filter(v->v.dock==0).toList();
                    if (aim.id()>=0 && aim.id()==(attack?-2-animalId:animalId-10000000)
                            && (attack?aim.attack(w):aim.use(w))) {
                        gestures[player]++;
                        for (var v:unfinished) if (v.dock!=0) {
                            for (var c:v.deck(v.dock)) {
                                changes.add(new SharedEdit(c,0));
                                changes.add(new SharedEdit(c,w.tile(c)));
                            }
                            lastPlacementRevision=changes.size();
                        }
                    }
                }
            } else if (action==EAT_FRAME) {
                lastIntent[player]=intent;
                w.eat();
            } else if (action==GATHER_FRAME || action==PLANT_FRAME) {
                lastIntent[player]=intent;
                if (hit && (action==GATHER_FRAME)==w.meadow.patches.containsKey(expected)
                        && w.meadow.handles(w,expected)) w.meadow.gather(w,expected);
            } else if (action==HOLD_FRAME) {
                if (!hit || !w.miningHint(w.tile(expected)).isEmpty() || changes.subList(since,changes.size()).stream().anyMatch(e->e.cell().equals(expected)))
                    dig.cancel();
                else if (dig.hold(w,expected,w.tile(expected),System.nanoTime())>=1) {
                    mine(player,intent,expected);
                    dig.cancel();
                }
                commit = intent==lastIntent[player] || belt>=0;
            } else if (action == BOX_FRAME) {
                // A replacement at the same coordinate is a different container.
                if (hit && TripWorld.storage(w.tile(expected)) && changes.subList(since,changes.size())
                        .stream().noneMatch(edit -> edit.cell().equals(expected))) {
                    box = w.boxes.get(expected);
                }
                if (intent > lastIntent[player]) {
                    lastIntent[player] = intent;
                    if (box!=null && page!=null) page.apply(w,w.chest(expected),expected);
                    else if (box!=null) transfer.apply(w,expected,box);
                }
            } else if (action == CRAFT_FRAME) {
                lastIntent[player] = intent;
                boolean currentFire=hit && w.tile(expected)==TripWorld.CAMPFIRE
                    && changes.subList(since,changes.size()).stream().noneMatch(e->e.cell().equals(expected));
                if (expected==null || currentFire || (hit && w.tile(expected)==TripWorld.BENCH))
                    crafted = pattern.craft(w,expected,(capabilities & WEAR)!=0);
            } else if (action == SWAP_FRAME) {
                lastIntent[player] = intent;
                if (move!=null && (move.shortcut==FURNACE || move.shortcut==POUR)) {
                    if (ray!=null) move.furnace(w,ray.cell());
                } else if (move!=null && move.shortcut==GUARD) w.raiseGuard(yaw);
                else if (move!=null && move.shortcut==BUCKET) {
                    if(move.observed==w.bag.token(w.hand) && move.slot==Bucket.targetKey(w,yaw,pitch))
                        Bucket.use(w,yaw,pitch);
                }
                else if (move!=null && move.shortcut==SKIFF) {
                    if(move.slot!=0 && move.slot==Skiff.key(w,yaw,pitch) && w.crouched==move.right &&
                       move.observed==w.bag.token(w.hand) && !Bucket.held(w) && PlayActions.aim(w,yaw,pitch).id()<0)
                        Skiff.use(w,yaw,pitch);
                }
                else if (move!=null && move.shortcut==RAIL) {
                    if (ray!=null && Freight.location(ray.cell())==move.slot && w.crouched==move.right &&
                        (w.meadow.freight.revision&65535)==move.observed && w.bag.token(w.hand)==move.pointer &&
                        PlayActions.aim(w,yaw,pitch).id()<0) w.meadow.freight.use(w,ray.cell(),yaw);
                }
                else if (move!=null && move.shortcut==SECONDARY) {
                    var cell=ray==null?null:ray.previous();
                    if (move.observed==w.offhand && move.slot==w.bag.token(w.hand) &&
                            PlayActions.aim(w,yaw,pitch).id()<0 && PlayActions.secondary(w,yaw,pitch) &&
                            (w.offhand>>>8!=TripWorld.TORCH || cell!=null && !players[1-player].overlaps(cell)) &&
                            w.useOffhand(yaw,cell,ray==null?null:ray.cell()) && move.observed>>>8==TripWorld.TORCH) {
                        changes.add(new SharedEdit(cell,TripWorld.TORCH));
                        lastPlacementRevision=changes.size();
                    }
                }
                else if (move!=null && move.shortcut==RESTORE) w.stage.restore(w);
                else if (move!=null) move.apply(w);
                else if (swap >= 0 && swap < FieldBag.SIZE) w.bag.swap(swap,w.hand);
            } else if (placement == null) mine(player, intent, hit ? expected : null);
            else {
                lastIntent[player] = intent;
                var cell = placement.destination();
                boolean valid=hit && ray.previous().equals(cell) && w.tile(expected)==placement.supportKind()
                    && changes.subList(since,changes.size()).stream().noneMatch(e->e.cell().equals(expected));
                if (valid) cell=w.placementCell(expected,cell,placement.material());
                if (valid && !w.crouched && w.tile(expected)==TripWorld.BED) {
                    w.stage.land.online=present[1-player]?2:1;
                    w.stage.bed(w,expected);
                    players[1-player].timeOfDay=w.timeOfDay;
                } else if (valid && (w.tile(expected)==TripWorld.DOOR && !w.crouched ||
                        w.tile(expected)==TripWorld.SLAB && placement.material()==TripWorld.SLAB && w.pieces.at(expected)!=Pieces.TOP)) {
                    if (w.pieces.interact(w,expected,players[1-player])) gestures[player]++;
                } else if (valid && (placement.material()!=TripWorld.BED || !players[1-player].overlaps(StageE.end(cell,yaw)))
                        && (placement.material()!=TripWorld.DOOR || !players[1-player].overlaps(Pieces.above(cell)))
                        && w.bag.kind[w.hand]==placement.material() && !players[1-player].overlaps(cell)
                        && w.place(cell,placement.material(),yaw,cell.y()<expected.y(),expected)) {
                    changes.add(new SharedEdit(cell,placement.material()));
                    if (placement.material()==TripWorld.BED) changes.add(new SharedEdit(StageE.end(cell,yaw),TripWorld.BED));
                    if (placement.material()==TripWorld.DOOR) changes.add(new SharedEdit(Pieces.above(cell),TripWorld.DOOR));
                    lastPlacementRevision = changes.size();
                }
            }
        }
        if (changes.size() != beforeEdit) {
            gestures[player]++;
            var changed=changes.get(changes.size()-1).cell();
            for (var active : digging) if (changed.equals(active.cell)) active.cancel();
        }
        if (w.beltTools) w.selectSlot(w.hand);
        if (commit) checkpoint();
        if (action == BOX_FRAME) {
            snapshot.writeBoolean(box != null);
            if (box!=null && page!=null) {
                var chest=w.chest(expected);
                int index=page.displayIndex(chest);
                snapshot.writeLong(chest.id); snapshot.writeInt(index); snapshot.writeInt(chest.pages());
                for (int j=0;j<27;j++) snapshot.writeShort(chest.get(index*27L+j));
            }
            int last = (capabilities & ORES)!=0 ? w.storageLimit() : (capabilities & LIGHT) != 0 ? TripWorld.TORCH : w.lastMaterial();
            if (box != null) for (int k=1; k<=last; k++) snapshot.writeInt(box[k]);
        }
        if (action == CRAFT_FRAME) snapshot.writeBoolean(crafted);
        for (int i = 0; i < players.length; i++) {
            var actor = players[i];
            snapshot.writeBoolean(present[i]);
            snapshot.writeDouble(actor.x); snapshot.writeDouble(actor.y); snapshot.writeDouble(actor.z);
            snapshot.writeBoolean(actor.crouched);
            snapshot.writeInt(actor.bag.count(TripWorld.AMBER));
        }
        snapshot.writeInt(w.health);
        snapshot.writeInt(w.grazerPhase);
        if ((capabilities & EXPLORER) != 0) snapshot.writeBoolean(w.pick);
        if ((capabilities & ORES)!=0) snapshot.writeBoolean(w.copperPick);
        if ((capabilities & WEAR)!=0 && w.version>=TripWorld.CAMP) snapshot.writeBoolean(w.stage.cobalt);
        if ((capabilities & WEAR)!=0) snapshot.writeByte(w.pickWear);
        if ((capabilities & CLOCK) != 0) snapshot.writeInt(players[0].timeOfDay);
        if ((capabilities & CHARACTERS) != 0) {
            int other = 1-player;
            snapshot.writeFloat((float)Math.IEEEremainder(heading[other], Math.PI*2));
            snapshot.writeFloat((float)Math.clamp(lookPitch[other],-1.52,1.52));
            snapshot.writeBoolean(players[other].verticalSpeed != 0);
            snapshot.writeInt(gestures[other]);
        }
        if (action != FRAME) { snapshot.writeByte(w.hand); w.bag.write(snapshot); if ((capabilities & WEAR)!=0) { w.bag.writePointer(snapshot); w.bag.writeGrid(snapshot); snapshot.writeLong(w.bag.locks); } }
        else {
            int[] totals = w.bag.totals();
            // The legacy aggregate frame predates the single-player trail marker.
            for (int kind=0; kind<=TripWorld.VEINSTONE; kind++) snapshot.writeInt(totals[kind]);
        }
        if ((capabilities & AUDIO)!=0)
            for (var actor : players) MaterialAudio.write(snapshot,actor.stepSound);
        if ((capabilities & AUDIO)!=0 && w.version>=TripWorld.WATERWAYS) w.writeFood(snapshot);
        if (action==HOLD_FRAME) snapshot.writeFloat(dig.progress);
        snapshot.writeInt(changes.size() - since);
        for (int i = since; i < changes.size(); i++) changes.get(i).write(snapshot,typed);
        if (w.version>=TripWorld.HOMESTEAD && (capabilities & WEAR)!=0) { w.meadow.write(snapshot); w.fishing.write(snapshot); w.stage.land.habitat.write(snapshot); }
        if (w.version>=TripWorld.EXPANSION && (capabilities & WEAR)!=0) { w.pieces.write(snapshot); w.runoff.write(snapshot); w.storm.write(snapshot); if(w.version>=TripWorld.WILDS) w.caves.write(snapshot);
            w.survey.write(snapshot); snapshot.writeUTF(w.survey.notice); }
        if ((capabilities & WEAR)!=0) {
            if(w.version>=TripWorld.WATERWAYS && w.version<TripWorld.EXPANSION) w.runoff.write(snapshot);
            if (w.hitUntil!=0 && System.nanoTime()<w.hitUntil) w.hit.write(snapshot);
            else snapshot.writeInt(0);
            snapshot.writeFloat(players[1-player].red());
            snapshot.writeBoolean(w.hasRules());
            if (!w.hasRules()) return;
            w.stage.land.write(snapshot); w.stage.write(snapshot); w.writeGuard(snapshot);
            w.stage.writeRestored(snapshot,true);
            snapshot.writeUTF(w.stage.notice); snapshot.writeBoolean(w.stage.resting);
            snapshot.writeByte(w.stage.land.online);
        }
    }

    // Zero requests the first available seat. Explicit seats are stable across connections.
    private synchronized int admit(int seat) {
        if (failed || (save != null && seat == 0)) return -1;
        for (int i = 0; i < players.length; i++) {
            if (!present[i] && (seat == 0 || seat == i + 1)) {
                digging[i].cancel();
                players[i].stride=0;
                players[0].stage.land.ready.clear();
                var hull=Skiff.aboard(players[i]);
                if(hull!=null && !present[1-i] && hull.passenger==i+1) hull.handover(hull.pilot);
                present[i] = true;
                return i;
            }
        }
        return -1;
    }

    static int requestedSeat(String name) {
        return switch (name) {
            case "A" -> 1;
            case "B" -> 2;
            default -> throw new IllegalArgumentException("Choose player A or B");
        };
    }

    static int connect(DataInputStream in, DataOutputStream out, int seat) throws IOException {
        out.writeByte(seat);
        out.flush();
        int player = in.readUnsignedByte();
        if (player == 0) throw new IOException("Seat unavailable. Use A or B for a saved session and close its previous client.");
        return player;
    }

    private void serve(Socket socket) {
        int player = -1;
        try (socket) {
            var in = new DataInputStream(socket.getInputStream());
            socket.setTcpNoDelay(true);
            var out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            socket.setSoTimeout(3000);
            int request = in.readUnsignedByte();
            boolean extended=request==EXTENDED;
            if (extended) {
                int protocol=in.readUnsignedByte();
                extended=protocol==WEAR_VERSION;
                if (!extended && protocol!=PACK_VERSION) throw new IOException("Unsupported mining client version");
                request=in.readUnsignedByte();
            }
            else if ((request & EXPLORER)!=0) throw new IOException("Inventory protocol required");
            int capabilities = request & (AUDIO | EXPLORER | CHARACTERS | CLOCK | LIGHT | ORES);
            if (extended) capabilities |= WEAR;
            boolean explorer = (capabilities & EXPLORER) != 0;
            player = admit(request & ~capabilities);
            out.writeByte(player + 1);
            if (player >= 0) {
                out.writeInt(lastIntent[player]);
                if (explorer) {
                    out.writeInt(players[player].seed);
                    out.writeInt(players[player].version);
                }
            }
            out.flush();
            if (player < 0) return;
            socket.setSoTimeout(0);
            var bytes = new ByteArrayOutputStream();
            var snapshotStream = new DataOutputStream(bytes);
            Boolean graphical = null;
            while (true) {
                int action = in.read();
                if (action < 0) return;
                int intent = in.readInt();
                boolean frameRequest=action>=FRAME && action<=MAP_FRAME;
                if (graphical == null) graphical = frameRequest;
                if (graphical != frameRequest) throw new IOException("Client mode changed");
                if (graphical) {
                    if (!explorer && players[player].version >= TripWorld.EXPEDITION)
                        throw new IOException("Use a client that supports seeded expeditions");
                    bytes.reset();
                    int keys = in.readUnsignedByte();
                    double yaw = in.readDouble(), pitch = in.readDouble();
                    int since = in.readInt();
                    if (!explorer && action!=FRAME) throw new IOException("Inventory protocol required");
                    int belt = action == FRAME ? -1 : in.readByte();
                    boolean target = action == CRAFT_FRAME ? in.readBoolean()
                        : action == BOX_FRAME || (action != MAP_FRAME && action != HUNT_FRAME && action != EAT_FRAME && action != SWAP_FRAME && intent > 0);
                    var expected = target ? new TripWorld.Cell(in.readInt(), in.readInt(), in.readInt()) : null;
                    var placement = action==PLACE_FRAME && intent>0 ? new Placement(
                        new TripWorld.Cell(in.readInt(),in.readInt(),in.readInt()),in.readUnsignedByte(),in.readUnsignedByte()) : null;
                    var pattern = action == CRAFT_FRAME ? Pattern.read(in,target,extended) : null;
                    var page=action==BOX_FRAME && extended ? Page.read(in,intent>0) : null;
                    var transfer = page==null && action == BOX_FRAME && intent > 0 ? Transfer.read(in) : null;
                    int swap = action == SWAP_FRAME ? in.readUnsignedByte() : -1;
                    frame(snapshotStream, player, intent, keys, yaw, pitch, since, expected, action, belt,
                        placement, pattern, swap, swap==255 ? Move.read(in) : null, page, transfer, capabilities, action==HUNT_FRAME ? in.readInt() : -1,
                        action==MAP_FRAME ? Survey.Command.read(in) : null);
                    bytes.writeTo(out);
                } else {
                    for (int value : apply(player, action, intent)) out.writeInt(value);
                }
                out.flush();
            }
        } catch (IOException ex) {
            System.err.println("Player " + (player + 1) + " disconnected: " + ex.getMessage());
        } finally {
            if (player >= 0) synchronized (this) { players[player].bag.closeGrid(); players[0].stage.land.ready.clear(); players[player].fishing.floatAt=null; present[player] = false; movement[player] = 0;
                var hull=Skiff.aboard(players[player]);
                if(hull!=null && present[1-player]) hull.handover(player+1);
                checkpointQuietly(); }
        }
    }

    void host(int port) throws IOException {
        try (var listener = new ServerSocket(port,2,InetAddress.getLoopbackAddress())) {
            if (save != null) Runtime.getRuntime().addShutdownHook(new Thread(this::checkpointQuietly));
            host(listener);
        }
    }

    void host(ServerSocket listener) throws IOException {
        var clock = Executors.newSingleThreadScheduledExecutor();
        clock.scheduleAtFixedRate(this::tick, 0, 1_000_000_000L / 60, TimeUnit.NANOSECONDS);
        Set<Socket> connections = ConcurrentHashMap.newKeySet();
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            System.out.println("Hosting on port " + listener.getLocalPort());
            try {
                while (!listener.isClosed()) {
                    var socket = listener.accept();
                    connections.add(socket);
                    workers.submit(() -> {
                        try { serve(socket); }
                        finally { connections.remove(socket); }
                    });
                }
            } catch (SocketException ex) {
                if (!listener.isClosed()) throw ex;
            } finally {
                clock.shutdownNow();
                // Wake idle readers and let any in-flight atomic commit finish on its worker.
                for (var connection : connections) connection.close();
            }
        }
        synchronized (this) { checkpoint(); }
    }

    private static void join(int port, int seat) throws IOException {
        try (var socket = new Socket(InetAddress.getLoopbackAddress(), port)) {
            var in = new DataInputStream(socket.getInputStream());
            var out = new DataOutputStream(socket.getOutputStream());
            var keyboard = new BufferedReader(new InputStreamReader(System.in));
            System.out.println("Player " + connect(in, out, seat) + ". Commands: west, east, look, quit");
            int intent = in.readInt();
            String command = "look";
            while (command != null && !command.equals("quit")) {
                int action = switch (command) {
                    case "look" -> STATUS;
                    case "west" -> WEST;
                    case "east" -> EAST;
                    default -> -1;
                };
                if (action < 0) System.out.println("Use west, east, look or quit.");
                else {
                    out.writeByte(action);
                    out.writeInt(action == STATUS ? 0 : ++intent);
                    System.out.printf("West %s | East %s | Amber P1 %d P2 %d%n",
                        TripWorld.BLOCK_NAMES[in.readInt()], TripWorld.BLOCK_NAMES[in.readInt()],
                        in.readInt(), in.readInt());
                }
                command = keyboard.readLine();
            }
        }
    }

    public static void main(String[] args) {
        if (args.length > (args[0].equals("--host") ? 4 : 3))
            throw new IllegalArgumentException("Expected --host [port [save-file [seed]]] or --join [port [A|B]]");
        int port = args.length >= 2 ? Integer.parseInt(args[1]) : 41027;
        try {
            if (args[0].equals("--host")) {
                try (var save = args.length >= 3 ? new SharedSave(Path.of(args[2]), count -> {}) : null) {
                    new SharedMining(save,args.length == 4 ? Integer.valueOf(args[3]) : null).host(port);
                }
            }
            else join(port, args.length == 3 ? requestedSeat(args[2]) : 0);
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }
}
