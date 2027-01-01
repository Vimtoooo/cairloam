import com.badlogic.gdx.utils.JsonValue;
import java.io.*;
import java.nio.file.*;
import java.util.*;

final class TripWorld {
    record Cell(int x, int y, int z) {}
    DeepCaves caves;
    final int seed, version, edge, mobRange, minX, maxX, minZ, maxZ, minY, maxY;
    final List<Cell> resources = new ArrayList<>();
    final Map<Cell, Integer> edits;
    static final int SOIL = 1, AMBER = 2, MASONRY = 3, SHALE = 4;
    static final int BOX = 7, BENCH = 8, VEINSTONE = 9, TRAIL_MARKER = 10, CHISEL_USES = 4;
    // Foundation is terrain only, outside the inventory material range.
    static final int STONE = 11, TORCH = 12, COPPER = 13, COBALT = 14, WOOD = 15, LEAVES = 16, PLANKS = 17, LAMP = 18, FOUNDATION = 127;
    static final int BERRIES=19, MUSHROOM=20;
    static final int SEED=21, GRAIN=22;
    static final int CAMPFIRE=23, STEW=24;
    static final int RAW_MEAT=25;
    static final int BED=34;
    static final int FURNACE=35;
    static final int CU_BAR=36;
    static final int CO_BAR=37;
    static final int CLAY=38;
    static final int SLATE=39;
    static final int TILE=40;
    static final int BEAN_SEED=41;
    static final int ROOT_SEED=42;
    static final int BEAN=43;
    static final int ROOT=44;
    static final int POT=45;
    static final int SQUASH_SEED=53, SQUASH=54, SQUASH_MEAL=55, HOPPER=56, ORE_FILTER=57, HARVEST_FILTER=58, WIND_DRIVE=59, MILL=60;
    static final int BUCKET=82, WATER_BUCKET=83, STICK=84, SKIFF=85, ROD=86, BELL=87;
    static final int COAL=88, IRON=89, GOLD=90, RUBY=91, STARSTEEL=92, IRON_BAR=93, GOLD_BAR=94,
        IRON_PICK=95, RUBY_PICK=96, STAR_PICK=97, MACE=98, RUBY_BLADE=99, STAR_BLADE=100, LANTERN=101, STAR_BAR=102;
    static final int CRYSTAL=103, BASALT=104, FISSURE=105, SUPPLIES=106, SEAL_ONE=107, SEAL_TWO=108,
        SEAL_THREE=109, RELIQUARY=110, CORE=111, CINDER_BLADE=112, CHALK=113,
        PINE=114, WILLOW=115, BLOSSOM=116, RUSH=117, ROSE_PANEL=118, RUSH_PANEL=119;
    static final int MAIZE=120, CLOVER=121, COMPOST=122, EGG=123, MILK=124, PIE=125;
    final List<Barge> barges;
    final Fishing fishing=new Fishing();
    int seat=1;
    boolean sharedCrew;
    static final int SPEAR=61, BOW=62, SWORD=63, PUMP=64;
    static final int SHEARS=65, WOOL=66, PANNIERS=67, FLOWER=68, HONEY=69, FISH=70, RUG=71, BANNER=72;
    static final int CHAIR=46;
    static final int LOW_TABLE=47;
    static final int SHELF=48;
    static final int CABINET=49, COMPASS=50, ROPE=51, STAR=52;
    static final int ROAST=26, SAND=27, GLASS=28, DOOR=29, WINDOW=30, STAIRS=31, FENCE=32, SLAB=33;
    final StageE stage=new StageE();
    final Survey survey=new Survey();
    Pieces pieces=new Pieces();
    Storm storm=new Storm();
    Runoff runoff=new Runoff();
    Meadow meadow=new Meadow();
    static final String[] BLOCK_NAMES = {"Air", "Soil", "Amber", "Masonry", "Shale", "Flint", "Ridgeglass", "Box", "Workbench", "Veinstone", "Trail marker", "Stone", "Torch", "Copper", "Cobalt", "Alder wood", "Leaves", "Planks", "Cobalt lamp", "Berries", "Mushroom", "Wild seed", "Grain", "Campfire", "Mushroom stew", "Raw meat", "Roast meat", "Sand", "Glass", "Door", "Window", "Stairs", "Fence", "Slab", "Alder bed", "Furnace", "Copper bar", "Cobalt bar", "Marsh clay", "Windscar slate", "Glazed tile", "Bean seed", "Root seed", "Marsh bean", "Hill root", "Garden stew", "Plank chair", "Low table", "Wall shelf", "Cabinet", "Homeward compass", "Rope ladder", "Star spindle", "Squash seed", "Dew squash", "Squash bowl", "Copper hopper", "Ore filter", "Harvest filter", "Wind drive", "Stone mill", "Copper spear", "Shortbow", "Cobalt sword", "Pump rotor", "Shears", "Ram wool", "Panniers", "Orchard flower", "Honey", "Fen fish", "Wool rug", "Dye banner","Flint pick","Copper pick","Shale chisel","Cobalt pick","Wood axe","Spade","Shield","Braced pick","Swift pick","Copper bucket","Water bucket","Stick","Alder skiff","Fishing rod","Brass bell",
        "Coal","Iron","Gold","Ruby","Starsteel","Iron bar","Gold bar","Iron pick","Ruby pick","Starsteel pick",
        "Iron mace","Ruby blade","Starsteel blade","Gold lantern","Starsteel bar",
        "Frost crystal","Basalt","Emberstone","Miner supplies","First seal","Second seal","Third seal",
        "Sealed reliquary","Heartcoal","Cinder blade","Chalk arrow",
        "Pine wood","Willow wood","Meadow blossom","Marsh rush","Rose pine panel","Woven willow panel",
        "Sun maize","Red clover","Compost","Copper hen egg","Belted cow milk","Hearth pie"};
    final Map<Cell,int[]> boxes, piles = new HashMap<>();
    // Runs of equal slots allow even Integer.MAX_VALUE legacy totals to load cheaply.
    static final class Chest {
        final int[] totals;
        long id=UUID.randomUUID().getMostSignificantBits();
        final TreeMap<Long,Integer> runs=new TreeMap<>();
        Chest(int[] totals) {
            this.totals=totals;
            long at=0;
            for (int k=1;k<totals.length;k++) {
                int q=totals[k];
                if (q>=32) { runs.put(at,k*256+32); at+=q/32; }
                if (q%32!=0) runs.put(at++,k*256+q%32);
            }
            runs.put(at,0);
        }
        int get(long i) { return runs.floorEntry(i).getValue(); }
        int pages() { return (int)(runs.lastKey()/27)+1; }
        void put(long i,int token) {
            int old=get(i), after=get(i+1);
            totals[old>>>8]-=old&255;
            totals[token>>>8]+=token&255;
            runs.put(i,token); runs.put(i+1,after);
            if (i>0 && get(i-1)==token) runs.remove(i);
            if (after==token) runs.remove(i+1);
        }
        void collect(FieldBag bag) {
            if (FieldBag.gear(bag.held) || bag.amount==0 || bag.source!=FieldBag.SIZE) return;
            // Walk compressed runs by quantity, visiting at most 31 matching slots.
            for (int n=1;n<=FieldBag.LIMIT && bag.amount<FieldBag.LIMIT;n++) {
                int token=bag.held*256+n;
                for (long start:new ArrayList<>(runs.keySet())) {
                    for (long i=start;get(i)==token && bag.amount<FieldBag.LIMIT;i++) {
                        int take=Math.min(n,FieldBag.LIMIT-bag.amount);
                        put(i,take==n ? 0 : token-take);
                        bag.amount+=take;
                    }
                    if (bag.amount==FieldBag.LIMIT) return;
                }
            }
        }

        int depositMatching(FieldBag bag) {
            if (bag.amount!=0) return 0;
            int moved=0;
            for (int i=FieldBag.QUICK;i<FieldBag.SIZE;i++) {
                if (bag.locked(i) || totals[bag.kind[i]]==0) continue;
                int before=bag.quantity[i];
                store(bag,i);
                moved+=before-bag.quantity[i];
            }
            return moved;
        }

        void store(FieldBag bag,int slot) {
            int k=bag.kind[slot];
            if (k==0 || bag.amount!=0) return;
            if (FieldBag.gear(k)) {
                long at=0;
                while (get(at)!=0) at=runs.higherKey(at);
                put(at,bag.token(slot));
                bag.kind[slot]=bag.quantity[slot]=0;
                return;
            }
            int left=Math.min(bag.quantity[slot],Integer.MAX_VALUE-totals[k]);
            // Consume adjacent partial stacks in a run before looking for an empty slot.
            for (int pass=0;pass<2 && left>0;pass++) {
                for (long start:new ArrayList<>(runs.keySet())) {
                    for (long i=start;left>0 && i<27L*Integer.MAX_VALUE-27;i++) {
                        int token=get(i), count=token&255;
                        if (pass==0 ? token>>>8!=k || count==FieldBag.LIMIT : token!=0) break;
                        int add=Math.min(left,FieldBag.LIMIT-count);
                        put(i,k*256+count+add);
                        bag.quantity[slot]-=add;
                        left-=add;
                    }
                    if (left==0) break;
                }
            }
            if (bag.quantity[slot]==0) bag.kind[slot]=0;
        }

        void move(FieldBag bag,long i,boolean right) {
            int old=get(i);
            if (bag.held!=0 && totals[bag.held]>Integer.MAX_VALUE-bag.amount) return;
            put(i,bag.exchange(FieldBag.SIZE,old,right));
        }
        void write(DataOutput out) throws IOException {
            out.writeLong(id); out.writeInt(runs.size());
            for (var e:runs.entrySet()) { out.writeLong(e.getKey()); out.writeShort(e.getValue()); }
        }
        void read(DataInput in) throws IOException {
            id=in.readLong(); runs.clear();
            long[] sum=new long[totals.length];
            int n=in.readInt(), token=0;
            long last=0;
            for (int j=0;j<n;j++) {
                long at=in.readLong();
                if ((j==0 ? at!=0 : at<=last) || at>27L*Integer.MAX_VALUE-27) throw new IOException("Invalid chest slot");
                sum[token>>>8]+=(at-last)*(token&255);
                token=in.readUnsignedShort();
                if ((token>>>8)>=sum.length || (token&255)>FieldBag.tokenLimit(token>>>8) || ((token>>>8)==0)!=((token&255)==0))
                    throw new IOException("Invalid chest stack");
                runs.put(at,token); last=at;
            }
            if (n<1 || token!=0) throw new IOException("Invalid chest end");
            for (int k=1;k<sum.length;k++) if (sum[k]!=totals[k]) throw new IOException("Inconsistent chest");
        }
    }
    Map<Cell,Chest> chests=new HashMap<>();
    Chest chest(Cell c) {
        int[] totals=boxes.get(c);
        var current=chests.get(c);
        if (current==null || current.totals!=totals) chests.put(c,current=new Chest(totals));
        return current;
    }
    void writeChests(DataOutput out) throws IOException {
        for (var c:boxes.keySet()) {
            out.writeInt(c.x); out.writeInt(c.y); out.writeInt(c.z); chest(c).write(out);
        }
    }
    void readChests(DataInput in) throws IOException {
        chests.clear();
        for (int i=0;i<boxes.size();i++) {
            Cell c=new Cell(in.readInt(),in.readInt(),in.readInt());
            if (!boxes.containsKey(c) || chests.containsKey(c)) throw new IOException("Invalid chest location");
            chest(c).read(in);
        }
    }
    final FieldBag bag = new FieldBag();
    int hand;
    static final int HOUR = 30*60, DAY = 24*HOUR, MORNING = 9*HOUR;
    int timeOfDay = MORNING;

    static final int FULL=6, MEAL_TICKS=3600, STARVE_TICKS=1800;
    int food=FULL, hungerTicks;

    String foodLabel() { return foodLabel(true,true); }

    String foodLabel(boolean hints,boolean reminders) { return foodLabel(hints,reminders,"G"); }
    String foodLabel(boolean hints,boolean reminders,String eatKey) {
        if (version<WATERWAYS) return "";
        String label="Food "+food+"/"+FULL;
        if (hungerOff()) return label+"   Hunger off"+weatherLabel();
        if (food==0) label+="   Starving ("+((STARVE_TICKS-hungerTicks+59)/60)+"s)";
        if (food<FULL && hints && nutrition(bag.kind[hand])>0)
            label+=(reminders?"   "+eatKey+" eat ":"   Ready: ")+BLOCK_NAMES[bag.kind[hand]];
        else if (food<FULL && hints) label+=bag.count(LEAVES)>=2
            ? (reminders?"   "+eatKey+" eat greens (2 leaves)":"   Greens available") : "   Gather 2 alder leaves";
        label+=weatherLabel();
        if (version>=HOMESTEAD && hints && reminders) label+=bag.kind[hand]==SEED
            ? "   Right-click clear soil to plant" : "   Right-click soil under plants to gather";
        return label;
    }

    static int nutrition(int kind) {
        return switch(kind) {
            case BERRIES,MUSHROOM,RAW_MEAT -> 1;
            case FISH,HONEY,MILK -> 2;
            case PIE -> 5;
            case ROAST -> 3;
            case STEW,POT -> 4;
            case SQUASH_MEAL -> 5;
            default -> 0;
        };
    }

    boolean eat() {
        if (version<WATERWAYS || food==FULL) return false;
        int kind=bag.kind[hand],gain=nutrition(kind);
        if (gain>0) bag.take(kind,1,hand);
        else {
            if (bag.count(LEAVES)<2) return false;
            bag.take(LEAVES,2,hand);
            gain=2;
        }
        selectSlot(hand);
        food=Math.min(FULL,food+gain);
        hungerTicks=0;
        return true;
    }

    boolean managedRules;
    boolean hasRules() { return managedRules || version>=CAMP; }
    WorldRules rules() { return stage.land.rules; }
    static final int RECOVERY_TICKS=1200;
    int recoveryTicks;
    private boolean injuredThisStep;

    boolean hungerOff() { return hasRules() && rules().hunger()==0; }
    boolean recovering() {
        return version>=WATERWAYS && health<MAX_HEALTH && (hungerOff() || food>=5);
    }
    private void recoveryTick() {
        if (injuredThisStep || !recovering()) recoveryTicks=0;
        else if (++recoveryTicks==RECOVERY_TICKS) {
            health++;
            if (!hungerOff()) food--;
            recoveryTicks=0;
        }
        injuredThisStep=false;
    }
    void readRecovery(DataInput in) throws IOException {
        recoveryTicks=in.readUnsignedShort();
        if (recoveryTicks>=RECOVERY_TICKS) throw new IOException("Invalid recovery clock");
    }

    void hungerTick() {
        if (hasRules() && (rules().hunger()==0 || rules().hunger()==1 && ((version>=HOMESTEAD?meadow.ticks:timeOfDay)&1)!=0)) return;
        if (version<WATERWAYS || ++hungerTicks<(food>0?MEAL_TICKS:STARVE_TICKS)) return;
        hungerTicks=0;
        if (food>0) food--;
        else if (graceTicks==0) {
            recordHit("Hunger",Float.NaN,false);
            damage();
        }
    }

    void writeFood(DataOutput out) throws IOException {
        out.writeByte(food);
        out.writeShort(hungerTicks);
    }

    void readFood(DataInput in) throws IOException {
        food=in.readUnsignedByte();
        hungerTicks=in.readUnsignedShort();
        if (food>FULL || hungerTicks>=(food>0?MEAL_TICKS:STARVE_TICKS))
            throw new IOException("Invalid food or hunger clock");
    }

