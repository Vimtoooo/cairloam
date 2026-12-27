import java.io.*;
import java.util.*;

/** A dry stair and branching gallery lead into a flooded chamber or quarry. */
final class Vault {
    static final int FLOOR=-3, VALVE=2, CACHE=3, PUMP=4, BONUS=5;
    final int x,z,turn,start,length;
    final boolean quarry;
    final Frontier.Village village;
    boolean gallery,drained,claimed,repaired,bonus;

    Vault(TripWorld w,Frontier.Village v,int index) {
        village=v; quarry=index==1; drained=quarry;
        z=v.center.z();
        int entrance=v.center.x()+21;
        start=Math.max(7,w.height(entrance,z));
        length=Math.max(21,start-FLOOR+3);
        x=entrance+length;
        turn=((w.seed+index)&1)==0?1:-1;
        // The entry aligns with the road. Different wings remain accessible without climbing gear.
        for (int i=-length;i<=-3;i++) {
            int floor=Math.max(FLOOR,start-(i+length));
            for (int j=-2;j<=2;j++) {
                int top=Math.max(w.height(x+i,z+j)+12,floor+4);
                for (int y=floor;y<=top;y++) {
                    boolean wall=Math.abs(j)==2;
                    if (y==floor+4 && (i+length>=4 || w.height(x+i,z+j)>floor+5)) {
                        Frontier.put(w,new TripWorld.Cell(x+i,y,z+j),TripWorld.STONE);
                        break;
                    }
                    int kind=y==floor?TripWorld.MASONRY:wall && y<=floor+2?TripWorld.SLATE:0;
                    if (wall && y==floor+2 && i%4==0) kind=TripWorld.LAMP;
                    Frontier.put(w,new TripWorld.Cell(x+i,y,z+j),kind);
                }
            }
        }
        for (int i=-3;i<=10;i++) for (int j=-8;j<=8;j++) {
            boolean hall=i<=3 && Math.abs(j)<=2;
            boolean room=i>=3 && Math.abs(j)<=3;
            boolean side=Math.abs(i)<=1 && Math.abs(j)<=7 || Math.abs(i)<=2 && Math.abs(j)==6;
            if (!hall && !room && !side) continue;
            for (int k=0;k<=4;k++) Frontier.put(w,at(i,k,j),k==0?quarry?TripWorld.SLATE:TripWorld.TILE:
                k==4?(i%4==0 && j==0?TripWorld.LAMP:TripWorld.STONE):0);
        }
        gallery=quarry && w.version>=TripWorld.GALLERIES;
        if (gallery) {
            for (int i=11;i<=23;i++) {
                int width=i<14?2:4;
                for (int j=-width;j<=width;j++) for (int k=0;k<=4;k++) {
                    boolean edge=Math.abs(j)==width;
                    int rock=edge || k==4 || k==0 || i==23?TripWorld.TILE:0;
                    if (edge && k==2 && j*turn>0) rock=TripWorld.COPPER;
                    if (i==23 && k==2 && Math.abs(j)<=2) rock=j%2==0?TripWorld.COBALT:TripWorld.LAMP;
                    if (k==4 && j==0 && i%4==0) rock=TripWorld.LAMP;
                    Frontier.put(w,at(i,k,j),rock);
                }
            }
        }
    }
    TripWorld.Cell at(int i,int k,int j) { return new TripWorld.Cell(x+i,FLOOR+k,z+j); }
    boolean stair(int bx,int bz) {
        return bx>=x-length && bx<x-3 && Math.abs(bz-z)<=2;
    }
    boolean flooded(int bx,int bz) { return gallery && bx>=x+14 && bx<x+23 && Math.abs(bz-z)>=2 && Math.abs(bz-z)<=3 || !drained && bx>=x+4 && bx<=x+10 && Math.abs(bz-z)<=3; }
    void drain(TripWorld w) {
        drained=true;
        for (int i=4;i<=10;i++) for (int j=-3;j<=3;j++) w.runoff.dirty.add(at(i,1,j));
    }
    void add(List<Frontier.Target> out,int base,int kind,TripWorld.Cell c,String label) {
        out.add(new Frontier.Target(base+kind,kind,c.x()+.5,c.y(),c.z()+.5,label));
    }
    void targets(List<Frontier.Target> out,int index) {
        int base=200+index*10;
        if (!drained) add(out,base,VALVE,at(0,1,turn*6),"Open sluice / drain vault");
        if (!bonus) add(out,base,BONUS,at(0,1,-turn*6),"Salvage rope ladder");
        if (!claimed) add(out,base,CACHE,at(8,1,0),!drained?"Find the side sluice":quarry?"Recover cobalt":"Recover pump rotor");
        if (!quarry) add(out,base,PUMP,village.at(5*village.side,1,-4),repaired?"Dye works open":"Repair dye works / pump rotor");
    }
    boolean use(TripWorld w,int kind) {
        if (kind==VALVE && !drained) { drain(w); w.stage.notice="Vault drained"; return true; }
        if (kind==PUMP && !quarry && !repaired && Frontier.exchange(w,TripWorld.PUMP,1,TripWorld.TILE,6)) {
            repaired=true;
            w.stage.notice="Dye works restored / patterned cloth unlocked";
            return true;
        }
        boolean rope=kind==BONUS;
        if (!rope && (kind!=CACHE || claimed) || rope && bonus) return false;
        if (!rope && !drained) { w.stage.notice="Follow the side passage to the sluice"; return false; }
        int loot=rope?TripWorld.ROPE:quarry?TripWorld.CO_BAR:TripWorld.PUMP;
        if (w.bag.add(loot,1)!=1) { w.stage.notice="Pack full"; return false; }
        if (rope) bonus=true; else claimed=true;
        w.selectSlot(w.hand);
        w.stage.notice="Recovered "+TripWorld.BLOCK_NAMES[loot];
        return true;
    }
    void write(DataOutput out) throws IOException {
        out.writeByte((drained?1:0)|(claimed?2:0)|(repaired?4:0)|(bonus?8:0));
    }
    void read(DataInput in,TripWorld w) throws IOException {
        int bits=in.readUnsignedByte();
        if (bits>15 || quarry && (bits&5)!=1 || (bits&2)!=0 && (bits&1)==0)
            throw new IOException("Invalid vault");
        if ((bits&1)!=0 && !drained) drain(w);
        drained=(bits&1)!=0; claimed=(bits&2)!=0; repaired=(bits&4)!=0; bonus=(bits&8)!=0;
    }
}
