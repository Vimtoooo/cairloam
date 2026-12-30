import java.nio.file.*;
import java.util.*;

public class WeatherCheck extends RegionalCheck {
    static void move(TripWorld w,int x,int z) {
        w.x=x+.5; w.z=z+.5; w.y=w.height(x,z)+1;
    }
    static void phase(TripWorld w,int elapsed) {
        w.timeOfDay=(11*TripWorld.HOUR+Math.floorMod(w.seed,3*TripWorld.HOUR)+elapsed)%TripWorld.DAY;
    }
    static void boundary() {
        var w=start(7,0);
        var b=start(7,1);
        phase(w,13*TripWorld.HOUR);
        b.timeOfDay=w.timeOfDay;
        move(w,90,196);
        check(w.rain()==0 && w.snow()==0 && !Storm.heavy(w) && Storm.fog(w)==0,"wet desert");
        move(w,198,284);
        check(w.rain()==.75f && !Storm.heavy(w),"meadow lightning");
        move(w,-198,-120);
        check(Storm.fog(w)>.7f && Storm.heavy(w),"swamp");
        move(w,-32,310);
        check(Storm.heavy(w) && Storm.fog(w)>.3f,"pine");
        int x=91,z=230;
        move(w,x,z);
        check(w.snow()==1 && Storm.thunderAt(w,x+1,z),"lost snow line");
        move(b,x+1,z);
        check(w.rain()==0 && !Storm.heavy(w) && b.rain()==1 && b.snow()==0,"boundary");
        System.out.println("Snow to thunder at "+x+" to "+(x+1)+", Z "+z);
        move(w,x+1,z);
        check(w.weatherLabel().equals(b.weatherLabel()) && Storm.fog(w)==Storm.fog(b),"same weather");
        phase(w,18*TripWorld.HOUR);
        move(w,-198,-120);
        check(w.rain()==0 && Storm.fog(w)==1,"dawn fog");
        move(w,90,196);
        check(Storm.fog(w)==0,"desert fog");
        var old=world(7,27);
        move(old,84,254);
        phase(old,13*TripWorld.HOUR);
        check(old.rain()==1 && old.snow()==0 && Storm.heavy(old),"legacy weather");
    }
    static void hazards() {
        var host=start(7,0);
        var guest=start(7,1);
        move(host,90,196);
        move(guest,-198,-120);
        phase(host,420*55);
        guest.timeOfDay=host.timeOfDay;
        check(host.rain()==0 && Storm.heavy(guest),"split seats");
        host.storm.tick(host,null,guest);
        check(host.storm.impact!=null,"dry host suppressed guest strike");
        var roof=new TripWorld.Cell(-10,10,0);
        move(host,-10,0);
        host.setTile(roof,TripWorld.ROSE_PANEL);
        check(host.sheltered(),"panel roof");
        host.storm.strike(host,-10,0,host);
        check(host.health==TripWorld.MAX_HEALTH && host.storm.fires.isEmpty() && host.tile(roof)==TripWorld.ROSE_PANEL,"build damage");
        host.setTile(roof,0);
        host.storm.strike(host,-10,0,host);
        check(host.health==TripWorld.MAX_HEALTH-1,"exposed strike");
        var trunk=new TripWorld.Cell(-32,14,310);
        move(host,90,196);
        phase(host,TripWorld.HOUR);
        host.storm.ignite(host,trunk,0);
        check(host.storm.fires.containsKey(trunk),"natural pine fuel");
        for(int i=0;i<46;i++) host.storm.tick(host,null,null);
        check(!host.storm.fires.containsKey(trunk) && host.tile(trunk)==TripWorld.WOOD,"remote rain ignored");
        host.setTile(trunk,TripWorld.WOOD);
        host.storm.ignite(host,trunk,0);
        check(!host.storm.fires.containsKey(trunk),"player wood burned");
    }
    static void shared() throws Exception {
        var dir=Files.createTempDirectory("front-");
        var file=dir.resolve("storm.shared");
        var a=start(7,0);
        var b=start(7,1);
        phase(a,13*TripWorld.HOUR);
        b.timeOfDay=a.timeOfDay;
        move(a,198,284);
        a.y=-35;
        a.survey.explore(a);
        a.survey.apply(a,new Survey.Command(Survey.DEEP,0,198,284,""),null);
        move(a,84,254); move(b,-198,-120);
        try(var save=new SharedSave(file,n->{})) {
            save.commit(new TripWorld[]{a,b},new int[2],List.of());
        }
        var entry=new WorldLibrary.Entry(file,"Front",7,true,0);
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                if(pass==0) { first.prepare(); second.prepare(); }
                else { second.prepare(); first.prepare(); }
                first.exchange(0,SharedDesktop.Interaction.LOOK);
                second.exchange(0,SharedDesktop.Interaction.LOOK);
                var p=first.world; var q=second.world;
                check(p.snow()==1 && Storm.heavy(q),"regional snapshot");
                check(p.survey.layer(1)==2 && p.survey.known(p,198,284,2) &&
                      !q.survey.known(q,198,284,2) && q.survey.pins.isEmpty(),"shared private depths");
                // Compare both client replicas at the very same tick, independent of network delay.
                q.timeOfDay=p.timeOfDay;
                for(var w:List.of(p,q)) {
                    check(Storm.snowAt(w,84,254)==1 && Storm.thunderAt(w,-198,-120),"client forecast");
                    check(!Storm.thunderAt(w,90,196),"desert strike");
                }
                move(p,91,230); move(q,91,230);
                check(p.snow()==1 && p.weatherLabel().equals(q.weatherLabel()),"shared snow");
                move(p,92,230); move(q,92,230);
                check(Storm.heavy(q) && p.weatherLabel().equals(q.weatherLabel()),"shared thunder");
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.delete(file); Files.deleteIfExists(dir.resolve("storm.shared.lock")); Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        boundary(); hazards(); shared();
    }
}
