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
    static void impact(boolean wall) throws Exception {
        var w=start(7,0);
        for(int x=-2;x<=5;x++) for(int z=-1;z<=1;z++) w.setTile(new TripWorld.Cell(x,39,z),TripWorld.SOIL);
        if(wall) w.setTile(new TripWorld.Cell(2,40,0),TripWorld.STONE);
        var h=w.meadow.hares[0];
        h.x=1; h.y=40; h.z=0; h.steps=0; h.tame=true;
        w.x=.5; w.y=40; w.z=.5;
        var aim=PlayActions.aim(w,0,Math.atan2(-1.23,1));
        check(aim.hare()==h && aim.attack(w),"missed hare");
        for(int i=0;i<4;i++) w.advanceClock();
        double early=h.px();
        check(early>1.5,"no momentum");
        var copy=StageCCheck.reopen(w);
        for(int i=0;i<32;i++) { w.advanceClock(); copy.advanceClock(); }
        check(h.px()==copy.meadow.hares[0].px() && h.pz()==.5,"resume");
        check(wall?h.px()<=1.79:h.px()>2.4 && h.px()>early,"snap back or wall penetration "+h.px());
        check(w.meadow.combat.response(w,0,h.px(),40,.5).red()==0,"lingering tint");
    }
    static void goat() {
        var w=start(7,0);
        for(int x=-2;x<=2;x++) for(int z=-4;z<=2;z++) w.setTile(new TripWorld.Cell(x,39,z),TripWorld.SOIL);
        var goat=new Wildlife.Actor(Wildlife.GOAT,new TripWorld.Cell(0,40,0));
        w.stage.land.wildlife.actors.add(goat);
        w.x=.5; w.y=40; w.z=1.5;
        var target=w.meadow.frontier.targets(w).stream().filter(t->t.id()==Frontier.enemyId(goat)).findFirst().orElseThrow();
        check(w.meadow.combat.hit(w,target,null),"goat attack");
        double peak=40;
        for(int i=0;i<36;i++) { w.advanceClock(); peak=Math.max(peak,goat.y); }
        check(peak>40.2 && peak<=40.4 && goat.y==40 && goat.z<-.1,"goat motion");
        var after=w.meadow.frontier.targets(w).stream().filter(t->t.id()==target.id()).findFirst().orElseThrow();
        check(after.z()==goat.z && after.x()==goat.x,"target detached from actor");
    }
    public static void main(String[] args) throws Exception {
        caves(); impact(false); impact(true); goat();
        shoreline(29);
        shoreline(TripWorld.CURRENT);
    }
}
