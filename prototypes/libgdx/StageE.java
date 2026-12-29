import java.io.*;
import java.util.*;

/** Shared simulation and per-seat progress for new expeditions. */
final class StageE {
    boolean running;
    Land land=new Land();
    final Map<TripWorld.Cell,Integer> terrain=new HashMap<>();
    final Map<TripWorld.Cell,String> sites=new LinkedHashMap<>();
    final Set<TripWorld.Cell> visited=new HashSet<>();

    // Separate candidate bands leave a guaranteed margin between footprints.
    void generate(TripWorld w) {
        var random=new Random(w.seed*37L+911);
        for (int row=-3;row<=3;row++) for (int col=-3;col<=3;col++) {
            if (row==0) continue;
            int type=Math.floorMod(row+col,3);
            for (int attempt=0;attempt<80;attempt++) {
                int x=col*132+random.nextInt(-45,46), z=row*132+random.nextInt(-45,46);
                int h=w.height(x,z);
                if (type==0 && h>10 || type==1 && h<14 || h<7 || h+7>w.maxY) continue;
                boolean flat=true;
                for (int i=-3;i<=3;i++) for (int j=-4;j<=3;j++)
                    if (Math.abs(w.height(x+i,z+j)-h)>1 || w.tile(new TripWorld.Cell(x+i,h+2,z+j))!=0) flat=false;
                if (!flat) continue;
                build(w,new TripWorld.Cell(x,h,z),type);
                break;
            }
        }
    }
    private void build(TripWorld w,TripWorld.Cell base,int type) {
        boolean vault=type==2;
        int floor=vault ? -4 : 0;
        int wall=type==0 ? TripWorld.PLANKS : TripWorld.MASONRY;
        for (int x=-3;x<=3;x++) for (int z=-3;z<=3;z++) {
            boolean edge=Math.abs(x)==3 || Math.abs(z)==3;
            terrain.put(offset(base,x,floor-1,z),TripWorld.STONE);
            terrain.put(offset(base,x,floor,z),wall);
            for (int y=1;y<=4;y++) {
                boolean entrance=z==-3 && Math.abs(x)<2;
                boolean corner=Math.abs(x)==3 && Math.abs(z)==3;
                int k=0;
                if (vault && (edge || y==4)) k=TripWorld.SLATE;
                if (!vault && edge && !entrance && (corner || y==1 || type==1 && y<=3 && x!=0 && z!=0)) k=wall;
                if (type==0 && y==4 && x<=0) k=TripWorld.PLANKS;
                if (type==1 && y==4 && corner) k=TripWorld.GLASS;
                terrain.put(offset(base,x,floor+y,z),k);
            }
        }
        if (vault) {
            for (int i=0;i<=4;i++) {
                terrain.put(offset(base,0,-i,-4+i),TripWorld.STONE);
                for (int y=1;y<=4;y++) terrain.put(offset(base,0,y-i,-4+i),0);
            }
            terrain.put(offset(base,2,1,-3),TripWorld.TILE);
        }
        var cache=offset(base,1,floor+1,1);
        terrain.put(cache,TripWorld.BOX);
        sites.put(cache,new String[]{"Reed camp","Ridge observatory","Underground cistern"}[type]);
        var stock=new int[TripWorld.BLOCK_NAMES.length];
        stock[TripWorld.TILE]=1; stock[TripWorld.TORCH]=3; stock[TripWorld.PLANKS]=4;
        w.boxes.putIfAbsent(cache,stock);
    }
    static double distance(TripWorld w,TripWorld.Cell c) {
        double dx=w.x-c.x()-.5,dy=w.y-c.y(),dz=w.z-c.z()-.5;
        return dx*dx+dy*dy+dz*dz;
    }
    static final String[] PATHS={"Homestead","Wayfinder","Naturalist"};
    static final String[] GOALS={"Bind a bed","Collect a furnace product","Harvest a crop","Place furniture",
        "Enter Reedfen","Enter Windscar","Find a settlement or ruin","Return to camp after discovery",
        "Watch a reed duck","Watch a terrace goat","Watch a glow moth"};
    static final int[] MASK={15,240,1792};
    boolean guide;
    int sightings;
    static final int OTTER=1<<11, SCHOOL=1<<12, REFUGE=1<<13;
    static final String[] RIVER_NOTES={"Wild otter","Feeding school","Occupied refuge"};

