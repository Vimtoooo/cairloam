import java.io.*;
import java.util.*;

/** The host locks a strike location before the warning. Both seats see the same attack. */
final class Encounters {
    static final int BURROW=20, THORN=21, MIRE=22, SENTINEL=23, WING=24;
    static final String[] NAMES={"Moss ram","Orchard bee","Fen otter","Hill yak","Lantern finch",
        "Shale burrower","Thorn spitter","Mire lurker","Vault sentinel","Ashwing"};
    static final String[] TIPS={"Hold shears for wool.","Plant a flower near squash.","Use a wild seed at the fishing pool.",
        "Fit panniers. Lead with grain.","At dusk follow it to a stair.",
        "Moving gravel! Step onto stone.","Buds opening! Guard or dodge.","Ripples! Leave the water.",
        "Charge! Dodge, then strike.","Dive! Get under cover."};
    static int page(int kind) { return kind>=BURROW?kind-BURROW+5:kind-Pasture.RAM; }
    static final class Mob {
        final int id,kind;
        final TripWorld.Cell home;
        int timer;
        double tx,tz;
        Mob(int id,int kind,TripWorld.Cell home) {
            this.id=id; this.kind=kind; this.home=home;
            tx=home.x()+.5; tz=home.z()+.5;
        }
        double phase() {
            if (timer==0) return 0;
            if (timer>0) return Math.max(0,1-timer/15.0);
            return Math.max(0,1-(timer+120)/30.0);
        }
        double x() { return home.x()+.5+(kind==THORN?0:phase()*(tx-home.x()-.5)); }
        double z() { return home.z()+.5+(kind==THORN?0:phase()*(tz-home.z()-.5)); }
        double y() { return home.y()+(kind==WING?3*(1-phase()):0); }
        double distance(TripWorld p) {
            return p==null?Double.MAX_VALUE:Math.hypot(p.x-x(),p.z-z());
        }
        boolean exposed() { return kind!=SENTINEL || timer<0; }
        String label() {
            int i=page(kind);
            return NAMES[i]+" / "+(timer>0?TIPS[i]:exposed()?"Strike":"Wait for charge");
        }
    }
    final List<Mob> mobs=new ArrayList<>();
    int next=1000;
    static boolean visible(TripWorld p,double x,double y,double z) {
        double eye=p.y+(p.crouched?.78:1.6);
        double dx=x-p.x,dy=y-eye,dz=z-p.z,d=Math.sqrt(dx*dx+dy*dy+dz*dz);
        return d<.05 || p.trace((float)p.x,(float)eye,(float)p.z,(float)(dx/d),(float)(dy/d),(float)(dz/d),(float)d)==null;
    }
    static boolean enabled(TripWorld w,int kind) {
        return w.rules().local()!=0 && (kind!=WING || w.rules().roaming() && StageE.night(w));
    }
    static boolean protectedAt(TripWorld w,double x,double y,double z) {
        return Wildlife.safe(w,x,z) || Wildlife.lit(w,x,y,z);
    }
    static boolean habitat(TripWorld w,int kind,TripWorld.Cell c) {
        int x=c.x(),y=c.y(),z=c.z();
        if (!w.inside(c) || w.tile(c)!=0 || protectedAt(w,x,y,z)) return false;
        if (kind==MIRE) return w.water(x,y,z);
        if (!StageE.clear(w,c)) return false;
        if (kind==SENTINEL) {
            for (var v:w.meadow.frontier.vaults)
                if (y==Vault.FLOOR+1 && x>=v.x-2 && x<=v.x+10 && Math.abs(z-v.z)<4) return true;
            return false;
        }
        if (kind==BURROW) return y<w.height(x,z)-1 && y>=0;
        if (kind==WING) return y>=13 && w.inside(StageE.offset(c,0,4,0)) &&
            w.tile(StageE.offset(c,0,2,0))==0 && w.tile(StageE.offset(c,0,3,0))==0;
        for (int j=2;j<=8;j++) if (w.tile(StageE.offset(c,0,j,0))==TripWorld.LEAVES) return true;
        return false;
    }

