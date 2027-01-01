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

    static void edges() throws Exception {
        var bench=Pieces.above(TARGET);
        for(int tool:new int[]{FieldBag.AXE,FieldBag.SPADE}) {
            var w=world(); w.startExpedition(0);
            loadout(w,tool);
            w.setTile(bench,TripWorld.BENCH);
            int k=tool==FieldBag.AXE?TripWorld.PINE:TripWorld.CLAY;
            int basic=w.miningMillis(k);
            w.bag.add(TripWorld.IRON_BAR,2); w.bag.add(TripWorld.CO_BAR,1);
            w.bag.add(TripWorld.SHALE,3);
            check(!w.applyRecipe(null,TripWorld.Recipe.IRON_EDGE) &&
                !w.applyRecipe(bench,TripWorld.Recipe.COBALT_EDGE),"ME1 bench and tier gate");
            check(w.takeResult(bench,TripWorld.Recipe.IRON_EDGE,false) &&
                !w.applyRecipe(bench,TripWorld.Recipe.IRON_EDGE) &&
                w.bag.count(TripWorld.IRON_BAR)==1 && w.bag.count(TripWorld.SHALE)==2,"ME1 iron cost");
            int iron=w.miningMillis(k);
            check(iron<basic && w.applyRecipe(bench,TripWorld.Recipe.COBALT_EDGE) &&
                w.miningMillis(k)<iron,"ME1 edge speed");
            w.setTile(TARGET,k);
            w.mine(TARGET);
            check(w.stage.uses[w.stage.tool]==63 && w.edgeTier()==2,"ME1 edge wear");
            w.bag.add(TripWorld.CU_BAR,1);
            check(w.applyRecipe(bench,TripWorld.Recipe.MEND) && w.edgeTier()==2 &&
                w.stage.uses[w.stage.tool]==64,"ME1 edge repair");
            w.bag.quantity[0]=129; w.selectSlot(0);
            var box=Runoff.shift(TARGET,2,0,0);
            w.setTile(box,TripWorld.BOX);
            w.boxes.put(box,new int[TripWorld.BLOCK_NAMES.length]);
            w.chest(box).store(w.bag,0);
            w.selectSlot(0);
            w=reopen(w);
            w.chest(box).move(w.bag,0,false);
            w.bag.move(0,false);
            w.selectSlot(0);
            check(w.edgeTier()==2 && w.equipmentDetail().contains("1/64"),"ME1 last use saved");
            w.setTile(TARGET,k); w.mine(TARGET);
            check(w.bag.kind[0]==0 && w.bag.quantity[0]==0,"ME1 worn edge must break");
        }
    }

    static void construction() {
        var w=world();
        loadout(w,FieldBag.AXE,FieldBag.PICK);
        int stone=w.miningMillis(TripWorld.STAIRS);
        w.selectSlot(1);
        check(w.miningMillis(TripWorld.STAIRS)<stone && w.effective(TripWorld.SLAB),"ME1 stone fittings");
        w.selectSlot(0);
        w.pieces.builds.put(w,TARGET,new Joinery.Part(Joinery.Form.STAIRS,TripWorld.WILLOW,0,false,0,0,"",0));
        var d=new Dig();
        d.hold(w,TARGET,w.tile(TARGET),0);
        check(d.detail(w).contains("Willow wood") && d.detail(w).contains("333 ms"),"ME1 shaped hint");
        check(d.hold(w,TARGET,w.tile(TARGET),150_000_000)>.4,"ME1 wooden stairs");
        w.bag.quantity[0]=128;
        w.selectSlot(0);
        check(d.hold(w,TARGET,w.tile(TARGET),200_000_000)<.01,"ME1 changed edge");
        check(d.detail(w).contains("Iron axe") && d.detail(w).contains("250 ms"),"ME1 edge hint");
        w.giveGear(FieldBag.SPADE,64);
        w.equip(FieldBag.SPADE);
        d.hold(w,TARGET,w.tile(TARGET),220_000_000);
        check(d.detail(w).contains("Faster with an axe") && d.detail(w).contains("1000 ms"),"ME1 advice");
        d.cancel();
        check(d.detail(w).isEmpty(),"ME1 release hint");
        w.selectSlot(0);
        w.mine(TARGET);
        check(w.bag.count(TripWorld.WILLOW)==1 && w.bag.quantity[0]==127,"ME1 shaped wear");
    }

    static void hosted() throws Exception {
        var dir=Files.createTempDirectory("efficiency-");
        var path=dir.resolve("mine.save");
        var entry=new WorldLibrary.Entry(path,"Efficiency",41027,true,0);
        var w=world(); var v=world();
        w.startExpedition(0); v.startExpedition(1);
        w.x=w.z=.5; w.y=41;
        loadout(w,FieldBag.COBALT,TripWorld.STAR_PICK,FieldBag.AXE,FieldBag.SPADE);
        w.bag.quantity[2]=128;
        w.bag.quantity[3]=192;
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
                        check(client.routeHint().contains("Cobalt pick"),"ME1 hosted details");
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
                    check(b.quantity[0]==192 && b.quantity[1]==191 && b.quantity[2]==127 && b.quantity[3]==191,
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
        construction();
        edges();
        hosted();
        System.out.println("Mining efficiency checks passed");
    }
}
