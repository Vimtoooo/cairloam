import java.util.*;

public class CorrectionsCheck extends WeatherCheck {
    static void shoreline(int version) throws Exception {
        var w=world(7,version);
        w.startExpedition(0);
        var r=w.caves.region(-500,-500);
        var source=r.basins.getLast();
        w.x=source.x()+.5; w.y=source.y()+2; w.z=source.z()+.5;
        check(w.lava(source.x(),source.y(),source.z()),"dry");
        var exits=new HashSet<TripWorld.Cell>();
        for(var c:r.flow) if(c.y()==source.y() && w.tile(Runoff.shift(c,0,-1,0))!=0)
            for(var side:Runoff.sides) {
                var edge=Runoff.side(c,side);
                if(!r.flow.contains(edge)&&w.tile(edge)==0) exits.add(edge);
            }
        check(exits.size()>4,"shoreline");
        var blocked=exits.iterator().next();
        exits.remove(blocked);
        for(int i=0;i<11;i++) {
            w.advanceClock();
            if(i==5) w.setTile(blocked,TripWorld.STONE);
        }
        for(var p:exits) check(!w.lava(p.x(),p.y(),p.z()),"early");
        w.advanceClock();
        for(var p:exits) check(w.lava(p.x(),p.y(),p.z()),"stranded "+p);
        check(!w.lava(blocked.x(),blocked.y(),blocked.z()),"flow inside wall");
        var copy=StageCCheck.reopen(w);
        for(var p:exits) check(copy.lava(p.x(),p.y(),p.z()),"reload "+p);
    }
    static void caves() throws Exception {
        var w=start(7,0);
        int routes=0,ruins=0,ponds=0;
        var headings=new HashSet<String>();
        TripWorld.Cell pool=null;
        for(int x=-512;x<512;x+=128) for(int z=-512;z<512;z+=128) {
            var r=w.caves.region(x,z);
            if(r.path.isEmpty()) continue;
            routes++;
            if(r.site!=null) ruins++;
            var a=r.path.getFirst(); var b=r.path.getLast();
            headings.add(Integer.signum(b.x()-a.x())+":"+Integer.signum(b.z()-a.z()));
            if(!r.water.isEmpty()) {
                ponds++;
                for(var c:r.water) if(w.water(c.x(),c.y(),c.z())) {
                    check(c.y()<0 && !w.lava(c.x(),c.y(),c.z()),"bad cave water");
                    if(w.water(c.x(),c.y()-1,c.z())) pool=c;
                }
            }
        }
        System.out.println(routes+" entrances, "+ruins+" sites, "+ponds+" ponds");
        check(routes>=32 && ruins>0 && ruins*2<routes && ponds>10 && headings.size()>=5,"cave variety");
        check(pool!=null,"no deep pond");
        w.setTile(pool,TripWorld.STONE);
        check(!w.water(pool.x(),pool.y(),pool.z()),"water in wall");
        w.setTile(pool,0);
        check(w.water(pool.x(),pool.y(),pool.z()),"lost spring");
    }
    public static void main(String[] args) throws Exception {
        caves();
        shoreline(29);
        shoreline(TripWorld.CURRENT);
    }
}
