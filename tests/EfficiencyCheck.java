import java.nio.file.*;
import java.util.*;

/** Instrument the same contact timer used by desktop and host. */
public class EfficiencyCheck extends StageCCheck {
    static final TripWorld.Cell TARGET=new TripWorld.Cell(2,24,2);

    static void loadout(TripWorld w,int... gear) {
        w.enableTools();
        w.bag.copyFrom(new FieldBag());
        for(int k:gear) w.giveGear(k,FieldBag.limit(k));
        w.selectSlot(0);
    }

    static void switches() {
        var w=world();
        w.setTile(TARGET,TripWorld.STONE);
        loadout(w,FieldBag.COPPER,TripWorld.IRON_PICK,FieldBag.COBALT,TripWorld.RUBY_PICK,
            TripWorld.STAR_PICK,FieldBag.BRACED,FieldBag.SWIFT,FieldBag.SWIFT);
        var d=new Dig();
        for(int slot=0;slot<8;slot++) {
            w.selectSlot(slot);
            long start=slot*200_000_000L;
            check(d.hold(w,TARGET,TripWorld.STONE,start)<.01,"ME1-AC2 carried progress into slot "+slot);
            float partial=d.hold(w,TARGET,TripWorld.STONE,start+140_000_000L);
            check(partial>.1 && partial<1,"ME1-AC2 continuous contact");
        }
    }

    static void timing() {
        var w=world();
        w.startExpedition(0);
        loadout(w);
        check(w.miningMillis(TripWorld.SAND)<w.miningMillis(TripWorld.SOIL) &&
            w.miningMillis(TripWorld.SOIL)<w.miningMillis(TripWorld.CLAY),"ME1 soft hardness");
        check(!w.miningHint(TripWorld.STONE).isEmpty(),"ME1 hands on stone");
        for(int k:new int[]{TripWorld.WOOD,TripWorld.WILLOW,TripWorld.PINE,TripWorld.PLANKS,
                TripWorld.SOIL,TripWorld.SAND,TripWorld.CLAY}) {
            w.setTile(TARGET,k);
            loadout(w);
            int hands=w.miningMillis(k);
            int tool=TripWorld.affinity(k)==TripWorld.Affinity.AXE?FieldBag.AXE:FieldBag.SPADE;
            loadout(w,tool==FieldBag.AXE?FieldBag.SPADE:FieldBag.AXE,tool);
            check(w.miningMillis(k)==hands,"ME1 wrong tool bonus "+k);
            w.mine(TARGET);
            check(w.bag.quantity[0]==64,"ME1 wrong wear");
            w.setTile(TARGET,k);
            w.selectSlot(1);
            check(w.miningMillis(k)<hands,"ME1 missing bonus "+k);
            finish(w,k);
            check(w.bag.quantity[1]==63 && w.bag.count(k)==2,"ME1 wear or drop "+k);
        }
        for(int k:new int[]{TripWorld.STONE,TripWorld.MASONRY,TripWorld.SHALE,TripWorld.IRON,TripWorld.STARSTEEL}) {
            int last=TripWorld.hardnessMillis(k);
            for(int gear:new int[]{FieldBag.PICK,FieldBag.COPPER,TripWorld.IRON_PICK,FieldBag.COBALT,
                    TripWorld.RUBY_PICK,TripWorld.STAR_PICK}) {
                loadout(w,gear);
                if(!w.miningHint(k).isEmpty()) continue;
                w.setTile(TARGET,k);
                int ms=w.miningMillis(k);
                check(ms<last,"ME1 quality "+gear+" "+k);
                last=ms;
                finish(w,k);
                check(w.bag.quantity[0]==FieldBag.limit(gear)-1 && w.bag.count(k)==1,"ME1 pick wear");
            }
        }
        loadout(w,FieldBag.PICK);
        check(!w.miningHint(TripWorld.STARSTEEL).isEmpty() && !w.miningHint(TripWorld.FOUNDATION).isEmpty(),
            "ME1 protected materials");
        w.setTile(TARGET,TripWorld.PINE);
        loadout(w,FieldBag.AXE);
        w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        w.mine(TARGET);
        check(w.tile(TARGET)==TripWorld.PINE && w.bag.quantity[0]==64,"ME1 rejected harvest spent wear");
    }

