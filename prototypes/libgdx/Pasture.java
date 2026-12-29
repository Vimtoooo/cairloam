import java.io.*;
import java.util.*;

/** One persistent pack animal and harvest timers. Other poses follow the meadow clock. */
final class Pasture {
    static final int RAM=10, BEE=11, OTTER=12, YAK=13, FINCH=14;
    final Frontier.Village village;
    final TripWorld.Cell pool,entry;
    TripWorld.Cell yak,flower;
    final NavigableSet<TripWorld.Cell> flowers=new TreeSet<>(Workshop.ORDER);
    int cargo;
    boolean fitted;
    long woolAt,honeyAt,fishAt;

    Pasture(TripWorld w,Frontier f) {
        village=f.villages.get(0);
        yak=village.at(7,1,-2);
        int level=village.center.y();
        for (int i=-17;i<=-11;i++) for (int j=-3;j<=3;j++)
            level=Math.max(level,w.height(village.center.x()+i,village.center.z()+j)-4);
        pool=new TripWorld.Cell(village.center.x()-14,level,village.center.z());
        var vault=f.vaults.get(0);
        entry=new TripWorld.Cell(vault.x-vault.length,vault.start+1,vault.z);
        for (int i=-3;i<=3;i++) for (int j=-3;j<=3;j++) {
            int x=pool.x()+i,z=pool.z()+j;
            for (int y=Math.min(level-1,w.height(x,z));y<=Math.max(level+3,w.height(x,z)+12);y++)
                Frontier.put(w,new TripWorld.Cell(x,y,z),y<level?TripWorld.CLAY:y==level && !pond(x,z)?TripWorld.SOIL:0);
        }
    }
    boolean pond(int x,int z) { return Math.abs(x-pool.x())<=2 && Math.abs(z-pool.z())<=2; }
    void edit(TripWorld.Cell c,int kind) {
        if (kind==TripWorld.FLOWER) flowers.add(c); else flowers.remove(c);
        flower=flowers.isEmpty()?null:flowers.first();
    }
    boolean pollinated(TripWorld.Cell c) {
        return flower!=null && Math.abs(c.y()+1-flower.y())<=1 && Math.hypot(c.x()-flower.x(),c.z()-flower.z())<=5;
    }
    boolean leading(TripWorld p) {
        return p!=null && p.bag.kind[p.hand]==TripWorld.GRAIN && StageE.distance(p,yak)<144;
    }
    void tick(TripWorld w,TripWorld a,TripWorld b) {
        if (w.meadow.ticks%20!=0) return;
        var leader=leading(a)?a:leading(b)?b:null;
        if (leader==null) return;
        var best=yak;
        for (var d:Runoff.sides) for (int dy=-1;dy<=1;dy++) {
            var c=StageE.offset(yak,d[0],dy,d[1]);
            if (StageE.distance(leader,c)<StageE.distance(leader,best) && StageE.clear(w,c)
                && (a==null || !a.overlaps(c)) && (b==null || !b.overlaps(c))) best=c;
        }
        yak=best;
    }
    boolean dusk(TripWorld w) { return w.timeOfDay>=17*TripWorld.HOUR && w.timeOfDay<20*TripWorld.HOUR; }
    void targets(TripWorld w,List<Frontier.Target> out) {
        double t=w.meadow.ticks*.025;
        var ram=village.at(-7,1,-2);
        out.add(new Frontier.Target(300,RAM,ram.x()+.5+.48*Math.sin(t),ram.y(),ram.z()+.5,
            w.meadow.ticks<woolAt?"Moss ram / wool growing":"Moss ram / equip shears"));
        var c=flower==null?village.at(-4,1,-4):flower;
        out.add(new Frontier.Target(301,BEE,c.x()+.5+.6*Math.cos(t),c.y()+.5+.18*Math.sin(t),c.z()+.5+.6*Math.sin(t),
            flower==null?"Bee / plant an orchard flower":"Orchard bee / collect honey"));
        out.add(new Frontier.Target(302,OTTER,pool.x()+.5+1.6*Math.sin(t),pool.y()+.35+.55*Math.sin(3*t),pool.z()+.5,
            "Otter dives / faster bites or trade a wild seed"));
        out.add(new Frontier.Target(cargo!=0?306:fitted?305:303,YAK,yak.x()+.5,yak.y(),yak.z()+.5,
            !fitted?"Hill yak / fit panniers":cargo==0?"Load stack / grain leads":"Crouch to take "+(cargo&255)+" "+TripWorld.BLOCK_NAMES[cargo>>>8]));
        double radius=dusk(w)?2:.4;
        out.add(new Frontier.Target(304,FINCH,entry.x()+.5+radius*Math.cos(t),entry.y()+1,entry.z()+.5+radius*Math.sin(t),
            "Lantern finch / vault stair below"));
    }
    boolean use(TripWorld w,int kind) {
        long now=w.meadow.ticks;
        if (kind==YAK) return pack(w);
        if (kind==FINCH) { w.stage.notice="Follow the stair to the vault"; return false; }
        if (kind==OTTER) {
            if (now<fishAt) { w.stage.notice="Fish returning"; return false; }
            if (!Frontier.exchange(w,TripWorld.SEED,1,TripWorld.FISH,1)) return false;
            fishAt=now+1200; w.stage.notice="Caught a fen fish"; return true;
        }
        boolean ram=kind==RAM;
        if (ram && w.bag.kind[w.hand]!=TripWorld.SHEARS || !ram && flower==null || now<(ram?woolAt:honeyAt)) {
            w.stage.notice=ram?"Need shears and fresh fleece":"Need a flowering plant and fresh honey"; return false;
        }
        var trial=new FieldBag(); trial.copyFrom(w.bag);
        if (trial.add(ram?TripWorld.WOOL:TripWorld.HONEY,ram?2:1)!=(ram?2:1)) { w.stage.notice="Pack full"; return false; }
        w.bag.copyFrom(trial); w.selectSlot(w.hand);
        if (ram) woolAt=now+3600; else honeyAt=now+2400;
        w.stage.notice=ram?"Gathered two wool":"Collected honey";
        return true;
    }
    boolean pack(TripWorld w) {
        int held=w.bag.kind[w.hand];
        if (FieldBag.gear(held) && cargo==0) return false;
        if (!fitted) {
            if (held!=TripWorld.PANNIERS) { w.stage.notice="Hold panniers"; return false; }
            w.bag.take(held,1,w.hand); fitted=true; w.stage.notice="Panniers fitted";
        } else if (cargo==0) {
            if (held==0 || w.crouched) { w.stage.notice="Hold a stack and stand"; return false; }
            cargo=w.bag.token(w.hand); w.bag.take(held,cargo&255,w.hand); w.stage.notice="Loaded / lead with grain";
        } else {
            var trial=new FieldBag(); trial.copyFrom(w.bag);
            if (!w.crouched || trial.add(cargo>>>8,cargo&255)!=(cargo&255)) { w.stage.notice="Crouch with pack space"; return false; }
            w.bag.copyFrom(trial); cargo=0; w.stage.notice="Unloaded";
        }
        w.selectSlot(w.hand);
        return true;
    }
    void write(DataOutput out) throws IOException {
        Runoff.put(out,yak); out.writeBoolean(fitted); out.writeShort(cargo);
        out.writeLong(woolAt); out.writeLong(honeyAt); out.writeLong(fishAt);
    }
    void read(DataInput in,TripWorld w) throws IOException {
        yak=Runoff.get(in,w); fitted=in.readBoolean(); cargo=in.readUnsignedShort();
        woolAt=in.readLong(); honeyAt=in.readLong(); fishAt=in.readLong();
        if (woolAt<0 || honeyAt<0 || fishAt<0 || cargo!=0 && (!fitted || cargo>>>8==0 ||
            cargo>>>8>w.materialLimit() || (cargo&255)==0 || (cargo&255)>FieldBag.LIMIT)) throw new IOException("Invalid pasture");
    }
}
