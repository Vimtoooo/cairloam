import java.io.*;
import java.util.*;

/** Shared pasture residents. A growing herd only appends, so a target ID survives a restart. */
final class Livestock {
    static final int HEN=15, COW=16, FIRST=320, LIMIT=8;
    static boolean animal(int kind) { return kind==HEN || kind==COW; }
    final List<Stock> herd=new ArrayList<>();

    static final class Stock {
        final Wildlife.Actor body;
        long adultAt, pairUntil, productAt;
        boolean walking;
        Stock(int kind,TripWorld.Cell c) { body=new Wildlife.Actor(kind,c); }
        boolean hen() { return body.kind==HEN; }
        int feed() { return hen()?TripWorld.MAIZE:TripWorld.CLOVER; }
        int product() { return hen()?TripWorld.EGG:TripWorld.MILK; }
        double radius() { return hen()?.24:.39; }
        double height() { return hen()?.78:1.45; }
        boolean lured(TripWorld p) {
            return p!=null && p.bag.kind[p.hand]==feed() && Math.abs(p.y-body.y)<3 && body.range(p)<9;
        }
        String label(long now) {
            if(now<adultAt) return (hen()?"Chick":"Calf")+" / grows in "+seconds(adultAt-now);
            String name=hen()?"Copper hen":"Belted cow";
            if(productAt==0) return name+" / feed "+TripWorld.BLOCK_NAMES[feed()];
            if(now>=productAt) return name+(hen()?" / collect egg":" / collect milk");
            if(now<pairUntil) return name+" / feed a mate in "+seconds(pairUntil-now);
            return name+(hen()?" / egg in ":" / milk in ")+seconds(productAt-now);
        }
        String seconds(long ticks) { return ((ticks+59)/60)+"s"; }
    }

