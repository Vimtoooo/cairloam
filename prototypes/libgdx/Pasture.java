import java.io.*;
import java.util.*;

/** One persistent pack animal and harvest timers. Other poses follow the meadow clock. */
final class Pasture {
    static final int RAM=10, BEE=11, OTTER=12, YAK=13, FINCH=14;
    final Frontier.Village village;
    final Livestock stock=new Livestock();
    final TripWorld.Cell pool,entry;
    TripWorld.Cell yak,flower;
    Wildlife.Actor walker;
    Wildlife.Actor body() {
        if(walker==null || !Habitat.cell(walker).equals(yak)) walker=new Wildlife.Actor(-1,yak);
        return walker;
    }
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
        stock.tick(w,a,b);
        var leader=leading(a)?a:leading(b)?b:null;
        var animal=body();
        boolean follow=leader!=null && animal.range(leader)>1.35;
        if(follow) animal.angle=Math.atan2(leader.z-animal.z,leader.x-animal.x);
        GroundMotion.walk(w,animal,follow?.05:0,.37,1.5);
        yak=Habitat.cell(animal);
    }
    boolean dusk(TripWorld w) { return w.timeOfDay>=17*TripWorld.HOUR && w.timeOfDay<20*TripWorld.HOUR; }
    void targets(TripWorld w,List<Frontier.Target> out) {
        stock.targets(w,out);
        double t=w.meadow.ticks*.025;
        double wander=t+.64*Math.sin(t*.63+w.seed)+.39*Math.sin(t*.31);
        double drift=.41*Math.sin(wander)+.16*Math.cos(t*.41);
        var ram=village.at(-7,1,-2);
        out.add(new Frontier.Target(300,RAM,ram.x()+.5+drift,ram.y(),ram.z()+.5,
            w.meadow.ticks<woolAt?"Moss ram / wool growing":"Moss ram / equip shears"));
        var c=flower==null?village.at(-4,1,-4):flower;
        out.add(new Frontier.Target(301,BEE,c.x()+.5+.6*Math.cos(wander),c.y()+.5+.18*Math.sin(t),c.z()+.5+.6*Math.sin(wander),
            flower==null?"Bee / plant an orchard flower":"Orchard bee / collect honey"));
        out.add(new Frontier.Target(302,OTTER,pool.x()+.5+1.6*Math.sin(wander),pool.y()+.35+.55*Math.sin(3*t),pool.z()+.5,
            "Otter dives / faster bites or trade a wild seed"));
        out.add(new Frontier.Target(cargo!=0?306:fitted?305:303,YAK,body().x,body().y,body().z,
            !fitted?"Hill yak / fit panniers":cargo==0?"Load stack / grain leads":"Crouch to take "+(cargo&255)+" "+TripWorld.BLOCK_NAMES[cargo>>>8]));
        double radius=dusk(w)?2:.4;
        out.add(new Frontier.Target(304,FINCH,entry.x()+.5+radius*Math.cos(wander),entry.y()+1,entry.z()+.5+radius*Math.sin(wander),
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
        Runoff.put(out,yak);
        var animal=body();
        boolean moving=animal.x!=yak.x()+.5 || animal.y!=yak.y() || animal.z!=yak.z()+.5 || animal.vy!=0;
        out.writeByte((fitted?1:0)|(moving?2:0)|(stock.herd.isEmpty()?0:4));
        if(moving) {
            out.writeDouble(animal.x); out.writeDouble(animal.y); out.writeDouble(animal.z);
            out.writeDouble(animal.vy);
        }
        out.writeShort(cargo);
        out.writeLong(woolAt); out.writeLong(honeyAt); out.writeLong(fishAt);
        if(!stock.herd.isEmpty()) stock.write(out);
    }
    void read(DataInput in,TripWorld w) throws IOException {
        yak=Runoff.get(in,w);
        walker=new Wildlife.Actor(-1,yak);
        int flags=in.readUnsignedByte();
        fitted=(flags&1)!=0;
        if(flags>7) throw new IOException("Invalid pasture flags");
        if((flags&2)!=0) {
            walker.x=in.readDouble(); walker.y=in.readDouble(); walker.z=in.readDouble();
            walker.vy=in.readDouble();
            if(!Double.isFinite(walker.x+walker.y+walker.z+walker.vy) || Math.abs(walker.vy)>.4 ||
                !Habitat.cell(walker).equals(yak)) throw new IOException("Invalid pack animal");
        }
        cargo=in.readUnsignedShort();
        woolAt=in.readLong(); honeyAt=in.readLong(); fishAt=in.readLong();
        if((flags&4)!=0) stock.read(in,w); else stock.populate(w,village);
        if (woolAt<0 || honeyAt<0 || fishAt<0 || cargo!=0 && (!fitted || cargo>>>8==0 ||
            cargo>>>8>w.materialLimit() || (cargo&255)==0 || (cargo&255)>FieldBag.LIMIT)) throw new IOException("Invalid pasture");
    }
}
