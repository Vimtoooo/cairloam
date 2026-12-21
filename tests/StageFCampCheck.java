import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Measure decoded responses from two real loopback clients without changing the shipping protocol. */
public class StageFCampCheck {
    static class Counter extends FilterInputStream {
        int bytes;
        Counter(InputStream in) { super(in); }
        public int read() throws IOException {
            int value=super.read();
            if (value!=-1) bytes++;
            return value;
        }
        public int read(byte[] b,int start,int size) throws IOException {
            int n=super.read(b,start,size);
            if (n>0) bytes+=n;
            return n;
        }
    }
    static Counter meter(SharedDesktop client) throws Exception {
        var field=SharedDesktop.class.getDeclaredField("in");
        field.setAccessible(true);
        var counter=new Counter((DataInputStream)field.get(client));
        field.set(client,new DataInputStream(counter));
        return counter;
    }

    static void sample(Path root,int cabinets) throws Exception {
        var a=TrailCheck.world();
        var b=TrailCheck.world();
        var edits=new ArrayList<SharedEdit>();
        var index=new CabinetIndex();
        for (int i=0;i<cabinets;i++) {
            var c=new TripWorld.Cell(i%16-8,40,i<16?3:-3);
            a.bag.add(TripWorld.CABINET,1);
            TrailCheck.check(a.place(c,TripWorld.CABINET),"Cabinet placement");
            edits.add(new SharedEdit(c,TripWorld.CABINET));
            var chest=a.chest(c);
            for (int j=0;j<64;j++) chest.put(j*2L,256*(j%2==0?TripWorld.CLAY:TripWorld.SLATE)+1);
            String name="Supplies "+i;
            a.stage.land.labels.put(c,name);
            index.observe(c,chest.id,name,chest.totals);
        }
        if (cabinets>0) {
            for (int i=0;i<10000;i++) {
                var matches=index.search("clay");
                TrailCheck.check(matches.size()==cabinets && matches.get(i%cabinets).count()==32,"Stale result");
            }
        }
        a.health=b.health=2;
        a.food=3;
        a.bag.add(TripWorld.LEAVES,2);
        TrailCheck.check(a.eat() && a.food==5,"Meal");
        b.food=4;
        var path=root.resolve("camp"+cabinets+".save");
        try (var storage=new SharedSave(path,n->{})) {
            storage.commit(new TripWorld[]{a,b},new int[2],edits);
        }
        long before=Files.size(path);
        try (var host=new MenuHost(new WorldLibrary.Entry(path,"Camp",41027,true,0),0)) {
            var first=new SharedDesktop(host.port(),1);
            var second=new SharedDesktop(host.port(),2);
            try {
                second.prepare(); first.prepare();
                var one=meter(first);
                var two=meter(second);
                int count=cabinets==0?100:440;
                for (int i=0;i<count;i++) {
                    Thread.sleep(50);
                    first.exchange(0,SharedDesktop.Interaction.LOOK);
                    second.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                TrailCheck.check(first.world.stage.land.labels.size()==cabinets &&
                    second.world.stage.land.labels.size()==cabinets,"Shared labels");
                if (cabinets>0) TrailCheck.check(first.world.health==3 && first.world.food==4 &&
                    second.world.health==2 && second.world.food==4,"Independent recovery");
                System.out.printf(Locale.ROOT,"%d cabinets, %d pairs, %.1f and %.1f bytes per reply%n",
                    cabinets,count,(double)one.bytes/count,(double)two.bytes/count);
            } finally { first.closeSocket(); second.closeSocket(); }
        }
        System.out.println("Shared save before / after "+before+" / "+Files.size(path));
        try (var storage=new SharedSave(path,n->{})) {
            var loaded=TrailCheck.world();
            storage.open(new TripWorld[]{loaded,TrailCheck.world()},new int[2],new ArrayList<>());
            TrailCheck.check(loaded.stage.land.labels.size()==cabinets,"Lost cabinet labels");
            if (cabinets>0) loaded=endurance(root,loaded,index);
            for (var c:loaded.stage.land.labels.keySet()) {
                var chest=loaded.chest(c);
                for (int j=0;j<128;j++) {
                    int expected=j%2!=0?0:256*(j%4==0?TripWorld.CLAY:TripWorld.SLATE)+1;
                    TrailCheck.check(chest.get(j)==expected,"Fragmented cabinet reload");
                }
            }
        }
    }
    // Exercise inventory lookup and periodic solo saves over one simulated hour at camp.
    static TripWorld endurance(Path root,TripWorld w,CabinetIndex index) throws Exception {
        Path save=root.resolve("endurance.save");
        w.stage.land.rules=WorldRules.defaults(0,0);
        w.x=.5; w.y=41; w.z=3.5;
        for (int minute=1;minute<=60;minute++) {
            for (int tick=0;tick<3600;tick++) {
                w.advanceClock();
                w.playerStep(0,0,0,false,false,false);
                if (tick%60==0) {
                    var c=new TripWorld.Cell((tick/60)%16-8,40,minute%2==0?3:-3);
                    var chest=w.chest(c);
                    int clay=TripWorld.CLAY*256+1;
                    chest.put(0,0);
                    index.observe(c,chest.id,w.stage.land.labels.get(c),chest.totals);
                    TrailCheck.check(index.search("clay").stream().anyMatch(r->r.cell().equals(c) && r.count()==31),"Withdrawal");
                    chest.put(0,clay);
                    index.observe(c,chest.id,w.stage.land.labels.get(c),chest.totals);
                }
            }
            w.save(save,()->{});
            if (minute==1 || minute%15==0) {
                System.out.println("Minute "+minute+" bytes "+Files.size(save));
                w=TrailCheck.world();
                w.load(save);
                TrailCheck.check(w.stage.land.labels.size()==32 && w.y==41,"Camp reload");
            }
        }
        return w;
    }

    public static void main(String[] args) throws Exception {
        var root=Files.createDirectory(Path.of(args[0]));
        sample(root,0);
        sample(root,32);
        System.out.println("Shared camp passed");
    }
}