    void observe(int flag) {
        if((journal&flag)!=0) return;
        journal|=flag;
        notice="Journal   "+RIVER_NOTES[Integer.numberOfTrailingZeros(flag)-11];
    }

    int journal;
    boolean complete(int path) { return (journal&MASK[path])==MASK[path]; }
    void credit(int bit) {
        if ((journal&(1<<bit))!=0) return;
        journal|=1<<bit;
        int path=bit/4;
        notice="Journal   "+(complete(path)?PATHS[path]+" pin unlocked":GOALS[bit]);
    }
    void visit(TripWorld w) {
        String region=w.landscape.at((int)Math.floor(w.x),(int)Math.floor(w.z)).region();
        if ("Reedfen".equals(region)) credit(4);
        if ("Windscar".equals(region)) credit(5);
        if (!visited.isEmpty() && Math.hypot(w.x,w.z)<7) credit(7);
        for (var a:land.wildlife.actors)
            if (a.kind<=2 && a.range(w)<6 && Math.abs(w.y-a.y)<4) credit(8+a.kind);
        for (var e:sites.entrySet()) if (distance(w,e.getKey())<20 && visited.add(e.getKey()))
            { credit(6); notice="Discovered "+e.getValue(); }
    }
    static final class Furnace {
        int id=UUID.randomUUID().hashCode(), heat, ticks, product;
        final int[] slots=new int[3];
        static int output(int k) {
            return switch(k) {
                case TripWorld.IRON -> TripWorld.IRON_BAR;
                case TripWorld.GOLD -> TripWorld.GOLD_BAR;
                case TripWorld.STARSTEEL -> TripWorld.STAR_BAR;
                case TripWorld.COPPER -> TripWorld.CU_BAR;
                case TripWorld.COBALT -> TripWorld.CO_BAR;
                case TripWorld.SAND -> TripWorld.GLASS;
                case TripWorld.CLAY -> TripWorld.TILE;
                default -> 0;
            };
        }
        static int fuel(int k) { return k==TripWorld.COAL ? 6 : k==TripWorld.WOOD ? 2 : k==TripWorld.PLANKS ? 1 : 0; }
        boolean accepts(int i,int k) { return i==0 ? output(k)!=0 : i==1 && fuel(k)!=0; }
        boolean empty() { return ticks==0 && slots[0]==0 && slots[1]==0 && slots[2]==0; }
        void spend(int i) { slots[i]=(slots[i]&255)==1 ? 0 : slots[i]-1; }
        void tick() {
            if (ticks==0) {
                int result=output(slots[0]>>>8);
                if (result==0 || slots[2]!=0 && (slots[2]>>>8!=result || (slots[2]&255)>=32)) return;
                if (heat==0) {
                    heat=fuel(slots[1]>>>8);
                    if (heat==0) return;
                    spend(1);
                }
                heat--; spend(0); product=result; ticks=600;
            }
            if (--ticks==0) { slots[2]=product*256+(slots[2]&255)+1; product=0; }
        }
        void write(DataOutput out) throws IOException {
            out.writeInt(id); out.writeByte(heat); out.writeShort(ticks); out.writeByte(product);
            for (int s:slots) out.writeShort(s);
        }
        void read(DataInput in) throws IOException {
            id=in.readInt(); heat=in.readUnsignedByte(); ticks=in.readUnsignedShort(); product=in.readUnsignedByte();
            if (ticks>600 || heat>5 || (ticks==0)!=(product==0) || product>=TripWorld.BLOCK_NAMES.length)
                throw new IOException("Invalid furnace batch");
            for (int i=0;i<3;i++) {
                int t=slots[i]=in.readUnsignedShort();
                if (t!=0 && ((t&255)>32 || (t&255)==0 || t>>>8>=TripWorld.BLOCK_NAMES.length || i<2 && !accepts(i,t>>>8)))
                    throw new IOException("Invalid furnace contents");
            }
        }
    }
    boolean observatory(TripWorld.Cell c) { return "Ridge observatory".equals(sites.get(c)); }