    String weatherLabel() {
        String label=Storm.fog(this)>.1f?"   Fog":"";
        if (Storm.heavy(this)) label+="   Thunderstorm";
        if (snow()>0) label+=sheltered()?"   Snowfall (sheltered)":"   Snowfall";
        else if (rain()>0 && !swimming()) label+=sheltered()?"   Sheltered":"   Rain slows sprint";
        return label+Seasons.label(this);
    }

    float rain() { return Storm.rainAt(this,floor(x),floor(z)); }
    float snow() { return Storm.snowAt(this,floor(x),floor(z)); }

    float front() {
        if (version<WATERWAYS) return 0;
        int start=11*HOUR+Math.floorMod(seed,3*HOUR);
        int elapsed=Math.floorMod(timeOfDay-start,DAY/2);
        return Math.clamp(Math.min(elapsed,2*HOUR-elapsed)/300f,0,1);
    }

    boolean sheltered() {
        for (int by=floor(y+bodyHeight());by<=maxY;by++) {
            int kind=tile(new Cell(floor(x),by,floor(z)));
            if (kind!=0 && kind!=LEAVES && kind!=TORCH && kind!=CHALK) return true;
        }
        return false;
    }

    void advanceClock() { advanceClock(this,null); }

    void advanceClock(TripWorld first,TripWorld second) {
        if(version>=WILDS) { caves.explore(first); caves.explore(second); }
        if (version>=CAMP) stage.tick(this,first,second);
        if (version>=HOMESTEAD) meadow.tick(this,first,second);
        if(version>=WATERWAYS && timeOfDay%6==0) {
            runoff.explore(this,first);
            runoff.explore(this,second);
        }
        if(version>=UNDERGROUND) {
            Underground.discover(this,first);
            Underground.discover(this,second);
        }
        runoff.tick(this);
        if(version>=WILDS) caves.pulse();
        if(caves!=null && timeOfDay%6==0) caves.cool(first,second);
        if(version>=CAMP) stage.land.habitat.tick(this,first,second);
        Seasons.tick(first); Seasons.tick(second);
        if(first!=null) first.fishing.tick(first);
        if(second!=null) second.fishing.tick(second);
        for(var hull:meadow.skiffs) hull.settle(this);
        if(!meadow.freight.rails.isEmpty()) Ferry.tick(this);
        if (version>=EXPANSION) {
            if(version>=KARST) pieces.dynamics.tick(this,first,second);
            storm.tick(this,first,second);
            if (first!=null) first.survey.explore(first);
            if (second!=null) second.survey.explore(second);
        }
        timeOfDay=(timeOfDay+1)%DAY;
        if (timeOfDay==6*HOUR) stage.land.wildlife.retire(this);
    }

    static int readTime(DataInput in) throws IOException {
        int tick = in.readInt();
        if (tick<0 || tick>=DAY) throw new IOException("Invalid world time");
        return tick;
    }

    String clockLabel() {
        int minutes=timeOfDay*60/HOUR;
        return (minutes/60<10 ? "0" : "") + minutes/60 + ":" + (minutes%60<10 ? "0" : "") + minutes%60;
    }
    int selected = MASONRY;
    int milestone, lastIntent;
    static final int FLINT = 5, RIDGEGLASS = 6, MAX_HEALTH = 6;
    int health = MAX_HEALTH, graceTicks, grazerPhase;
    boolean pick, copperPick;
    int pickWear; // Successful pick harvests since crafting or sharpening.

    int pickCapacity() { return stage.cobalt ? 192 : copperPick ? 128 : pick ? 64 : 0; }
    int pickRemaining() { return pickCapacity()-pickWear; }
    boolean dull() { return pick && pickRemaining()==0; }

    void readWear(DataInput in) throws IOException {
        stage.cobalt=version>=CAMP && in.readBoolean();
        if (stage.cobalt && !copperPick) throw new IOException("Missing copper pick");
        int wear=in.readUnsignedByte();
        if (wear>pickCapacity()) throw new IOException("Invalid pick condition");
        pickWear=wear;
    }
    int chiselUses = -1; // -1 means uncrafted. Zero is a depleted, repairable tool.
    boolean chiselEquipped;
    static final int EXPEDITION = 3, WILD = 4, STRATA = 5, ORES = 6, GROVES = 7, REGIONS = 8, WATERWAYS = 9, HOMESTEAD = 10, EXPANSION = 11, CAMP=12, DISTRICTS=13, SITES=14, GARDENS=15, SETTLEMENT=16, VILLAGES=17, VAULTS=18, PASTURES=19, ENCOUNTERS=20, GALLERIES=21, RIVERS=22, VARIETY=23, BARGES=24, DEPTHS=25, UNDERGROUND=26, WILDERNESS=27, REGIONAL=28, WILDS=29, KARST=30, CURRENT = KARST;
    final WildTerrain landscape;
    final Cell flintCell, secondFlint, glassCell;
    double x, y, z, verticalSpeed;

    TripWorld(JsonValue fixture) {
        this(fixture, fixture.getInt("seed"), fixture.getInt("generator_version"));
    }

    TripWorld(JsonValue fixture, int seed, int version) {
        this(fixture, seed, version, new HashMap<>(), new HashMap<>());
    }

    TripWorld(JsonValue fixture, int seed, int version, Map<Cell, Integer> edits, Map<Cell,int[]> boxes) {
        this.boxes = boxes;
        this.edits = edits;
        this.seed = seed;
        this.version = version;
        if (version < 1 || version > CURRENT) throw new IllegalArgumentException("Unsupported generator " + version);
        landscape = version >= WILD ? new WildTerrain(seed,version>=REGIONS,version>=WATERWAYS,version>=DISTRICTS) : null;
        if (version>=KARST) landscape.karst=true;
        if (version>=VARIETY) landscape.vary();
        if (version>=WILDERNESS) landscape.wilderness=true;
        if (version>=RIVERS) landscape.rivers();
        edge = fixture.getInt("section_size");
        var bounds = fixture.require("benchmark_world");
        mobRange = edge * bounds.getInt("visible_radius_chunks");
        var min = bounds.require("min_chunk_xz");
        var max = bounds.require("max_chunk_xz_inclusive");
        minX = (version >= EXPEDITION ? -32 : min.getInt(0)) * edge;
        minZ = (version >= EXPEDITION ? -32 : min.getInt(1)) * edge;
        maxX = (version >= EXPEDITION ? 32 : max.getInt(0)+1) * edge - 1;
        maxZ = (version >= EXPEDITION ? 32 : max.getInt(1)+1) * edge - 1;
        caves=version>=DEPTHS?new DeepCaves(this):null;
        minY = caves!=null ? -64 : version >= STRATA ? -16 : bounds.getInt("min_y");
        maxY = bounds.getInt("max_y_inclusive");
        var setup = fixture.require("setup");
        for (var column : setup.require("surface_resource_columns_xz"))
            resources.add(surface(column));
        bag.add(AMBER,setup.getInt("raw_units"));
        bag.add(MASONRY,setup.getInt("crafted_blocks"));
        x = fixture.require("route_x").getInt(0) + 0.5;
        z = bounds.getInt("route_z") + 0.5;
        y = height(floor(x), floor(z)) + 1;
        flintCell = new Cell(14, height(14, 1), 1);
        secondFlint = version >= EXPEDITION ? new Cell(16,height(16,1),1) : null;
        glassCell = new Cell(102, height(102, 2), 2);
        stage.guide=version>=ENCOUNTERS;
        if (version>=SITES) stage.generate(this);
        meadow.populate(this);
        if (version>=VILLAGES) meadow.frontier.generate(this);
        barges=Barge.sites(this);
    }

    // Pick one pair for the world, independent of who connects first.
    void startExpedition(int seat) {
        if(version<VARIETY) return;
        var rng=new SplittableRandom(seed ^ 0x42a0919d7bL);
        for(int i=0;i<192;i++) {
            int bx=rng.nextInt(-40,13), bz=rng.nextInt(9,37)*(rng.nextBoolean()?1:-1);
            int by=height(bx,bz)+1;
            if(by<3 || by>=maxY-2 || tile(new Cell(bx,by-1,bz))!=SOIL) continue;
            boolean safe=true;
            for(int dx=-1;dx<=2 && safe;dx++) for(int dz=-1;dz<=1;dz++) {
                int h=height(bx+dx,bz+dz)+1;
                if(Math.abs(h-by)>1 || !StageE.clear(this,new Cell(bx+dx,h,bz+dz))) { safe=false; break; }
            }
            if(!safe || tile(new Cell(bx+1,height(bx+1,bz),bz))!=SOIL) continue;
            x=bx+.5; z=bz+.5;
            for(var hare:meadow.hares) if(hare!=null) hare.settle(this,this,null);
            x+=seat; y=height(bx+seat,bz)+1;
            return;
        }
        x=-16.5+seat; z=.5; y=standingY(floor(x),0);
    }

    static int floor(double n) { return (int)Math.floor(n); }
    int[] address(double n) {
        int block = floor(n);
        return new int[]{block, Math.floorDiv(block, edge), Math.floorMod(block, edge)};
    }
    String regionLabel() {
        if (version<REGIONS) return "";
        if(version>=UNDERGROUND && y<0) {
            var site=caves.region(floor(x),floor(z)).site;
            if(site!=null && site.near(this,site.pool,14)) return "   |   Cinder Basin";
            if(site!=null && site.near(this,site.mine,9)) return "   |   Frostlight Cavern";
            if(site!=null && site.near(this,site.ruin,10)) return "   |   Hall of Three Seals";
        }
        var region=landscape.at(floor(x),floor(z)).region();
        return region.isEmpty() ? "" : "   |   "+region;
    }

