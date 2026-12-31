import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.nio.file.Path;
import java.nio.file.Files;

/** Run only with a disposable root. The preview comes from the uploaded atlas. */
public class PixelCheck extends ApplicationAdapter {
    final Path root;
    PixelCheck(Path root) { this.root=root; }

    public static void main(String[] args) {
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(args.length>1?1280:768,args.length>1?720:576); config.disableAudio(true);
        new Lwjgl3Application(new PixelCheck(Path.of(args[0])),config);
    }

    void capture(String name) {
        var image=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.absolute(root.resolve(name+".png").toString()),image,6,true);
        image.dispose();
    }

    void survivalScene(TripDesktop game) {
        var w=game.world;
        w.x=.5; w.z=.5; w.y=7;
        game.yaw=0; game.pitch=-.35;
        w.timeOfDay=TripWorld.HOUR*12;
        game.updateCamera();
        w.meadow.patches.clear();
        var h=w.meadow.hares[0];
        for (var other:w.meadow.hares) if (other!=h) other.returnsAt=10800;
        h.x=4; h.y=7; h.z=0; h.heading=2; h.steps=0;
        int[] kinds={TripWorld.BERRIES,TripWorld.MUSHROOM,0,TripWorld.SEED,TripWorld.GRAIN};
        for (int i=0;i<kinds.length;i++) if (kinds[i]!=0) {
            var soil=new TripWorld.Cell(4,6,i-2);
            w.setTile(soil,TripWorld.SOIL);
            w.meadow.patches.put(soil,new Meadow.Patch(kinds[i],0));
        }
        w.setTile(new TripWorld.Cell(6,7,1),TripWorld.CAMPFIRE);
        game.terrain.refresh(new TripWorld.Cell(6,7,1));
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
        game.drawScene();
        capture("survival");
        game.yaw=Math.atan2(-2,4);
        game.pitch=Math.atan2(-1.61,Math.hypot(4,2));
        game.updateCamera();
        int before=w.bag.count(TripWorld.BERRIES);
        w.bag.take(TripWorld.SOIL,w.bag.count(TripWorld.SOIL),0);
        game.edit(true,w.lastIntent+1);
        TripReplay.check(w.bag.count(TripWorld.BERRIES)==before+1,"Forage through interaction ray");
    }

    void overrides(SpriteBatch batch,int size) throws java.io.IOException {
        Path dir=Files.createTempDirectory(root,"pack-");
        var file=Gdx.files.absolute(dir.resolve("grass.png").toString());
        var color=new Pixmap(size,size,Pixmap.Format.RGBA8888);
        color.setColor(0xdc23baff); color.fill();
        PixmapIO.writePNG(file,color);
        color.dispose();
        Files.writeString(dir.resolve("stone.png"),"invalid");
        String old=System.setProperty("cairloam.textures",dir.toString());
        try {
            var custom=new PixelAtlas();
            batch.begin();
            batch.draw(custom.region(PixelAtlas.Tile.GRASS),0,0,16,16);
            batch.draw(custom.region(PixelAtlas.Tile.STONE),16,0,16,16);
            batch.end();
            var sample=Pixmap.createFromFrameBuffer(0,0,32,16);
            int stone=sample.getPixel(24,8);
            TripReplay.check(sample.getPixel(8,8)==0xdc23baff && (stone>>>24)>180
                && (stone>>>24)==((stone>>>16)&255),"Override or fallback missing");
            sample.dispose();
            custom.dispose();
        } finally {
            if (old==null) System.clearProperty("cairloam.textures");
            else System.setProperty("cairloam.textures",old);
        }
    }

    // Keep the background fixed so a camera jump cannot hide jitter in the wrist.
    void sprintJump(TripDesktop game,int updateHz,int kind) {
        var w=game.world;
        w.x=-16.5; w.y=7; w.z=.5; w.verticalSpeed=0;
        w.pick=true; w.copperPick=true; w.chiselEquipped=false;
        w.selectSlot(0);
        if (kind==0) w.bag.take(w.bag.kind[0],w.bag.quantity[0],0);
        else w.equip(kind);
        var hands=new FirstPerson(updateHz==60 ? 1 : 2);
        int previous=-1, peak=0, low=576, high=0;
        boolean airborne=false;
        try {
            for (int frame=0;frame<168;frame++) {
                if (frame%(120/updateHz)==0) {
                    for (int tick=0;tick<60/updateHz;tick++)
                        w.playerStep(1,0,0,true,false,frame==40 && tick==0);
                }
                airborne|=w.y>7.5;
                Gdx.gl.glClearColor(0,0,0,1);
                Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
                hands.draw(w,game.terrain.atlas(),game.models,1f/120);
                var image=Pixmap.createFromFrameBuffer(384,0,384,360);
                int top=0;
                outer: for (int y=359;y>=0;y--) for (int x=0;x<384;x++)
                    if ((image.getPixel(x,y)>>>8)!=0) { top=y; break outer; }
                image.dispose();
                if (previous>=0) peak=Math.max(peak,Math.abs(top-previous));
                previous=top;
                low=Math.min(low,top); high=Math.max(high,top);
            }
            System.out.println("Sprint jump "+updateHz+" Hz, peak "+peak+" px, travel "+(high-low)+" px");
            TripReplay.check(airborne && w.y==7 && w.x>-7,"Missing sprint, jump or landing");
            TripReplay.check(low>0 && high-low>=2 && peak<=2,"Held model jitter or missing motion");
        } finally { hands.dispose(); }
    }

    public void render() {
        var atlas=new PixelAtlas();
        var slots=new java.util.HashSet<Integer>();
        for(var ore:new PixelAtlas.Tile[]{PixelAtlas.Tile.AMBER,PixelAtlas.Tile.FLINT}) {
            for(int i=0;i<PixelAtlas.HOSTS;i++) {
                int slot=PixelAtlas.seamIndex(ore,i);
                if(slot>=14*14 || !slots.add(slot)) throw new AssertionError("overlapping mineral textures");
                int same=0;
                for(int x=0;x<16;x++) for(int y=0;y<16;y++)
                    if(PixelAtlas.seamPixel(ore,i,x,y)==PixelAtlas.seamPixel(ore,(i+5)%PixelAtlas.HOSTS,x,y)) same++;
                if(same<5 || same==256) throw new AssertionError("missing crystal or matrix "+ore+" "+i);
            }
        }
        var red=new WildTerrain.Column(0,0,20,TripWorld.AMBER,0,0,0,"Sunstep Terraces");
        var mountain=new WildTerrain.Column(0,0,20,TripWorld.FLINT,0,0,0,"Highlands");
        for(int face=-1;face<=1;face++)
            if(PixelAtlas.host(red,20,face,false)!=1 || PixelAtlas.host(mountain,20,face,false)!=0)
                throw new AssertionError("forest backing on rock");
        var batch=new SpriteBatch();
        Gdx.gl.glClearColor(.1f,.15f,.17f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.begin();
        int size=Integer.getInteger("cairloam.tileSize",16);
        for (var tile:PixelAtlas.Tile.values()) {
            var region=atlas.region(tile);
            TripReplay.check(region.getRegionWidth()==size && region.getRegionHeight()==size,"Wrong resolution");
            var colors=new java.util.HashSet<Integer>();
            for (int x=0;x<16;x++) for (int y=0;y<16;y++) colors.add(PixelAtlas.pixel(tile,x,y));
            TripReplay.check(tile==PixelAtlas.Tile.WHITE || colors.size()>=3,"Flat tile "+tile);
            int i=tile.ordinal();
            batch.draw(region,8+i%10*76,504-i/10*80,64,64);
        }
        batch.end();
        capture("tiles");
        try { overrides(batch,size); }
        catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        batch.dispose();
        atlas.dispose();
        var game=new TripDesktop(new String[0],root.resolve("survey.save"));
        game.exploration=true;
        game.create();
        game.resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
        var w=game.world;
        w.x=-16.5; w.z=.5; w.y=7;
        w.timeOfDay=12*TripWorld.HOUR;
        game.yaw=1.05;
        game.pitch=-.18;
        game.updateCamera();
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
        game.drawScene();
        if (Gdx.graphics.getWidth()==1280) {
            w.pick=true;
            w.creatureHit("Prowler",w.x+1,w.z);
            w.hitUntil=Long.MAX_VALUE;
            meterVariants(game,w);
            hammerScene(game);
            game.release();
            System.out.println("Wide HUD passed");
            Gdx.app.exit();
            return;
        }
        capture("meadow");
        var patch=Pixmap.createFromFrameBuffer(350,75,64,48);
        var tones=new java.util.HashSet<Integer>();
        for (int x=0;x<64;x++) for (int y=0;y<48;y++) tones.add(patch.getPixel(x,y));
        patch.dispose();
        TripReplay.check(tones.size()>2,"No grass texture on the ground");
        for (int kind=1;kind<TripWorld.BLOCK_NAMES.length;kind++) {
            int solid=0;
            for (int y=0;y<16;y++) for (int x=0;x<16;x++)
                if ((ItemArt.icon(kind,x,y)&255)!=0) solid++;
            TripReplay.check(solid>10 && solid<256,"Invalid icon "+kind);
            w.bag.add(kind,1);
        }
        game.pack.open=true;
        game.pack.draw(game.hud,game.font,w);
        capture("inventory");
        game.pack.focus=0;
        game.pack.draw(game.hud,game.font,w);
        TripReplay.check(game.pack.tooltip.contains(TripWorld.BLOCK_NAMES[w.bag.kind[0]]),"Immediate pack focus");
        game.pack.focus=-1;
        if (w.version>=TripWorld.EXPANSION) {
            int[] before=w.bag.totals();
            game.pack.preview(w,game.pack.output(TripWorld.WINDOW));
            TripReplay.check(java.util.Arrays.stream(game.pack.pattern(w)).sum()==0,"Bench pattern leaked to hand");
            game.pack.query="window";
            game.pack.inspect(TripWorld.GLASS);
            TripReplay.check(game.pack.recipes(w).contains(TripWorld.Recipe.SMELT),"Glass source");
            game.pack.preview(w,TripWorld.Recipe.SMELT);
            game.pack.inspect(TripWorld.SAND);
            game.pack.back(); game.pack.back();
            TripReplay.check(game.pack.query.equals("window"),"Lost search history");
            w.bag.cells[0]=TripWorld.SOIL*256+7;
            game.pack.uses(TripWorld.SAND);
            var uses=game.pack.recipes(w);
            TripReplay.check(uses.contains(TripWorld.Recipe.SMELT) && uses.size()==(w.version>=TripWorld.CAMP?2:1)
                && uses.stream().allMatch(r->r.output==TripWorld.GLASS && r.cost[TripWorld.SAND]==1)
                && uses.stream().map(r->r.id).distinct().count()==uses.size(),"Direct sand uses");
            game.pack.preview(w,TripWorld.Recipe.SMELT);
            game.pack.uses(TripWorld.GLASS);
            var window=game.pack.output(TripWorld.WINDOW);
            TripReplay.check(game.pack.recipes(w).contains(window) && !game.pack.recipes(w).contains(TripWorld.Recipe.SMELT),"Glass uses included source");
            game.pack.preview(w,window);
            game.pack.draw(game.hud,game.font,w);
            capture("window-uses");
            game.pack.back(); game.pack.back();
            TripReplay.check(game.pack.query.equals("window") && w.bag.cells[0]==263,"Discovery changed inputs or search");
            w.bag.cells[0]=0;
            game.pack.query="no matches";
            TripReplay.check(game.pack.recipes(w).isEmpty(),"Empty search");
            TripReplay.check(java.util.Arrays.equals(before,w.bag.totals()) && game.pack.pendingRecipe==null,"Browsing spent items");
            game.pack.resetPattern();
        }
        game.pack.open=false;
        for (int kind:new int[]{TripWorld.WOOD,TripWorld.COPPER}) {
            w.equip(kind);
            w.act(w.lastIntent+1,"drop",null);
        }
        game.drawScene();
        w.collectAtFeet();
        TripReplay.check(w.bag.count(TripWorld.COPPER)==1 && w.piles.isEmpty(),"Dropped material lost");
        for (int kind:new int[]{TripWorld.WOOD,TripWorld.COPPER,-1,-2,-3}) {
            if (kind>0) w.equip(kind);
            else {
                w.pick=true;
                w.copperPick=kind==-2;
                w.chiselEquipped=kind==-3;
                game.hands.swing(true);
            }
            game.drawScene();
            var original=Pixmap.createFromFrameBuffer(0,0,768,576);
            game.hands.draw(w,game.terrain.atlas(),game.models);
            var drawn=Pixmap.createFromFrameBuffer(0,0,768,576);
            int pixels=0;
            for (int x=440;x<768;x++) for (int y=0;y<288;y++)
                if (original.getPixel(x,y)!=drawn.getPixel(x,y)) pixels++;
            TripReplay.check(pixels>500 && original.getPixel(384,288)==drawn.getPixel(384,288),"Hand or aim "+kind);
            original.dispose(); drawn.dispose();
            capture("held"+kind);
        }
        w.chiselEquipped=false;
        game.prefs.adjust(PlayerSettings.Option.HINTS,1);
        game.prefs.adjust(PlayerSettings.Option.CROSSHAIR,1);
        game.prefs.adjust(PlayerSettings.Option.REDUCED,1);
        game.prefs.adjust(PlayerSettings.Option.REMINDERS,1);
        meterVariants(game,w);
        game.prefs.reset(PlayerSettings.Group.INTERFACE);
        w.pickWear=0;
        int old=game.dust.count();
        game.dust.chips(w.flintCell,0);
        TripReplay.check(game.dust.count()==old,"Empty cell emitted debris");
        game.dust.chips(w.flintCell,TripWorld.FLINT);
        TripReplay.check(game.dust.count()==old+8,"Lost chips");
        for (int i=0;i<20;i++) game.dust.chips(w.flintCell,TripWorld.FLINT);
        TripReplay.check(game.dust.count()==64,"Particle budget");
        game.drawScene();
        sprintJump(game,60,TripWorld.WOOD);
        sprintJump(game,30,0);
        survivalScene(game);
        w.survey.explore(w);
        w.survey.add(4,-2,"Grove",0);
        game.map.open=true;
        game.map.draw(game.hud,game.font,game.pack.pixel,w,game.yaw,true);
        capture("field-map");
        var map=Pixmap.createFromFrameBuffer(0,0,768,576);
        TripReplay.check(map.getPixel(70,270)!=map.getPixel(370,270),"Map omitted surveyed land");
        map.dispose();
        frontierScene(game);
        game.release();
        System.out.println("Pixel atlas passed: "+PixelAtlas.Tile.values().length+" tiles at "+size);
        Gdx.app.exit();
    }

    private void frontierScene(TripDesktop game) {
        var w=game.world;
        var f=w.meadow.frontier;
        TripReplay.check(f.encounters!=null,"Frontier renderer fixture");
        var v=f.villages.get(0);
        w.x=v.center.x()+.5; w.y=v.center.y()+1; w.z=v.center.z()-6.5;
        game.yaw=Math.PI/2; game.pitch=-.08; game.updateCamera();
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
        if (!game.prefs.enabled(PlayerSettings.Option.REDUCED)) game.prefs.adjust(PlayerSettings.Option.REDUCED,1);
        for (int kind=20;kind<=24;kind++) {
            var m=new Encounters.Mob(1000+kind,kind,v.at((kind-22)*2,1,-1));
            m.timer=kind==21?10:42;
            f.encounters.mobs.add(m);
        }
        game.drawScene();
        capture("frontier");
        long start=System.nanoTime();
        for (int i=0;i<20;i++) game.drawScene();
        System.out.println("Frontier 20-frame mean submission ms "+(System.nanoTime()-start)/20e6);
        f.encounters.mobs.clear();
    }

    void hammerScene(TripDesktop game) {
        var w=game.world;
        w.x=-16.5; w.y=40; w.z=.5;
        w.bag.copyFrom(new FieldBag()); w.bag.add(TripWorld.PLANKS,20); w.selectSlot(0);
        game.yaw=0; game.pitch=-.16;
        game.updateCamera();
        for(int x=-18;x<=-9;x++) for(int z=-6;z<=6;z++)
            w.setTile(new TripWorld.Cell(x,39,z),TripWorld.TILE);
        int i=0;
        for(var form:new Joinery.Form[]{Joinery.Form.PILLAR,Joinery.Form.BOOKCASE,Joinery.Form.PANE,
            Joinery.Form.CHAIR,Joinery.Form.TABLE,Joinery.Form.BANNER,Joinery.Form.COLORED_LAMP,
            Joinery.Form.DOUBLE_DOOR,Joinery.Form.FENCE}) {
            var c=new TripWorld.Cell(-13,40,i-4);
            w.pieces.builds.put(w,c,new Joinery.Part(form,TripWorld.PLANKS,0,false,i%6,1,"CAMP",0));
            i++;
        }
        game.terrain.refresh(new TripWorld.Cell(-13,40,0));
        game.drawScene();
        game.hammer.open=true;
        game.hammer.shape=Joinery.Form.BANNER.ordinal();
        game.hammer.text="CAMP";
        game.hud.setProjectionMatrix(game.hudProjection);
        game.hud.begin();
        game.hammer.draw(w,game.yaw,game.pitch,game.hud,game.font,game.pack.pixel);
        game.hud.end();
        var patch=Pixmap.createFromFrameBuffer(12,Gdx.graphics.getHeight()-250,4,20);
        TripReplay.check(patch.getPixel(1,1)>>>8==Joinery.colors[0]>>>8,"Missing hammer color strip");
        patch.dispose();
        capture("hammer");
    }

    private void meterVariants(TripDesktop game,TripWorld w) {
        for (int percent:new int[]{100,125,150}) {
            if (percent>100) game.prefs.adjust(PlayerSettings.Option.ICON_SIZE,1);
            for (int flags=0;flags<4;flags++) {
                var hp=PlayerSettings.Option.HEALTH_NUMBER;
                var food=PlayerSettings.Option.FOOD_NUMBER;
                if (game.prefs.enabled(hp)!=((flags&1)!=0)) game.prefs.adjust(hp,1);
                if (game.prefs.enabled(food)!=((flags&2)!=0)) game.prefs.adjust(food,1);
                checkMeters(game,w,percent,flags);
            }
        }
    }

    private void checkMeters(TripDesktop game,TripWorld w,int percent,int flags) {
        for (int wear:new int[]{0,52,64}) {
            w.pickWear=wear;
            w.health=wear==0?6:1; w.food=wear==0?6:wear==52?2:0;
            game.drawScene();
            game.pack.draw(game.hud,game.font,w);
            if (flags==0) capture("condition-"+wear+"-"+percent);
            float scale=Math.min(Gdx.graphics.getWidth()/820f,Gdx.graphics.getHeight()/470f);
            if (Gdx.graphics.getWidth()==1280) {
                int cx=Gdx.graphics.getWidth()/2,cy=Gdx.graphics.getHeight()/2;
                var cue=Pixmap.createFromFrameBuffer(Math.round(cx-102*scale),Math.round(cy+56*scale),1,1);
                TripReplay.check((cue.getPixel(0,0)>>>8)==0xffbc45,"Hit cue covered");
                cue.dispose();
            }
            int left=Math.round(Gdx.graphics.getWidth()/2f-(9*39/2f+48)*scale);
            var bar=Pixmap.createFromFrameBuffer(left+Math.round(6*scale),Math.round(16*scale),1,1);
            int color=wear==0?0xa9e5bb:wear==52?0xe9b75d:0x35443f;
            TripReplay.check((bar.getPixel(0,0)>>>8)==color,"Belt condition "+wear);
            bar.dispose();
            float belt=Gdx.graphics.getWidth()/2f-9*39/2f*scale;
            float size=percent/100f,extra=Math.max(0,6*22*size+12-9*39/2f);
            for (int side=0;side<2;side++) {
                int start=(int)(belt+(side==0?-34-extra:353+extra)*scale);
                var digits=Pixmap.createFromFrameBuffer(start,(int)(49*scale),(int)(32*scale),(int)(23*scale));
                int lit=0;
                for (int u=0;u<digits.getWidth();u++) for (int v=0;v<digits.getHeight();v++)
                    {
                        int p=digits.getPixel(u,v);
                        if((p>>>24)>220 && ((p>>>16)&255)>205 && ((p>>>8)&255)>175) lit++;
                    }
                digits.dispose();
                TripReplay.check((lit>3)==((flags&(1<<side))!=0),"Numeric meter "+side+" at "+flags+" measured "+lit);
            }
            for (int i=0;i<12;i++) {
                boolean heart=i<6,filled=heart?i<w.health:i-6<w.food;
                float dx=heart?2-extra+i*22*size:9*39+extra-6*22*size+(i-6)*22*size;
                var center=Pixmap.createFromFrameBuffer((int)(belt+(dx+9*size)*scale),(int)((52+9*size)*scale),1,1);
                int expected=filled?(heart?0xff5462:0xffbc45):0x494452;
                TripReplay.check((center.getPixel(0,0)>>>8)==expected,"Survival meter "+i+" at "+wear+" size "+percent);
                center.dispose();
            }
            if (wear>0) {
                var banner=Pixmap.createFromFrameBuffer(left,Math.round(147*scale),400,Math.round(24*scale));
                int letters=0;
                for (int u=0;u<banner.getWidth();u++) for (int v=0;v<banner.getHeight();v++)
                    if ((banner.getPixel(u,v)>>>24)>200) letters++;
                banner.dispose();
                TripReplay.check(letters>100,"Hidden condition warning");
            }
        }
    }
}
