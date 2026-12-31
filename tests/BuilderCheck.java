import com.badlogic.gdx.Input.Keys;

public class BuilderCheck extends WeatherCheck {
    static TripWorld.Cell cell(int x) { return new TripWorld.Cell(x,40,3); }
    static final TripWorld.Cell a=cell(1), b=cell(2);
    static TripWorld bench() {
        var w=start(7,0);
        w.x=.5; w.y=40; w.z=.5;
        w.bag.copyFrom(new FieldBag());
        w.bag.add(TripWorld.PLANKS,24);
        w.bag.add(TripWorld.TORCH,10);
        w.hand=0;
        return w;
    }
    static boolean act(TripWorld w,TripWorld.Cell c,int op,Joinery.Form f) {
        var ray=op==Joinery.BUILD || op==Joinery.PRINT?new TripWorld.RayHit(Runoff.shift(c,0,-1,0),c):new TripWorld.RayHit(c,null);
        return w.pieces.builds.action(w,null,ray,new Survey.Command(op,f.ordinal(),2,3,"RIVER 7"),0);
    }
    static void shapes() {
        var w=bench();
        for(int k=1;k<TripWorld.BLOCK_NAMES.length;k++) if(Joinery.material(k))
            for(var f:Joinery.Form.values()) {
                var p=new Joinery.Part(f,k,1,false,0,0,"",0);
                for(var box:p.boxes()) check(box.x()>=0 && box.y()>=0 && box.z()>=0 && box.a()<=1 && box.b()<=1 && box.d()<=1 &&
                        box.a()>box.x() && box.b()>box.y() && box.d()>box.z(),"B1 invalid "+f);
            }
        var f=Joinery.Form.STAIRS;
        check(act(w,a,Joinery.BUILD,f) && w.pieces.boxes(w,a,w.tile(a)).size()==2,"B1 stairs");
        var old=w.pieces.boxes(w,a,w.tile(a));
        check(act(w,a,Joinery.TURN,f) && !w.pieces.boxes(w,a,w.tile(a)).equals(old),"B5 rotate");
        check(act(w,a,Joinery.RESHAPE,Joinery.Form.SLAB) && !w.blocked(1.5,40.5,3.5) && w.blocked(1.5,40.49,3.5),"B5 slab");
        var paid=new FieldBag(); paid.copyFrom(w.bag);
        w.bag.copyFrom(new FieldBag()); w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        check(!act(w,a,Joinery.REMOVE,f) && w.tile(a)!=0,"B5 full bag destroyed piece");
        w.bag.copyFrom(paid);
        check(act(w,a,Joinery.REMOVE,f) && w.bag.count(TripWorld.PLANKS)==24 && !act(w,a,Joinery.REMOVE,f),"B5 salvage once");
    }
    static void furniture() throws Exception {
        for(var f:Joinery.Form.values()) if(Joinery.storage(f)) {
            var w=bench();
            check(act(w,a,Joinery.BUILD,f),"B2 place");
            if(f==Joinery.Form.WEAPON_RACK) {
                check(!act(w,a,Joinery.USE,f),"B2 nonweapon");
                w.bag.add(TripWorld.SWORD,1); w.equip(TripWorld.SWORD);
            }
            int held=w.bag.kind[w.hand],before=w.bag.count(held);
            check(act(w,a,Joinery.USE,f) && !act(w,a,Joinery.REMOVE,f),"B2 occupied");
            w=StageCCheck.reopen(w);
            check(w.bag.count(held)==before-1 && act(w,a,Joinery.USE,f) && w.bag.count(held)==before,"B2 retrieve");
        }
        var w=bench();
        check(act(w,a,Joinery.BUILD,Joinery.Form.CHAIR) && act(w,a,Joinery.USE,Joinery.Form.CHAIR) && w.y==40.5,"B2 sit");
    }
    static void fixtures() {
        var doors=bench();
        var section=Joinery.Form.DOUBLE_DOOR;
        check(act(doors,a,Joinery.BUILD,section) && act(doors,Pieces.above(a),Joinery.BUILD,section),"B3 pair");
        check(act(doors,Pieces.above(a),Joinery.USE,section) && Runoff.open(doors,a) &&
            Runoff.open(doors,Pieces.above(a)) && !doors.blocked(1.5,40,3.5),"B3 paired opening");
        for(var f:Joinery.Form.values()) if(f.hinged() || f.light() || f==Joinery.Form.PANE) {
            var w=bench();
            check(act(w,a,Joinery.BUILD,f),"place "+f);
            if(f.light()) {
                check(new BlockLight(w,1,3,1,1).interior(1,3,1).sample(1,41,3)%BlockLight.RADIX>0 && w.bag.count(TripWorld.TORCH)==9,"B4 light");
                check(act(w,a,Joinery.USE,f) && !w.pieces.builds.lit(a) &&
                    new BlockLight(w,1,3,1,1).interior(1,3,1).sample(1,41,3)%BlockLight.RADIX==0,"B4 snuff");
            } else if(f.hinged()) {
                var closed=w.pieces.boxes(w,a,w.tile(a));
                check(!Runoff.open(w,a) && act(w,a,Joinery.USE,f) && Runoff.open(w,a) && !closed.equals(w.pieces.boxes(w,a,w.tile(a))),"B3 "+f);
                w.x=1.5; w.z=3.5;
                check(!act(w,a,Joinery.USE,f),"B3 crush");
            } else check(w.pieces.boxes(w,a,w.tile(a)).size()==1 && !Runoff.open(w,a),"B3 pane");
        }
    }
    static void blueprint() throws Exception {
        var w=bench();
        var f=Joinery.Form.SIGN;
        check(act(w,a,Joinery.BUILD,f) && act(w,b,Joinery.BUILD,Joinery.Form.BANNER),"B7 signs");
        check(act(w,b,Joinery.MARK,f) && act(w,a,Joinery.COPY,f),"B6 capture");
        w=StageCCheck.reopen(w);
        int n=w.bag.count(TripWorld.PLANKS);
        check(!act(w,b,Joinery.PRINT,f) && w.bag.count(TripWorld.PLANKS)==n,"B6 overlap");
        check(act(w,cell(4),Joinery.PRINT,f) && w.bag.count(TripWorld.PLANKS)==n-2,"B6 cost");
        var p=w.pieces.builds.parts.get(cell(5));
        check(w.pieces.builds.action(w,null,new TripWorld.RayHit(a,null),
            new Survey.Command(Joinery.PAINT,0,5,0,"GATE"),0) && w.pieces.builds.parts.get(a).text().equals("GATE"),"B7 repaint");
        check(!w.pieces.builds.action(w,null,new TripWorld.RayHit(a,null),
            new Survey.Command(Joinery.PAINT,0,5,0,"x".repeat(25)),0),"B7 oversized text");
        check(p.dye()==2 && p.pattern()==3 && p.text().equals("RIVER 7"),"B7 style");
        w.bag.copyFrom(new FieldBag()); w.bag.add(TripWorld.PLANKS,1);
        check(!act(w,cell(6),Joinery.PRINT,f) && w.tile(cell(6))==0 && w.bag.count(TripWorld.PLANKS)==1,"B6 partial");
    }
    static void controls() throws Exception {
        var w=bench();
        var old=com.badlogic.gdx.Gdx.input;
        var input=com.badlogic.gdx.Input.class;
        var h=new Hammer();
        int[] pressed={0};
        try {
            com.badlogic.gdx.Gdx.input=(com.badlogic.gdx.Input)java.lang.reflect.Proxy.newProxyInstance(
                input.getClassLoader(),new Class<?>[]{input},
                (proxy,method,args)->method.getName().equals("isKeyJustPressed") && args[0].equals(pressed[0]));
            for(int key:new int[]{Keys.F7,Keys.RIGHT,Keys.UP,Keys.DOWN,Keys.F6,Keys.A,Keys.NUM_1,Keys.ENTER,Keys.ENTER}) {
                pressed[0]=key; h.input(w);
            }
            check(h.open && !h.typing && h.pending.equals(new Survey.Command(Joinery.BUILD,1,1,1,"A1")),"hammer controls");
            check(w.pieces.builds.action(w,null,new TripWorld.RayHit(Runoff.shift(a,0,-1,0),a),h.pending,0),"hammer build");
            pressed[0]=Keys.FORWARD_DEL;
            check(h.input(w) && h.pending.op()==Joinery.REMOVE,"salvage key");
        } finally { com.badlogic.gdx.Gdx.input=old; }
    }
    static void shared() throws Exception {
        var dir=java.nio.file.Files.createTempDirectory("hammer");
        var path=dir.resolve("builder.shared");
        var entry=new WorldLibrary.Entry(path,"Hammer",41027,true,0);
        var w=start(41027,0);
        w.bag.copyFrom(new FieldBag()); w.bag.add(TripWorld.PLANKS,4); w.selectSlot(0);
        try(var save=new SharedSave(path,n->{})) {
            save.commit(new TripWorld[]{w,start(41027,1)},new int[2],new java.util.ArrayList<>());
        }
        for(int pass=0;pass<2;pass++) try(var host=new MenuHost(entry,0)) {
            var first=new SharedDesktop(host.port(),1);
            var other=new SharedDesktop(host.port(),2);
            try {
                other.prepare(); first.prepare();
                if(pass==0) {
                    first.yaw=Math.PI/2; first.pitch=-.7;
                    first.command=new Survey.Command(Joinery.BUILD,Joinery.Form.BANNER.ordinal(),1,2,"CAMP");
                    first.exchange(0,SharedDesktop.Interaction.LOOK);
                    other.exchange(0,SharedDesktop.Interaction.LOOK);
                }
                var builds=first.world.pieces.builds.parts;
                check(builds.size()==1 && builds.equals(other.world.pieces.builds.parts) &&
                    first.world.bag.count(TripWorld.PLANKS)==3,"shared banner "+pass+" "+first.world.survey.notice);
            } finally { first.closeSocket(); other.closeSocket(); }
        }
        java.nio.file.Files.deleteIfExists(path);
        java.nio.file.Files.deleteIfExists(dir.resolve("builder.shared.lock"));
        java.nio.file.Files.delete(dir);
    }
    public static void main(String[] args) throws Exception {
        shapes(); furniture(); fixtures(); blueprint(); controls(); shared();
        System.out.println("B1 through B7 passed");
    }
}