    static void finish(TripWorld w,int kind) {
        var d=new Dig();
        check(d.target(w,new TripWorld.RayHit(TARGET,Pieces.above(TARGET)),"T"),"ME1 rejected target "+kind);
        int ms=w.miningMillis(kind);
        for(int t=0;t<ms;t+=100)
            check(d.hold(w,TARGET,kind,t*1_000_000L)<1,"ME1 early break");
        check(d.hold(w,TARGET,kind,(ms-1)*1_000_000L)<1 && d.hold(w,TARGET,kind,ms*1_000_000L)==1,
            "ME1 threshold "+kind);
        int id=w.lastIntent+1;
        w.act(id,"mine",TARGET);
        w.act(id,"mine",TARGET);
        check(w.tile(TARGET)==0,"ME1 break failed "+kind);
    }

    static void hosted() throws Exception {
        var dir=Files.createTempDirectory("efficiency-");
        var path=dir.resolve("mine.save");
        var entry=new WorldLibrary.Entry(path,"Efficiency",41027,true,0);
        var w=world(); var v=world();
        w.startExpedition(0); v.startExpedition(1);
        w.x=w.z=.5; w.y=41;
        loadout(w,FieldBag.COBALT,TripWorld.STAR_PICK,FieldBag.AXE,FieldBag.SPADE);
        int[] layers={TripWorld.STONE,TripWorld.PINE,TripWorld.CLAY,TripWorld.STONE};
        var edits=new ArrayList<SharedEdit>();
        for(int i=0;i<layers.length;i++) {
            var c=new TripWorld.Cell(0,40-i,0);
            w.setTile(c,layers[i]);
            edits.add(new SharedEdit(c,layers[i]));
        }
        try(var save=new SharedSave(path,n->{})) { save.commit(new TripWorld[]{w,v},new int[2],edits); }
        try {
            for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
                var client=new SharedDesktop(host.port(),1);
                try {
                    client.prepare(); client.pitch=-Math.PI/2;
                    if(pass==0) {
                        client.exchange(0,SharedDesktop.Interaction.MINE);
                        Thread.sleep(120);
                        client.exchange(0,SharedDesktop.Interaction.MINE);
                        check(client.dig.progress>.1,"ME1 hosted initial contact");
                        for(int i=0;i<3;i++) {
                            var c=edits.get(i).cell();
                            client.pendingBelt=i+1;
                            client.exchange(0,SharedDesktop.Interaction.MINE);
                            check(client.dig.progress>0 && client.dig.progress<.01 && client.world.tile(c)==layers[i],
                                "ME1 fresh hosted contact "+i);
                            for(int t=0;t<65 && client.world.tile(c)!=0;t++) {
                                Thread.sleep(25);
                                client.exchange(0,SharedDesktop.Interaction.MINE);
                            }
                            check(client.world.tile(c)==0,"ME1 hosted completion "+i);
                            client.exchange(0,SharedDesktop.Interaction.LOOK);
                        }
                    }
                    var b=client.world.bag;
                    check(b.quantity[0]==192 && b.quantity[1]==191 && b.quantity[2]==63 && b.quantity[3]==63,
                        "ME1 hosted wear "+pass);
                    for(int i=0;i<3;i++) check(b.count(layers[i])==1,"ME1 hosted drops "+pass);
                } finally { client.closeSocket(); }
            }
        } finally {
            Files.deleteIfExists(path);
            Files.deleteIfExists(dir.resolve("mine.save.lock"));
            Files.deleteIfExists(dir);
        }
    }

    public static void main(String[] args) throws Exception {
        var w=world();
        loadout(w,FieldBag.AXE);
        var pine=new TripWorld.Cell(-33,15,-193);
        var willow=new TripWorld.Cell(-221,9,-112);
        check(w.miningMaterial(pine,w.tile(pine))==TripWorld.PINE &&
            w.miningMaterial(willow,w.tile(willow))==TripWorld.WILLOW,"ME1 natural logs");
        w.mine(pine); w.mine(willow);
        check(w.bag.quantity[0]==62 && w.bag.count(TripWorld.PINE)==1 &&
            w.bag.count(TripWorld.WILLOW)==1,"ME1 natural wood yield");
        switches();
        timing();
        hosted();
        System.out.println("Mining efficiency checks passed");
    }
}
