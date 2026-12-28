import java.nio.file.*;
import java.util.*;

public class SkiffCheck {
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); }
    static TripWorld.Cell c(int x,int y,int z) { return new TripWorld.Cell(x,y,z); }
    static TripWorld launch() {
        var w=StageCCheck.world();
        var bench=c(12,42,0);
        w.setTile(bench,TripWorld.BENCH);
        var recipe=TripWorld.Recipe.shared.stream().filter(r->r.output==TripWorld.SKIFF).findFirst().orElseThrow();
        w.bag.add(TripWorld.PLANKS,5);
        check(!w.applyRecipe(null,recipe) && w.applyRecipe(bench,recipe),"bench skiff");
        w.equip(TripWorld.SKIFF);
        w.x=13.5; w.z=-31.5; w.y=7;
        w.setTile(c(13,6,-32),TripWorld.STONE);
        double pitch=-.69;
        check(c(15,6,-32).equals(Bucket.target(w,0,pitch)),"lake target");
        for(var block:List.of(c(15,8,-31),c(16,6,-32))) {
            w.setTile(block,TripWorld.STONE);
            check(!Skiff.use(w,0,pitch) && w.bag.count(TripWorld.SKIFF)==1,"blocked launch");
            w.setTile(block,0);
        }
        check(Skiff.use(w,0,pitch) && w.bag.count(TripWorld.SKIFF)==0,"launch");
        return w;
    }
    static void journey() throws Exception {
        var w=launch();
        check(Skiff.use(w,0,-.69) && Skiff.aboard(w)!=null,"board");
        w=StageCCheck.reopen(w);
        check(Skiff.aboard(w)!=null && w.meadow.skiffs.size()==1,"save afloat");
        for(int y=7;y<=9;y++) w.setTile(c(13,y,-32),TripWorld.STONE);
        w.playerStep(0,0,0,false,true,false);
        check(Skiff.aboard(w)!=null && w.stage.notice.contains("bank"),"blocked exit");
        for(int y=7;y<=9;y++) w.setTile(c(13,y,-32),0);
        w.playerStep(0,0,0,false,true,false);
        check(Skiff.aboard(w)==null && w.x==13.5,"land");
        w.crouched=true;
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(!Skiff.use(w,0,-.36) && w.meadow.skiffs.size()==1,"full pack lost hull");
        w.bag.take(TripWorld.SOIL,FieldBag.LIMIT,0);
        check(Skiff.use(w,0,-.36) && !Skiff.use(w,0,-.36),"recover once");
        w=StageCCheck.reopen(w);
        check(w.bag.count(TripWorld.SKIFF)==1 && w.meadow.skiffs.isEmpty(),"no duplicate after reload");
    }
    static void drained() {
        var w=launch();
        check(Skiff.use(w,0,-.69),"board before drainage");
        var h=Skiff.aboard(w);
        for(int x=14;x<=16;x++) for(int z=-33;z<=-31;z++)
            for(int y=1;y<=6;y++) w.runoff.dry.add(c(x,y,z));
        h.settle(w);
        check(h.pilot==0 && h.y<6.9 && w.meadow.skiffs.size()==1,"grounded skiff");
    }
    static void crossing() {
        var w=launch();
        check(Skiff.use(w,0,-.69),"board for crossing");
        int paddling=0,swimming=0,walking=0;
        while(w.x<19.5 && paddling++<120) w.playerStep(1,0,0,false,false,false);
        check(w.x>=19.5,"lake crossing stalled");
        for(int i=0;i<60;i++) w.playerStep(-1,0,0,false,false,false);
        check(w.x>14.75 && w.x<15.1,"pier collision");
        w.playerStep(0,0,0,false,true,false);
        check(Skiff.aboard(w)==null,"land after return");
        w.meadow.skiffs.clear();
        w.x=15.5; w.y=6.45;
        while(w.x<19.5 && swimming++<180) w.playerStep(1,0,0,false,false,false);
        check(w.x>=19.5,"swim comparison stalled");
        w.x=15.5; w.y=7; w.z=.5;
        while(w.x<19.5 && walking++<120) w.playerStep(1,0,0,false,false,false);
        System.out.println("Four blocks in ticks: paddle "+paddling+", walk "+walking+", swim "+swimming);
        check(w.x>=19.5 && paddling<walking && walking<swimming,"travel speeds");
    }
    static void survey(int seed) {
        var w=VarietyCheck.start(seed,0);
        var map=w.landscape.rivers;
        var r=map.springs.get(0);
        var h=new Skiff(1,0,0,0,0);
        int clear=0,turns=0,drops=0,exits=0;
        boolean paddled=false;
        for(int n=0;n<400 && !r.lake();n++) {
            var next=map.at(r.x()+r.dx(),r.z()+r.dz());
            if(next.level()<r.level()) drops++;
            if(r.dz()!=next.dz()) turns++;
            h.x=r.x()+.5; h.z=r.z()+.5; h.y=r.level()+.9;
            if(h.clear(w,h.x,h.y,h.z)) {
                clear++;
                if(h.land(w)) exits++;
                else {
                    for(int sign:new int[]{-1,1}) {
                        h.z=r.z()+.5+sign*(r.radius()-1);
                        if(h.clear(w,h.x,h.y,h.z) && h.land(w)) {
                            if(exits==0) System.out.println("Landing from "+h.x+","+h.y+","+h.z+" to "+w.x+","+w.y+","+w.z);
                            exits++;
                            break;
                        }
                    }
                    h.z=r.z()+.5;
                }
                if(!paddled && next.level()==r.level()) {
                    double x=h.x,z=h.z;
                    double heading=Math.atan2(r.dz(),r.dx());
                    h.paddle(w,0,0,heading,false);
                    check((h.x-x)*r.dx()+(h.z-z)*r.dz()>0,"downstream");
                    h.paddle(w,-1,0,heading,false);
                    check((h.x-x)*r.dx()+(h.z-z)*r.dz()<0,"upstream");
                    System.out.println("Seed "+seed+" drift at "+r.x()+","+r.level()+","+r.z());
                    paddled=true;
                }
            }
            r=next;
        }
        System.out.println("Clear centers "+clear+", turns "+turns+", drops "+drops+", exits "+exits);
        check(paddled && exits>0 && clear>50 && r.lake(),"river survey");
        h.x=15.5; h.z=-31.5; h.y=6.9;
        check(h.clear(w,h.x,h.y,h.z),"lake clearance");
    }
    static void claim(SharedDesktop d,double yaw,double pitch) throws Exception {
        d.yaw=yaw; d.pitch=pitch;
        int key=Skiff.key(d.world,yaw,d.pitch);
        check(key<0,"client sees empty hull");
        d.fieldAction=new SharedMining.Move(key,d.world.bag.token(d.world.hand),0,false,SharedMining.SKIFF);
        d.exchange(0,SharedDesktop.Interaction.LOOK);
    }
    static void shared() throws Exception {
        var w=launch();
        var b=StageCCheck.world();
        b.x=17.5; b.z=-31.5; b.y=7;
        w.setTile(c(17,6,-32),TripWorld.STONE);
        var dir=Files.createTempDirectory("skiff-");
        var file=dir.resolve("game.shared");
        var edits=new ArrayList<SharedEdit>();
        for(var e:w.edits.entrySet()) edits.add(new SharedEdit(e.getKey(),e.getValue()));
        try(var save=new SharedSave(file,n->{})) { save.commit(new TripWorld[]{w,b},new int[2],edits); }
        var entry=new WorldLibrary.Entry(file,"Boats",41027,true,0);
        for(int attempt=0;attempt<3;attempt++) try(var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                if(attempt==2) {
                    first.prepare(); second.prepare();
                    check(Skiff.aboard(first.world).pilot==1 && Skiff.aboard(second.world).passenger==2,
                        "reverse reconnect helm");
                    continue;
                }
                second.prepare(); first.prepare();
                if(attempt==0) { claim(first,0,-.69); claim(second,Math.PI,-.69); }
                check(Skiff.aboard(first.world)!=null && Skiff.aboard(second.world)==null &&
                    second.world.meadow.skiffs.get(0).pilot==1,"single pilot after stale claim or restart");
                if(attempt==1) {
                    claim(first,0,-1.5);
                    second.exchange(0,SharedDesktop.Interaction.LOOK);
                    claim(second,Math.PI,-.69);
                    check(Skiff.aboard(second.world).passenger==2,"invite");
                    double start=second.world.x;
                    second.exchange(1,SharedDesktop.Interaction.LOOK);
                    Thread.sleep(100);
                    second.exchange(0,SharedDesktop.Interaction.LOOK);
                    check(Math.abs(second.world.x-start)<.01,"passenger steered");
                    first.closeSocket();
                    for(int i=0;i<40 && Skiff.aboard(second.world).pilot!=2;i++) {
                        Thread.sleep(25); second.exchange(0,SharedDesktop.Interaction.LOOK);
                    }
                    check(Skiff.aboard(second.world).pilot==2,"handover");
                    var back=new SharedDesktop(host.port(),1);
                    try {
                        back.prepare();
                        check(Skiff.aboard(back.world).passenger==1 && !back.world.submerged() &&
                            !back.world.blocked(back.world.x,back.world.y,back.world.z),"safe return");
                    } finally { back.closeSocket(); }
                }
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        Files.deleteIfExists(file);
        Files.deleteIfExists(dir.resolve("game.shared.lock"));
        Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        survey(41027); survey(7); crossing(); drained(); journey(); shared();
        System.out.println("Skiff checks passed");
    }
}