    void spawn(TripWorld w,TripWorld p,TripWorld other) {
        if (p==null || mobs.size()>=4 || w.rules().local()==0 || w.mobRange<Wildlife.MIN_SPAWN) return;
        int near=0;
        for (var m:mobs) if (m.distance(p)<24) near++;
        if (near>=(w.rules().local()==1?1:2)) return;
        var rng=new Random(w.seed+w.meadow.ticks*53+TripWorld.floor(p.x));
        // Search the actual gallery for sentinels. A random surface ring rarely intersects a small room.
        if (p.y<0) {
            for (var v:w.meadow.frontier.vaults) {
                if (Math.hypot(p.x-v.x,p.z-v.z)>w.mobRange+5) continue;
                if (mobs.stream().anyMatch(m->m.kind==SENTINEL && Math.hypot(m.home.x()-v.x,m.home.z()-v.z)<12)) continue;
                for (int i=0;i<36;i++) {
                    var c=v.at(rng.nextInt(-2,11),1,rng.nextInt(-2,3));
                    if (add(w,p,other,SENTINEL,c)) return;
                }
            }
            return;
        }
        for (int i=0;i<100;i++) {
            double angle=rng.nextDouble()*Math.PI*2;
            double radius=Wildlife.MIN_SPAWN+rng.nextDouble()*(w.mobRange-Wildlife.MIN_SPAWN);
            int x=TripWorld.floor(p.x+radius*Math.cos(angle)),z=TripWorld.floor(p.z+radius*Math.sin(angle));
            int y=TripWorld.floor(p.y);
            int kind=y<w.height(TripWorld.floor(p.x),TripWorld.floor(p.z))-1?BURROW:
                i%3==0?MIRE:i%3==1?THORN:WING;
            if (!enabled(w,kind) || mobs.stream().anyMatch(m->m.kind==kind && m.distance(p)<28)) continue;
            if (kind==MIRE) y=6;
            else if (kind==THORN || kind==WING) y=w.height(x,z)+1;
            if (add(w,p,other,kind,new TripWorld.Cell(x,y,z))) return;
        }
    }
    private boolean add(TripWorld w,TripWorld p,TripWorld other,int kind,TripWorld.Cell c) {
        if (!Wildlife.hostileSpawn(p,other,c) || Math.abs(c.y()-p.y)>3 || !habitat(w,kind,c)) return false;
        if (mobs.stream().anyMatch(m->m.home.equals(c))) return false;
        while (next==10000 || mobs.stream().anyMatch(m->m.id==next)) next=next==10000?1000:next+1;
        mobs.add(new Mob(next++,kind,c));
        return true;
    }
    static boolean avoids(TripWorld p,int kind) {
        int x=TripWorld.floor(p.x),y=TripWorld.floor(p.y),z=TripWorld.floor(p.z);
        return switch(kind) {
            case BURROW -> p.tile(new TripWorld.Cell(x,y-1,z))==TripWorld.STONE;
            case MIRE -> !p.swimming();
            case WING -> p.sheltered();
            default -> false;
        };
    }
    static boolean inRange(TripWorld p,Mob m) {
        return m.distance(p)<9 && Math.abs(p.y-m.home.y())<2 &&
            !protectedAt(p,p.x,p.y,p.z) && visible(p,m.x(),m.y()+.6,m.z());
    }
    void attack(Mob m,TripWorld a,TripWorld b) {
        if (m.timer<0) { m.timer++; return; }
        if (m.timer==0) {
            var p=m.distance(a)<m.distance(b)?a:b;
            if (p==null || !inRange(p,m) || avoids(p,m.kind)) return;
            m.tx=p.x; m.tz=p.z; m.timer=60;
            p.stage.notice=TIPS[page(m.kind)];
            return;
        }
        if (--m.timer>0) return;
        m.timer=-120;
        for (var p:new TripWorld[]{a,b}) {
            if (p==null || p.graceTicks>0 || Math.hypot(p.x-m.tx,p.z-m.tz)>1.15 || avoids(p,m.kind)
                || !inRange(p,m) || !visible(p,m.home.x()+.5,m.home.y()+.6,m.home.z()+.5)) continue;
            int health=p.health;
            p.deflect(NAMES[page(m.kind)],m.home.x()+.5,m.home.z()+.5);
            if (m.kind==THORN && p.health<health && !p.hungerOff() && p.food>0) {
                p.food--; p.hungerTicks=0; p.stage.notice="Thorn venom / lost one food";
            }
        }
    }
    void observe(TripWorld p) {
        if (p==null) return;
        for (var t:p.meadow.frontier.targets(p)) {
            if (t.kind()<Pasture.RAM || Math.hypot(p.x-t.x(),p.z-t.z())>10 || Math.abs(p.y-t.y())>5) continue;
            int bit=1<<page(t.kind());
            if ((p.stage.sightings&bit)==0 && visible(p,t.x(),t.y()+.6,t.z())) p.stage.sightings|=bit;
        }
    }
    void tick(TripWorld w,TripWorld a,TripWorld b) {
        mobs.removeIf(m->!enabled(w,m.kind) || Math.min(m.distance(a),m.distance(b))>w.mobRange ||
            protectedAt(w,m.home.x(),m.home.y(),m.home.z()) || w.tile(m.home)!=0);
        if (w.meadow.ticks%300==0) { spawn(w,a,b); spawn(w,b,a); }
        if (w.meadow.ticks%20==0) { observe(a); observe(b); }
        for (var m:mobs) attack(m,a,b);
    }
    boolean strike(TripWorld w,int id) {
        for (var it=mobs.iterator();it.hasNext();) {
            var m=it.next();
            if (m.id!=id) continue;
            if (!m.exposed()) { w.stage.notice="Armored / dodge first"; return false; }
            if (!Frontier.armed(w)) return false;
            w.stage.sightings|=1<<page(m.kind);
            it.remove();
            w.stage.notice=NAMES[page(m.kind)]+" defeated";
            return true;
        }
        return false;
    }
    void write(DataOutput out) throws IOException {
        out.writeShort(next); out.writeByte(mobs.size());
        for (var m:mobs) {
            out.writeShort(m.id); out.writeByte(m.kind); Runoff.put(out,m.home);
            out.writeByte(m.timer); out.writeDouble(m.tx); out.writeDouble(m.tz);
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        next=in.readUnsignedShort(); int n=in.readUnsignedByte();
        if (n>4 || next<1000 || next>10000) throw new IOException("Invalid encounter count");
        mobs.clear();
        for (int i=0;i<n;i++) {
            var m=new Mob(in.readUnsignedShort(),in.readUnsignedByte(),Runoff.get(in,w));
            m.timer=in.readByte(); m.tx=in.readDouble(); m.tz=in.readDouble();
            if (m.id<1000 || m.id>=10000 || m.kind<BURROW || m.kind>WING || m.timer< -120 || m.timer>60 ||
                !Double.isFinite(m.tx+m.tz) || Math.hypot(m.tx-m.home.x()-.5,m.tz-m.home.z()-.5)>10 ||
                mobs.stream().anyMatch(old->old.id==m.id)) throw new IOException("Invalid encounter");
            mobs.add(m);
        }
    }
}
