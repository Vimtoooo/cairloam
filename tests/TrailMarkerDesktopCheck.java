import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.BufferUtils;
import java.nio.file.Path;

/** Script a fresh expedition through the home screen, crafting panel and desktop camera ray. */
public class TrailMarkerDesktopCheck extends HomeDesktopCheck {
    private final boolean alternate;
    private final TripWorld.Cell bench = new TripWorld.Cell(-15,7,1);
    private final TripWorld.Cell marker = new TripWorld.Cell(-14,7,1);

    TrailMarkerDesktopCheck(Path root,boolean alternate) { super(root); this.alternate=alternate; }

    public static void main(String[] args) {
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960,600); config.disableAudio(true);
        new Lwjgl3Application(new TrailMarkerDesktopCheck(Path.of(args[0]),args.length>1),config);
    }

    void walk(int x) {
        var w=solo.world;
        double target=x+.5;
        for (int i=0;i<4000;i++) {
            double dx=Math.clamp(target-w.x,-5.0/60,5.0/60);
            if (dx==0 && w.blocked(w.x,w.y-.001,w.z)) return;
            w.move(dx,0,dx!=0 && w.blocked(w.x+dx,w.y,w.z));
        }
        throw new AssertionError("Route stalled at "+w.x);
    }

    void aim(TripWorld.Cell c,double height) {
        var w=solo.world;
        double dx=c.x()+.5-w.x, dz=c.z()+.5-w.z;
        solo.yaw=Math.atan2(dz,dx);
        solo.pitch=Math.atan2(c.y()+height-w.y-1.6,Math.hypot(dx,dz));
        solo.updateCamera();
    }

    void edit(TripWorld.Cell target,boolean place) {
        aim(target,.98);
        var actual=solo.edit(place,solo.world.lastIntent+1);
        var wanted=place && solo.world.tile(target)!=TripWorld.BENCH
            ? new TripWorld.Cell(target.x(),target.y()+1,target.z()) : target;
        TripReplay.check(wanted.equals(actual),"Camera target "+actual+" expected "+wanted);
    }

    void clickPack(int x,int y) {
        float scale=Math.min(Gdx.graphics.getWidth()/820f,Gdx.graphics.getHeight()/470f);
        solo.pack.click(solo.world,Math.round(Gdx.graphics.getWidth()/2f+(x+(x>=230 ? 188 : 0)-405)*scale),
            Math.round(Gdx.graphics.getHeight()/2f-(y-177)*scale),false);
    }

    void selectRecipe(TripWorld.Recipe r) {
        int i=solo.pack.reveal(solo.world,r);
        clickPack(457+i%4*39,217-i/4*39);
    }

    void takeOutput() {
        if (solo.pack.container==null) clickPack(366,203); else clickPack(400,184);
        var bag=solo.world.bag;
        if (bag.amount!=0) {
            int i=bag.first(0);
            clickPack(30+i%9*39,i<9 ? 34 : 218-(i/9-1)*39);
        }
    }

    void craft(TripWorld.Recipe r) { selectRecipe(r); takeOutput(); }

    void recoverGlass() {
        var w=solo.world;
        w.equip(TripWorld.RIDGEGLASS);
        w.act(w.lastIntent+1,"drop",null);
        int y=TripWorld.floor(w.y);
        TripReplay.check(solo.survivalHint().contains("Press F"),"Missing ridgeglass pickup cue");
        for (int tick=0;tick<20;tick++) w.move(0,0,tick==0);
        TripReplay.check(solo.survivalHint().contains("below"),"Pile at a different height offered pickup");
        walk(102);
        int added=w.bag.add(TripWorld.SOIL,FieldBag.SIZE*FieldBag.LIMIT);
        w.act(w.lastIntent+1,"collect",null);
        TripReplay.check(solo.survivalHint().contains("Free a slot"),"Full pack still offers pickup");
        w.bag.take(TripWorld.SOIL,added,0);
        walk(98);
        w.equip(TripWorld.SOIL);
        w.act(w.lastIntent+1,"drop",null);
        String hint=solo.survivalHint();
        TripReplay.check(hint.contains("E   X 102  Z 0") && hint.contains("Y "+y),"Wrong pile: "+hint);
        pauseSolo(); choose("Save and return to title");
        choose("Singleplayer"); choose("Continue: Beacon meadow");
        TripReplay.check(solo.survivalHint().equals(hint),"Continue lost the pile cue");
        w=solo.world;
        w.act(w.lastIntent+1,"collect",null);
        walk(102);
        w.act(w.lastIntent+1,"collect",null);
        TripReplay.check(w.bag.count(TripWorld.RIDGEGLASS)==1 && solo.survivalHint().contains("meadow"),
            "Pickup did not restore the journey home");
    }

    void journey() {
        choose("Singleplayer"); choose("Create world");
        var fields=menu.rows.getChildren().select(a -> a instanceof TextField).iterator();
        ((TextField)fields.next()).setText("Beacon meadow");
        ((TextField)fields.next()).setText("41027");
        choose("Create and play");
        var w=solo.world;
        TripReplay.check(w.seed==41027 && Math.abs(w.z)>8,"Expected seeded exploration start");
        // Move to the teaching route for this scripted camera and marker journey.
        w.x=-16.5; w.z=.5; w.y=7;
        for (int x=-18;x<=-14;x++) edit(new TripWorld.Cell(x,6,-1),false);
        w.bag.add(TripWorld.WOOD,2);
        solo.pack.toggleInventory();
        craft(solo.pack.output(TripWorld.PLANKS));
        craft(solo.pack.output(TripWorld.PLANKS));
        craft(TripWorld.Recipe.TABLE);
        solo.pack.toggleInventory();
        w.equip(TripWorld.BENCH); edit(new TripWorld.Cell(-15,6,1),true);
        walk(-1);
        for (var ore:w.resources) edit(ore,false);
        solo.pack.toggleInventory(); craft(TripWorld.Recipe.MASON); solo.pack.toggleInventory();
        walk(14); edit(w.flintCell,false);
        solo.pack.toggleInventory(); craft(TripWorld.Recipe.PICK); solo.pack.toggleInventory();
        walk(102); edit(w.glassCell,false);
        if (!alternate) {
            recoverGlass();
            w=solo.world;
        }
        walk(-16); edit(bench,true);
        TripReplay.check(solo.pack.open && bench.equals(solo.pack.container),"Workbench not opened");
        if (!alternate) {
            w.bag.add(TripWorld.WOOD,1);
            w.bag.add(TripWorld.COBALT,1);
            craft(solo.pack.output(TripWorld.PLANKS));
            TripReplay.check(w.bag.count(TripWorld.PLANKS)==2,"Recipe planks");
            craft(solo.pack.output(TripWorld.LAMP));
            TripReplay.check(w.bag.count(TripWorld.LAMP)==1 && w.bag.count(TripWorld.PLANKS)==1,
                "Recipe lamp");
        }
        selectRecipe(solo.pack.output(TripWorld.TRAIL_MARKER));
        solo.pack.draw(solo.hud,solo.font,w);
        if (alternate) SupplyPreview.check(true,true,true);
        else SupplyPreview.check(true,true);
        takeOutput();
        TripReplay.check(w.bag.count(TripWorld.TRAIL_MARKER)==1 && w.bag.count(TripWorld.RIDGEGLASS)==0
            && w.bag.count(TripWorld.MASONRY)==0 && w.bag.count(TripWorld.SOIL)==(alternate?4:5),
            "Marker did not consume the configured ingredients");
        solo.pack.toggleInventory();
        walk(-13); w.equip(TripWorld.TRAIL_MARKER); edit(new TripWorld.Cell(-14,6,1),true);
        TripReplay.check(!solo.survivalHint().contains("Dropped ridgeglass"),"Stale cue after crafting");
        walk(6); aim(marker,.81);
        while (solo.terrain.center==null || !solo.terrain.incoming.isEmpty()) solo.terrain.stream();
    }

    void visibleCap() {
        int side=28;
        var pixels=BufferUtils.newByteBuffer(side*side*4);
        Gdx.gl.glReadPixels((Gdx.graphics.getBackBufferWidth()-side)/2,(Gdx.graphics.getBackBufferHeight()-side)/2,
            side,side,GL20.GL_RGBA,GL20.GL_UNSIGNED_BYTE,pixels);
        int blue=0;
        for (int i=0;i<pixels.capacity();i+=4) {
            int r=pixels.get(i)&255,g=pixels.get(i+1)&255,b=pixels.get(i+2)&255;
            if (r<110 && g>180 && b>200) blue++;
        }
        TripReplay.check(blue>=8,"Missing blue cap from twenty blocks away: "+blue+" pixels");
    }

    public void render() {
        renderHome();
        switch (++frames) {
            case 2 -> journey();
            case 8 -> {
                visibleCap();
                pauseSolo(); choose("Save and return to title");
                choose("Singleplayer"); choose("Continue: Beacon meadow");
                var w=solo.world;
                TripReplay.check(w.tile(marker)==TripWorld.TRAIL_MARKER && w.tile(bench)==TripWorld.BENCH
                    && w.bag.count(TripWorld.TRAIL_MARKER)==0 && w.bag.count(TripWorld.RIDGEGLASS)==0
                    && w.bag.count(TripWorld.MASONRY)==0,"Continue lost the marker or refunded a cost");
                aim(marker,.81);
            }
            case 90 -> { visibleCap(); Gdx.app.exit(); }
        }
    }
}
