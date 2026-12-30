import java.io.*;
import java.util.*;

final class Wildlife {
    static final int DUCK=0, GOAT=1, GLOW=2, STONE=3, PROWLER=4, CRAB=5, CAVE_MOTH=6, KILN=7, ELDER=8;
    static boolean boss(int k) { return k==KILN || k==ELDER; }
    static boolean hostile(int kind) { return kind==STONE || kind==PROWLER || kind==CRAB; }
    static final class Actor {
        int kind,charge,away;
        TripWorld.Cell step,previous;
        TripWorld.Cell home;
        double x,y,z,angle,vy;
        Actor(int k,TripWorld.Cell c) { kind=k; home=c; x=c.x()+.5; y=c.y(); z=c.z()+.5; }
        double range(TripWorld p) { return p==null?Double.MAX_VALUE:kind>=CRAB?Math.hypot(y-p.y,Math.hypot(x-p.x,z-p.z)):Math.hypot(x-p.x,z-p.z); }
    }
    final List<Actor> actors=new ArrayList<>();
    static boolean safe(TripWorld w,double x,double z) {
        if (Math.abs(z)<7 && x>-36 && x<128) return true;
        for (var c:w.stage.land.beds.keySet()) if (Math.hypot(c.x()-x,c.z()-z)<9) return true;
        return false;
    }
    static boolean lit(TripWorld w,double x,double y,double z) {
        for (var e:w.edits.entrySet()) if (e.getValue()==TripWorld.LANTERN || e.getValue()==TripWorld.LAMP || e.getValue()==TripWorld.TORCH) {
            var c=e.getKey();
            if (Math.abs(c.y()-y)<5 && Math.hypot(c.x()-x,c.z()-z)<7) return true;
        }
        return false;
    }
    void retire(TripWorld w) {
        actors.removeIf(a->(a.kind==STONE || a.kind==CRAB || boss(a.kind)) && w.rules().local()==0 ||
            a.kind==PROWLER && (!w.rules().roaming() || !StageE.night(w)) ||
            a.kind==GLOW && !StageE.night(w));
    }
    static final int MIN_SPAWN=10;

    // Measure the final cell center, including when a site replaced a sampled position.
    static boolean hostileSpawn(TripWorld p,TripWorld other,TripWorld.Cell c) {
        double x=c.x()+.5,z=c.z()+.5;
        double d=Math.hypot(x-p.x,z-p.z);
        return d>=MIN_SPAWN && d<=p.mobRange &&
            (other==null || Math.hypot(x-other.x,z-other.z)>=MIN_SPAWN);
    }

    static int habitatY(TripWorld w,int kind,int x,int z) {
        int y=w.standingY(x,z);
        if(kind==DUCK || kind==GLOW)
            while(y<w.maxY && w.water(x,y,z) && w.water(x,y+1,z)) y++;
        return y;
    }

