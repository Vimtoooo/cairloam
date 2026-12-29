import java.io.*;

/** Fixed population slots give the host and both views the same animal identities. */
final class ReedHare {
    static final int COUNT=4;
    static final int[] DX={1,0,-1,0}, DZ={0,1,0,-1};
    final int id;
    int x,y,z,heading,steps,period;
    boolean fleeing;
    long returnsAt;
    boolean dropped;
    boolean alive() { return returnsAt==0 && !dropped; }

    boolean tame;
    long fedUntil,adultAt,coolUntil;
    boolean feeding(TripWorld w) {
        return alive() && w.version>=TripWorld.SETTLEMENT && w.bag.kind[w.hand]==TripWorld.GRAIN;
    }
    String action(TripWorld w) {
        if (dropped) return "Gather meat";
        if (w.version<TripWorld.SETTLEMENT) return "Hunt reed hare";
        if (!tame) return feeding(w)?"Tame with grain":"Hunt hare / Hold grain to tame";
        long now=w.meadow.ticks;
        if (adultAt>now) return "Young hare";
        if (coolUntil>now) return "Resting hare";
        if (fedUntil>now) return "Fed / Feed another tame hare nearby";
        return feeding(w)?"Feed to breed":"Tame hare / Hold grain to breed";
    }
    boolean interact(TripWorld w) {
        if (feeding(w)) return w.meadow.feed(w,this);
        if (tame) { w.stage.notice=action(w); return false; }
        return claim(w);
    }

    boolean claim(TripWorld w) {
        if (tame || !alive() && !dropped) return false;
        if (w.bag.add(TripWorld.RAW_MEAT,1)==0) {
            dropped=true;
            return false;
        }
        dropped=false;
        returnsAt=w.meadow.ticks+10800;
        w.selectSlot(w.hand);
        return true;
    }

    ReedHare(int id) { this.id=id; }

    // Reuse only wild, unobserved adults. Pets, offspring and drops keep their positions.
    boolean settle(TripWorld w,TripWorld p,TripWorld other) {
        if(p==null || tame || dropped || adultAt>w.meadow.ticks) return false;
        var rng=new java.util.SplittableRandom(31L*w.seed+id*34517L+w.meadow.ticks
            +TripWorld.floor(p.x)*65537L+TripWorld.floor(p.z));
        for(int i=0;i<96;i++) {
            int bx=TripWorld.floor(p.x)+rng.nextInt(-23,24);
            int bz=TripWorld.floor(p.z)+rng.nextInt(-23,24);
            if(Math.hypot(p.x-bx-.5,p.z-bz-.5)<10 ||
                    other!=null && Math.hypot(other.x-bx-.5,other.z-bz-.5)<10) continue;
            int by=w.height(bx,bz)+1;
            var cell=new TripWorld.Cell(bx,by,bz);
            if(!dry(w,bx,by,bz) || !StageE.clear(w,cell) || w.edits.containsKey(Runoff.shift(cell,0,-1,0))) continue;
            x=bx; y=by; z=bz; steps=0; period=30; heading=rng.nextInt(4); fleeing=false;
            return true;
        }
        return false;
    }

    void spawn(TripWorld w) {
        if(w.version>=TripWorld.VARIETY && settle(w,w,null)) return;
        x=(id%2==0?-1:1)*(6+id);
        z=id<2?-3:4;
        y=w.standingY(x,z);
        heading=id%4;
        steps=0;
        period=30;
        fleeing=false;
        for (int i=0;i<25;i++) {
            int nx=x+i%5-2,nz=z+i/5-2;
            int ny=w.height(nx,nz)+1;
            if (dry(w,nx,ny,nz)) { x=nx; y=ny; z=nz; return; }
        }
    }

    static boolean dry(TripWorld w,int x,int y,int z) {
        return w.tile(new TripWorld.Cell(x,y-1,z))==TripWorld.SOIL &&
            w.passable(new TripWorld.Cell(x,y,z)) && !w.water(x,y,z);
    }