    TripWorld.Cell nearbyRidge(TripWorld w) {
        for (var c:visited) if (observatory(c) && distance(w,c)<20) return c;
        return null;
    }

    boolean restore(TripWorld w) {
        var c=nearbyRidge(w);
        if (c==null || land.restored.contains(c) || resting) return false;
        var trial=new FieldBag();
        trial.copyFrom(w.bag);
        for (int k:new int[]{TripWorld.TILE,TripWorld.CO_BAR,TripWorld.GLASS}) {
            if (trial.count(k)==0) { notice="Need "+TripWorld.BLOCK_NAMES[k]; return false; }
            trial.take(k,1,w.hand);
        }
        if (trial.add(TripWorld.STAR,1)==0) { notice="Make room for the star spindle"; return false; }
        w.bag.copyFrom(trial);
        w.selectSlot(w.hand);
        land.restored.add(c);
        notice="Restored! Star spindle added. See Pause > Bearings";
        return true;
    }

    void writeRestored(DataOutput out,boolean personal) throws IOException {
        var visible=new LinkedHashSet<>(land.restored);
        if (personal) visible.retainAll(visited);
        out.writeInt(visible.size());
        for (var c:visible) Runoff.put(out,c);
    }
    void readRestored(DataInput in,TripWorld w) throws IOException {
        land.restored.clear();
        for (int n=size(in);n>0;n--) {
            var c=Runoff.get(in,w);
            if (!observatory(c) || !land.restored.add(c)) throw new IOException("Invalid observatory");
        }
    }

    static final int CABINET_NAME_LIMIT=32;
    static boolean validCabinetName(String name) {
        return name.length()<=CABINET_NAME_LIMIT && name.chars().allMatch(c->c>=32 && c<127);
    }

    static final class Land {
        final Set<TripWorld.Cell> restored=new LinkedHashSet<>();
        final Map<TripWorld.Cell,String> labels=new HashMap<>();
        final Wildlife wildlife=new Wildlife();
        final Habitat habitat=new Habitat();
        WorldRules rules=WorldRules.defaults(2,0);
        final Map<TripWorld.Cell,Furnace> furnaces=new HashMap<>();
        final Map<TripWorld.Cell,Long> beds=new HashMap<>();
        final Set<Long> ready=new HashSet<>();
        int online=1;
        void write(DataOutput out) throws IOException {
            rules.write(out); wildlife.write(out);
            out.writeInt(labels.size());
            for (var e:labels.entrySet()) { Runoff.put(out,e.getKey()); out.writeUTF(e.getValue()); }
            out.writeInt(furnaces.size());
            for (var e:furnaces.entrySet()) { Runoff.put(out,e.getKey()); e.getValue().write(out); }
            out.writeInt(beds.size());
            for (var e:beds.entrySet()) { Runoff.put(out,e.getKey()); out.writeLong(e.getValue()); }
        }
        void read(DataInput in,TripWorld w) throws IOException {
            rules=WorldRules.read(in); wildlife.read(in,w);
            labels.clear();
            for (int n=size(in);n>0;n--) {
                var c=Runoff.get(in,w); String value=in.readUTF();
                if (value.isEmpty() || !validCabinetName(value) || labels.put(c,value)!=null) throw new IOException("Invalid label");
            }
            furnaces.clear();
            for (int n=size(in);n>0;n--) {
                var c=Runoff.get(in,w);
                var f=new Furnace(); f.read(in);
                if (w.tile(c)!=TripWorld.FURNACE || furnaces.put(c,f)!=null) throw new IOException("Invalid furnace");
            }
            beds.clear();
            for (int n=size(in);n>0;n--) {
                var c=Runoff.get(in,w);
                long id=in.readLong();
                if (id==0 || w.tile(c)!=TripWorld.BED || beds.put(c,id)!=null) throw new IOException("Invalid bed");
            }
        }
    }

