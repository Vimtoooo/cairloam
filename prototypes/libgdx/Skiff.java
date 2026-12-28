import java.io.*;

/** Hulls belong to the shared meadow. Seat numbers survive a reconnect. */
final class Skiff {
    final int id;
    int pilot,passenger;
    long movingUntil;
    boolean invited,box;
    int cargo;
    TripWorld.Cell dock;
    boolean moored;
    boolean loading(TripWorld w) {
        int k=w.bag.kind[w.hand];
        return w.version>=TripWorld.GALLERIES && (k==TripWorld.BOX || box && Freight.ore(k));
    }
    boolean load(TripWorld w) {
        if(passenger!=0 || invited || pilot!=0 && pilot!=w.seat) return false;
        int k=w.bag.kind[w.hand];
        if(k==TripWorld.BOX && !box) {
            w.bag.take(k,1,w.hand); box=true;
        } else if(box && cargo==0 && Freight.ore(k)) {
            cargo=w.bag.token(w.hand);
            w.bag.take(k,cargo&255,w.hand);
        } else return false;
        w.selectSlot(w.hand);
        return true;
    }
    boolean unload(TripWorld w) {
        int k=cargo==0?TripWorld.BOX:cargo>>>8,count=cargo==0?1:cargo&255;
        var trial=new FieldBag(); trial.copyFrom(w.bag);
        if(trial.add(k,count)!=count) return false;
        w.bag.copyFrom(trial);
        if(cargo==0) box=false;
        cargo=0;
        return true;
    }
    void leave(int seat) {
        if(pilot==seat) pilot=passenger;
        passenger=0; invited=false;
    }
    void handover(int seat) {
        if(pilot==seat && passenger!=0) { pilot=passenger; passenger=seat; }
    }
    boolean carries(int seat) { return seat!=0 && (seat==pilot || seat==passenger); }
    boolean invite(TripWorld w) { return !box && w.sharedCrew && pilot==w.seat && passenger==0; }
    double x,y,z,yaw;
    Skiff(int id,double x,double y,double z,double yaw) {
        this.id=id; this.x=x; this.y=y; this.z=z; this.yaw=yaw;
    }
    static Skiff aboard(TripWorld w) {
        for(var h:w.meadow.skiffs) if(h.carries(w.seat)) return h;
        return null;
    }
    static Skiff target(TripWorld w,double yaw,double pitch) {
        if(w.meadow.skiffs.isEmpty()) return null;
        double dx=Math.cos(yaw)*Math.cos(pitch), dz=Math.sin(yaw)*Math.cos(pitch), dy=Math.sin(pitch);
        double eye=w.y+(w.crouched?.78:1.6);
        for(int i=0;i<=100;i++) {
            double t=i*.05, x=w.x+dx*t,z=w.z+dz*t,y=eye+dy*t;
            if(w.tile(new TripWorld.Cell(TripWorld.floor(x),TripWorld.floor(y),TripWorld.floor(z)))!=0) break;
            for(var h:w.meadow.skiffs)
                if(y>=h.y-.16 && y<=h.y+.44 && Math.hypot(x-h.x,z-h.z)<.83) return h;
        }
        return null;
    }
    static int key(TripWorld w,double yaw,double pitch) {
        var wreck=Barge.target(w,yaw,pitch);
        if(wreck!=null) return Integer.MIN_VALUE+1+wreck.id();
        if(Fishing.held(w)) return w.fishing.key(w,yaw,pitch);
        var riding=aboard(w);
        if(riding!=null) return (riding.invite(w) || riding.loading(w)) && target(w,yaw,pitch)==riding ? -riding.id : 0;
        var h=target(w,yaw,pitch);
        if(h!=null) return -h.id;
        if(w.bag.kind[w.hand]!=TripWorld.SKIFF) return 0;
        return 2+Bucket.targetKey(w,yaw,pitch);
    }
    static String prompt(TripWorld w,double yaw,double pitch,String use,String crouch) {
        var wreck=Barge.target(w,yaw,pitch);
        if(wreck!=null) return wreck.empty(w)?"Salvage chest empty":use+"  Salvage chest";
        if(Fishing.held(w)) return w.fishing.prompt(w,use);
        var riding=aboard(w);
        if(riding!=null) {
            if(riding.passenger==w.seat) return "Passenger   "+crouch+" to land";
            if(riding.cargo!=0) return "Use empty hand on a pier cart to transfer "+(riding.cargo&255)+" "+TripWorld.BLOCK_NAMES[riding.cargo>>>8];
            if(riding.box) return "Aim down with stone or ore to load   "+crouch+" to land";
            String join=riding.invite(w)?"   Aim down + "+use+(riding.invited?" to cancel invite":" to invite"):"";
            return "Move to paddle   "+crouch+" to land"+join;
        }
        var h=target(w,yaw,pitch);
        if(h!=null && h.box) return use+"  Board / load ore   "+crouch+" + "+use+(h.cargo==0?"  Remove box":"  Take cargo");
        if(h!=null && w.bag.kind[w.hand]==TripWorld.BOX) return use+"  Fit freight box";
        if(h!=null && h.invited) return use+"  Join as passenger";
        if(h!=null) return h.pilot!=0?"Skiff occupied":use+"  Board skiff   "+crouch+" + "+use+"  Recover";
        if(w.bag.kind[w.hand]!=TripWorld.SKIFF) return "";
        return w.crouched?"Stand to launch":use+"  Launch on open water";
    }
    static boolean use(TripWorld w,double yaw,double pitch) {
        var wreck=Barge.target(w,yaw,pitch);
        if(wreck!=null) return wreck.claim(w);
        if(Fishing.held(w)) return w.fishing.use(w,yaw,pitch);
        var riding=aboard(w);
        if(riding!=null) {
            if(target(w,yaw,pitch)!=riding) return false;
            if(riding.loading(w)) return riding.load(w);
            if(!riding.invite(w)) return false;
            riding.invited=!riding.invited;
            return true;
        }
        var boats=w.meadow.skiffs;
        var h=target(w,yaw,pitch);
        if(h!=null) {
            if(h.loading(w) && !w.crouched) return h.load(w);
            if(h.pilot!=0) {
                if(!h.invited || w.crouched || !h.clear(w,h.x,h.y,h.z)) return false;
                h.passenger=w.seat; h.invited=false; h.seat(w);
                return true;
            }
            if(w.crouched) {
                if(h.box) return h.unload(w);
                if(w.bag.add(TripWorld.SKIFF,1)!=1) { w.stage.notice="Free a slot for the skiff"; return false; }
                boats.remove(h);
            } else {
                if(!h.clear(w,h.x,h.y,h.z)) return false;
                h.pilot=w.seat;
                h.seat(w);
            }
            return true;
        }
        if(w.crouched || w.bag.kind[w.hand]!=TripWorld.SKIFF || boats.size()>=64 || w.meadow.nextHull==Integer.MAX_VALUE) return false;
        var c=Bucket.target(w,yaw,pitch);
        if(c==null) return false;
        h=new Skiff(w.meadow.nextHull,c.x()+.5,c.y()+w.depth(c),c.z()+.5,yaw);
        if(!h.clear(w,h.x,h.y,h.z)) { w.stage.notice="Find deeper, open water"; return false; }
        boats.add(h);
        w.meadow.nextHull++;
        w.bag.take(TripWorld.SKIFF,1,w.hand);
        w.selectSlot(w.hand);
        return true;
    }
    // Conservative square around the hull, including room above for a standing pilot.
    boolean clear(TripWorld w,double px,double py,double pz) {
        for(var other:w.meadow.skiffs)
            if(other!=this && Math.abs(py-other.y)<1 && Math.hypot(px-other.x,pz-other.z)<1.8) return false;
        for(int bx=TripWorld.floor(px-.78);bx<=TripWorld.floor(px+.78);bx++)
            for(int bz=TripWorld.floor(pz-.78);bz<=TripWorld.floor(pz+.78);bz++) {
                int by=TripWorld.floor(py-.1);
                if(!w.water(bx,by,bz) && w.water(bx,by-1,bz)) by--;
                var c=new TripWorld.Cell(bx,by,bz);
                if(!w.inside(c) || !w.water(bx,by,bz) || w.depth(c)<.5) return false;
                for(int k=by;k<=TripWorld.floor(py+1.95);k++)
                    if(w.tile(new TripWorld.Cell(bx,k,bz))!=0) return false;
            }
        return true;
    }
    void seat(TripWorld w) {
        double shift=passenger==0 && !box?0:pilot==w.seat?.32:-.32;
        w.x=x+shift*Math.cos(yaw); w.y=y+.12; w.z=z+shift*Math.sin(yaw); w.verticalSpeed=0; w.crouched=false;
    }
    boolean move(TripWorld w,double px,double pz) {
        int bx=TripWorld.floor(px),bz=TripWorld.floor(pz),by=TripWorld.floor(y-.1);
        if(w.water(bx,by+1,bz)) by++;
        else if(!w.water(bx,by,bz)) by--;
        var c=new TripWorld.Cell(bx,by,bz);
        if(!w.water(bx,by,bz)) return false;
        double surface=by+w.depth(c);
        if(Math.abs(surface-y)>1.01 || !clear(w,px,surface,pz)) return false;
        if(Math.hypot(px-x,pz-z)>.0001) movingUntil=w.meadow.ticks+12;
        x=px; y=surface; z=pz;
        return true;
    }
    // Recheck support after runoff changes. A stranded hull remains recoverable.
    void settle(TripWorld w) {
        int bx=TripWorld.floor(x),bz=TripWorld.floor(z),by=TripWorld.floor(y-.1);
        if(w.water(bx,by,bz) && !w.water(bx,by+1,bz) && Math.abs(by+w.depth(new TripWorld.Cell(bx,by,bz))-y)<.001) return;
        while(by<w.maxY && w.water(bx,by+1,bz)) by++;
        while(by>w.minY && !w.water(bx,by,bz) && w.tile(new TripWorld.Cell(bx,by,bz))==0) by--;
        double level=w.water(bx,by,bz)?by+w.depth(new TripWorld.Cell(bx,by,bz)):by+1;
        if(level>y && !clear(w,x,level,z)) return;
        if(level<y) {
            for(int ax=TripWorld.floor(x-.78);ax<=TripWorld.floor(x+.78);ax++)
                for(int az=TripWorld.floor(z-.78);az<=TripWorld.floor(z+.78);az++)
                    for(int k=TripWorld.floor(y-.1);k>=TripWorld.floor(level);k--)
                        if(w.tile(new TripWorld.Cell(ax,k,az))!=0) level=Math.max(level,k+1);
        }
        y=level;
        if(!w.water(bx,TripWorld.floor(y-.1),bz)) { pilot=passenger=0; invited=false; }
    }
    void paddle(TripWorld w,int forward,int right,double heading,boolean sneak) {
        if(sneak) {
            if(!land(w)) w.stage.notice="No clear bank nearby";
            return;
        }
        if(passenger==w.seat) { seat(w); return; }
        var c=new TripWorld.Cell(TripWorld.floor(x),TripWorld.floor(y-.1),TripWorld.floor(z));
        if(forward==0 && right==0) {
            for(var pier:w.meadow.freight.rails.keySet()) if(Ferry.near(this,pier) && Freight.pier(w,pier)) {
                seat(w);
                return;
            }
        }
        var current=w.runoff.current(w,c);
        double speed=.105/Math.max(1,Math.hypot(forward,right));
        double dx=speed*(forward*Math.cos(heading)-right*Math.sin(heading))+current.x();
        double dz=speed*(forward*Math.sin(heading)+right*Math.cos(heading))+current.z();
        if(!move(w,x+dx,z+dz)) {
            if(dx!=0) move(w,x+dx,z);
            if(dz!=0) move(w,x,z+dz);
        }
        if(forward!=0 || right!=0) yaw=heading;
        seat(w);
    }
    boolean land(TripWorld w) {
        for(int d=1;d<=2;d++) for(int[] dir:Runoff.sides) {
            int bx=TripWorld.floor(x)+d*dir[0],bz=TripWorld.floor(z)+d*dir[1];
            int by=TripWorld.floor(y)+1;
            for(int k=by+1;k>=by-1;k--) {
                var c=new TripWorld.Cell(bx,k,bz);
                if(Math.abs(k-y)>1.25 || Math.hypot(bx+.5-x,bz+.5-z)<1.08 || !StageE.clear(w,c)) continue;
                if(d==2 && (w.tile(new TripWorld.Cell(bx-dir[0],by,bz-dir[1]))!=0 ||
                    w.tile(new TripWorld.Cell(bx-dir[0],by+1,bz-dir[1]))!=0)) continue;
                leave(w.seat); w.x=bx+.5; w.z=bz+.5; w.y=k; w.verticalSpeed=0;
                return true;
            }
        }
        return false;
    }
    static void write(DataOutput out,Meadow m) throws IOException {
        out.writeInt(m.nextHull); out.writeByte(m.skiffs.size());
        for(var h:m.skiffs) {
            out.writeInt(h.id); out.writeByte(h.pilot | h.passenger<<2 | (h.invited?16:0) | (h.box?32:0) | (h.dock!=null?64:0) | (h.moored?128:0));
            if(h.dock!=null) Runoff.put(out,h.dock);
            if(h.box) out.writeShort(h.cargo);
            out.writeDouble(h.x); out.writeDouble(h.y); out.writeDouble(h.z); out.writeDouble(h.yaw);
        }
    }
    static void read(DataInput in,TripWorld w,Meadow m) throws IOException {
        m.nextHull=in.readInt();
        int n=in.readUnsignedByte();
        if(n>64 || m.nextHull<1) throw new IOException("Invalid skiff count");
        for(int i=0;i<n;i++) {
            int id=in.readInt(),flags=in.readUnsignedByte(),pilot=flags&3,passenger=(flags>>2)&3;
            var dock=(flags&64)!=0?Runoff.get(in,w):null;
            boolean moored=(flags&128)!=0;
            flags&=63;
            if(moored && dock==null || dock!=null && !m.freight.rails.containsKey(dock)) throw new IOException("Invalid landing");
            boolean box=(flags&32)!=0;
            int cargo=box?in.readUnsignedShort():0;
            if(box && ((flags&~3)!=32 || cargo!=0 && (!Freight.ore(cargo>>>8) || (cargo&255)<1 || (cargo&255)>FieldBag.LIMIT)))
                throw new IOException("Invalid skiff freight");
            flags&=~32;
            var h=new Skiff(id,in.readDouble(),in.readDouble(),in.readDouble(),in.readDouble());
            if(id<1 || id>=m.nextHull || pilot>2 || flags>18 || passenger>2 || passenger!=0 && (pilot==0 || pilot==passenger) || flags==16 || !Double.isFinite(h.x+h.y+h.z+h.yaw) ||
                !w.inside(new TripWorld.Cell(TripWorld.floor(h.x),TripWorld.floor(h.y),TripWorld.floor(h.z))) ||
                m.skiffs.stream().anyMatch(a->a.id==id || a.carries(pilot) || a.carries(passenger)))
                throw new IOException("Invalid skiff");
            h.dock=dock; h.moored=moored; h.box=box; h.cargo=cargo; h.pilot=pilot; h.passenger=passenger; h.invited=(flags&16)!=0; m.skiffs.add(h);
        }
    }
}