    void spawn(TripWorld w,TripWorld p,TripWorld other,int kind) {
        if(p==null || w.stage.land.habitat.population(w)>=120) return;
        boolean passive=kind==GOAT || kind==DUCK;
        int cap=passive?3:1;
        if(actors.stream().filter(a->a.kind==kind && a.range(p)<34).count()>=cap) return;
        var rng=new Random(w.seed+w.meadow.ticks+kind*971L+(int)p.x+65537L*TripWorld.floor(p.z));
        for (int i=0;i<72;i++) {
            double angle=rng.nextDouble()*Math.PI*2,r=kind==PROWLER?17+rng.nextDouble()*14:5+rng.nextDouble()*20;
            int x=(int)Math.floor(p.x+Math.cos(angle)*r),z=(int)Math.floor(p.z+Math.sin(angle)*r);
            if (kind==STONE) {
                var site=w.stage.sites.keySet().stream().filter(c->StageE.distance(p,c)<900).findFirst().orElse(null);
                if (site==null) return;
                x=site.x()+5; z=site.z();
            }
            int y=habitatY(w,kind,x,z);
            var c=new TripWorld.Cell(x,y,z);
            if (!w.inside(c) || y<=w.minY || y>=w.maxY) continue;
            if(kind==DUCK && !Habitat.safe(w,c)) continue;
            boolean wet=w.water(x,y,z);
            if (kind==DUCK || kind==GLOW) {
                if (!wet || w.water(x,y+1,z)) continue;
            } else if (wet || !StageE.clear(w,c)) continue;
            if(kind==GOAT && w.height(x,z)<12 && (w.tile(Runoff.shift(c,0,-1,0))!=TripWorld.SOIL || rng.nextInt(5)!=0)) continue;
            if(passive) {
                if(Math.hypot(x+.5-p.x,z+.5-p.z)<9 ||
                   other!=null && Math.hypot(x+.5-other.x,z+.5-other.z)<9 ||
                   w.edits.containsKey(Runoff.shift(c,0,-1,0))) continue;
                boolean crowded=false;
                for(var existing:actors) if(Math.hypot(existing.x-x-.5,existing.z-z-.5)<4) { crowded=true; break; }
                if(crowded) continue;
            }
            if (kind>=STONE && (!hostileSpawn(p,other,c) || safe(w,x,z) || lit(w,x,y,z))) continue;
            var a=new Actor(kind,c);
            if (kind==PROWLER && a.range(other)<16) continue;
            a.angle=angle; actors.add(a); return;
        }
    }
    private static boolean caveFloor(TripWorld w,TripWorld.Cell c) {
        return c.y()<=-5 && w.caves.open(c.x(),c.y(),c.z()) && StageE.clear(w,c)
            && !w.lava(c.x(),c.y(),c.z());
    }
    void caveSpawn(TripWorld w,TripWorld p,TripWorld other,int kind) {
        if(w.caves==null || p==null || p.y>-4 || !p.sheltered() || kind==CRAB && w.rules().local()==0 ||
            w.stage.land.habitat.population(w)>=120 ||
            actors.stream().anyMatch(a->a.kind==kind && a.range(p)<32)) return;
        var r=w.caves.region(TripWorld.floor(p.x),TripWorld.floor(p.z));
        if(r.path.isEmpty()) return;
        int start=Math.floorMod(w.meadow.ticks/180+w.seed+kind,r.path.size());
        for(int i=0;i<r.path.size();i++) {
            var c=r.path.get((i+start)%r.path.size());
            if(kind==CAVE_MOTH) c=Runoff.shift(c,0,0,i%2==0?1:-1);
            var a=new Actor(kind,c);
            if(a.range(p)>19 || a.range(p)<6 || a.range(other)<6 ||
                kind==CRAB && (!hostileSpawn(p,other,c) || lit(w,a.x,a.y,a.z) || safe(w,a.x,a.z)) ||
                !caveFloor(w,c)) continue;
            int roof=c.y()+2;
            while(roof<=w.maxY && w.passable(new TripWorld.Cell(c.x(),roof,c.z()))) roof++;
            if(roof>w.maxY) continue;
            a.angle=Math.atan2(p.z-a.z,p.x-a.x);
            actors.add(a);
            return;
        }
    }

    static boolean resting(TripWorld w,Actor a) {
        if(a.kind!=GOAT && a.kind!=GLOW && a.kind!=CAVE_MOTH) return false;
        int hash=Objects.hash(w.seed,a.home,a.kind);
        int cycle=110+Math.floorMod(hash,97);
        long phase=w.meadow.ticks+Math.floorMod(hash,cycle);
        int pause=16+Math.floorMod(hash^(phase/cycle*1000003L),45);
        return phase%cycle<pause;
    }

