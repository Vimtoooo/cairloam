import java.io.*;
import java.util.*;

/** Shared simulation and per-seat progress for new expeditions. */
final class StageE {
    Land land=new Land();
    static final class Furnace {
        int id=UUID.randomUUID().hashCode(), heat, ticks, product;
        final int[] slots=new int[3];
        static int output(int k) {
            return switch(k) {
                case TripWorld.COPPER -> TripWorld.CU_BAR;
                case TripWorld.COBALT -> TripWorld.CO_BAR;
                case TripWorld.SAND -> TripWorld.GLASS;
                default -> 0;
            };
        }
        static int fuel(int k) { return k==TripWorld.WOOD ? 2 : k==TripWorld.PLANKS ? 1 : 0; }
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
            if (ticks>600 || heat>1 || (ticks==0)!=(product==0) || product>=TripWorld.BLOCK_NAMES.length)
                throw new IOException("Invalid furnace batch");
            for (int i=0;i<3;i++) {
                int t=slots[i]=in.readUnsignedShort();
                if (t!=0 && ((t&255)>32 || (t&255)==0 || t>>>8>=TripWorld.BLOCK_NAMES.length || i<2 && !accepts(i,t>>>8)))
                    throw new IOException("Invalid furnace contents");
            }
        }
    }
    static final class Land {
        final Map<TripWorld.Cell,Furnace> furnaces=new HashMap<>();
        final Map<TripWorld.Cell,Long> beds=new HashMap<>();
        final Set<Long> ready=new HashSet<>();
        int online=1;
        void write(DataOutput out) throws IOException {
            out.writeInt(furnaces.size());
            for (var e:furnaces.entrySet()) { Runoff.put(out,e.getKey()); e.getValue().write(out); }
            out.writeInt(beds.size());
            for (var e:beds.entrySet()) { Runoff.put(out,e.getKey()); out.writeLong(e.getValue()); }
        }
        void read(DataInput in,TripWorld w) throws IOException {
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
    final int[] armor={-1,-1,-1};
    int worn,guard;
    int gearState(int index) { return (armor[index]+1)*2+((worn>>index)&1); }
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
    long home;
    String notice="";
    void write(DataOutput out) throws IOException {
        out.writeByte(worn); out.writeByte(guard);
        for (int n:armor) out.writeByte(n);
        out.writeByte(tool);
        for (int i=1;i<=2;i++) out.writeByte(uses[i]);
        out.writeLong(home);
    }
    void read(DataInput in,TripWorld w) throws IOException {
        worn=in.readUnsignedByte(); guard=in.readUnsignedByte();
        if (worn>7 || guard>3) throw new IOException("Armor flags");
        for (int i=0;i<3;i++) {
            armor[i]=in.readByte();
            if (armor[i]<-1 || armor[i]>8 || armor[i]<0 && (worn&(1<<i))!=0) throw new IOException("Armor wear");
        }
        tool=in.readUnsignedByte();
        for (int i=1;i<=2;i++) {
            uses[i]=in.readByte();
            if (uses[i]<-1 || uses[i]>64) throw new IOException("Tool condition");
        }
        if (tool>2 || uses[tool]<0) throw new IOException("Missing tool");
        home=in.readLong();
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
        return w.inside(c) && w.inside(Pieces.above(c)) && k!=0 && !Pieces.shaped(k)
            && w.tile(c)==0 && w.tile(Pieces.above(c))==0 && !w.water(c.x(),c.y(),c.z())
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
        home=id;
        notice="Return point set";
        if (!night(w)) return;
        land.ready.add(home); resting=true;
        if (land.ready.size()>=land.online) {
            w.timeOfDay=6*TripWorld.HOUR;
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
        for (var f:land.furnaces.values()) f.tick();
        land.online=first!=null && second!=null ? 2 : 1;
        if (!night(w)) land.ready.clear();
        for (var p:new TripWorld[]{first,second}) if (p!=null && p.stage.resting && !land.ready.contains(p.stage.home))
            p.stage.resting=false;
    }
}
