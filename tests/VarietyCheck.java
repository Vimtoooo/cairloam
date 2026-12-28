import com.badlogic.gdx.utils.JsonReader;
import java.util.*;

public class VarietyCheck {
    static TripWorld start(int seed,int seat) {
        var w=new TripWorld(new JsonReader().parse(VarietyCheck.class.getResourceAsStream("/m1-trip.json")),seed,TripWorld.CURRENT);
        w.startExpedition(seat);
        return w;
    }
    static void check(boolean ok,String reason) { if(!ok) throw new AssertionError(reason); }
    public static void main(String[] args) throws Exception {
        Set<String> woods=new HashSet<>(), starts=new HashSet<>(), slopes=new HashSet<>(), rivers=new HashSet<>();
        for(int seed:new int[]{Integer.MIN_VALUE,-91,-1,0,1,2,3,4,5,7,41027,Integer.MAX_VALUE}) {
            var w=start(seed,0);
            var b=start(seed,1);
            check(w.x+1==b.x && w.z==b.z,"different camps");
            for(var p:List.of(w,b)) check(StageE.clear(p,new TripWorld.Cell((int)Math.floor(p.x),(int)p.y,(int)Math.floor(p.z))),"unsafe start");
            starts.add(w.x+"/"+w.z);
            rivers.add(w.landscape.rivers.springs.toString());
            StringBuilder relief=new StringBuilder();
            for(int x=-40;x<=40;x+=5) for(int z=-40;z<=40;z+=5) {
                check(w.landscape.at(x,z).equals(b.landscape.at(x,z)),"seed mismatch");
                relief.append(w.height(x,z)).append(',');
            }
            StringBuilder trunks=new StringBuilder();
            for(int x=-36;x<=36;x++) for(int z=-36;z<=36;z++)
                if(w.landscape.tree(x,w.height(x,z)+1,z)==TripWorld.WOOD) trunks.append(x).append('/').append(z).append(',');
            woods.add(trunks.toString());
            slopes.add(relief.toString());
        }
        System.out.println("Distinct groves, camps, landscapes and rivers across 12 seeds: "+woods.size()+", "+starts.size()+", "+slopes.size()+", "+rivers.size());
        check(woods.size()==12 && starts.size()>=10 && slopes.size()==12 && rivers.size()>=10,"repeating worlds");
        var old=StageCCheck.world(22);
        double original=old.x;
        old.startExpedition(0);
        check(old.x==original,"moved older player");
        var a=start(41027,0);
        var b=start(41027,1);
        a.x=15; a.z=-32;
        b.x=320; b.z=265;
        var fauna=a.stage.land.wildlife;
        var pet=a.meadow.hares[0];
        pet.adultAt=7200;
        check(!pet.settle(a,b,null),"moved a young hare");
        pet.adultAt=0;
        pet.dropped=true;
        check(!pet.settle(a,b,null),"moved loot");
        pet.dropped=false;
        pet.tame=true;
        check(!pet.settle(a,b,null),"moved a pet");
        for(int i=1;i<=10;i++) {
            a.meadow.ticks=i*180;
            fauna.tick(a,a,b);
            for(var h:a.meadow.hares) h.tick(a,a,b,a.meadow.ticks+h.id*7);
        }
        check(fauna.actors.stream().anyMatch(h->h.kind==Wildlife.DUCK && h.range(a)<35),"lake ducks");
        check(fauna.actors.stream().anyMatch(h->h.kind==Wildlife.GOAT && h.range(b)<35),"distant goats");
        check(Arrays.stream(a.meadow.hares).anyMatch(h->Math.hypot(h.x-b.x,h.z-b.z)<36),"distant hares");
        check(fauna.actors.size()<=18,"population limit");
        a.y=a.standingY(15,-32);
        var restored=StageCCheck.reopen(a);
        check(restored.x==a.x && restored.z==a.z,"reset on load");
    }
}