    void tick(TripWorld w,TripWorld first,TripWorld second) {
        retire(w);
        // A brief disconnect between the two seat saves must not erase the first seat's cave fauna.
        actors.removeIf(a->{
            if(Math.min(a.range(first),a.range(second))<=(a.kind>=STONE?w.mobRange:48)) a.away=0;
            else a.away++;
            return a.away>(a.kind==CRAB || a.kind==CAVE_MOTH?120:0);
        });
        if(w.version>=TripWorld.UNDERGROUND) {
            if(w.version>=TripWorld.WILDS) {
                w.outposts.awaken(w,first,actors);
                w.outposts.awaken(w,second,actors);
            }
            Underground.awaken(w,first,actors);
            Underground.awaken(w,second,actors);
        }
        long time=w.meadow.ticks;
        if(w.caves!=null && time%180==0) for(int k=CRAB;k<=CAVE_MOTH;k++) {
            caveSpawn(w,first,second,k);
            caveSpawn(w,second,first,k);
        }
        for (int k=0;k<=4;k++) {
            if(k==GOAT || k==DUCK) {
                if(time%180!=0) continue;
            } else if(time%600!=0) continue;
            if (k==GLOW && !StageE.night(w) || k==STONE && w.rules().local()==0 ||
                k==PROWLER && (!w.rules().roaming() || !StageE.night(w))) continue;
            spawn(w,first,second,k);
            spawn(w,second,first,k);
        }
        for (var a:actors) {
            if(a.away>0) continue;
            if(boss(a.kind)) { Underground.attack(w,a,first,second); continue; }
            var p=a.range(first)<a.range(second)?first:second;
            double d=a.range(p),speed=.012,home=Math.hypot(a.x-a.home.x(),a.z-a.home.z());
            double toward=Math.atan2(p.z-a.z,p.x-a.x);
            if(a.charge==0 && a.kind!=DUCK && !hostile(a.kind)) {
                int hash=Objects.hash(w.seed,a.home,a.kind);
                int cycle=110+Math.floorMod(hash,97);
                long phase=time+Math.floorMod(hash,cycle);
                if(resting(w,a)) speed=0;
                if(phase%cycle==0) a.angle=new Random(hash+phase/cycle*1000003L).nextDouble()*Math.PI*2;
            } else if(a.charge==0 && time%120==0) a.angle+=1.4;
            if (home>5 && a.kind!=PROWLER) a.angle=Math.atan2(a.home.z()-a.z,a.home.x()-a.x);
            if (a.kind==DUCK) {
                Habitat.swim(w,a,d<6 && p.stage.running?p:null);
                continue;
            }
            if (a.kind==GLOW && time%90==0) for (var e:w.edits.entrySet()) {
                var c=e.getKey();
                if (e.getValue()==TripWorld.LAMP && Math.hypot(c.x()-a.x,c.z()-a.z)<9)
                    a.angle=Math.atan2(c.z()-a.z,c.x()-a.x);
            }
            if (hostile(a.kind)) {
                boolean retreat=safe(w,p.x,p.z) || lit(w,p.x,p.y,p.z) || a.kind==STONE && home>=7;
                if (retreat) {
                    a.charge=0;
                    a.angle=a.kind==STONE?Math.atan2(a.home.z()-a.z,a.home.x()-a.x):toward+Math.PI;
                } else {
                    if (a.charge < -120) { a.angle=toward+Math.PI; speed=.14; }
                    if (a.charge<0) a.charge++;
                    if (a.charge==0 && d<5 && Math.abs(a.y-p.y)<2) {
                        a.charge=70; a.angle=toward;
                        p.stage.notice=a.kind==CRAB?"Rock crab raises its claws! Step aside":a.kind==STONE?"Stoneback rush! Step aside":"Prowler rush! Step aside";
                    }
                    if (a.charge>0) {
                        speed=a.charge>30?0:.16;
                        if (speed>0 && d<1.25 && Math.abs(a.y-p.y)<1.5 && p.graceTicks==0 &&
                                p.deflect(a.kind==CRAB?"Rock crab":a.kind==STONE?"Stoneback":"Prowler",a.x,a.z)) {
                            a.angle=toward+Math.PI;
                            speed=.14;
                            a.charge=-127;
                        } else if (--a.charge==0) a.charge=-120;
                    } else if ((a.kind==PROWLER || a.kind==CRAB) && a.charge==0) { a.angle=toward; speed=.043; }
                }
            }
            if(a.kind==GOAT || hostile(a.kind)) {
                GroundMotion.walk(w,a,speed,a.kind==STONE?.37:.29,a.kind==CRAB?.65:1.35);
                continue;
            }
            double x=a.x+speed*Math.cos(a.angle),z=a.z+speed*Math.sin(a.angle);
            int bx=(int)Math.floor(x),bz=(int)Math.floor(z);
            if(a.kind>=CRAB) {
                boolean moved=false;
                for(int dy=0;dy<=2;dy++) {
                    var to=new TripWorld.Cell(bx,(int)a.y+(dy==2?-1:dy),bz);
                    if(!w.inside(to) || !caveFloor(w,to)) continue;
                    a.x=x; a.y=to.y(); a.z=z; moved=true; break;
                }
                if(!moved) a.angle+=1.7;
                continue;
            }
            int y=habitatY(w,a.kind,bx,bz);
            var c=new TripWorld.Cell(bx,y,bz);
            if (w.inside(c) && Math.abs(y-a.y)<=1 && (a.kind==GLOW ||
                StageE.clear(w,c)) &&
                (a.kind!=PROWLER || !safe(w,x,z) && !lit(w,x,y,z))) {
                a.x=x; a.y=y; a.z=z;
            } else a.angle+=1.7;
        }
    }
    void write(DataOutput out) throws IOException {
        out.writeInt(actors.size());
        for (var a:actors) {
            out.writeByte(a.kind|(a.vy==0?0:128)); Runoff.put(out,a.home);
            if(a.vy!=0) out.writeDouble(a.vy);
            out.writeDouble(a.x); out.writeDouble(a.y); out.writeDouble(a.z);
            out.writeDouble(a.angle); out.writeInt(a.charge);
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        actors.clear();
        int n=StageE.size(in);
        if (n>128) throw new IOException("Wildlife limit");
        while (n-->0) {
            int code=in.readUnsignedByte();
            var a=new Actor(code&127,Runoff.get(in,w));
            if(code>=128) a.vy=in.readDouble();
            if(!Double.isFinite(a.vy) || Math.abs(a.vy)>.4) throw new IOException("Wildlife velocity");
            a.x=in.readDouble(); a.y=in.readDouble(); a.z=in.readDouble();
            a.angle=in.readDouble(); a.charge=in.readInt();
            if (a.kind>(w.version>=TripWorld.WILDS?ELDER:w.version>=TripWorld.UNDERGROUND?KILN:w.caves==null?PROWLER:CAVE_MOTH) || !Double.isFinite(a.x+a.y+a.z+a.angle) || a.charge < -127 || a.charge>70)
                throw new IOException("Invalid wildlife");
            actors.add(a);
        }
    }
}