    double px() { return x+.5+DX[heading]*steps/(double)period; }
    double pz() { return z+.5+DZ[heading]*steps/(double)period; }
    float hop() { return .16f*(float)Math.sin(Math.PI*steps/period); }

    boolean occupies(TripWorld.Cell c) {
        return (alive() || dropped) && y==c.y() && ((x==c.x() && z==c.z()) ||
            (steps>0 && x+DX[heading]==c.x() && z+DZ[heading]==c.z()));
    }

    private double distance(TripWorld p,int bx,int bz) {
        return p==null || Math.abs(p.y-y)>2 ? 1000 : Math.hypot(p.x-bx-.5,p.z-bz-.5);
    }

    void tick(TripWorld w,TripWorld a,TripWorld b,long time) {
        if (dropped) return;
        if (returnsAt>0) {
            if (time>=returnsAt) { spawn(w); returnsAt=0; }
            return;
        }
        if(w.version>=TripWorld.VARIETY && !tame && time%180==id*7%180 &&
                (a==null || Math.hypot(x-a.x,z-a.z)>55) && (b==null || Math.hypot(x-b.x,z-b.z)>55)) {
            boolean second=b!=null && (a==null || id%2==1);
            settle(w,second?b:a,second?a:b);
        }
        if (!dry(w,x,y,z)) { spawn(w); return; }
        if (steps==0) {
            var near=distance(a,x,z)<distance(b,x,z)?a:b;
            boolean follow=tame && distance(near,x,z)<8 && near.bag.kind[near.hand]==TripWorld.GRAIN;
            fleeing=!tame && distance(near,x,z)<3.5;
            if (tame && (!follow || distance(near,x,z)<1.4)) return;
            if (!fleeing && !follow && (time+id*11)%90!=0) return;
            int first=Math.floorMod((int)(time/90)+w.seed+id*3,4);
            double best=-1;
            for (int i=0;i<4;i++) {
                int dir=(first+i)%4,nx=x+DX[dir],nz=z+DZ[dir];
                if (w.version<TripWorld.VARIETY && (Math.abs(nx)>22 || Math.abs(nz)>16) || !dry(w,nx,y,nz)
                        || w.meadow.occupied(new TripWorld.Cell(nx,y,nz))) continue;
                double score=follow?distance(near,x,z)-distance(near,nx,nz):fleeing?distance(near,nx,nz):4-i;
                if (follow && score<=0) continue;
                if (score>best) { best=score; heading=dir; }
            }
            if (best<0) return;
            period=fleeing?14:32;
        }
        int nx=x+DX[heading],nz=z+DZ[heading];
        if (!dry(w,nx,y,nz)) { steps=0; return; }
        if (++steps==period) { x=nx; z=nz; steps=0; }
    }

    void write(DataOutput out) throws IOException {
        out.writeInt(x); out.writeInt(y); out.writeInt(z);
        out.writeByte(heading); out.writeByte(steps); out.writeByte(period);
        out.writeBoolean(fleeing);
        out.writeLong(returnsAt); out.writeBoolean(dropped);
    }

    void read(DataInput in,TripWorld w,int format) throws IOException {
        x=in.readInt(); y=in.readInt(); z=in.readInt();
        heading=in.readUnsignedByte(); steps=in.readUnsignedByte(); period=in.readUnsignedByte();
        fleeing=in.readBoolean();
        returnsAt=format>=3 ? in.readLong() : 0;
        dropped=format>=3 && in.readBoolean();
        if (returnsAt<0 || (dropped && returnsAt!=0)) throw new IOException("Invalid hare recovery");
        if (!w.inside(new TripWorld.Cell(x,y,z)) || heading>3 || steps>=period || period>32)
            throw new IOException("Invalid hare position");
    }
}