    boolean occupied(TripWorld.Cell c) {
        for(var stock:herd) {
            var a=stock.body;
            if(a.y<c.y()+1 && a.y+stock.height()>c.y() &&
                Math.abs(a.x-c.x()-.5)<.5+stock.radius() && Math.abs(a.z-c.z()-.5)<.5+stock.radius()) return true;
        }
        return false;
    }
    private boolean open(TripWorld w,TripWorld peer,TripWorld.Cell c) {
        var floor=Runoff.shift(c,0,-1,0);
        var top=Pieces.above(c);
        return w.inside(top) && w.tile(floor)==TripWorld.SOIL && w.tile(c)==0 && w.tile(top)==0 &&
            !w.meadow.patches.containsKey(floor) && !w.water(c.x(),c.y(),c.z()) && !w.lava(c.x(),c.y(),c.z()) &&
            !w.piles.containsKey(c) && !occupied(c) && !w.meadow.occupied(c) &&
            !Dynamics.occupied(w,peer,c) && !Dynamics.occupied(w,peer,top);
    }
    void populate(TripWorld w,Frontier.Village village) {
        herd.clear();
        if(w.version<TripWorld.KARST) return;
        for(int sign:new int[]{-1,1}) {
            int added=0;
            for(int z:new int[]{-6,-3,1,2,7}) for(int x:new int[]{8,6,4,2}) {
                if(added==2) break;
                var c=village.at(sign*x,1,z);
                if(open(w,null,c)) {
                    herd.add(new Stock(sign<0?HEN:COW,c));
                    added++;
                }
            }
        }
    }
    void tick(TripWorld w,TripWorld first,TripWorld second) {
        for(var stock:herd) {
            var a=stock.body;
            var leader=stock.lured(first)?first:null;
            if(stock.lured(second) && (leader==null || a.range(second)<a.range(leader))) leader=second;
            stock.walking=leader!=null && a.range(leader)>1.4;
            if(stock.walking) {
                a.angle=Math.atan2(leader.z-a.z,leader.x-a.x);
                for(var other:herd) if(other!=stock && Math.abs(a.y-other.body.y)<1) {
                    double dx=other.body.x-a.x,dz=other.body.z-a.z;
                    if(Math.hypot(dx,dz)<stock.radius()+other.radius()+.06 &&
                        dx*Math.cos(a.angle)+dz*Math.sin(a.angle)>0) { stock.walking=false; break; }
                }
            }
            GroundMotion.walk(w,a,stock.walking?.047:0,stock.radius(),stock.height());
        }
    }
    void targets(TripWorld w,List<Frontier.Target> out) {
        for(int i=0;i<herd.size();i++) {
            var stock=herd.get(i);
            var a=stock.body;
            out.add(new Frontier.Target(FIRST+i,a.kind,a.x,a.y,a.z,stock.label(w.meadow.ticks)));
        }
    }
    boolean use(TripWorld w,TripWorld peer,Frontier.Target target) {
        int i=target.id()-FIRST;
        if(i<0 || i>=herd.size()) return false;
        var stock=herd.get(i);
        var a=stock.body;
        long now=w.meadow.ticks;
        if(a.kind!=target.kind() || Math.hypot(a.range(w),a.y-w.y)>4 || now<stock.adultAt) return false;
        if(stock.productAt!=0) {
            if(now<stock.productAt) return false;
            if(w.bag.add(stock.product(),1)!=1) { w.stage.notice="Make room in pack"; return false; }
            stock.productAt=stock.pairUntil=0;
            w.selectSlot(w.hand);
            w.stage.notice="Collected "+TripWorld.BLOCK_NAMES[stock.product()];
            return true;
        }
        if(w.bag.kind[w.hand]!=stock.feed()) return false;
        Stock mate=null;
        int count=0;
        for(var other:herd) if(other.body.kind==a.kind) {
            count++;
            if(other!=stock && other.pairUntil>now && Math.abs(other.body.y-a.y)<=1 &&
                Math.hypot(other.body.x-a.x,other.body.z-a.z)<=5) mate=other;
        }
        boolean birth=mate!=null && count<LIMIT;
        if(birth) {
            TripWorld.Cell site=null;
            for(var d:Runoff.sides) {
                var c=Runoff.shift(Habitat.cell(a),d[0],0,d[1]);
                if(open(w,peer,c)) { site=c; break; }
            }
            if(site==null) { w.stage.notice="Clear soil next to the parent"; return false; }
            var child=new Stock(a.kind,site);
            child.adultAt=now+7200;
            herd.add(child);
            mate.pairUntil=0;
        }
        stock.pairUntil=birth || count>=LIMIT?0:now+1800;
        stock.productAt=now+3600;
        w.bag.take(stock.feed(),1,w.hand);
        w.selectSlot(w.hand);
        w.stage.notice=birth?(stock.hen()?"Chick hatched":"Calf born"):stock.label(now);
        return true;
    }

    void write(DataOutput out) throws IOException {
        out.writeByte(herd.size());
        for(var stock:herd) {
            var a=stock.body;
            out.writeByte(a.kind);
            out.writeDouble(a.x); out.writeDouble(a.y); out.writeDouble(a.z);
            out.writeDouble(a.angle); out.writeDouble(a.vy); out.writeBoolean(stock.walking);
            out.writeLong(stock.adultAt); out.writeLong(stock.pairUntil); out.writeLong(stock.productAt);
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        int n=in.readUnsignedByte();
        if(n>LIMIT*2 || w.version<TripWorld.KARST) throw new IOException("Invalid herd");
        var counts=new int[2];
        herd.clear();
        while(n-->0) {
            int k=in.readUnsignedByte();
            if(!animal(k) || ++counts[k-HEN]>LIMIT) throw new IOException("Invalid livestock");
            double x=in.readDouble(),y=in.readDouble(),z=in.readDouble();
            var stock=new Stock(k,new TripWorld.Cell(TripWorld.floor(x),TripWorld.floor(y),TripWorld.floor(z)));
            var a=stock.body;
            a.x=x; a.y=y; a.z=z; a.angle=in.readDouble(); a.vy=in.readDouble(); stock.walking=in.readBoolean();
            stock.adultAt=in.readLong(); stock.pairUntil=in.readLong(); stock.productAt=in.readLong();
            if(!Double.isFinite(x+y+z+a.angle+a.vy) || !w.inside(a.home) || Math.abs(a.vy)>.4 ||
                stock.adultAt<0 || stock.pairUntil<0 || stock.productAt<stock.pairUntil)
                throw new IOException("Invalid farm state");
            herd.add(stock);
        }
    }
}
