import java.io.*;
import java.util.*;

/** Transient sightings, selected once by the simulation for both seats. */
final class RegionalFauna {
    enum Species {
        BEAR("Pine Forest"), WOLF("Pine Forest"), DEER("Flowering Meadow"),
        FOX("Flowering Meadow"), FROG("Swamp"), EAGLE("Snowy Mountains");

        final String region;
        Species(String region) { this.region=region; }
    }

    static final Species[] kinds=Species.values();
    final List<Wildlife.Actor> animals=new ArrayList<>();

    static boolean clear(TripWorld w,Species species,TripWorld.Cell c) {
        if(!w.inside(c) || !w.inside(Pieces.above(c))) return false;
        if(species==Species.EAGLE)
            return c.y()>w.height(c.x(),c.z())+2 && w.tile(c)==0 && w.tile(Pieces.above(c))==0;
        return StageE.clear(w,c) && !w.edits.containsKey(Runoff.shift(c,0,-1,0));
    }

    void discover(TripWorld w,TripWorld p,TripWorld other) {
        if(p==null) return;
        for(var species:kinds) {
            if(w.stage.land.habitat.population(w)>=120) return;
            int kind=species.ordinal();
            if(animals.stream().anyMatch(a->a.kind==kind && a.range(p)<=40) ||
               animals.stream().filter(a->a.kind==kind).count()>=2) continue;
            var rng=new Random(w.seed+w.meadow.ticks+kind*971L+TripWorld.floor(p.x)+65537L*TripWorld.floor(p.z));
            for(int i=0;i<40;i++) {
                int x=TripWorld.floor(p.x)+rng.nextInt(41)-20,z=TripWorld.floor(p.z)+rng.nextInt(41)-20;
                if(x<w.minX || z<w.minZ || x>w.maxX || z>w.maxZ || Math.abs(p.y-w.height(x,z))>16 || !Storm.region(w,x,z).equals(species.region)) continue;
                int y=w.height(x,z)+(species==Species.EAGLE?8:1);
                var c=new TripWorld.Cell(x,y,z);
                var a=new Wildlife.Actor(kind,c);
                if(a.range(p)<9 || a.range(p)>23 || a.range(other)<9 || !clear(w,species,c)) continue;
                if(animals.stream().anyMatch(b->Math.hypot(b.x-a.x,b.z-a.z)<(b.kind==kind?40:4))) continue;
                a.angle=rng.nextDouble()*2*Math.PI;
                animals.add(a);
                break;
            }
        }
    }

    void tick(TripWorld w,TripWorld first,TripWorld second) {
        if(w.version<TripWorld.REGIONAL) return;
        animals.removeIf(a->Math.min(a.range(first),a.range(second))>40 ||
            (a.kind>=Species.FROG.ordinal() && !clear(w,kinds[a.kind],Habitat.cell(a))));
        if(w.meadow.ticks%180==0) {
            discover(w,first,second);
            discover(w,second,first);
        }
        for(var a:animals) advance(w,a,a.range(first)<a.range(second)?first:second);
    }

    static void advance(TripWorld w,Wildlife.Actor a,TripWorld p) {
        var species=kinds[a.kind];
        int phase=Math.floorMod(w.meadow.ticks+31L*a.home.x()+17L*a.home.z(),240);
        double dx=a.home.x()+.5-a.x,dz=a.home.z()+.5-a.z;
        if(Math.hypot(dx,dz)>6) a.angle=Math.atan2(dz,dx);
        else if(phase==0 || phase==120)
            a.angle+=new Random(w.seed^a.home.hashCode()^w.meadow.ticks*971L).nextDouble()*4-2;
        // Send pose along with movement so an observer sees the same pause or hop.
        a.charge=0;
        if(species.ordinal()<Species.FROG.ordinal() && (a.vy!=0 ||
                !GroundMotion.blocked(w,a.x,a.y-.001,a.z,.29,1.4))) {
            GroundMotion.walk(w,a,.032,species==Species.BEAR?.37:.29,1.4);
            return;
        }
        double speed=.018;
        switch(species) {
            case BEAR -> {
                if(phase<100) { a.charge=1; return; }
                speed=.009;
            }
            case WOLF -> {
                if(StageE.night(w) && phase<80) { a.charge=2; return; }
                speed=.033;
            }
            case DEER -> {
                if(a.range(p)<6) { a.angle=Math.atan2(a.z-p.z,a.x-p.x); speed=.085; }
                else if(phase<120) { a.charge=1; return; }
            }
            case FOX -> {
                if(phase%80>=32) { a.charge=3; return; }
                speed=.062;
            }
            case FROG -> {
                int hop=phase%60;
                a.y=a.home.y()+.36*Math.sin(Math.PI*Math.min(hop,20)/20);
                if(hop>=20) { a.charge=3; return; }
                speed=.052;
            }
            case EAGLE -> {
                a.angle=Math.atan2(dz,dx)-Math.PI/2+Math.clamp((Math.hypot(dx,dz)-4)*.25,-1,1);
                speed=.075;
            }
        }
        if(species!=Species.EAGLE) speed*=1-.42*Seasons.winter(w);
        if(species.ordinal()<Species.FROG.ordinal()) {
            GroundMotion.walk(w,a,speed,species==Species.BEAR?.37:.29,1.4);
            return;
        }
        double x=a.x+speed*Math.cos(a.angle),z=a.z+speed*Math.sin(a.angle);
        var to=new TripWorld.Cell(TripWorld.floor(x),a.home.y(),TripWorld.floor(z));
        if(clear(w,species,to)) { a.x=x; a.z=z; }
        else a.angle+=2.1;
    }

    void write(DataOutput out) throws IOException {
        out.writeByte(animals.size());
        for(var a:animals) {
            out.writeByte(a.kind);
            Runoff.put(out,a.home);
            out.writeDouble(a.x); out.writeDouble(a.y); out.writeDouble(a.z);
            out.writeDouble(a.angle); out.writeByte(a.charge);
        }
    }

    void read(DataInput in,TripWorld w) throws IOException {
        animals.clear();
        int count=in.readUnsignedByte();
        if(count>kinds.length*2) throw new IOException("Regional animal limit");
        int[] seen=new int[kinds.length];
        while(count-->0) {
            int kind=in.readUnsignedByte();
            if(kind>=kinds.length || ++seen[kind]>2 || w.version<TripWorld.REGIONAL)
                throw new IOException("Invalid regional species");
            var a=new Wildlife.Actor(kind,Runoff.get(in,w));
            a.x=in.readDouble(); a.y=in.readDouble(); a.z=in.readDouble();
            a.angle=in.readDouble(); a.charge=in.readUnsignedByte();
            if(!Double.isFinite(a.x+a.y+a.z+a.angle) || !w.inside(Habitat.cell(a)) || a.charge>3)
                throw new IOException("Invalid regional animal");
            animals.add(a);
        }
    }
}
