final class MiningCheck {
    static void check(boolean ok,String reason) { if (!ok) throw new AssertionError(reason); }
    static void survey() throws Exception {
        var w=SettlementCheck.world();
        var f=w.meadow.frontier;
        var smith=f.targets(w).stream().filter(a->a.kind()==Frontier.SMITH).findFirst();
        if (smith.isEmpty()) {
            FrontierCheck.stand(w,f.villages.get(0).at(0,1,0));
            smith=f.targets(w).stream().filter(a->a.kind()==Frontier.SMITH).findFirst();
        }
        w.bag.add(TripWorld.AMBER,2); w.equip(TripWorld.AMBER);
        w.timeOfDay=22*TripWorld.HOUR;
        check(!f.use(w,smith.orElseThrow()) && w.bag.count(TripWorld.AMBER)==2,"closed smith");
        w.timeOfDay=10*TripWorld.HOUR;
        check(f.use(w,smith.get()) && !f.use(w,smith.get()) && w.bag.count(TripWorld.AMBER)==1,"survey cost");
        var other=SettlementCheck.world();
        var q=f.vaults.get(1);
        other.x=q.x-q.length+.5; other.z=q.z+.5; other.y=q.start+1;
        f.tick(w,w,other);
        check(SettlementCheck.reopen(w).meadow.frontier.survey==2,"discovery");
    }
    static void caves() throws Exception {
        var w=SettlementCheck.world();
        var q=w.meadow.frontier.vaults.get(1);
        for (int i=11;i<23;i++) {
            check(w.tile(q.at(i,1,0))==0 && w.tile(q.at(i,2,0))==0 && !w.water(q.x+i,-2,q.z),"dry trail");
        }
        check(w.water(q.x+15,-2,q.z+2),"pool");
        check(!StageGCheck.world(20).meadow.frontier.vaults.get(1).gallery,"legacy");
        var ore=q.at(23,2,0);
        check(w.tile(ore)==TripWorld.COBALT,"seam");
        w.enableTools(); w.giveGear(FieldBag.COPPER,128); w.equip(FieldBag.COPPER);
        w.mine(ore);
        check(w.tile(ore)==TripWorld.COBALT && w.pickWear==0,"copper skipped iron");
        w.giveGear(TripWorld.IRON_PICK,128); w.equip(TripWorld.IRON_PICK);
        w.mine(ore);
        check(SettlementCheck.reopen(w).tile(ore)==0,"mined seam");
    }
    static void freight() throws Exception {
        var w=SettlementCheck.line(TripWorld.HOPPER,TripWorld.CABINET);
        var top=SettlementCheck.TOP;
        var base=StageE.offset(top,-1,-1,0);
        var box=SettlementCheck.down(1);
        w.setTile(base,TripWorld.STONE);
        var f=w.meadow.freight;
        w.bag.copyFrom(new FieldBag());
        w.crouched=true;
        w.bag.add(TripWorld.CU_BAR,2); w.equip(TripWorld.CU_BAR);
        f.use(w,base,0); f.use(w,top,0);
        w.mine(base); check(w.tile(base)==TripWorld.STONE,"rail support");
        w.bag.add(TripWorld.BOX,1); w.equip(TripWorld.BOX); f.use(w,base,0);
        w.bag.add(TripWorld.COPPER,2); w.equip(TripWorld.COPPER); f.use(w,base,0);
        w.crouched=false; f.use(w,base,0);
        for (int i=0;i<27;i++) w.chest(box).put(i,TripWorld.STONE*256+32);
        f.tick(w); f.tick(w);
        check((f.rails.get(top).cart.cargo&255)==2,"full cabinet");
        w.chest(box).put(0,0); f.tick(w);
        var dir=java.nio.file.Files.createTempDirectory("freight");
        var path=dir.resolve("shared.save");
        var peer=SettlementCheck.world();
        var edits=new java.util.ArrayList<SharedEdit>();
        for (var c:java.util.List.of(base,box,top)) {
            if (peer.tile(c)!=0) edits.add(new SharedEdit(c,0));
            edits.add(new SharedEdit(c,w.tile(c)));
        }
        try (var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{w,peer},new int[2],edits);
        }
        var entry=new WorldLibrary.Entry(path,"Rail",41027,true,0);
        for (int pass=0;pass<2;pass++) try (var host=new MenuHost(entry,0)) {
            var a=new SharedDesktop(host.port(),1);
            var b=new SharedDesktop(host.port(),2);
            try {
                a.prepare(); b.prepare();
                for (var seat:java.util.List.of(a,b)) {
                    var cart=seat.world.meadow.freight.rails.get(top).cart;
                    check((cart.cargo&255)<=1,"shared cargo");
                }
            } finally { a.closeSocket(); b.closeSocket(); }
        }
        try (var save=new SharedSave(path,n->{})) {
            var a=SettlementCheck.world();
            save.open(new TripWorld[]{a,SettlementCheck.world()},new int[2],new java.util.ArrayList<>());
            int count=a.meadow.freight.rails.get(top).cart.cargo&255;
            check(count+a.boxes.get(box)[TripWorld.COPPER]==2,"reconnected inventory");
        }
        java.nio.file.Files.delete(path);
        java.nio.file.Files.deleteIfExists(dir.resolve("shared.save.lock"));
        java.nio.file.Files.delete(dir);
        var copy=SettlementCheck.reopen(w);
        var restored=copy.meadow.freight;
        check((restored.rails.get(top).cart.cargo&255)==1,"in transit");
        restored.tick(copy); restored.tick(copy);
        check(copy.chest(box).get(0)==TripWorld.COPPER*256+2 && restored.rails.get(top).cart.cargo==0,"transfer once");
    }
    static void signals() throws Exception {
        var w=SettlementCheck.world();
        var start=SettlementCheck.TOP;
        var turn=StageE.offset(start,1,0,0);
        var end=StageE.offset(turn,0,0,1);
        var f=w.meadow.freight;
        for (var c:java.util.List.of(start,turn,end)) {
            w.setTile(c,TripWorld.STONE);
            f.rails.put(c,new Freight.Track());
        }
        var cart=f.rails.get(start).cart=new Freight.Cart();
        cart.cargo=TripWorld.COPPER*256+4; cart.direction=0;
        w.bag.add(TripWorld.TORCH,1); w.equip(TripWorld.TORCH);
        f.use(w,turn,Math.PI/2);
        w.bag.add(TripWorld.PLANKS,1); w.equip(TripWorld.PLANKS);
        f.use(w,end,0);
        var door=StageE.offset(end,1,1,0);
        w.setTile(StageE.offset(door,0,-1,0),TripWorld.STONE);
        w.bag.add(TripWorld.DOOR,1); check(w.place(door,TripWorld.DOOR),"door");
        var copy=SettlementCheck.reopen(w); f=copy.meadow.freight;
        f.tick(copy); f.tick(copy); f.signals(copy,copy,null);
        check(f.rails.get(end).cart.cargo==cart.cargo && (copy.pieces.at(door)&Pieces.OPEN)!=0,"arrival");
        f.rails.get(end).cart=null;
        var peer=SettlementCheck.world();
        FrontierCheck.stand(peer,door); f.signals(copy,copy,peer);
        check((copy.pieces.at(door)&Pieces.OPEN)!=0,"peer in door");
        f.signals(copy,copy,null);
        check((copy.pieces.at(door)&Pieces.OPEN)==0,"release");
    }
    static void smith() throws Exception {
        for (boolean swift:new boolean[]{true,false}) {
            var w=SettlementCheck.world();
            w.enableTools();
            w.bag.copyFrom(new FieldBag());
            w.giveGear(FieldBag.COPPER,100); w.equip(FieldBag.COPPER);
            var f=w.meadow.frontier;
            FrontierCheck.stand(w,f.villages.get(0).at(0,1,0));
            w.timeOfDay=10*TripWorld.HOUR; w.crouched=swift;
            var smith=f.targets(w).stream().filter(a->a.kind()==Frontier.SMITH).findFirst().orElseThrow();
            check(!f.use(w,smith),"missing bar");
            w.bag.add(TripWorld.CO_BAR,2);
            int original=w.miningMillis(TripWorld.STONE);
            int kind=swift?FieldBag.SWIFT:FieldBag.BRACED;
            check(f.use(w,smith) && w.selected==kind && w.pickWear==28,"upgrade");
            check(w.bag.count(TripWorld.CO_BAR)==1 && w.miningMillis(TripWorld.STONE)==(swift?original/2:original),"stone");
            w=SettlementCheck.reopen(w);
            w.enableTools(); w.equip(kind);
            check(w.pickWear==28 && w.toolName().equals(TripWorld.BLOCK_NAMES[kind]),"saved condition");
            w.setTile(SettlementCheck.TOP,TripWorld.BENCH);
            w.bag.add(TripWorld.SHALE,2);
            check(w.applyRecipe(SettlementCheck.TOP,TripWorld.Recipe.SHARPEN),"repair");
            var chest=new TripWorld.Chest(new int[TripWorld.BLOCK_NAMES.length]);
            chest.store(w.bag,w.hand);
            var peer=SettlementCheck.world(); peer.enableTools();
            peer.bag.copyFrom(new FieldBag()); chest.move(peer.bag,0,false); peer.bag.move(0,false); peer.selectSlot(0);
            check(peer.selected==kind && peer.pickRemaining()==FieldBag.limit(kind),"trade");
        }
    }
    static void dock() throws Exception {
        var w=SettlementCheck.world();
        var f=w.meadow.frontier;
        var v=f.villages.get(0);
        FrontierCheck.stand(w,v.at(0,1,0));
        w.timeOfDay=10*TripWorld.HOUR;
        var grower=f.targets(w).stream().filter(a->a.kind()==Frontier.GROWER).findFirst().orElseThrow();
        w.bag.add(TripWorld.PLANKS,7); w.equip(TripWorld.PLANKS);
        check(f.use(w,grower) && v.planks==6,"planks");
        var peer=SettlementCheck.world(); peer.meadow=w.meadow; peer.timeOfDay=w.timeOfDay;
        peer.bag.add(TripWorld.STONE,2); peer.equip(TripWorld.STONE);
        check(f.use(peer,grower),"partner");
        var blocked=v.at(1,1,5); var other=v.at(1,1,-5);
        w.setTile(blocked,TripWorld.GLASS); w.setTile(other,TripWorld.GLASS);
        w.bag.add(TripWorld.CU_BAR,1); w.equip(TripWorld.CU_BAR);
        check(!f.use(w,grower) && v.dock==0,"blocked site");
        w.setTile(other,0);
        check(f.use(w,grower) && v.dock==-1 && w.tile(blocked)==TripWorld.GLASS,"alternate lane");
        peer.bag.add(TripWorld.CU_BAR,1); peer.equip(TripWorld.CU_BAR);
        check(!f.use(peer,grower) && peer.bag.count(TripWorld.CU_BAR)==1,"duplicate delivery");
        var copy=SettlementCheck.reopen(w);
        v=copy.meadow.frontier.villages.get(0);
        check(v.dock==-1 && copy.tile(v.at(0,0,-5))==TripWorld.LAMP,"saved dock");
        copy.timeOfDay=13*TripWorld.HOUR;
        for (int i=0;i<600;i++) {
            copy.meadow.ticks++;
            for (var r:v.people) r.tick(copy,null,null);
        }
        for (var r:v.people) check(r.cell.equals(r.goal(copy)) && r.cell.z()==v.center.z()-5,"dock meeting");
    }
    static void emptyTrack() throws Exception {
        var w=SettlementCheck.world();
        var f=w.meadow.freight;
        var c=SettlementCheck.TOP;
        w.setTile(c,TripWorld.STONE);
        w.bag.copyFrom(new FieldBag()); w.crouched=true;
        w.bag.add(TripWorld.CU_BAR,1); w.equip(TripWorld.CU_BAR);
        f.use(w,c,0);
        check(w.selected==0 && f.revision==1,"rail placement");
        f.use(w,c,0);
        var restored=SettlementCheck.reopen(w);
        check(f.rails.isEmpty() && f.revision==restored.meadow.freight.revision,"empty network reconnect");
        f.use(w,c,0);
        check(f.rails.size()==1 && w.bag.count(TripWorld.CU_BAR)==0,"rail replaced");
    }
    static void routes() throws Exception {
        for (int seed:new int[]{7,41027}) {
            try (var stream=MiningCheck.class.getResourceAsStream("/m1-trip.json")) {
                var w=new TripWorld(new com.badlogic.gdx.utils.JsonReader().parse(stream),seed,TripWorld.CURRENT);
                var f=w.meadow.frontier;
                var q=f.vaults.get(1);
                w.timeOfDay=10*TripWorld.HOUR;
                w.bag.add(TripWorld.AMBER,1); w.equip(TripWorld.AMBER);
                check(f.buySurvey(w),"map");
                for (int i=-q.length;i<=22;i++) {
                    int y=Math.max(Vault.FLOOR,q.start-(i+q.length));
                    check(!w.blocked(q.x+i+.5,y+1,q.z+.5) && w.blocked(q.x+i+.5,y+.9,q.z+.5),"path "+seed+" at "+i);
                }
                FrontierCheck.stand(w,new TripWorld.Cell(q.x-q.length,q.start+1,q.z));
                f.tick(w,w,null);
                check(f.survey==2,"arrival");
            }
        }
    }
    public static void main(String[] args) throws Exception {
        survey();
        caves();
        freight();
        signals();
        smith();
        dock();
        emptyTrack();
        routes();
        System.out.println("Quarry checks passed");
    }
}