    int height(int x, int z) {
        if (landscape != null) return landscape.at(x,z).height();
        if (Math.abs(x) <= 20 && Math.abs(z) <= 2) return 6;
        if (version >= 2) {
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

    final Outposts outposts=new Outposts();
    private int generatedTile(Cell c) {
        if (version>=SITES && !stage.terrain.isEmpty()) {
            Integer built=stage.terrain.get(c);
            if (built!=null) return built;
        }
        if(version>=WILDS && c.y>=5 && Math.abs(c.z)>39) {
            var site=outposts.at(this,c.x,c.z);
            if(site!=null && Math.abs(site.center().x()-c.x)<=5 && Math.abs(site.center().z()-c.z)<=5) {
                Integer built=site.blocks().get(c);
                if(built!=null) return built;
            }
        }
        if(caves!=null && c.y>=-61 && Math.abs(c.z)>6) {
            var region=caves.region(c.x,c.z);
            if(region.site!=null && c.y<=3) {
                Integer built=region.site.blocks.get(c);
                if(built!=null) return built;
            }
            if(region.open(c.x,c.y,c.z)) return 0;
            if(c.y<0) {
                int vein=caves.ore(c.x,c.y,c.z);
                if(vein!=0) return vein;
            }
            if(c.y>=0 && region.floor(c.x,c.y,c.z)) return STONE;
        }
        if (version >= ORES && c.y < 0 && c.y > minY && Math.abs(c.z)>3) {
            int ore=landscape.ore(c.x,c.y,c.z);
            if (ore!=0) return ore;
        }
        if (version >= STRATA && c.y <= 0) return c.y == minY ? FOUNDATION : STONE;
        int surface = height(c.x, c.z);
        if (c.y > surface) {
            if (version<GROVES || c.y>surface+12 || Math.abs(c.z)<=2) return 0;
            return landscape.tree(c.x,c.y,c.z);
        }
        if (version >= ORES && c.z==2 && c.y==surface) {
            if (c.x>=24 && c.x<=26) return COPPER;
            if (c.x>=36 && c.x<=38) return COBALT;
        }
        if (resources.contains(c)) return 2;
        if (version >= 2 && (c.equals(flintCell) || c.equals(secondFlint))) return FLINT;
        if (version >= 2 && c.equals(glassCell)) return RIDGEGLASS;
        if (version >= 2 && c.x >= 104 && c.x <= 107 && c.z == 2 && c.y == surface) return VEINSTONE;
        if (landscape != null) {
            var column = landscape.at(c.x,c.z);
            if (c.y >= column.hollow() && c.y < column.ceiling()) return 0;
            if (version>=EXPANSION && c.y==surface && surface<=6 &&
                (column.region().equals("Lake") || column.region().equals("River"))) return SAND;
            if (c.y == surface) return column.material();
            if (version >= STRATA && c.y <= surface-3) return STONE;
            return surface >= 17 || c.y < surface-3 ? SHALE : SOIL;
        }
        return version >= 2 && surface >= 11 ? 4 : 1;
    }

    boolean lava(int x,int y,int z) {
        return caves!=null && y<0 && y>=-61 && x>=minX && x<=maxX && z>=minZ && z<=maxZ && caves.hot(x,y,z);
    }

    void setTile(Cell c, int kind) {
        boolean below=caves!=null && c.y<0 && inside(c);
        if(below && version>=WILDS) caves.hot(c.x,c.y,c.z);
        meadow.invalidateIrrigation();
        if (version>=SETTLEMENT) meadow.workshop.edit(c,kind);
        if (meadow.frontier.pasture!=null) meadow.frontier.pasture.edit(c,kind);
        if (version>=EXPANSION) {
            pieces.state.remove(c);
            pieces.builds.parts.remove(c);
            storm.fires.remove(c);
        }
        if(version>=WATERWAYS) runoff.edit(c,kind);
        if (kind!=SOIL) meadow.patches.remove(c);
        if (kind == generatedTile(c) && (version<EXPANSION || kind==0)) edits.remove(c);
        else edits.put(c, kind);
        if(version>=KARST) pieces.dynamics.edited(this,c,kind);
        if(below) caves.changed(c);
        if(version>=WATERWAYS && version<EXPANSION) runoff.legacyEdit(this);
    }
    record RayHit(Cell cell, Cell previous) {}

    RayHit trace(float px, float py, float pz, float dx, float dy, float dz) {
        return trace(px,py,pz,dx,dy,dz,5);
    }

    RayHit trace(float px,float py,float pz,float dx,float dy,float dz,float range) {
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
            if (next[axis] > range) return null;
            var previous = new TripWorld.Cell(cell[0],cell[1],cell[2]);
            cell[axis] += direction[axis] > 0 ? 1 : -1;
            next[axis] += stride[axis];
            var hit = new TripWorld.Cell(cell[0],cell[1],cell[2]);
            int kind=tile(hit);
            if (kind==0 || Pieces.shaped(kind) && pieces.boxes(this,hit,kind).stream()
                .noneMatch(box->box.hit(hit,origin,direction,range))) continue;
            return new RayHit(hit, previous);
        }
    }

    boolean crouched;
    double bodyHeight() { return crouched ? .95 : 1.8; }

    // Transient gait state. Only resolved horizontal motion can produce a step.
    record Step(long number, int material, double x, double y, double z, boolean quiet) {}
    Step stepSound = new Step(0,0,0,0,0,false);
    double stride;

    boolean water(int bx,int by,int bz) {
        if (by<minY || by>maxY || bx<minX || bx>maxX || bz<minZ || bz>maxZ) return false;
        var c=new Cell(bx,by,bz);
        if (runoff.placed.contains(c) || runoff.wet.contains(c)) return true;
        return !runoff.dry.contains(c) && source(c);
    }

    boolean source(Cell c) {
        if (runoff.placed.contains(c)) return true;
        if(version>=KARST && c.y<0 && inside(c) && caves.region(c.x,c.z).water.contains(c))
            return tile(c)==0;
        var pasture=meadow.frontier.pasture;
        if (pasture!=null && c.y==pasture.pool.y() && pasture.pond(c.x,c.z) ||
            version>=VAULTS && c.y==Vault.FLOOR+1 && meadow.frontier.flooded(c.x,c.z))
            return tile(c)==0;
        if (version<WATERWAYS || !inside(c) || c.y<1 || c.y>RiverMap.MAX_LEVEL || Math.abs(c.z)<6 ||
                c.y>landscape.waterLevel(c.x,c.z)) return false;
        if (version>=VAULTS && Math.abs(c.z)>40 && Math.abs(c.z)<77)
            for (var vault:meadow.frontier.vaults) if (vault.stair(c.x,c.z)) return false;
        var col=landscape.at(c.x,c.z);
        return c.y>col.height() && col.waterSource() && tile(c)==0;
    }

    double depth(Cell c) {
        if (!water(c.x,c.y,c.z)) return 0;
        if (water(c.x,c.y+1,c.z)) return 1;
        return (9-runoff.distance(c))*.1;
    }

    float waterCorner(int y,int vx,int vz) {
        double total=0;
        int count=0;
        boolean full=false;
        for(int i=vx-1;i<=vx;i++) for(int j=vz-1;j<=vz;j++) {
            double h=depth(new Cell(i,y,j));
            if(h==1) return 1;
            if(h>0) { total+=h; count++; full|=h>=.9; }
        }
        return full?.9f:count==0?0:(float)(total/count);
    }

    boolean immersed(double px,double py,double pz) {
        int base=floor(py);
        int bx=floor(px), bz=floor(pz);
        if(!water(bx,base,bz)) return false;
        double u=px-bx,v=1-(pz-bz);
        // Match the top quad's two triangles (southwest to northeast diagonal).
        double a=waterCorner(base,bx,bz+1), c=waterCorner(base,bx+1,bz);
        double h=u>v ? (1-u)*a+(u-v)*waterCorner(base,bx+1,bz+1)+v*c
                     : (1-v)*a+(v-u)*waterCorner(base,bx,bz)+u*c;
        return py-base<h;
    }
    boolean submerged() { return immersed(x,y+(crouched?.78:1.6),z); }
    boolean swimming() { return immersed(x,y+.08,z); }


    int support() {
        int by = floor(y-.001);
        var under=new Cell(floor(x),by,floor(z));
        var design=pieces.builds.parts.get(under);
        if(design!=null) return design.material();
        int center = tile(under);
        if (center != 0) return center;
        for (int bx=floor(x-.3); bx<=floor(x+.3-1e-8); bx++)
            for (int bz=floor(z-.3); bz<=floor(z+.3-1e-8); bz++) {
                int kind = tile(new Cell(bx,by,bz));
                if (kind!=0) return kind;
            }
        return 0;
    }

    void playerStep(int forward, int right, double yaw, boolean sprint, boolean sneak, boolean jump) {
        var skiff=Skiff.aboard(this);
        if(skiff!=null) {
            skiff.paddle(this,forward,right,yaw,sneak);
            return;
        }
        var seat=pieces.builds.parts.get(new Cell(floor(x),floor(y),floor(z)));
        boolean sitting=seat!=null && seat.form()==Joinery.Form.CHAIR && forward==0 && right==0 && !jump &&
            Math.abs(y-floor(y)-.5)<.001;
        crouched = sitting || sneak || blocked(x, y, z, 1.8);
        boolean wet=swimming();
        stage.running=sprint && forward>0;
        if (stage.resting && (forward!=0 || right!=0 || jump)) stage.wake();
        double speed = crouched ? 1.8 : sprint && forward > 0 ? 7.5 : 5;
        if (speed>5 && !wet && rain()>0 && !sheltered()) speed-=(Storm.heavy(this)?2.3:1.5)*rain();
        if(version>=KARST && !pieces.dynamics.snow.isEmpty())
            speed*=1-.06*pieces.dynamics.snow.getOrDefault(new Cell(floor(x),floor(y),floor(z)),0);
        double step = speed / (60 * Math.max(1, Math.hypot(forward, right)));
        double startX=x, startZ=z;
        boolean grounded = !wet && verticalSpeed==0 && blocked(x,y-.001,z);
        move(step * (forward*Math.cos(yaw) - right*Math.sin(yaw)),
            step * (forward*Math.sin(yaw) + right*Math.cos(yaw)), jump, wet);
        double distance=Math.hypot(x-startX,z-startZ);
        if (!grounded || verticalSpeed!=0 || distance>.126) {
            stride=0;
        } else if (distance>0 && (stride+=distance)>=1.8-1e-9) {
            stride-=1.8;
            int surface=support();
            if (surface!=0) stepSound=new Step(stepSound.number()+1,surface,x,y,z,crouched);
        }
    }

    boolean overlaps(Cell c) {
        return x + 0.3 > c.x && x - 0.3 < c.x + 1 && z + 0.3 > c.z &&
               z - 0.3 < c.z + 1 && y + bodyHeight() > c.y && y < c.y + 1;
    }
    // Older builds could sink the player into either bed half before saving.
    void recoverBedPosition() {
        if (version<CAMP || y>=floor(y)+.5) return;
        double top=floor(y)+.5;
        for (int bx=floor(x-.3);bx<=floor(x+.3-1e-8);bx++)
            for (int bz=floor(z-.3);bz<=floor(z+.3-1e-8);bz++) {
                if (tile(new Cell(bx,floor(y),bz))!=BED) continue;
                if (!blocked(x,top,z,.95)) {
                    y=top;
                    verticalSpeed=0;
                    crouched=blocked(x,y,z,1.8);
                }
                return;
            }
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
                    if (pieces.solid(this,new Cell(bx,by,bz),px,py,pz,height)) return true;
        return false;
    }

    void move(double dx, double dz, boolean jump) {
        move(dx,dz,jump,swimming());
    }

    int recoilTicks;
    double recoilX,recoilZ;
    float red() {
        if(hit.blocked() || !Float.isFinite(hit.bearing()) || hit.source().equals("Dart trap")) return 0;
        return Math.clamp((hitUntil-System.nanoTime()-1_100_000_000L)/400_000_000f,0f,1f);
    }
    boolean surfaceJump;
    private void move(double dx,double dz,boolean jump,boolean wet) {
        if(recoilTicks>0) {
            dx+=recoilX; recoilX*=.84;
            dz+=recoilZ; recoilZ*=.84;
            recoilTicks--;
        }
        if(!jump) surfaceJump=false;
        if (wet) {
            dx*=.56;
            dz*=.56;
            // Only lift onto a bank when moving against a clear, supported lip.
            double lip=floor(y+.08)+1;
            if (jump && lip-y<=.5 && (dx!=0 || dz!=0) && blocked(x+dx,y,z+dz)
                    && !blocked(x,lip,z) && !blocked(x+dx,lip,z+dz)
                    && blocked(x+dx,lip-.001,z+dz)) {
                y=lip;
                verticalSpeed=0;
                wet=false;
                jump=false;
            }
            if (wet) {
                var flow=runoff.current(this,new Cell(floor(x),floor(y+.08),floor(z)));
                dx+=flow.x(); dz+=flow.z();
            }
        }
        if (version>=EXPANSION && !wet && !jump && verticalSpeed==0 && blocked(x,y-.001,z)
                && blocked(x+dx,y,z+dz) && !blocked(x,y+.5,z) && !blocked(x+dx,y+.5,z+dz)
                && blocked(x+dx,y+.499,z+dz)) y+=.5;
        boolean guardEdge = !onRope() && !wet && crouched && !jump && blocked(x, y - .001, z);
        if (!blocked(x + dx, y, z) && (!guardEdge || blocked(x + dx, y - .001, z))) x += dx;
        if (!blocked(x, y, z + dz) && (!guardEdge || blocked(x, y - .001, z + dz))) z += dz;
        if (onRope()) {
            verticalSpeed=crouched?-3:jump?3:0;
            if (verticalSpeed>0 && tile(new Cell(floor(x),floor(y+.05),floor(z)))!=ROPE && tile(new Cell(floor(x),floor(y+.6),floor(z)))!=ROPE)
                verticalSpeed=Math.max(0,(Math.ceil(y)-y)*60);
        } else if (wet) {
            if(jump && surfaceJump && verticalSpeed>3) verticalSpeed-=.3;
            else if(jump && immersed(x,y+.35,z)) verticalSpeed=3;
            else if(jump && !surfaceJump) {
                surfaceJump=true;
                verticalSpeed=6.6;
            } else verticalSpeed=jump?0:crouched?-2:-.48;
        } else {
            if (jump && !surfaceJump && blocked(x, y - 0.001, z)) verticalSpeed = 7;
            verticalSpeed = Math.max(-30, verticalSpeed - 18.0 / 60);
        }
        if(wet && runoff.current(this,new Cell(floor(x),floor(y+.08),floor(z))).fall()) verticalSpeed=-4;
        double nextY = y + verticalSpeed / 60;
        if (blocked(x, nextY, z)) {
            double scale=version>=EXPANSION?2:1;
            y = verticalSpeed < 0 ? Math.floor(y*scale)/scale : Math.ceil((y+bodyHeight())*scale)/scale-bodyHeight();
            verticalSpeed = 0;
        } else {
            y = nextY;
        }
        if (guardTicks>0) guardTicks--;
        if (cooldown>0) cooldown--;
        if (version >= 2) tickEncounters();
        hungerTick();
        recoveryTick();
    }

    double grazerX() { return 98.5 + Math.min(grazerPhase, 480 - grazerPhase) / 40.0; }
    static final double GRAZER_Z = 2.5;

    boolean passable(Cell c) { int k=tile(c); return k==0 || k==TORCH || k==CHALK; }

    int standingY(int bx, int bz) {
        int top = height(bx, bz);
        while (top >= minY && passable(new Cell(bx, top, bz))) top--;
        while (top < maxY && !passable(new Cell(bx, top + 1, bz))) top++;
        return top + 1;
    }

    enum Patrol {
        BEETLE(23,360,"Rust beetle"), MOTH(35,240,"Dusk moth");
        final int start, period;
        final String name;
        Patrol(int start,int period,String name) {
            this.start=start;
            this.period=period;
            this.name=name;
        }
        Cell beacon(TripWorld w) { return new Cell(start,w.height(start,1)+1,1); }
        boolean lit(TripWorld w) { return w.tile(beacon(w))==LAMP; }
        boolean active(TripWorld w) {
            return !w.meadow.combat.dead(Frontier.PATROL+ordinal()) && (!w.hasRules() || w.rules().local()!=0) && w.version>=REGIONS && (w.timeOfDay>=19*HOUR || w.timeOfDay<6*HOUR) && !lit(w);
        }
        double x(TripWorld w) {
            int phase=w.timeOfDay%period;
            return start+.5+8.0*Math.min(phase,period-phase)/period;
        }
        double y(TripWorld w) {
            int feet=w.standingY(floor(x(w)),2);
            return feet+(this==BEETLE ? .26 : 1.42+.12*Math.sin(w.timeOfDay*Math.PI/30));
        }
        boolean touches(TripWorld w) {
            if(!active(w)) return false;
            var hit=w.meadow.combat.response(w,Frontier.PATROL+ordinal(),x(w),y(w),2.5);
            if(Math.abs(w.z-2.5-hit.z())>=.75 || Math.abs(w.x-x(w)-hit.x())>=.8) return false;
            double center=y(w);
            return w.y<center+.26 && w.y+w.bodyHeight()>center-.26;
        }
    }

    record Hit(int sequence,String source,float bearing,boolean blocked) {
        String direction(double yaw) {
            if (!Float.isFinite(bearing)) return "";
            return switch(Math.floorMod(Math.round((bearing-yaw)*2/Math.PI),4)) {
                case 0 -> "Front";
                case 1 -> "Right";
                case 2 -> "Behind";
                default -> "Left";
            };
        }
        void write(DataOutput out) throws IOException {
            out.writeInt(sequence);
            if (sequence!=0) {
                out.writeUTF(source);
                out.writeFloat(bearing);
                out.writeBoolean(blocked);
            }
        }
    }
    Hit hit=new Hit(0,"",Float.NaN,false);
    long hitUntil;
    void readHit(DataInput in,boolean live) throws IOException {
        int sequence=in.readInt();
        if (sequence==0) return;
        String source=in.readUTF();
        float bearing=in.readFloat();
        boolean blocked=in.readBoolean();
        if (sequence!=hit.sequence()) {
            hit=new Hit(sequence,source,bearing,blocked);
            hitUntil=live ? System.nanoTime()+1_500_000_000L : 0;
        }
    }
    String lastContact="Grazer";
    void recordHit(String source,float bearing,boolean blocked) {
        lastContact=source;
        hit=new Hit(hit.sequence()+1,source,bearing,blocked);
        hitUntil=System.nanoTime()+1_500_000_000L;
    }
    String mealHint(String eatKey) {
        if (version<WATERWAYS || hungerOff() || food>2) return "";
        int kind=bag.kind[hand],gain=nutrition(kind);
        if (gain==0 && bag.count(LEAVES)<2) return "Low food   Gather 2 alder leaves";
        String meal=gain==0?"Greens (2 leaves)":BLOCK_NAMES[kind];
        return (eatKey.isEmpty()?"":eatKey+"   ")+meal+"   +"+Math.min(FULL-food,gain==0?2:gain)+" food";
    }

    private void tickEncounters() {
        grazerPhase = (grazerPhase + 1) % 480;
        if (graceTicks > 0) graceTicks--;
        if(graceTicks==0 && lava(floor(x),floor(y+.05),floor(z))) {
            recordHit("Lava",Float.NaN,false);
            damage();
            return;
        }
        if (graceTicks > 0 || hasRules() && rules().local()==0) return;
        if (Patrol.BEETLE.touches(this)) patrolHit(Patrol.BEETLE);
        else if (Patrol.MOTH.touches(this)) patrolHit(Patrol.MOTH);
        else {
            var offset=grazerShift();
            if (meadow.combat.dead(Frontier.GRAZER) || Math.abs(z-GRAZER_Z-offset.z())>=.9 ||
                Math.abs(x-grazerX()-offset.x())>=1) return;
            int feet = standingY(floor(grazerX()), floor(GRAZER_Z));
            if (y >= feet + 1 || y + bodyHeight() <= feet) return;
            creatureHit();
        }
    }

    int shield,guardTicks,cooldown;
    double guardYaw;
    void raiseGuard(double yaw) {
        if (version<CAMP || shield==0 || cooldown!=0 || stage.resting) return;
        guardYaw=yaw;
        guardTicks=18;
        cooldown=72;
    }
    boolean deflect(String source,double sx,double sz) {
        double angle=Math.atan2(sz-z,sx-x);
        if (guardTicks==0 || Math.cos(angle-guardYaw)<.5) {
            creatureHit(source,sx,sz);
            return false;
        }
        guardTicks=0;
        shield--;
        if (beltTools) offhand=shield==0?0:FieldBag.SHIELD*256+shield;
        recordHit(source,(float)angle,true);
        stage.notice=shield==0?"Shield broken":"Rush deflected";
        return true;
    }
    void writeGuard(DataOutput out) throws IOException {
        out.writeByte(shield | (beltTools?128:0));
        if (beltTools) {
            out.writeShort(offhand);
            out.writeInt(lostTools.size());
            for (var e:lostTools.entrySet()) {
                Runoff.put(out,e.getKey()); out.writeInt(e.getValue().size());
                for (int t:e.getValue()) out.writeShort(t);
            }
        }
        out.writeByte(guardTicks); out.writeByte(cooldown); out.writeDouble(guardYaw);
    }
    void readGuard(DataInput in) throws IOException {
        shield=in.readUnsignedByte(); beltTools=(shield&128)!=0; shield&=127;
        lostTools.clear(); offhand=0;
        if (beltTools) {
            offhand=in.readUnsignedShort();
            int k=offhand>>>8,n=offhand&255;
            if ((k==0)!=(n==0) || n>FieldBag.limit(k) || k!=0 && k!=FieldBag.SHIELD && k!=TORCH && nutrition(k)==0 ||
                shield!=(k==FieldBag.SHIELD?n:0)) throw new IOException("Invalid offhand");
            for (int i=StageE.size(in);i>0;i--) {
                var c=Runoff.get(in,this);
                var tools=lostTools.computeIfAbsent(c,key->new ArrayList<>());
                for (int j=StageE.size(in);j>0;j--) {
                    int token=in.readUnsignedShort();
                    if (!FieldBag.gear(token>>>8) && (token>>>8)!=TORCH && nutrition(token>>>8)==0 || (token&255)==0 || (token&255)>FieldBag.tokenLimit(token>>>8)) throw new IOException("Invalid tool");
                    tools.add(token);
                }
            }
        }
        guardTicks=in.readUnsignedByte(); cooldown=in.readUnsignedByte(); guardYaw=in.readDouble();
        if (shield>8 || guardTicks>18 || cooldown>72 || !Double.isFinite(guardYaw) ||
                guardTicks>0 && (shield==0 || cooldown!=guardTicks+54)) throw new IOException("Invalid shield");
    }

    Combat.Response grazerShift() {
        return meadow.combat.response(this,Frontier.GRAZER,grazerX(),0,GRAZER_Z);
    }
    void patrolHit(Patrol p) {
        var offset=meadow.combat.response(this,Frontier.PATROL+p.ordinal(),p.x(this),p.y(this),2.5);
        creatureHit(p.name,p.x(this)+offset.x(),2.5+offset.z());
    }
    void creatureHit() { creatureHit("Grazer",grazerX()+grazerShift().x(),GRAZER_Z+grazerShift().z()); }

    void creatureHit(String source,double sx,double sz) {
        stage.wake();
        boolean blocked=stage.absorb();
        recordHit(source,(float)Math.atan2(sz-z,sx-x),blocked);
        if(!blocked) {
            if(health>1 && !source.equals("Dart trap")) {
                double angle=Math.atan2(z-sz,x-sx);
                recoilTicks=10;
                recoilX=.17*Math.cos(angle); recoilZ=.17*Math.sin(angle);
                if(blocked(x,y-.001,z)) verticalSpeed=3.9;
            }
            damage();
        }
        graceTicks=!hasRules() ? 90 : switch(rules().local()) { case 1 -> 180; case 3 -> 75; default -> 90; };
    }

    void damage() {
        injuredThisStep=true;
        recoveryTicks=0;
        stage.wake();
        graceTicks = 90;
        if (--health == 0) {
            fishing.floatAt=null;
            var skiff=Skiff.aboard(this);
            if(skiff!=null) skiff.leave(seat);
            if (hasRules() && !rules().keep()) stage.drop(this); else bag.closeGrid();
            food=FULL;
            hungerTicks=0;
            stride=0;
            x = -16.5;
            z = .5;
            y = standingY(floor(x), floor(z));
            while (blocked(x, y, z)) y++;
            stage.respawn(this);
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

    // Legacy terrain has no stone. Keep its network box width for returning clients.
    int lastMaterial() { return version >= STRATA ? STONE : TRAIL_MARKER; }

    boolean needsPick(int kind) { return kind>=CRYSTAL && kind<=FISSURE || kind>=COAL && kind<=STARSTEEL || kind == SHALE || kind == RIDGEGLASS || kind == STONE || kind == COPPER || kind == COBALT; }

    int equippedTool() {
        if (beltTools) return selected;
        if (stage.tool==1) return FieldBag.AXE;
        if (stage.tool==2) return FieldBag.SPADE;
        if (chiselEquipped) return FieldBag.CHISEL;
        if (stage.cobalt) return FieldBag.COBALT;
        if (copperPick) return FieldBag.COPPER;
        return pick ? FieldBag.PICK : 0;
    }

    // Eligibility is checked separately so a failed attempt can explain the missing tool.
    // Hands are the baseline. Extraction gates remain in miningHint, independent of speed.
    enum Affinity { HAND, AXE, SPADE, PICK, CHISEL }

    static Affinity affinity(int k) {
        return switch(k) {
            case WOOD,PINE,WILLOW,PLANKS,ROSE_PANEL,RUSH_PANEL,BOX,BENCH,DOOR,FENCE,
                 CHAIR,LOW_TABLE,SHELF,CABINET,CAMPFIRE,BED,WIND_DRIVE,LEAVES -> Affinity.AXE;
            case SOIL,SAND,CLAY -> Affinity.SPADE;
            case VEINSTONE -> Affinity.CHISEL;
            case STONE,SHALE,RIDGEGLASS,COPPER,COBALT,COAL,IRON,GOLD,RUBY,STARSTEEL,CRYSTAL,
                 STAIRS,SLAB,FLINT,AMBER,LAMP,LANTERN,ORE_FILTER,HARVEST_FILTER,
                 BASALT,FISSURE,MASONRY,SLATE,TILE,FURNACE,HOPPER,MILL,PUMP,BELL -> Affinity.PICK;
            default -> Affinity.HAND;
        };
    }

    static int hardnessMillis(int k) {
        return switch(k) {
            case TORCH,CHALK,FLOWER -> 150;
            case LEAVES,RUG,BANNER,WOOL -> 250;
            case GLASS,WINDOW,ROPE -> 350;
            case SAND -> 450;
            case SOIL -> 600;
            case CLAY -> 800;
            case RUSH_PANEL,ROSE_PANEL,FENCE -> 650;
            case AMBER,FLINT -> 700;
            case PLANKS,DOOR,CHAIR,LOW_TABLE,SHELF,BED -> 800;
            case LAMP,LANTERN,STAR -> 900;
            case BOX,BENCH,CABINET,CAMPFIRE,WIND_DRIVE -> 950;
            case WILLOW -> 1000;
            case WOOD -> 1200;
            case PINE -> 1400;
            case TILE,BELL,STAIRS,SLAB,ORE_FILTER,HARVEST_FILTER -> 1500;
            case MASONRY,SLATE,FURNACE,HOPPER,MILL,PUMP -> 1800;
            case SHALE,COAL -> 1900;
            case STONE -> 2200;
            case COPPER,CRYSTAL -> 2500;
            case IRON,RIDGEGLASS -> 2800;
            case GOLD,COBALT,BASALT -> 3200;
            case RUBY,FISSURE -> 3600;
            case STARSTEEL -> 4000;
            case VEINSTONE -> 1600;
            default -> 500;
        };
    }

    // The tool that earns a speed bonus also pays for a successful break.
    boolean effective(int kind) {
        if (version<KARST) return needsPick(kind) || kind==VEINSTONE || stage.specialized(kind);
        return switch(affinity(kind)) {
            case AXE -> stage.tool==1 && stage.uses[1]>0;
            case SPADE -> stage.tool==2 && stage.uses[2]>0;
            case PICK -> pick && !chiselEquipped && stage.tool==0;
            case CHISEL -> chiselEquipped && chiselUses>0;
            case HAND -> false;
        };
    }

    int miningMillis(int kind) {
        if(version<KARST) return legacyMiningMillis(kind);
        int base=hardnessMillis(kind);
        if(!effective(kind)) return base;
        if(stage.tool!=0) return Math.max(100,base/(3+edgeTier()));
        if(chiselEquipped) return base/2;
        int percent=switch(selected) {
            case FieldBag.SWIFT -> 18;
            case FieldBag.BRACED -> 36;
            case IRON_PICK -> 30;
            case RUBY_PICK -> 17;
            case STAR_PICK -> 12;
            default -> stage.cobalt?23:copperPick?36:50;
        };
        return base*percent*(dull()?2:1)/100;
    }

    private int legacyMiningMillis(int kind) {
        if (!needsPick(kind)) {
            int ms=kind==SOIL || kind==LEAVES ? 300 : 500;
            return stage.specialized(kind) ? ms/2 : ms;
        }
        int duration=switch (kind) {
            case RIDGEGLASS -> copperPick ? 650 : 1000;
            case COBALT -> 800;
            default -> copperPick ? 500 : 800;
        };
        if (beltTools && selected==FieldBag.BRACED) return duration;
        if (beltTools && selected==FieldBag.SWIFT) return duration/2;
        if(selected==STAR_PICK) return duration/3;
        if(selected==RUBY_PICK) return duration/2;
        if(selected==IRON_PICK) return duration*4/5;
        return dull() ? duration*2 : stage.cobalt ? duration*2/3 : duration;
    }

    String equipmentDetail() {
        if (stage.tool!=0) return toolName()+" "+stage.uses[stage.tool]+"/64";
        return pick && !chiselEquipped ? toolName()+" "+pickRemaining()+"/"+pickCapacity() : toolName();
    }

    String conditionWarning() {
        if (chiselEquipped)
            return chiselUses==0 ? "Chisel depleted. Repair with one shale at a bench." : "";
        if (!pick || pickRemaining()*5>pickCapacity()) return "";
        return dull() ? "Dull pick. Mining takes twice as long. Sharpen at a bench."
                      : "Pick nearly dull. Sharpen with two shale at a bench.";
    }

    int edgeTier() { return beltTools?FieldBag.edge(selected,bag.quantity[hand]):0; }

    String toolName() {
        if(edgeTier()>0) return FieldBag.toolLabel(selected,bag.quantity[hand]);
        if (chiselEquipped) return "Shale chisel " + chiselUses + "/" + CHISEL_USES;
        if (stage.tool!=0) return stage.tool==1 ? "Wood axe" : "Spade";
        if (beltTools && (selected==FieldBag.SWIFT || selected==FieldBag.BRACED || selected>=IRON_PICK && selected<=STAR_PICK)) return BLOCK_NAMES[selected];
        if (stage.cobalt) return "Cobalt pick";
        if (copperPick) return "Copper pick";
        return pick ? "Flint pick" : "Bare hands";
    }

    static final class Recipe {
        static final Recipe MASON = new Recipe("Amber masonry", MASONRY, false, "22");
        static final Recipe LEGACY_TABLE = new Recipe("Field bench", BENCH, false, "11","11");
        static final Recipe TABLE = new Recipe("Field bench",BENCH,false,"Use any four planks.",
            new int[][]{{PLANKS,PLANKS},{PLANKS,PLANKS}});
        static final Recipe PICK = new Recipe("Flint pick", 0, false, "5");
        static final Recipe LEGACY_CRATE = new Recipe("Storage box", BOX, true, "101","030");
        static final Recipe CRATE = new Recipe("Storage box",BOX,true,"Reinforce two planks with masonry.",
            new int[][]{{PLANKS,0,PLANKS},{0,MASONRY,0}});
        static final Recipe CUT = new Recipe("Shale masonry", MASONRY, true, "444");
        static final Recipe CHISEL = new Recipe("Shale chisel", 0, true, "4","4");
        static final Recipe SHARPEN = new Recipe("Sharpen pick",0,true,"Restore all pick uses.",new int[][]{{SHALE,SHALE}});
        static final Recipe REPAIR = new Recipe("Chisel repair", 0, true, "4");
        static final Recipe LEGACY_LIGHT = new Recipe("Torch", TORCH, false, "2","1");
        static final Recipe LIGHT = new Recipe("Torch",TORCH,false,"Place amber above a stick.",
            new int[][]{{AMBER},{STICK}});

        boolean supportedMaterials(TripWorld w) {
            if(edgeUpgrade()>0) return w.version>=KARST && w.beltTools;
            if (output>=MAIZE) return w.version>=KARST;
            if (this==GRAIN_POT) return w.version>=KARST;
            if (armor.indexOf(this)>=3) return w.version>=UNDERGROUND;
            if (output>=PINE || cost[PINE]>0 || cost[WILLOW]>0) return w.version>=REGIONAL;
            if (output>=CRYSTAL) return w.version>=UNDERGROUND;
            if (output>=COAL) return w.version>=DEPTHS;
            if (output==BELL) return w.version>=GALLERIES;
            if (output==ROD) return w.version>=PASTURES;
            if (output==SKIFF) return w.version>=HOMESTEAD;
            if (output==STICK) return w.version>=GROVES;
            if (output==BUCKET) return this==EARLY_BUCKET ? w.version>=WATERWAYS && w.version<CAMP : w.version>=CAMP;
            if (this==LEGACY_TABLE || this==LEGACY_CRATE || this==LEGACY_LIGHT) return w.version<GROVES;
            return w.version>=GROVES || this!=TABLE && this!=CRATE && this!=LIGHT;
        }
        static final Recipe UPGRADE = new Recipe("Copper pick",0,true,"Mine deeper metals and cut stone faster.",new int[][]{{COPPER,COPPER},{STONE,0}});
        static final Recipe SHIELD=new Recipe("Alder shield",0,true,"Guard just before impact to shove a rushing creature.",
            new int[][]{{PLANKS,CU_BAR,PLANKS},{0,PLANKS,0}});
        static final Recipe LADDER=new Recipe("Rope ladder",ROPE,true,"Anchor to stone. Use a rung to extend. Jump up, crouch down.",
            new int[][]{{LEAVES,STICK,LEAVES},{LEAVES,STICK,LEAVES}},3);
        static final Recipe DIAL=new Recipe("Homeward compass",COMPASS,true,"Select a target in Pause > Compass.",
            new int[][]{{0,CU_BAR,0},{CU_BAR,GLASS,CU_BAR},{0,CU_BAR,0}});
        static final Recipe DEEP=new Recipe("Cobalt pick",0,true,"Quicker stone and ore.",new int[][]{{CO_BAR,CO_BAR},{STICK,0}});
        static final Recipe AXE=new Recipe("Wood axe",0,true,"Equip in hotbar.",new int[][]{{CU_BAR,CU_BAR},{STICK,0}});
        static final Recipe SPADE=new Recipe("Spade",0,true,"Dig soil, sand and clay faster.",new int[][]{{CU_BAR},{STICK}});
        static final Recipe IRON_EDGE=new Recipe("Iron edge",0,true,"Upgrade your equipped axe or spade.",new int[][]{{IRON_BAR,SHALE}});
        static final Recipe COBALT_EDGE=new Recipe("Cobalt edge",0,true,"Upgrade an iron axe or spade.",new int[][]{{CO_BAR,SHALE}});
        int edgeUpgrade() { return this==IRON_EDGE?1:this==COBALT_EDGE?2:0; }
        static final Recipe MEND=new Recipe("Mend gear",0,true,"Broken armor first, then axe or spade.",new int[][]{{CU_BAR}});
        static final Recipe CAP=new Recipe("Copper cap",0,true,"Guard the head.",new int[][]{{CU_BAR,CU_BAR,CU_BAR}});
        static final Recipe VEST=new Recipe("Copper vest",0,true,"Guard the torso.",new int[][]{{CU_BAR,0,CU_BAR},{CU_BAR,CU_BAR,CU_BAR}});
        static final Recipe BOOTS=new Recipe("Copper boots",0,true,"Guard the feet.",new int[][]{{CU_BAR,0,CU_BAR},{CU_BAR,0,CU_BAR}});
        static final List<Recipe> armor=armorRecipes();
        private static List<Recipe> armorRecipes() {
            var list=new ArrayList<>(List.of(CAP,VEST,BOOTS));
            int tier=0;
            for(int m:new int[]{IRON_BAR,CO_BAR,RUBY,STAR_BAR}) {
                String prefix=StageE.METAL[++tier]+" ";
                String hint="Replaces weaker gear. "+StageE.capacity(tier)+" blocks.";
                list.add(new Recipe(prefix+"cap",0,true,hint,new int[][]{{m,m,m}}));
                list.add(new Recipe(prefix+"vest",0,true,hint,new int[][]{{m,0,m},{m,m,m}}));
                list.add(new Recipe(prefix+"boots",0,true,hint,new int[][]{{m,0,m},{m,0,m}}));
            }
            return List.copyOf(list);
        }
        static final List<Recipe> gear=List.of(DEEP,AXE,SPADE,MEND,CAP,VEST,BOOTS,SHIELD);
        static final Recipe FIRE = new Recipe("Campfire",CAMPFIRE,false,"Place and open to cook.",new int[][]{{WOOD,WOOD},{STONE,STONE}});
        static final Recipe SOUP = new Recipe("Mushroom stew",STEW,true,"Restores four food.",new int[][]{{GRAIN,MUSHROOM}});
        static final Recipe GARDEN=new Recipe("Garden stew",POT,true,"Restores four food.",new int[][]{{BEAN,ROOT}});
        static final Recipe SUN=new Recipe("Sun maize",MAIZE,false,"Plant on soil or feed Copper hens.",new int[][]{{GRAIN,SEED}},2);
        static final Recipe RED=new Recipe("Red clover",CLOVER,false,"Plant on soil or feed Belted cows.",new int[][]{{SEED,BLOSSOM}},2);
        static final Recipe MULCH=new Recipe("Compost",COMPOST,false,"Use on a growing crop.",new int[][]{{LEAVES},{LEAVES}});
        static final Recipe SUPPER=new Recipe("Hearth pie",PIE,true,"Cook at a campfire. Restores five food.",new int[][]{{MAIZE,EGG,MILK}});
        static final Recipe GRAIN_POT=new Recipe("Garden stew with grain",POT,true,"Grain and hill root. Restores four food.",new int[][]{{GRAIN,ROOT}});
        static final Recipe EARLY_BUCKET=new Recipe("Field bucket",BUCKET,true,"Use to carry water.",
            new int[][]{{COPPER,0,COPPER},{0,COPPER,0}});
        static final Recipe CHUTE=new Recipe("Copper hopper",HOPPER,true,"Move one item down per second. Use the first page.",
            new int[][]{{CU_BAR,0,CU_BAR},{0,PLANKS,0}});
        static final Recipe BOWL=new Recipe("Squash bowl",SQUASH_MEAL,true,"Restores five food.",new int[][]{{SQUASH,BEAN}});
        static final Recipe GRILL = new Recipe("Roast meat",ROAST,true,"Restores three food.",new int[][]{{RAW_MEAT}});
        static final Recipe SMELT=new Recipe("Fire glass",GLASS,true,"Heat river sand.",new int[][]{{SAND}});
        static final List<Recipe> building=List.of(SMELT,
            new Recipe("Alder door",DOOR,true,"Right click to swing.",new int[][]{{PLANKS,PLANKS},{PLANKS,PLANKS},{PLANKS,PLANKS}}),
            new Recipe("Window",WINDOW,true,"Lets light in.",new int[][]{{PLANKS,GLASS,PLANKS}}),
            new Recipe("Stone stairs",STAIRS,true,"Face uphill to place.",new int[][]{{STONE,0},{STONE,STONE}},2),
            new Recipe("Alder fence",FENCE,true,"Connects to neighbors.",new int[][]{{WOOD,PLANKS,WOOD}},3),
            new Recipe("Stone slab",SLAB,true,"Aim under a block for an upper slab.",new int[][]{{STONE,STONE}},4));
        boolean smelting() { return title.startsWith("Smelt "); }
        boolean cooking() { return this==SUPPER || this==BOWL || this==GARDEN || this==GRAIN_POT || this==SMELT || this==SOUP || this==GRILL; }
        static final List<Recipe> catalog = loadCatalog();
        static final List<Recipe> shared = sharedCatalog();

        private static List<Recipe> sharedCatalog() {
            var patterns = new ArrayList<>(List.of(MASON,TABLE,CRATE,PICK,CUT,LEGACY_TABLE,LEGACY_CRATE,LEGACY_LIGHT));
            for (var recipe : catalog) if (recipe.output == TRAIL_MARKER) patterns.add(recipe);
            patterns.add(LIGHT);
            patterns.add(UPGRADE);
            for (var recipe : catalog) if (!gear.contains(recipe) && (recipe.output==PLANKS || recipe.woodcraft() || recipe.output>=BED || recipe.smelting())) patterns.add(recipe);
            patterns.add(SHARPEN);
            patterns.add(FIRE); patterns.add(SOUP); patterns.add(GRILL); patterns.addAll(building);
            patterns.addAll(gear);
            patterns.addAll(armor.subList(3,armor.size()));
            patterns.add(IRON_EDGE); patterns.add(COBALT_EDGE);
            return List.copyOf(patterns);
        }

        final String title, purpose, id;
        final int output, amount;
        final boolean bench;
        final int[][] rows;
        final int[] cost = new int[BLOCK_NAMES.length];

        private Recipe(String title,int output,boolean bench,String... digits) {
            this(title,output,bench,"",Arrays.stream(digits)
                .map(row -> row.chars().map(c -> c-'0').toArray()).toArray(int[][]::new));
        }

        private Recipe(String title,int output,boolean bench,String purpose,int[][] rows) {
            this(title,output,bench,purpose,rows,1);
        }

        private Recipe(String title,int output,boolean bench,String purpose,int[][] rows,int amount) {
            if (amount<1 || amount>FieldBag.LIMIT) throw new IllegalArgumentException("Invalid output count");
            this.amount=amount;
            // Numeric material and pattern identity survives renaming, reordering and balance changes.
            StringBuilder key=new StringBuilder(bench ? "b" : "h").append(output);
            for (int[] row:rows) {
                key.append('_');
                for (int k:row) key.append(Integer.toString(k,36));
            }
            id=(title.startsWith("Smelt ")?"f":"")+key;
            this.title=title; this.output=output; this.bench=bench; this.purpose=purpose; this.rows=rows;
            for (int[] row : rows) for (int kind : row) if (kind!=0) cost[kind]++;
        }

        boolean woodcraft() {
            return this!=TABLE && this!=LIGHT && this!=CRATE && !gear.contains(this) && output<SAND && this!=FIRE && (cost[WOOD]>0 || cost[PLANKS]>0);
        }

        private static List<Recipe> loadCatalog() {
            var recipes = new ArrayList<>(List.of(MASON,TABLE,PICK,CRATE,CUT,CHISEL,REPAIR,LEGACY_TABLE,LEGACY_CRATE,LEGACY_LIGHT));
            try (var source = Recipe.class.getResourceAsStream("/workbench-recipes.json")) {
                if (source == null) throw new IllegalStateException("Missing workbench-recipes.json");
                for (var entry : new com.badlogic.gdx.utils.JsonReader().parse(source)) recipes.add(fromData(entry));
            } catch (IOException ex) { throw new UncheckedIOException(ex); }
            // Keep the original marker and torch shortcuts on the first page.
            int start=recipes.size();
            for (int i=0;i<recipes.size();i++) if (recipes.get(i).woodcraft()) { start=i; break; }
            recipes.add(start,LIGHT);
            recipes.add(start+1,UPGRADE);
            recipes.add(SHARPEN);
            recipes.add(FIRE); recipes.add(SOUP); recipes.add(GRILL); recipes.add(GARDEN); recipes.add(BOWL); recipes.addAll(building);
            recipes.addAll(gear); recipes.add(DIAL); recipes.add(LADDER); recipes.add(CHUTE);
            recipes.add(new Recipe("Ore filter",ORE_FILTER,true,"One side cabinet to below. Sort ores.",
                new int[][]{{COPPER,HOPPER}}));
            recipes.add(new Recipe("Harvest filter",HARVEST_FILTER,true,"One side cabinet to below. Garden produce.",
                new int[][]{{GRAIN,HOPPER}}));
            recipes.add(new Recipe("Wind drive",WIND_DRIVE,true,"Open sky. Place beside a mill.",
                new int[][]{{0,PLANKS,0},{PLANKS,CU_BAR,PLANKS},{0,PLANKS,0}}));
            recipes.add(new Recipe("Stone mill",MILL,true,"Wind beside. Stone above, sand below.",
                new int[][]{{STONE,STONE,STONE},{CO_BAR,0,CO_BAR},{0,PLANKS,0}}));
            recipes.add(new Recipe("Copper spear",SPEAR,true,"Hunt at five blocks.",new int[][]{{CU_BAR},{STICK},{STICK}}));
            recipes.add(new Recipe("Shortbow",BOW,true,"Hunt at 14 blocks. Costs one flint.",new int[][]{{0,WOOD,0},{STICK,0,ROPE},{0,WOOD,0}}));
            recipes.add(new Recipe("Cobalt sword",SWORD,true,"Hunt within three blocks.",new int[][]{{CO_BAR},{CO_BAR},{STICK}}));
            recipes.add(new Recipe("Shears",SHEARS,true,"Use on a moss ram.",new int[][]{{CU_BAR,0},{0,CU_BAR}}));
            recipes.add(new Recipe("Panniers",PANNIERS,true,"Fit to a hill yak.",new int[][]{{PLANKS,ROPE,PLANKS},{WOOL,0,WOOL}}));
            recipes.add(new Recipe("Orchard flower",FLOWER,true,"Place near squash for bees.",new int[][]{{SEED,BERRIES}}));
            recipes.add(new Recipe("Wool rug",RUG,true,"Woven floor covering.",new int[][]{{WOOL,WOOL}}));
            recipes.add(new Recipe("Dye banner",BANNER,true,"Restore the dye works first.",new int[][]{{PLANKS,PLANKS},{WOOL,WOOL},{TILE,TILE}}));
            recipes.add(new Recipe("Brass bell",BELL,true,"Hang on a plank pier station.",
                new int[][]{{0,CU_BAR,0},{CU_BAR,AMBER,CU_BAR},{0,STICK,0}}));
            recipes.add(new Recipe("Fishing rod",ROD,true,"Cast in deep water. Reel when the float dips.",
                new int[][]{{0,0,STICK},{0,STICK,LEAVES},{STICK,0,LEAVES}}));
            recipes.add(new Recipe("Alder skiff",SKIFF,true,"Launch on open water. Use to board. Crouch to land.",
                new int[][]{{PLANKS,0,PLANKS},{PLANKS,PLANKS,PLANKS}}));
            for(int metal:new int[]{IRON_BAR,RUBY,STAR_BAR}) {
                int tool=metal==IRON_BAR?IRON_PICK:metal==RUBY?RUBY_PICK:STAR_PICK;
                recipes.add(new Recipe(BLOCK_NAMES[tool],tool,true,
                    metal==IRON_BAR?"Mine gold and cobalt.":metal==RUBY?"Mine starsteel.":"Fastest deep mining.",
                    new int[][]{{metal,metal,metal},{0,STICK,0},{0,STICK,0}}));
                int weapon=metal==IRON_BAR?MACE:metal==RUBY?RUBY_BLADE:STAR_BLADE;
                recipes.add(new Recipe(BLOCK_NAMES[weapon],weapon,true,"Close combat underground.",
                    weapon==MACE?new int[][]{{metal,metal},{metal,metal},{STICK,0}}:new int[][]{{metal},{metal},{STICK}}));
            }
            recipes.add(new Recipe("Gold lantern",LANTERN,true,"A sturdy, luminous block.",
                new int[][]{{0,GOLD_BAR,0},{GLASS,TORCH,GLASS},{0,GOLD_BAR,0}}));
            recipes.addAll(armor.subList(3,armor.size()));
            recipes.add(new Recipe("Cinder blade",CINDER_BLADE,true,"Forge Heartcoal with starsteel.",
                new int[][]{{CORE},{STAR_BAR},{STICK}}));
            recipes.add(new Recipe("Chalk arrows",CHALK,false,"Face your route. Crouch for down on walls.",
                new int[][]{{SHALE},{CLAY}},6));
            recipes.add(EARLY_BUCKET);
            recipes.add(new Recipe("Copper bucket",BUCKET,true,"Use to collect water. Use again to pour.",
                new int[][]{{CU_BAR,0,CU_BAR},{0,CU_BAR,0}}));
            recipes.addAll(List.of(GRAIN_POT,SUN,RED,MULCH,SUPPER));
            recipes.add(IRON_EDGE); recipes.add(COBALT_EDGE);
            var ids=new HashSet<String>();
            var patterns=new HashSet<String>();
            for (var r:recipes) {
                if (!ids.add(r.id)) throw new IllegalArgumentException("Duplicate recipe "+r.id);
                String pattern=(r.cooking()?"fire":"grid")+Arrays.deepToString(r.rows);
                if (!patterns.add(pattern)) throw new IllegalArgumentException("Duplicate pattern for "+r.title);
            }
            for (int k=1;k<BLOCK_NAMES.length;k++) if (StageE.Furnace.output(k)!=0)
                recipes.add(new Recipe("Smelt "+BLOCK_NAMES[k],StageE.Furnace.output(k),true,"Furnace   /   10 seconds   /   Wood or coal",new int[][]{{k}}));
            return List.copyOf(recipes);
        }

        static Recipe fromData(JsonValue entry) {
            String title = entry.getString("title");
            var pattern = entry.require("pattern");
            if (!pattern.isArray() || pattern.size < 1 || pattern.size > 3)
                throw new IllegalArgumentException("Invalid workbench pattern for " + title);
            int width = pattern.get(0).size;
            if (width < 1 || width > 3) throw new IllegalArgumentException("Invalid pattern width for " + title);
            int[][] rows = new int[pattern.size][width];
            boolean occupied = false;
            for (int y=0; y<rows.length; y++) {
                var row = pattern.get(y);
                if (!row.isArray() || row.size!=width) throw new IllegalArgumentException("Unequal pattern rows for " + title);
                for (int x=0; x<width; x++) {
                    if (row.get(x).isNull()) continue;
                    rows[y][x] = material(row.getString(x));
                    occupied = true;
                }
            }
            if (!occupied) throw new IllegalArgumentException("Empty pattern for " + title);
            return new Recipe(title,material(entry.getString("output")),!entry.getBoolean("hand",false),entry.getString("purpose"),rows,entry.getInt("amount",1));
        }

        private static int material(String name) {
            for (int i=1; i<BLOCK_NAMES.length; i++) if (BLOCK_NAMES[i].equals(name)) return i;
            throw new IllegalArgumentException("Unknown recipe material: " + name);
        }

        record Ingredient(int kind,int have,int need) {
            boolean enough() { return have>=need; }
            String counts() { return have+"/"+need; }
        }

        List<Ingredient> ingredients(FieldBag bag) {
            var result=new ArrayList<Ingredient>();
            for (int i=1;i<cost.length;i++) if (cost[i]>0) {
                int have=bag.count(i);
                for (int token:bag.cells) if ((token>>>8)==i) have+=token&255;
                result.add(new Ingredient(i,have,cost[i]));
            }
            return result;
        }
        boolean matches(int[] grid,int edge) {
            for (int oy=0;oy<=edge-rows.length;oy++) for (int ox=0;ox<=edge-rows[0].length;ox++) {
                boolean match=true;
                for (int y=0;y<edge;y++) for (int x=0;x<edge;x++) {
                    int dx=x-ox, dy=y-oy;
                    int want=dy>=0 && dy<rows.length && dx>=0 && dx<rows[0].length ? rows[dy][dx] : 0;
                    if (grid[y*edge+x]!=want) match=false;
                }
                if (match) return true;
            }
            return false;
        }
        String blockedReason(TripWorld w) { return blockedReason(w,false); }

        String blockedReason(TripWorld w,boolean staged) {
            if (!supportedMaterials(w)) return "Unavailable in this world";
            if (edgeUpgrade()>0 && (!FieldBag.edged(w.bag.kind[w.hand]) || w.edgeTier()!=edgeUpgrade()-1))
                return this==IRON_EDGE?"Equip a basic axe or spade":"Equip an iron axe or spade";
            if (output!=BUCKET && output!=STICK && output!=SKIFF && output>w.materialLimit() && output>=SPEAR) return "Needs a newer world";
            if (output==BANNER && !w.meadow.frontier.vaults.get(0).repaired) return "Repair the village dye works";
            if (Workshop.machine(output) && w.version<SETTLEMENT) return "Needs a settlement world";
            if (this==BOWL && w.version<GARDENS) return "Needs a new garden world";
            if (gear.contains(this) && w.version<CAMP) return "New expeditions only";
            if (this==SHIELD && w.shield>0) return "Shield equipped";
            int part=armor.indexOf(this);
            if(part>=0 && w.stage.armor[part%3]>=0 && w.stage.tier[part%3]>=part/3)
                return "Already own equal or stronger armor";
            if (this==DEEP && (w.selected==IRON_PICK || !w.copperPick || w.stage.cobalt || w.selected==FieldBag.SWIFT)) return "Needs copper pick";
            if (!w.beltTools && (this==AXE && w.stage.uses[1]>=0 || this==SPADE && w.stage.uses[2]>=0)) return "Already equipped";
            if (this==MEND && w.stage.repairPart()<0 && (w.stage.tool==0 || w.stage.uses[w.stage.tool]==64)) return "Equip a worn axe or spade";
            if (smelting()) return "Use a furnace";
            if (output!=BUCKET && output!=STICK && output!=SKIFF && output>=BED && w.version<CAMP) return "New expeditions only";
            if (output!=BUCKET && output!=STICK && output!=SKIFF && output>=SAND && w.version<EXPANSION) return "New expeditions only";
            if ((this==FIRE || cooking()) && w.version<HOMESTEAD) return "New expeditions only";
            if (woodcraft() && w.version<GROVES) return "Needs alder groves";
            if (this==UPGRADE && (w.version<ORES || !w.pick)) return "Need flint pick";
            if (this==UPGRADE && w.copperPick) return "Already upgraded";
            if ((this==LIGHT || this==LEGACY_LIGHT) && w.version<2) return "Expeditions only";
            if (this==PICK && (w.version<2 || !w.beltTools && w.pick)) return "Pick unavailable";
            if (this==SHARPEN && !w.pick) return "Craft a pick first";
            if (this==SHARPEN && w.pickWear==0) return "Already sharp";
            if (!w.beltTools && this==CHISEL && w.chiselUses>=0) return "Already crafted";
            if (this==REPAIR && w.chiselUses<0) return "Craft the chisel first";
            if (this==REPAIR && w.chiselUses==CHISEL_USES) return "Already at full condition";
            if (staged) {
                // Grid ingredients are already outside the pack. Reserve space for
                // the complete meal stack, including any bowls still on the cursor.
                if (w.bag.staged() && cooking() && nutrition(output)>0) {
                    var pack=new FieldBag();
                    pack.copyFrom(w.bag);
                    int need=amount+(pack.held==output ? pack.amount : 0);
                    if (pack.add(output,need)!=need) return "Pack full";
                }
                return "";
            }
            for (int k=1;k<cost.length;k++) {
                int missing=cost[k]-w.bag.count(k);
                if (missing>0) return "Need "+missing+" more "+BLOCK_NAMES[k].toLowerCase(Locale.ROOT);
            }
            var after=trial(w);
            if (after==null) return "Pack full";
            if (cooking() && nutrition(output)>0 && after.held==output
                    && after.add(output,after.amount)!=after.amount) return "Pack full";
            return "";
        }
        int units() { return FieldBag.gear(output)?FieldBag.limit(output):amount; }
        FieldBag trial(TripWorld w) {
            var result=new FieldBag();
            result.copyFrom(w.bag);
            for (int k=1;k<cost.length;k++) if (cost[k]>0) result.take(k,cost[k],w.hand);
            return output==0 || result.add(output,units())==units() ? result : null;
        }
    }

    void craft(int id,Cell station,Recipe recipe) {
        if (id<=lastIntent) return;
        lastIntent=id;
        applyRecipe(station,recipe);
    }

    boolean applyRecipe(Cell station,Recipe recipe) {
        if (bag.amount!=0) return false;
        int at=station==null ? 0 : tile(station);
        if (recipe.cooking()!=(at==CAMPFIRE) || (recipe.bench && !recipe.cooking() && at!=BENCH)
                || !recipe.blockedReason(this).isEmpty()) return false;
        bag.copyFrom(recipe.trial(this));
        finishRecipe(recipe);
        return true;
    }

    // One intent, one recipe and one source. Only commit complete yields.
    boolean craftAll(Cell station,Recipe recipe,boolean manual) {
        if (bag.amount!=0 || manual!=bag.staged()) return false;
        if (recipe.output==0) return takeResult(station,recipe,manual);
        int at=station==null?0:tile(station),edge=station==null?2:3;
        if (station!=null && at!=BENCH && at!=CAMPFIRE || recipe.cooking()!=(at==CAMPFIRE)
                || recipe.bench && station==null || !recipe.blockedReason(this,true).isEmpty()) return false;
        int limit=manual?FieldBag.LIMIT:FieldBag.SIZE*FieldBag.LIMIT;
        if (!manual) for (int k=1;k<recipe.cost.length;k++) if (recipe.cost[k]>0)
            limit=Math.min(limit,bag.count(k)/recipe.cost[k]);
        var trial=new FieldBag();
        boolean made=false;
        for (int n=0;n<limit;n++) {
            trial.copyFrom(bag);
            if (manual) {
                if (!recipe.matches(trial.pattern(edge),edge)) break;
                debitCells(trial,edge);
            } else {
                for (int k=1;k<recipe.cost.length;k++) if (recipe.cost[k]>0) trial.take(k,recipe.cost[k],hand);
            }
            if (trial.addFrom(recipe.output,recipe.units(),FieldBag.QUICK)!=recipe.units()) break;
            bag.copyFrom(trial);
            made=true;
        }
        if (made) { finishRecipe(recipe); selectSlot(hand); }
        return made;
    }

    private static void debitCells(FieldBag pack,int edge) {
        for (int i=0;i<edge*edge;i++) {
            int token=pack.cells[i];
            if (token!=0) pack.cells[i]=(token&255)==1 ? 0 : token-1;
        }
    }

    // Validate the station and real cell contents before debiting either source.
    boolean takeResult(Cell station,Recipe recipe,boolean manual) {
        int at=station==null ? 0 : tile(station);
        int edge=station==null ? 2 : 3;
        if (station!=null && at!=BENCH && at!=CAMPFIRE) return false;
        if (recipe.cooking()!=(at==CAMPFIRE) || recipe.bench && station==null
                || manual!=bag.staged() || !recipe.blockedReason(this,manual).isEmpty()) return false;
        if (bag.amount>0 && (FieldBag.gear(recipe.output) || bag.held!=recipe.output || bag.amount+recipe.amount>FieldBag.LIMIT)) return false;
        if (manual) {
            if (!recipe.matches(bag.pattern(edge),edge)) return false;
            debitCells(bag,edge);
        } else {
            for (int k=1;k<recipe.cost.length;k++) if (recipe.cost[k]>0) bag.take(k,recipe.cost[k],hand);
        }
        if (recipe.output!=0) {
            bag.held=recipe.output; bag.amount+=recipe.units(); bag.source=-1;
        }
        finishRecipe(recipe);
        selectSlot(hand);
        return true;
    }

    private void finishRecipe(Recipe recipe) {
        if (beltTools) {
            if(recipe.edgeUpgrade()>0) {
                bag.quantity[hand]=(recipe.edgeUpgrade()+1)*64;
                selectSlot(hand);
                stage.notice=toolName()+" ready";
                return;
            }
            int k=recipe==Recipe.PICK?FieldBag.PICK:recipe==Recipe.AXE?FieldBag.AXE:
                recipe==Recipe.SPADE?FieldBag.SPADE:recipe==Recipe.CHISEL?FieldBag.CHISEL:
                recipe==Recipe.SHIELD?FieldBag.SHIELD:0;
            if (k!=0) { giveGear(k,FieldBag.limit(k)); selectSlot(hand); return; }
            if (recipe==Recipe.DEEP || recipe==Recipe.UPGRADE || recipe==Recipe.SHARPEN ||
                recipe==Recipe.REPAIR || recipe==Recipe.MEND && stage.repairPart()<0) {
                if (recipe==Recipe.DEEP) bag.kind[hand]=FieldBag.COBALT;
                if (recipe==Recipe.UPGRADE) bag.kind[hand]=FieldBag.COPPER;
                bag.quantity[hand]=64*edgeTier()+FieldBag.limit(bag.kind[hand]);
                selectSlot(hand); return;
            }
        }
        if (recipe==Recipe.SHIELD) shield=8;
        if (Recipe.armor.contains(recipe)) {
            int part=Recipe.armor.indexOf(recipe),i=part%3;
            stage.tier[i]=part/3;
            stage.armor[i]=StageE.capacity(stage.tier[i]); stage.worn|=1<<i;
        }
        if (recipe==Recipe.MEND && stage.repairPart()>=0) { int i=stage.repairPart(); stage.armor[i]=StageE.capacity(stage.tier[i]); return; }
        if (recipe==Recipe.DEEP) { stage.cobalt=true; pickWear=0; }
        if (recipe==Recipe.DEEP || recipe==Recipe.UPGRADE || recipe==Recipe.CHISEL) stage.tool=0;
        if (recipe==Recipe.DEEP || recipe==Recipe.AXE || recipe==Recipe.SPADE) chiselEquipped=false;
        if (recipe==Recipe.AXE || recipe==Recipe.SPADE) stage.tool=recipe==Recipe.AXE ? 1 : 2;
        if (recipe==Recipe.AXE || recipe==Recipe.SPADE || recipe==Recipe.MEND) stage.uses[stage.tool]=64;
        if (recipe==Recipe.UPGRADE) { copperPick=true; chiselEquipped=false; }
        if (recipe==Recipe.PICK) pick=true;
        if (recipe==Recipe.PICK || recipe==Recipe.UPGRADE || recipe==Recipe.SHARPEN) pickWear=0;
        if (recipe==Recipe.MASON || recipe==Recipe.CUT) milestone=1;
        if (recipe==Recipe.CHISEL || recipe==Recipe.REPAIR) { chiselUses=CHISEL_USES; chiselEquipped=true; }
    }

    void dropHeld(boolean all) {
        int k=bag.kind[hand];
        if (k==0) return;
        int count=all || FieldBag.gear(k)?bag.quantity[hand]:1;
        var c=new Cell(floor(x),floor(y),floor(z));
        if (!inside(c) || tile(c)!=0) return;
        var combat=meadow.combat;
        if (FieldBag.gear(k) && combat.loot.containsKey(c) && combat.loot.get(c)[k]!=0) {
            stage.notice="Move to drop another tool"; return;
        }
        combat.drop(x,y,z,k,count);
        combat.waitUntil=meadow.ticks+45;
        bag.take(k,count,hand);
        selectSlot(hand);
    }
    boolean beltTools;
    private boolean legacyEquipment;
    void preserveEquipmentSave(Path path) throws IOException {
        if (!beltTools || !legacyEquipment || Files.notExists(path) || Files.size(path)==0) return;
        Path backup=path.resolveSibling(path.getFileName()+".before-tools");
        if (Files.notExists(backup)) {
            Path temp=Files.createTempFile(path.toAbsolutePath().getParent(),".equipment-",".tmp");
            try {
                Files.copy(path,temp,StandardCopyOption.REPLACE_EXISTING);
                Files.move(temp,backup);
            } finally { Files.deleteIfExists(temp); }
        }
        legacyEquipment=false;
    }
    int offhand;
    final Map<Cell,List<Integer>> lostTools=new LinkedHashMap<>();

    void giveGear(int k,int uses) {
        if (uses<=0 || bag.add(k,uses)>0) return;
        var feet=new Cell(floor(x),floor(y),floor(z));
        lostTools.computeIfAbsent(feet,c->new ArrayList<>()).add(k*256+uses);
        stage.graves.computeIfAbsent(feet,c->new int[BLOCK_NAMES.length]);
    }
    void enableTools() {
        if (version<CAMP || beltTools) return;
        legacyEquipment=pick || chiselUses>=0 || stage.uses[1]>=0 || stage.uses[2]>=0 || shield>0;
        beltTools=true;
        if (pick) giveGear(stage.cobalt?FieldBag.COBALT:copperPick?FieldBag.COPPER:FieldBag.PICK,Math.max(1,pickRemaining()));
        if (chiselUses>=0) giveGear(FieldBag.CHISEL,Math.max(1,chiselUses));
        if (stage.uses[1]>=0) giveGear(FieldBag.AXE,Math.max(1,stage.uses[1]));
        if (stage.uses[2]>=0) giveGear(FieldBag.SPADE,Math.max(1,stage.uses[2]));
        if (shield>0) offhand=FieldBag.SHIELD*256+shield;
        selectSlot(hand);
    }
    void selectSlot(int slot) {
        hand=slot; selected=bag.kind[slot];
        if (!beltTools) return;
        stage.cobalt=selected==RUBY_PICK || selected==STAR_PICK || selected==FieldBag.COBALT || selected==FieldBag.BRACED;
        copperPick=stage.cobalt || selected==IRON_PICK || selected==FieldBag.COPPER || selected==FieldBag.SWIFT;
        pick=copperPick || selected==FieldBag.PICK;
        pickWear=pick?pickCapacity()-bag.quantity[slot]:0;
        chiselEquipped=selected==FieldBag.CHISEL;
        chiselUses=chiselEquipped?bag.quantity[slot]:-1;
        stage.tool=selected==FieldBag.AXE?1:selected==FieldBag.SPADE?2:0;
        stage.uses[1]=stage.tool==1?FieldBag.remaining(selected,bag.quantity[slot]):-1;
        stage.uses[2]=stage.tool==2?FieldBag.remaining(selected,bag.quantity[slot]):-1;
    }
    void cycleBelt() {
        for (int i=1;i<FieldBag.QUICK;i++) {
            int slot=(hand+i)%FieldBag.QUICK;
            if (FieldBag.gear(bag.kind[slot])) { selectSlot(slot); return; }
        }
    }
    void offhandClick() {
        int k=bag.held;
        if (!beltTools || k!=0 && k!=FieldBag.SHIELD && k!=TORCH && nutrition(k)==0) return;
        if (k!=0 && offhand!=0 && !FieldBag.gear(k) && !FieldBag.gear(offhand>>>8) && k!=(offhand>>>8)) {
            int previous=offhand;
            offhand=bag.pointer(); bag.held=previous>>>8; bag.amount=previous&255; bag.source=-1;
        } else offhand=bag.exchange(-1,offhand,false);
        guardTicks=0;
        shield=(offhand>>>8)==FieldBag.SHIELD?offhand&255:0;
    }
    boolean useOffhand(double yaw,Cell cell) { return useOffhand(yaw,cell,null); }
    boolean useOffhand(double yaw,Cell cell,Cell support) {
        int k=offhand>>>8;
        if (k==FieldBag.SHIELD) {
            if (guardTicks>0) { guardTicks=18; cooldown=72; guardYaw=yaw; }
            else raiseGuard(yaw);
            return guardTicks>0;
        }
        if (k==TORCH && cell==null || nutrition(k)>0 && food==FULL || offhand==0) return false;
        int old=bag.token(hand);
        bag.kind[hand]=k; bag.quantity[hand]=offhand&255;
        try {
            boolean ok=k==TORCH?place(cell,TORCH,yaw,false,support):nutrition(k)>0 && eat();
            offhand=bag.token(hand);
            return ok;
        } finally {
            bag.kind[hand]=old>>>8; bag.quantity[hand]=old&255;
            selectSlot(hand);
        }
    }

    void equip(int kind) {
        int i=bag.first(kind);
        if (i<0) return;
        if (i>=FieldBag.QUICK) { bag.swap(i,hand); i=hand; }
        selectSlot(i);
    }

    void depositSlot(int id,Cell box,int slot,boolean half) {
        if (id<=lastIntent) return;
        lastIntent=id;
        deposit(box,slot,half);
    }

    void deposit(Cell cell,int slot,boolean half) {
        var box=boxes.get(cell);
        if (box==null || slot<0 || bag.kind[slot]==0) return;
        int kind=bag.kind[slot], amount=bag.quantity[slot];
        if (half) amount=(amount+1)/2;
        amount=Math.min(amount,Integer.MAX_VALUE-box[kind]);
        bag.take(kind,amount,slot);
        box[kind]+=amount;
        chests.remove(cell);
    }

    void withdraw(Cell cell,int kind,boolean half) {
        int[] box=boxes.get(cell);
        if (box==null || kind==0) return;
        int amount=box[kind];
        if (half) amount=amount/2+amount%2;
        box[kind]-=bag.add(kind,amount);
        chests.remove(cell);
    }

    void collectAtFeet() {
        var feet = new Cell(floor(x),floor(y),floor(z));
        int[] pile=piles.get(feet);
        if (pile==null) return;
        for (int k=1;k<pile.length;k++) pile[k]-=bag.add(k,pile[k]);
        if (Arrays.stream(pile).allMatch(n->n==0)) piles.remove(feet);
    }

    private boolean grazerOccupies(Cell c) {
        var offset=grazerShift();
        double gx=grazerX()+offset.x(),gz=GRAZER_Z+offset.z();
        if (meadow.combat.dead(Frontier.GRAZER) || version < 2 || c.x+1<=gx-.8 || c.x>=gx+.8
            || c.z+1<=gz-.31 || c.z>=gz+.31) return false;
        return c.y == standingY(floor(grazerX()), floor(GRAZER_Z));
    }

    String miningHint(int kind) { return miningHint(kind,"T"); }
    String miningHint(int kind,String toolKey) {
        if (kind==FOUNDATION) return "Solid foundation.";
        if(version>=DEPTHS) {
            int rank=selected==STAR_PICK?6:selected==RUBY_PICK?5:stage.cobalt?4:selected==IRON_PICK?3:copperPick?2:pick?1:0;
            if(kind==STARSTEEL && rank<5) return "Needs a ruby pick";
            if(kind==RUBY && rank<4) return "Needs a cobalt pick";
            if((kind==GOLD || kind==COBALT) && rank<3) return "Needs an iron pick";
            if(kind==IRON && rank<2) return "Needs a copper pick";
        }
        if (kind==COBALT && !copperPick) return "Upgrade to a copper pick at a bench.";
        if (needsPick(kind) && (!pick || chiselEquipped || stage.tool!=0))
            return pick ? "Press "+toolKey+" to equip your pick." : "A flint pick is required.";
        if (kind==VEINSTONE && (!chiselEquipped || chiselUses<=0))
            return chiselUses==0 ? "Repair the chisel at a workbench." : "Equip a shale chisel to harvest veinstone.";
        return "";
    }

    static boolean storage(int kind) { return kind==BOX || kind==CABINET; }

    boolean onRope() {
        if (version<CAMP) return false;
        int bx=floor(x), bz=floor(z);
        return tile(new Cell(bx,floor(y-.01),bz))==ROPE || tile(new Cell(bx,floor(y),bz))==ROPE || tile(new Cell(bx,floor(y+.6),bz))==ROPE;
    }

    boolean usingRung(Cell c) {
        if (overlaps(c)) return true;
        if (floor(x)!=c.x || floor(z)!=c.z) return false;
        int feet=floor(y-.01);
        for (int by=c.y;by<=feet;by++)
            if (tile(new Cell(c.x,by,c.z))!=ROPE) return false;
        return c.y<=feet;
    }

    int ropeDirection(Cell c) {
        var top=Pieces.above(c);
        if (tile(top)==ROPE) return pieces.at(top);
        for (int s=0;s<4;s++) {
            int k=tile(StageE.end(c,s*Math.PI/2));
            if (k!=0 && k!=WOOD && k!=LEAVES && k!=TORCH && !Pieces.shaped(k)) return s;
        }
        return -1;
    }

    Cell placementCell(Cell hit,Cell previous,int material) {
        return material==ROPE && tile(hit)==ROPE ? StageE.offset(hit,0,-1,0) : previous;
    }

    // Decorative plants belong to the original surface. Player replacements never regrow them.
    int plantAt(Cell c) {
        if(version<WILDERNESS || c.y!=height(c.x,c.z) || tile(Pieces.above(c))!=0 ||
            version>=REGIONAL && edits.containsKey(c)) return 0;
        if(landscape.flower(c.x,c.z) && tile(c)==SOIL) return BLOSSOM;
        return landscape.at(c.x,c.z).region().equals("Swamp") && (c.x*37+c.z*13+seed&7)==0
            && (version<REGIONAL || tile(c)==SOIL || tile(c)==CLAY) ? RUSH : 0;
    }

    int miningMaterial(Cell cell,int kind) {
        if(version>=KARST && kind==STAIRS) {
            var part=pieces.builds.parts.get(cell);
            if(part!=null) return part.material();
        }
        if(kind!=WOOD || version<REGIONAL || edits.containsKey(cell)) return kind;
        return switch(landscape.at(cell.x,cell.z).region()) {
            case "Pine Forest" -> PINE;
            case "Swamp" -> WILLOW;
            default -> WOOD;
        };
    }

    private boolean collectSurface(Cell c,int kind) {
        if(version<REGIONAL || edits.containsKey(c)) return bag.add(kind,1)>0;
        if(kind==WOOD) return bag.add(miningMaterial(c,kind),1)>0;
        int plant=plantAt(c);
        if(plant==0) return bag.add(kind,1)>0;
        var trial=new FieldBag();
        trial.copyFrom(bag);
        if(trial.add(kind,1)==0 || trial.add(plant,1)==0) {
            stage.notice="Make room for block and plant";
            return false;
        }
        bag.copyFrom(trial);
        return true;
    }

    private void wearMiningTool(int kind) {
        if(!effective(kind)) return;
        if(kind==VEINSTONE) chiselUses--;
        else if(stage.tool!=0) stage.uses[stage.tool]--;
        else if(!dull()) pickWear++;
        if(!beltTools) return;
        if(FieldBag.remaining(selected,bag.quantity[hand])==1) {
            bag.kind[hand]=0;
            bag.quantity[hand]=0;
            stage.notice="Tool broke";
        } else bag.quantity[hand]--;
        selectSlot(hand);
    }

    void mine(Cell cell) {
        var part=pieces.builds.parts.get(cell);
        if(part!=null) {
            if(pieces.builds.remove(this,cell)) wearMiningTool(part.material());
            return;
        }
        if(version>=EXPANSION) for(int i=0;i<=4;i++) {
            Cell candidate=i==0?Pieces.above(cell):torchBase(cell,i);
            if(tile(candidate)==CHALK) {
                int code=pieces.at(candidate);
                if(torchBase(candidate,code<4?0:1+code%4).equals(cell)) {
                    stage.notice="Lift the chalk mark first";
                    return;
                }
            }
            if(tile(candidate)==TORCH && torchBase(candidate,pieces.at(candidate)).equals(cell)) {
                stage.notice="Remove the torch first";
                return;
            }
        }
        if (meadow.freight.rails.containsKey(cell)) { stage.notice="Lift rail first"; return; }
        if (version>=CAMP) {
            if (tile(cell)==ROPE && (usingRung(cell) || tile(StageE.offset(cell,0,-1,0))==ROPE)) {
                stage.notice="Clear lower rungs and step off first"; return;
            }
            for (var d:Runoff.sides) {
                var n=StageE.offset(cell,d[0],0,d[1]);
                if (tile(n)==ROPE && tile(Pieces.above(n))!=ROPE && StageE.end(n,pieces.at(n)*Math.PI/2).equals(cell)) {
                    stage.notice="Remove the ladder first"; return;
                }
            }
        }
        for (var d:Runoff.sides) {
            var n=StageE.offset(cell,d[0],0,d[1]);
            if (tile(n)==SHELF && StageE.end(n,pieces.at(n)*Math.PI/2).equals(cell)) {
                stage.notice="Remove the shelf first"; return;
            }
        }
        if ((tile(cell)==CABINET || tile(cell)==BOX && beltTools && java.util.stream.IntStream.range(FieldBag.PICK,BLOCK_NAMES.length).anyMatch(k->FieldBag.gear(k) && boxes.get(cell)[k]>0)) && Arrays.stream(boxes.get(cell)).anyMatch(q->q>0)) {
            stage.notice="Empty the cabinet first"; return;
        }
        int kind = tile(cell);
        if (kind==MILL && meadow.workshop.jobs.containsKey(cell)) {
            stage.notice="Finish the mill batch first"; return;
        }
        if (kind==0 || cell.y==minY || !miningHint(kind).isEmpty()) return;
        if(kind>=SUPPLIES && kind<=RELIQUARY) {
            var site=outposts.at(this,cell.x,cell.z);
            if(site!=null && site.cache().equals(cell)) {
                if(outposts.claim(this,site)) setTile(cell,0);
            } else {
                var gallery=caves.region(cell.x,cell.z).site;
                if(gallery!=null && gallery.claim(this,cell,kind)) setTile(cell,0);
            }
            return;
        }
        if (kind==FURNACE) {
            var f=stage.land.furnaces.get(cell);
            if (f!=null && (!f.empty() || f.heat!=0)) { stage.notice="Empty the furnace and vent heat first"; return; }
        }
        if (kind==SLAB && pieces.at(cell)==Pieces.TOP) {
            var trial=new FieldBag();
            trial.copyFrom(bag);
            if (trial.add(kind,2)!=2) return;
            bag.copyFrom(trial);
        } else if (!collectSurface(cell,kind)) return;
        if (kind==BED) {
            var end=stage.partner(cell);
            stage.land.ready.remove(stage.land.beds.remove(cell));
            if (end!=null) { stage.land.beds.remove(end); setTile(end,0); }
        }
        if (kind==DOOR) setTile(pieces.other(cell),0);
        wearMiningTool(version>=KARST?miningMaterial(cell,kind):kind);
        if(version>=KARST && kind==WOOD) pieces.dynamics.cut(this,cell);
        setTile(cell, 0);
        stage.land.furnaces.remove(cell);
        stage.land.labels.remove(cell);
        chests.remove(cell);
        spill(cell, boxes.remove(cell));
        spill(cell, piles.remove(new Cell(cell.x,cell.y+1,cell.z)));
    }

    void act(int id, String action, Cell cell) {
        if (id <= lastIntent) return;
        lastIntent = id;
        switch (action) {
            case "mine" -> mine(cell);
            case "craftBench" -> applyRecipe(null,version>=GROVES?Recipe.TABLE:Recipe.LEGACY_TABLE);
            case "switchTool" -> {
                if (beltTools) cycleBelt();
                else stage.cycle(this);
            }
            case "drop", "dropStack" -> {
                if (beltTools && FieldBag.gear(selected)) { dropHeld(true); return; }
                Cell feet = new Cell(floor(x),floor(y),floor(z));
                if (!inside(feet) || tile(feet) != 0 || bag.count(selected) == 0) return;
                int[] items = new int[BLOCK_NAMES.length];
                items[selected] = action.equals("drop") ? 1 : bag.quantity[bag.kind[hand]==selected ? hand : bag.first(selected)];
                bag.take(selected,items[selected],hand);
                spill(feet, items);
            }
            case "collect" -> { stage.recover(this); collectAtFeet(); }
            case "deposit", "depositHalf" -> deposit(cell,bag.kind[hand]==selected ? hand : bag.first(selected),action.endsWith("Half"));
            case "withdraw", "withdrawHalf" -> withdraw(cell,selected,action.endsWith("Half"));
            case "upgrade" -> applyRecipe(null,Recipe.PICK);
            case "craft" -> applyRecipe(null,Recipe.MASON);
            case "place" -> place(cell,selected);
            default -> throw new IllegalArgumentException(action);
        }
    }
    boolean place(Cell cell,int material) { return place(cell,material,0,false); }

    boolean place(Cell cell,int material,double yaw,boolean upper) {
        return place(cell,material,yaw,upper,null);
    }

    static Cell torchBase(Cell cell,int mount) {
        return mount==0?Runoff.shift(cell,0,-1,0):StageE.end(cell,(mount-1)*Math.PI/2);
    }

    int mount(Cell cell,Cell support) {
        for(int i=0;i<=4;i++) {
            Cell base=torchBase(cell,i);
            if(support!=null && !support.equals(base)) continue;
            int k=tile(base);
            if(k!=0 && k!=TORCH && k!=CHALK && !Pieces.shaped(k)) return i;
        }
        return -1;
    }

    boolean place(Cell cell,int material,double yaw,boolean upper,Cell supportCell) {
        if(cell==null) return false;
        int mount=(material==TORCH || material==CHALK) && version>=EXPANSION?mount(cell,supportCell):0;
        if(mount<0) { stage.notice="Attach to a floor or wall"; return false; }
        if(cell!=null) for(var h:meadow.skiffs)
            if(Math.abs(cell.x()+.5-h.x)<1.28 && Math.abs(cell.z()+.5-h.z)<1.28 &&
                    cell.y()+1>h.y-.16 && cell.y()<h.y+.44) return false;
        if (cell!=null && meadow.freight.rails.containsKey(StageE.offset(cell,0,-1,0))) return false;
        var top=Pieces.above(cell);
        if (material==ROPE && ropeDirection(cell)<0) { stage.notice="Anchor to a solid wall"; return false; }
        if (material==SHELF) {
            int support=tile(StageE.end(cell,yaw));
            if (support==0 || Pieces.shaped(support) || support==TORCH) return false;
        }
        if (material==DOOR && (!inside(top) || tile(top)!=0 || piles.containsKey(top)
                || overlaps(top) || meadow.occupied(top) || grazerOccupies(top))) return false;
        if (material==BED && (!StageE.clear(this,cell) || !StageE.clear(this,StageE.end(cell,yaw))
                || overlaps(StageE.end(cell,yaw)))) return false;
        if (material<=0 || (material>LAMP && !(version>=REGIONAL && (material==ROSE_PANEL || material==RUSH_PANEL)) && !(version>=UNDERGROUND && (material>=CRYSTAL && material<=FISSURE || material==CHALK)) && !(version>=DEPTHS && material==LANTERN) && !(version>=PASTURES && (material==RUG || material==BANNER || material==FLOWER)) && !(version>=SETTLEMENT && Workshop.machine(material)) && !(version>=CAMP && (material==STAR || material==ROPE || material==BED || material==FURNACE || material==CLAY || material==SLATE || material==TILE || material>=CHAIR && material<=CABINET)) && !(version>=EXPANSION && material>=SAND && material<=SLAB) && !(version>=HOMESTEAD && material==CAMPFIRE)) || bag.count(material)==0 || !inside(cell) || tile(cell)!=0 ||
                piles.containsKey(cell) || overlaps(cell) || meadow.occupied(cell) || grazerOccupies(cell)) return false;
        var below=new Cell(cell.x,cell.y-1,cell.z);
        var patch=meadow.patches.get(below);
        if (patch!=null && meadow.stage(patch)!=0) return false;
        meadow.patches.remove(below);
        setTile(cell,material);
        if(material==CHALK) {
            // Floor states follow yaw. Each wall has a separate up and down state.
            int state=mount==0?Freight.facing(yaw):mount+3+(crouched?4:0);
            pieces.state.put(cell,state);
        }
        if(material==TORCH && mount!=0) pieces.state.put(cell,mount);
        if (Pieces.shaped(material)) {
            int s=material==ROPE?ropeDirection(cell):material==SLAB?(upper?Pieces.OPEN:0):Math.floorMod((int)Math.round(yaw*2/Math.PI),4);
            pieces.state.put(cell,s);
            if (material==DOOR) {
                setTile(top,material);
                pieces.state.put(top,s|Pieces.TOP);
            }
        }
        if (material==FURNACE) stage.land.furnaces.put(cell,new StageE.Furnace());
        if (material==BED) {
            var end=StageE.end(cell,yaw);
            setTile(end,BED);
            pieces.state.put(end,pieces.at(cell));
            long id=UUID.randomUUID().getLeastSignificantBits() | 1;
            stage.land.beds.put(cell,id); stage.land.beds.put(end,id);
        }
        if (storage(material)) boxes.put(cell,new int[BLOCK_NAMES.length]);
        if (material>=CHAIR && material<=CABINET) stage.credit(3);
        bag.take(material,1,hand);
        return true;
    }

    int[] inventory() { return new int[]{bag.count(AMBER), bag.count(MASONRY), milestone}; }

    private void spill(Cell at, int[] items) {
        if (items == null || Arrays.stream(items).allMatch(n -> n == 0)) return;
        int h = at.y;
        while (h > minY && tile(new Cell(at.x,h-1,at.z)) == 0) h--;
        int[] pile = piles.computeIfAbsent(new Cell(at.x,h,at.z), ignored -> new int[BLOCK_NAMES.length]);
        for (int i=1; i<items.length; i++) pile[i] += items[i];
    }

    int storageLimit() { return version>=PASTURES?materialLimit():version>=HOMESTEAD?SKIFF:version>=GROVES?STICK:materialLimit(); }
    int materialLimit() {
        if(version>=KARST) return PIE;
        return version>=CAMP && beltTools || version>=PASTURES ? (version>=REGIONAL?RUSH_PANEL:version>=UNDERGROUND?CHALK:version>=DEPTHS?STAR_BAR:BELL) : version>=VAULTS ? PUMP : version>=SETTLEMENT ? MILL : version>=GARDENS ? SQUASH_MEAL : version>=CAMP ? STAR : version>=EXPANSION ? SLAB : version>=HOMESTEAD ? ROAST : version>=ORES ? LAMP : TORCH; }

    static int readLimit(DataInput in) throws IOException {
        int limit=in.readUnsignedByte();
        if (limit<COBALT || limit>=BLOCK_NAMES.length) throw new IOException("Unknown material catalog");
        return limit;
    }

    void writeStacks(DataOutputStream out, Map<Cell,int[]> locations) throws IOException {
        out.writeInt(locations.size());
        for (var entry : locations.entrySet()) {
            var c = entry.getKey();
            out.writeInt(c.x); out.writeInt(c.y); out.writeInt(c.z);
            for (int i=1; i<=storageLimit(); i++) out.writeInt(entry.getValue()[i]);
        }
    }

    boolean completeStorage() {
        for (var e:edits.entrySet()) if (storage(e.getValue()) && !boxes.containsKey(e.getKey())) return false;
        for (var c:stage.sites.keySet()) if (tile(c)==BOX && !boxes.containsKey(c)) return false;
        return true;
    }

    void readStacks(DataInputStream in, Map<Cell,int[]> locations, int expectedTile, int lastKind) throws IOException {
        int count = in.readInt();
        if (count < 0) throw new IOException("Invalid location count");
        for (int n=0; n<count; n++) {
            var c = new Cell(in.readInt(),in.readInt(),in.readInt());
            if (!inside(c) || (expectedTile==BOX?!storage(tile(c)):tile(c)!=expectedTile) || locations.containsKey(c)) throw new IOException("Invalid storage location");
            int[] items = new int[BLOCK_NAMES.length];
            for (int i=1; i<=lastKind; i++) {
                items[i] = in.readInt();
                if (items[i] < 0) throw new IOException("Negative item count");
            }
            locations.put(c,items);
        }
    }

    void save(Path path, Runnable beforeCommit) throws IOException {
        preserveEquipmentSave(path);
        Path staged = path.resolveSibling(path.getFileName() + ".tmp");
        try (var file = new FileOutputStream(staged.toFile()); var out = new DataOutputStream(file)) {
            out.writeInt(version<WATERWAYS ? (hasRules()?19:18) : (hasRules()?23:20)); out.writeInt(seed); out.writeInt(version);
            if (hasRules()) rules().write(out);
            if (version>=ORES) out.writeByte(storageLimit());
            out.writeDouble(x); out.writeDouble(y); out.writeDouble(z);
            for (int n : inventory()) out.writeInt(n);
            out.writeInt(lastIntent);
            out.writeInt(edits.size());
            for (var edit : edits.entrySet()) {
                Cell c = edit.getKey();
                out.writeInt(c.x); out.writeInt(c.y); out.writeInt(c.z); out.writeInt(edit.getValue());
            }
            if (version >= 2) {
                out.writeInt(health); out.writeInt(graceTicks); out.writeInt(grazerPhase);
                out.writeInt(bag.count(FLINT)); out.writeBoolean(pick); out.writeInt(bag.count(RIDGEGLASS));
            }
            out.writeInt(bag.count(SOIL)); out.writeInt(bag.count(SHALE)); out.writeInt(selected);
            out.writeInt(bag.count(BOX));
            writeStacks(out,boxes); writeStacks(out,piles);
            out.writeInt(bag.count(BENCH)); out.writeInt(bag.count(VEINSTONE));
            out.writeInt(chiselUses); out.writeBoolean(chiselEquipped);
            out.writeInt(bag.count(TRAIL_MARKER));
            out.writeInt(bag.count(STONE));
            out.writeInt(bag.count(TORCH));
            if (version>=ORES) {
                out.writeBoolean(copperPick);
                for (int k=COPPER;k<=storageLimit();k++) out.writeInt(bag.count(k));
            }
            writeChests(out); out.writeLong(bag.locks); bag.writeGrid(out); bag.writePointer(out); out.writeByte(hand); bag.write(out);
            out.writeInt(timeOfDay);
            if (version>=WATERWAYS) { writeFood(out); out.writeShort(recoveryTicks); }
            if (version>=CAMP) out.writeBoolean(stage.cobalt);
            out.writeByte(pickWear);
            if (version>=HOMESTEAD) meadow.write(out);
            if (version>=EXPANSION) { pieces.write(out); runoff.write(out); storm.write(out); if(version>=TripWorld.WILDS) caves.write(out); survey.write(out); }
            if (hasRules()) { stage.land.write(out); stage.write(out); if (version>=WATERWAYS) { writeGuard(out); stage.writeRestored(out,false); } }
            if(version>=WATERWAYS && version<EXPANSION && runoff.hasChanges()) runoff.write(out);
            file.getFD().sync();
        }
        beforeCommit.run();
        Files.move(staged, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
    static int soloGenerator(Path path) throws IOException {
        if (Files.notExists(path)) return CURRENT;
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            in.readInt(); // load checks format and seed before applying edits
            in.readInt();
            int generator = in.readInt();
            if (generator != 2 && (generator < WILD || generator > CURRENT)) throw new IOException("Unknown solo generator");
            return generator;
        }
    }

    void load(Path path) throws IOException {
        try (var in = new DataInputStream(Files.newInputStream(path))) {
            int[] stacks=new int[BLOCK_NAMES.length];
            int format = in.readInt();
            if (format < 1 || format > 23 || (format == 2 && version != 2) || in.readInt() != seed || in.readInt() != version)
                throw new IOException("Save header differs from fixture");
            boolean recovery=format>=20;
            boolean restored=format==23;
            boolean guard=restored || format==22;
            boolean withRules=format==19 || format==21 || guard;
            managedRules=withRules || path.endsWith("world.save") || path.getFileName().toString().startsWith("ridge-");
            if (withRules) stage.land.rules=WorldRules.read(in);
            // Format 13 extends the generator-specific layout with one wear byte.
            boolean locks=format>=18, grid=format>=17, ordered=format>=16, pointer=format>=15, wide=format>=14, hasWear=format>=13;
            if (hasWear) format=version>=WATERWAYS ? 12 : version>=ORES ? 11 : 10;
            int lastKind = format >= 11 ? readLimit(in) : format >= 10 ? TORCH : format >= 8 ? STONE : format >= 7 ? TRAIL_MARKER : format >= 5 ? VEINSTONE : format == 4 ? BOX : RIDGEGLASS;
            x = in.readDouble(); y = in.readDouble(); z = in.readDouble();
            stacks[AMBER] = in.readInt(); stacks[MASONRY] = in.readInt(); milestone = in.readInt();
            lastIntent = in.readInt();
            edits.clear();
            runoff=new Runoff();
            meadow.workshop.machines.clear();
            if (meadow.frontier.pasture!=null) {
                meadow.frontier.pasture.flowers.clear();
                meadow.frontier.pasture.flower=null;
            }
            int count = in.readInt();
            if (count < 0) throw new IOException("Invalid edit count");
            for (int i = 0; i < count; i++) {
                var cell = new Cell(in.readInt(), in.readInt(), in.readInt());
                int kind = in.readInt();
                if (!inside(cell) || cell.y==minY || kind < 0 || kind > lastKind) throw new IOException("Invalid saved block");
                edits.put(cell, kind);
                if (version>=SETTLEMENT) meadow.workshop.edit(cell,kind);
                if (meadow.frontier.pasture!=null) meadow.frontier.pasture.edit(cell,kind);
            }
            health = MAX_HEALTH;
            grazerPhase = graceTicks = stacks[FLINT] = stacks[RIDGEGLASS] = 0;
            pick = false;
            if (format >= 2 && version >= 2) {
                health = in.readInt(); graceTicks = in.readInt(); grazerPhase = in.readInt();
                stacks[FLINT] = in.readInt(); pick = in.readBoolean(); stacks[RIDGEGLASS] = in.readInt();
                if (health < 1 || health > MAX_HEALTH || graceTicks < 0 || graceTicks > 180
                    || grazerPhase < 0 || grazerPhase >= 480 || stacks[FLINT] < 0 || stacks[RIDGEGLASS] < 0)
                    throw new IOException("Invalid survival state");
            }
            stacks[SOIL] = stacks[SHALE] = 0;
            selected = MASONRY;
            if (format >= 3) {
                stacks[SOIL] = in.readInt(); stacks[SHALE] = in.readInt(); selected = in.readInt();
                if (selected < (format>=6 ? 0 : SOIL) || selected > lastKind || stacks[SOIL] < 0 || stacks[SHALE] < 0)
                    throw new IOException("Invalid building inventory");
            }
            boxes.clear(); piles.clear(); stacks[BOX] = 0;
            if (format >= 4) {
                stacks[BOX] = in.readInt();
                if (stacks[BOX] < 0) throw new IOException("Negative box count");
                readStacks(in,boxes,BOX,lastKind); readStacks(in,piles,0,lastKind);
                if (!completeStorage())
                    throw new IOException("Missing box inventory");
            }
            stacks[BENCH] = stacks[VEINSTONE] = 0; chiselUses = -1; chiselEquipped = false;
            if (format >= 5) {
                stacks[BENCH] = in.readInt(); stacks[VEINSTONE] = in.readInt();
                chiselUses = in.readInt(); chiselEquipped = in.readBoolean();
                if (stacks[BENCH]<0 || stacks[VEINSTONE]<0 || chiselUses < -1 || chiselUses > CHISEL_USES
                    || (chiselEquipped && chiselUses < 0)) throw new IOException("Invalid workbench inventory");
            }
            if (format >= 7) stacks[TRAIL_MARKER] = in.readInt();
            if (format >= 8) stacks[STONE] = in.readInt();
            if (format >= 10) stacks[TORCH] = in.readInt();
            copperPick = format>=11 && in.readBoolean();
            if (copperPick && !pick) throw new IOException("Missing base pick");
            for (int k=COPPER;k<=lastKind;k++) stacks[k]=in.readInt();
            if (Arrays.stream(stacks).anyMatch(n->n<0)) throw new IOException("Negative pack count");
            var loaded=new FieldBag();
            if (format>=6) {
                chests.clear();
                if (ordered) readChests(in);
                if (locks) loaded.readLocks(in);
                if (grid) loaded.readGrid(in);
                if (pointer) loaded.readPointer(in);
                hand=in.readUnsignedByte();
                loaded.read(in,wide ? FieldBag.SIZE : FieldBag.LEGACY);
                if (hand>=FieldBag.QUICK || !Arrays.equals(loaded.totals(),stacks)) throw new IOException("Inconsistent pack");
            } else {
                int[] overflow=new int[BLOCK_NAMES.length];
                for (int k=1;k<stacks.length;k++) overflow[k]=stacks[k]-loaded.add(k,stacks[k]);
                if (Arrays.stream(overflow).anyMatch(n->n>0)) {
                    var feet=new Cell(floor(x),floor(y),floor(z));
                    while (inside(feet) && (tile(feet)!=0 || piles.containsKey(feet)))
                        feet=new Cell(feet.x,feet.y+1,feet.z);
                    if (!inside(feet)) throw new IOException("No space for legacy overflow");
                    piles.put(feet,overflow);
                }
                int slot=loaded.first(selected);
                hand=slot<0 ? 0 : Math.min(slot,FieldBag.QUICK-1);
                if (slot>=FieldBag.QUICK) loaded.swap(hand,slot);
            }
            timeOfDay = format>=9 ? readTime(in) : MORNING;
            if (format>=12) readFood(in);
            if (recovery) readRecovery(in); else recoveryTicks=0;
            if (hasWear) readWear(in); else pickWear=0;
            if (version>=HOMESTEAD) meadow.read(in,this);
            if (version>=EXPANSION) { pieces.read(in,this); runoff.read(in,this); storm.read(in,this); if(this.version>=TripWorld.WILDS) this.caves.read(in); survey.read(in,this); }
            if (withRules) { stage.land.read(in,this); stage.read(in,this); }
            if (guard) readGuard(in); else shield=guardTicks=cooldown=0;
            if (restored) stage.readRestored(in,this); else stage.land.restored.clear();
            if(version>=WATERWAYS && version<EXPANSION && in.available()>0) runoff.read(in,this);
            loaded.closeGrid();
            bag.copyFrom(loaded);
            if (beltTools) selectSlot(hand);
            if (in.read() != -1) throw new IOException("Unexpected trailing data");
            recoverBedPosition();
            crouched = blocked(x, y, z, 1.8);
        }
    }
}