    static int size(DataInput in) throws IOException {
        int n=in.readInt();
        if (n<0 || n>1000000) throw new IOException("Invalid world record count");
        return n;
    }

    static final String[] PART={"Cap","Vest","Boots"};
    static final String[] METAL={"Copper","Iron","Cobalt","Ruby","Starsteel"};
    final int[] tier=new int[3];
    static int capacity(int tier) { return 8+4*tier; }
    // Preserve the original copper byte and -1 sentinel. Five tiers fit in 0..124.
    int condition(int i) { return tier[i]*25+armor[i]; }
    final int[] armor={-1,-1,-1};
    int worn,guard;
    int gearState(int index) { return (condition(index)+1)*2+((worn>>index)&1); }
    void equip(int i,int expected) {
        if (i<0 || i>=3 || expected!=gearState(i) || armor[i]<0) return;
        worn^=1<<i;
        if ((worn&(1<<i))==0) guard=0;
    }
    boolean absorb() {
        for (int i=0;i<3;i++) if ((worn&(1<<i))!=0 && armor[i]>0) guard++;
        if (guard<4) return false;
        guard-=4;
        for (int i:new int[]{1,0,2}) if ((worn&(1<<i))!=0 && armor[i]>0) {
            armor[i]--; notice=PART[i]+" absorbed a hit"; return true;
        }
        return false;
    }
    int repairPart() {
        for (int i=0;i<3;i++) if (armor[i]==0 && (worn&(1<<i))!=0) return i;
        return -1;
    }
    int tool; // 0 pick or hands, 1 axe, 2 spade
    boolean cobalt;
    final int[] uses={0,-1,-1};
    void cycle(TripWorld w) {
        if (w.beltTools) return;
        int current=w.chiselEquipped ? 3 : tool;
        do { current=(current+1)%4; }
        while (current==3 ? w.chiselUses<0 : uses[current]<0);
        w.chiselEquipped=current==3;
        tool=w.chiselEquipped ? 0 : current;
        notice=w.equipmentDetail();
    }
    boolean specialized(int k) {
        return uses[tool]>0 && (tool==1 && k==TripWorld.WOOD || tool==2 && (k==TripWorld.SOIL || k==TripWorld.SAND));
    }
    final Map<TripWorld.Cell,int[]> graves=new LinkedHashMap<>();
    long home;
    void drop(TripWorld w) {
        var origin=new TripWorld.Cell(TripWorld.floor(w.x),TripWorld.floor(w.y+.1),TripWorld.floor(w.z));
        var safe=origin;
        if (!clear(w,safe)) {
            safe=new TripWorld.Cell(-17,w.standingY(-17,0),0);
            double nearest=Double.MAX_VALUE;
            for (int a=-4;a<=4;a++) for (int b=-4;b<=4;b++) for (int y=-3;y<=3;y++) {
                var candidate=offset(origin,a,y,b);
                if (clear(w,candidate) && distance(w,candidate)<nearest) {
                    safe=candidate; nearest=distance(w,candidate);
                }
            }
        }
        var bag=w.bag;
        if (w.beltTools) {
            var tools=w.lostTools.computeIfAbsent(safe,c->new ArrayList<>());
            for (int i=0;i<FieldBag.SIZE;i++) if (FieldBag.gear(bag.kind[i])) {
                tools.add(bag.token(i)); bag.kind[i]=bag.quantity[i]=0;
            }
            if (FieldBag.gear(bag.held)) { tools.add(bag.pointer()); bag.amount=bag.held=0; bag.source=-1; }
            if (w.offhand!=0) { tools.add(w.offhand); w.offhand=w.shield=w.guardTicks=0; }
            if (!tools.isEmpty()) graves.computeIfAbsent(safe,c->new int[TripWorld.BLOCK_NAMES.length]);
            else w.lostTools.remove(safe);
            w.selectSlot(w.hand);
        }
        var left=bag.totals();
        left[bag.held]+=bag.amount;
        for (int t:bag.cells) left[t>>>8]+=t&255;
        if (Arrays.stream(left).sum()==0) return;
        var store=graves.computeIfAbsent(safe,c->new int[TripWorld.BLOCK_NAMES.length]);
        for (int i=1;i<left.length;i++) store[i]=Math.addExact(store[i],left[i]);
        long locks=bag.locks;
        bag.copyFrom(new FieldBag()); bag.locks=locks;
        w.selectSlot(w.hand);
        notice="Recover your pack with F";
    }
    void recover(TripWorld w) {
        var iterator=graves.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry=iterator.next();
            if (distance(w,entry.getKey())>9) continue;
            int[] stock=entry.getValue();
            for (int k=1;k<stock.length;k++) if (stock[k]>0) stock[k]-=w.bag.add(k,stock[k]);
            var tools=w.lostTools.get(entry.getKey());
            if (tools!=null) {
                tools.removeIf(t->w.bag.add(t>>>8,t&255)==(t&255));
                if (tools.isEmpty()) w.lostTools.remove(entry.getKey());
            }
            if (Arrays.stream(stock).sum()==0 && !w.lostTools.containsKey(entry.getKey())) iterator.remove();
            w.selectSlot(w.hand);
            notice=graves.isEmpty()?"Pack recovered":"Some items remain";
        }
    }
    String marker(TripWorld w,String collect) {
        var c=graves.keySet().stream().min(Comparator.comparingDouble(p->distance(w,p))).orElse(null);
        return c==null?"":collect+"  Recover   "+c.x()+", "+c.y()+", "+c.z()+"   "+(int)Math.sqrt(distance(w,c))+" m";
    }
    String notice="";
    void write(DataOutput out) throws IOException {
        out.writeByte(worn); out.writeByte(guard);
        for(int i=0;i<3;i++) out.writeByte(condition(i));
        out.writeByte(tool);
        for (int i=1;i<=2;i++) out.writeByte(uses[i]);
        out.writeInt(visited.size());
        for (var c:visited) Runoff.put(out,c);
        out.writeInt(graves.size());
        for (var e:graves.entrySet()) {
            Runoff.put(out,e.getKey());
            // Keep the pre-garden width unless a newer material is actually stored.
            var stock=e.getValue();
            int count=stock.length;
            while (count>TripWorld.STAR+1 && stock[count-1]==0) count--;
            out.writeByte(count);
            for (int i=0;i<count;i++) out.writeInt(stock[i]);
        }
        out.writeLong(home); out.writeShort(journal);
        if (guide) out.writeShort(sightings);
    }
    void read(DataInput in,TripWorld w) throws IOException {
        worn=in.readUnsignedByte(); guard=in.readUnsignedByte();
        if (worn>7 || guard>3) throw new IOException("Armor flags");
        for (int i=0;i<3;i++) {
            int code=in.readByte();
            tier[i]=code/25;
            armor[i]=code%25;
            if(code< -1 || tier[i]>(w.version>=TripWorld.UNDERGROUND?4:0) || armor[i]>capacity(tier[i]) || armor[i]<0 && (worn&(1<<i))!=0) throw new IOException("Armor wear");
        }
        tool=in.readUnsignedByte();
        for (int i=1;i<=2;i++) {
            uses[i]=in.readByte();
            if (uses[i]<-1 || uses[i]>64) throw new IOException("Tool condition");
        }
        if (tool>2 || uses[tool]<0) throw new IOException("Missing tool");
        visited.clear();
        for (int n=size(in);n>0;n--) visited.add(Runoff.get(in,w));
        graves.clear();
        for (int n=size(in);n>0;n--) {
            var c=Runoff.get(in,w);
            int count=in.readUnsignedByte();
            var stock=new int[TripWorld.BLOCK_NAMES.length];
            if (count>stock.length || graves.put(c,stock)!=null) throw new IOException("Invalid recovery cache");
            for (int k=0;k<count;k++) if ((stock[k]=in.readInt())<0) throw new IOException("Invalid cache count");
        }
        home=in.readLong(); journal=in.readUnsignedShort();
        sightings=guide?in.readUnsignedShort():0;
        if (sightings>1023) throw new IOException("Field guide flags");
        if (journal>16383) throw new IOException("Journal flags");
    }
    static TripWorld.Cell offset(TripWorld.Cell c,int x,int y,int z) {
        return new TripWorld.Cell(c.x()+x,c.y()+y,c.z()+z);
    }
    static TripWorld.Cell end(TripWorld.Cell c,double yaw) {
        int s=Math.floorMod((int)Math.round(yaw*2/Math.PI),4);
        return offset(c,s==0?1:s==2?-1:0,0,s==1?1:s==3?-1:0);
    }
    static boolean clear(TripWorld w,TripWorld.Cell c) {
        int k=w.tile(offset(c,0,-1,0));
        return w.inside(c) && w.inside(Pieces.above(c)) && k!=0 && k!=TripWorld.TORCH && k!=TripWorld.CHALK && !Pieces.shaped(k)
            && w.passable(c) && w.passable(Pieces.above(c)) && !w.water(c.x(),c.y(),c.z())
            && !w.meadow.occupied(c) && !w.piles.containsKey(c);
    }
    TripWorld.Cell partner(TripWorld.Cell c) {
        Long id=land.beds.get(c);
        if (id!=null) for (var e:land.beds.entrySet())
            if (id.equals(e.getValue()) && !c.equals(e.getKey())) return e.getKey();
        return null;
    }
    boolean resting;
    void bed(TripWorld w,TripWorld.Cell c) {
        Long id=land.beds.get(c);
        if (id==null) return;
        if (resting && home==id) { wake(); notice="Got up"; return; }
        if (land.ready.contains(id)) { notice="Bed occupied"; return; }
        wake();
        home=id; credit(0);
        notice="Return point set";
        if (!night(w)) return;
        land.ready.add(home); resting=true;
        if (land.ready.size()>=land.online) {
            w.timeOfDay=6*TripWorld.HOUR;
            land.wildlife.retire(w);
            land.ready.clear();
            resting=false;
            notice="Good morning";
        }
    }
    static boolean night(TripWorld w) {
        return w.timeOfDay>=19*TripWorld.HOUR || w.timeOfDay<6*TripWorld.HOUR;
    }
    void wake() {
        if (resting) land.ready.remove(home);
        resting=false;
    }
    void respawn(TripWorld w) {
        for (var e:land.beds.entrySet()) if (e.getValue()==home) {
            for (int[] d:Runoff.sides) {
                var c=offset(e.getKey(),d[0],0,d[1]);
                if (clear(w,c)) { w.x=c.x()+.5; w.y=c.y(); w.z=c.z()+.5; return; }
            }
        }
    }
    void tick(TripWorld w,TripWorld first,TripWorld second) {
        land.wildlife.tick(w,first,second);
        if (first!=null) first.stage.visit(first);
        if (second!=null) second.stage.visit(second);
        for (var f:land.furnaces.values()) f.tick();
        if (w.version>=TripWorld.SETTLEMENT) w.meadow.workshop.tick(w);
        land.online=first!=null && second!=null ? 2 : 1;
        if (!night(w)) land.ready.clear();
        for (var p:new TripWorld[]{first,second}) if (p!=null && p.stage.resting && !land.ready.contains(p.stage.home))
            p.stage.resting=false;
    }
}
