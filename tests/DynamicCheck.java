public class DynamicCheck extends BuilderCheck {
    static void ticks(TripWorld w,int count) { for(int i=0;i<count;i++) w.advanceClock(); }
    static void fire() {
        var w=bench(); w.stage.land.rules=WorldRules.defaults(2,0); w.timeOfDay=7*TripWorld.HOUR;
        var src=w.caves.region(-500,-500).basins.getLast();
        var wood=Runoff.shift(src,1,0,0);
        var branch=Pieces.above(wood);
        w.setTile(wood,TripWorld.LEAVES); w.setTile(branch,TripWorld.LEAVES);
        ticks(w,1);
        check(w.storm.fires.containsKey(wood),"D1 cold lava");
        ticks(w,25);
        check(w.storm.fires.containsKey(branch),"D1 spread");
        ticks(w,66);
        check(w.tile(wood)==0,"D1 timber");
        var pine=new TripWorld.Cell(-32,14,310);
        w.setTile(Runoff.shift(pine,1,0,0),TripWorld.CAMPFIRE);
        ticks(w,1);
        check(w.storm.fires.containsKey(pine),"D1 campfire at tree");
        w.setTile(a,TripWorld.LEAVES);
        w.storm.ignite(w,a,0);
        check(w.storm.fires.containsKey(a),"D1 fixture dry");
        w.timeOfDay=12*TripWorld.HOUR+Math.floorMod(w.seed,3*TripWorld.HOUR);
        ticks(w,1);
        check(!w.storm.fires.containsKey(a) && w.tile(a)==TripWorld.LEAVES,"D1 rain");
        w.timeOfDay=7*TripWorld.HOUR;
        w.storm.ignite(w,a,0);
        w.runoff.placed.add(b);
        ticks(w,1);
        check(!w.storm.fires.containsKey(a) && w.tile(a)==TripWorld.LEAVES,"D1 neighboring water");
        w.stage.land.rules=WorldRules.defaults(0,0);
        w.storm.ignite(w,a,0);
        check(!w.storm.fires.containsKey(a),"D1 disabled");
    }
    static void gravity() throws Exception {
        var copy=bench();
        copy.setTile(a,TripWorld.SAND);
        copy.bag.add(TripWorld.SAND,2);
        var arch=Joinery.Form.ARCH;
        check(act(copy,a,Joinery.MARK,arch) && act(copy,a,Joinery.COPY,arch) &&
            act(copy,b,Joinery.PRINT,arch),"D2 print sand");
        copy.equip(TripWorld.SAND);
        check(act(copy,cell(3),Joinery.BUILD,arch),"sand arch");
        ticks(copy,4);
        check(copy.tile(a)==0 && copy.tile(b)==0 && copy.tile(cell(3))!=0,"D2 printed sand suspended");
        for(var f:new Joinery.Form[]{null,Joinery.Form.GRAVEL,Joinery.Form.LOOSE_ROCK}) {
            var w=bench();
            var landing=Runoff.shift(a,0,-3,0);
            var support=Runoff.shift(a,0,-1,0);
            w.setTile(Runoff.shift(landing,0,-1,0),TripWorld.STONE);
            w.setTile(support,TripWorld.STONE);
            if(f==null) w.setTile(a,TripWorld.SAND);
            else check(act(w,a,Joinery.BUILD,f),"D2 place");
            ticks(w,4);
            check(w.tile(a)!=0,"D2 supported");
            w.setTile(support,0);
            ticks(w,4);
            check(w.tile(a)==0 && w.tile(support)!=0,"D2 first step");
            w=StageCCheck.reopen(w);
            ticks(w,12);
            check(f==null?w.tile(landing)==TripWorld.SAND:w.pieces.builds.parts.get(landing).form()==f,"D2 landing");
        }
    }
    static void snow() throws Exception {
        var w=bench();
        w.x=84.5; w.z=254.5; w.y=35;
        w.timeOfDay=12*TripWorld.HOUR+Math.floorMod(w.seed,3*TripWorld.HOUR);
        w.meadow.ticks=Seasons.LENGTH*7/2;
        var c=new TripWorld.Cell(84,35,254);
        var peer=bench();
        peer.x=92.5; peer.z=w.z; peer.y=w.y;
        var dynamics=w.pieces.dynamics;
        dynamics.climate(w,peer,w);
        check(dynamics.snow.getOrDefault(c,0)==1,"D3 second seat missed snow");
        var first=new java.util.HashMap<>(dynamics.snow);
        dynamics.snow.clear();
        dynamics.climate(w,w,peer);
        check(first.equals(dynamics.snow) && !first.containsValue(2),"D3 seat-dependent snowfall");
        dynamics.snow.clear();
        var roof=Runoff.shift(c,1,5,0);
        w.setTile(roof,TripWorld.STONE);
        ticks(w,240);
        check(w.pieces.dynamics.snow.getOrDefault(c,0)==2,"D3 accumulation");
        check(w.pieces.dynamics.snow.keySet().stream().noneMatch(p->p.x()==85 && p.z()==254),"D3 roof");
        w=StageCCheck.reopen(w);
        check(w.pieces.dynamics.snow.get(c)==2,"D3 thawed on reload");
        double start=w.x;
        w.playerStep(1,0,0,false,false,false);
        check(Math.abs(w.x-start-5*.88/60)<.00001,"D3 two-layer movement");
        w.meadow.ticks=Seasons.LENGTH*4;
        ticks(w,240);
        check(w.pieces.dynamics.snow.isEmpty(),"D3 thaw");
    }
    static void lava() {
        for(int i=0;i<3;i++) {
            var w=bench();
            var src=w.caves.region(-500,-500).basins.getLast();
            var c=i==0?src:Runoff.shift(src,1,0,0);
            w.runoff.placed.add(i==2?Pieces.above(c):c);
            if(i==0) {
                var peer=bench(); peer.x=c.x()+.5; peer.z=c.z()+.5; peer.y=c.y();
                w.caves.cool(w,peer);
                check(w.tile(c)==0,"D4 cooled into second player");
            }
            w.caves.cool(w,null);
            check(w.tile(c)==new int[]{TripWorld.BASALT,TripWorld.RIDGEGLASS,TripWorld.STONE}[i] &&
                !w.lava(c.x(),c.y(),c.z()) && !w.water(c.x(),c.y(),c.z()),"D4 reaction "+i);
        }
    }
    static void trees() throws Exception {
        var w=bench();
        var base=new TripWorld.Cell(-32,14,310);
        w.x=base.x()-.5; w.z=base.z()+.5; w.y=base.y();
        w.mine(base);
        ticks(w,12);
        var tree=w.pieces.dynamics.trees.getFirst();
        check(tree.angle()>0 && tree.dx()==1 && w.tile(Pieces.above(base))==0,"D5 detach");
        w=StageCCheck.reopen(w);
        check(w.pieces.dynamics.trees.getFirst().equals(tree),"D5 motion save");
        var wall=Runoff.shift(base,1,0,0);
        w.setTile(wall,TripWorld.MASONRY);
        ticks(w,20);
        check(w.tile(wall)==TripWorld.MASONRY,"D5 wall overwritten");
        check(w.pieces.dynamics.trees.isEmpty() && w.edits.values().stream().filter(k->k==TripWorld.WOOD).count()==tree.length(),"D5 log conservation");
        w.setTile(a,TripWorld.WOOD); w.setTile(Pieces.above(a),TripWorld.WOOD);
        w.mine(a); ticks(w,2);
        check(w.pieces.dynamics.trees.isEmpty() && w.tile(Pieces.above(a))==TripWorld.WOOD,"D5 house toppled");
    }
    static void audio() {
        var w=bench(); w.y=-10;
        var mixer=new MaterialAudio();
        var sounds=new java.util.ArrayList<String>();
        var gains=new java.util.ArrayList<Float>();
        var settings=new java.util.Properties();
        settings.setProperty("effectsVolume","50");
        mixer.prefs.read(settings);
        mixer.sink=(key,gain)->{sounds.add(key); gains.add(gain);};
        mixer.step(1,new TripWorld.Step(1,TripWorld.SLATE,w.x,w.y,w.z,false),w,true);
        check(sounds.equals(java.util.List.of("stone-step")),"D6 dry step");
        w.meadow.ticks+=8; mixer.echoes(w);
        check(sounds.size()==1,"D6 early echo");
        w.meadow.ticks++; mixer.echoes(w);
        check(sounds.size()==2 && Math.abs(gains.get(1)-gains.get(0)*.32f)<.00001,"D6 delayed reflection");
        mixer.step(1,new TripWorld.Step(2,TripWorld.PINE,w.x,w.y,w.z,false),w,true);
        check(sounds.getLast().equals("wood-step"),"D6 pine footstep");
        settings.setProperty("effectsVolume","0"); mixer.prefs.read(settings);
        w.meadow.ticks+=9; mixer.echoes(w);
        check(sounds.size()==3 && mixer.echoes.isEmpty(),"D6 mute pending echo");
        var fall=new TripWorld.Cell(2,-10,0);
        w.runoff.active.put(fall,new Runoff.Path(0,Pieces.above(fall),false));
        check(Ambience.waterfall(w)>.8,"D6 nearby");
        w.x+=40;
        check(Ambience.waterfall(w)==0,"D6 distance");
        w.y=40;
        w.setTile(a,TripWorld.LEAVES);
        check(!Ambience.foliageNear(w),"D6 distant canopy");
        w.x=1.5; w.z=3.5;
        check(Ambience.foliageNear(w),"D6 wind");
    }
    static void sharedFall() throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("fall");
        var path=dir.resolve("fall.shared");
        var entry=new WorldLibrary.Entry(path,"Falling",7,true,0);
        var w=bench();
        var support=Runoff.shift(a,0,-5,0);
        var landing=Pieces.above(support);
        var pine=new TripWorld.Cell(-32,14,310);
        w.setTile(support,TripWorld.STONE);
        w.setTile(a,TripWorld.SAND);
        w.mine(pine);
        var edits=java.util.List.of(new SharedEdit(support,TripWorld.STONE),new SharedEdit(a,TripWorld.SAND),
            new SharedEdit(pine,0));
        try(var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{w,start(7,1)},new int[2],edits);
        }
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var other=new SharedDesktop(host.port(),2);
            try {
                other.prepare(); first.prepare();
                for(int i=0;i<90 && (first.world.tile(landing)!=TripWorld.SAND ||
                        !first.world.pieces.dynamics.trees.isEmpty());i++) {
                    Thread.sleep(20); first.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                other.exchange(0,SharedDesktop.Interaction.LOOK);
                for(var client:new SharedDesktop[]{first,other}) {
                    var p=client.world;
                    check(p.tile(landing)==TripWorld.SAND && p.tile(a)==0,"shared gravity "+pass);
                    check(p.pieces.dynamics.trees.isEmpty() && p.tile(Pieces.above(pine))==0 &&
                        p.edits.values().stream().anyMatch(k->k==TripWorld.WOOD),"shared tree "+pass);
                }
            } finally { first.closeSocket(); other.closeSocket(); }
        }
        java.nio.file.Files.deleteIfExists(path);
        java.nio.file.Files.deleteIfExists(dir.resolve("fall.shared.lock"));
        java.nio.file.Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        fire(); gravity(); snow(); lava(); trees(); audio(); sharedFall();
        System.out.println("D1 through D6 passed");
    }
}
