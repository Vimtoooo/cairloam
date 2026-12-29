import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import java.nio.file.Files;
import java.nio.file.Path;

/** Compare three freshly created worlds from exactly the same survey camera. */
public class LandscapeDesktopCheck extends ApplicationAdapter {
    private final Path folder;
    private int index;
    private final int[] seeds = {41027,41028,41027};
    private int[] reference;

    LandscapeDesktopCheck(Path folder) { this.folder=folder; }

    public static void main(String[] args) throws Exception {
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(800,450);
        config.disableAudio(true);
        new Lwjgl3Application(new LandscapeDesktopCheck(Files.createTempDirectory(Path.of(args[0]),"vista-")),config);
    }

    private Pixmap view(TripDesktop game,int hour,double yaw,double pitch) {
        game.world.timeOfDay=hour*TripWorld.HOUR;
        game.yaw=yaw;
        game.pitch=pitch;
        game.updateCamera();
        game.drawScene();
        var image=Pixmap.createFromFrameBuffer(0,0,800,450);
        var file=folder.resolve("sky-"+hour+"-"+Math.round(yaw)+".png");
        PixmapIO.writePNG(new FileHandle(file.toFile()),image,6,true);
        return image;
    }

    private void checkPatrols(TripDesktop game) {
        var w=game.world;
        w.timeOfDay=0;
        for (var patrol : TripWorld.Patrol.values()) {
            w.x=patrol.x(w); w.z=-.5;
            do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
            game.camera.position.set((float)w.x,(float)patrol.y(w),-.5f);
            game.camera.direction.set(0,0,1);
            game.camera.up.set(0,1,0);
            game.camera.update();
            game.drawScene();
            var before=Pixmap.createFromFrameBuffer(0,0,800,450);
            // Hold the terrain mesh fixed so only the patrol can change the center pixels.
            var spot=patrol.beacon(w);
            w.setTile(spot,TripWorld.LAMP);
            game.drawScene();
            var after=Pixmap.createFromFrameBuffer(0,0,800,450);
            int changed=0;
            for (int x=350;x<450;x++) for (int y=180;y<270;y++)
                if (before.getPixel(x,y)!=after.getPixel(x,y)) changed++;
            before.dispose(); after.dispose();
            w.setTile(spot,0);
            TripReplay.check(changed>100,patrol.name+" absent at midnight");
            System.out.println(patrol.name+" changed "+changed+" center pixels.");
        }
    }

    private void checkDaylight(TripDesktop game) {
        var noon=view(game,12,Math.PI,0);
        var dusk=view(game,18,Math.PI,0);
        var night=view(game,0,Math.PI,0);
        int blue=noon.getPixel(300,340), orange=dusk.getPixel(300,280);
        TripReplay.check(((blue>>>8)&255)>(blue>>>24) && (orange>>>24)>((orange>>>8)&255),"Sky colors");
        int stars=0, dimmed=0;
        for (int x=0;x<800;x++) {
            for (int y=330;y<450;y++) if ((night.getPixel(x,y)>>>24)>65) stars++;
            if ((noon.getPixel(x,40)>>>24)>(night.getPixel(x,40)>>>24)+25) dimmed++;
        }
        TripReplay.check(stars>5 && stars<2000 && dimmed>600,"Night stars and shade "+stars+" "+dimmed);
        noon.dispose(); dusk.dispose(); night.dispose();
        for (int hour : new int[]{0,12}) {
            var sky=view(game,hour,Math.PI/2,Math.atan2(.96,.28));
            int center=sky.getPixel(400,225)>>>24;
            TripReplay.check(center>(hour==0 ? 100 : 245) && center>(sky.getPixel(310,225)>>>24)+50,"Missing moon or sun");
            sky.dispose();
        }
        game.pack.open=true;
        game.play();
        TripReplay.check(game.world.timeOfDay==12*TripWorld.HOUR,"Inventory advanced time");
        game.pack.open=false;
        System.out.println("Sun, moon, sunset, night stars and terrain shade passed.");
    }

    private void checkShaft(TripDesktop game) {
        var w=game.world;
        w.enableTools(); w.giveGear(FieldBag.COBALT,192); w.equip(FieldBag.COBALT);
        for (int y=6;y>w.minY;y--) w.mine(new TripWorld.Cell(3,y,0));
        game.terrain.refresh(new TripWorld.Cell(3,0,0));
        game.camera.position.set(3.5f,w.minY+2f,.5f);
        game.camera.direction.set(0,-1,0);
        game.camera.up.set(1,0,0);
        game.camera.update();
        game.drawScene();
        var pix=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(new FileHandle(folder.resolve("shaft.png").toFile()),pix,6,true);
        var tones=new java.util.HashSet<Integer>();
        for (int i=4;i<=6;i++) for (int j=4;j<=6;j++) {
            int color=pix.getPixel(pix.getWidth()*i/10,pix.getHeight()*j/10);
            TripReplay.check((color>>>24)<90,"Expected dark foundation");
            tones.add(color);
        }
        int wall=pix.getPixel(pix.getWidth()/10,pix.getHeight()/2);
        int red=wall>>>24, blue=(wall>>>8)&255;
        TripReplay.check(tones.size()>=2 && red>=64 && red<=102 && blue>red && blue-red<20,"Expected patterned floor and gray stone "+tones+" "+Integer.toHexString(wall));
        pix.dispose();
    }

    private int floorRed(TripDesktop game,String scene,int hour,float x,float y,float z) {
        game.world.timeOfDay=hour*TripWorld.HOUR;
        game.camera.position.set(x,y,z);
        game.camera.direction.set(0,-1,0);
        game.camera.up.set(1,0,0);
        game.camera.update();
        game.drawScene();
        var image=Pixmap.createFromFrameBuffer(0,0,800,450);
        int color=image.getPixel(400,225);
        PixmapIO.writePNG(new FileHandle(folder.resolve(scene+"-"+hour+".png").toFile()),image,6,true);
        image.dispose();
        System.out.println(scene+" "+hour+"h "+Integer.toHexString(color));
        return color>>>24;
    }

    private void checkLighting(TripDesktop game) {
        var w=game.world;
        w.bag.quantity[w.hand]=192; w.selectSlot(w.hand);
        for (int x=-3;x<=3;x++) for (int z=3;z<=7;z++) for (int y=-10;y<=-7;y++)
            if (x!=0) w.mine(new TripWorld.Cell(x,y,z));
        var door=new TripWorld.Cell(0,-10,5);
        var source=new TripWorld.Cell(-1,-10,5);
        game.terrain.refresh(door);
        var item=new com.badlogic.gdx.graphics.g3d.Renderable();
        item.worldTransform.setToTranslation(1.5f,-10,5.5f);
        int unlit=game.terrain.modelLight(item);
        TripReplay.check(unlit==BlockLight.RANGE*BlockLight.RADIX,"Moving model exposed indoors");
        int dark=floorRed(game,"room",12,1.5f,-7,5.5f);
        TripReplay.check(dark>0 && dark<35,"Sealed room received daylight");
        for (int hour : new int[]{18,0})
            TripReplay.check(floorRed(game,"room",hour,1.5f,-7,5.5f)==dark,"Sky leaked into room");
        w.bag.add(TripWorld.TORCH,1);
        TripReplay.check(w.place(source,TripWorld.TORCH),"Place at negative border");
        game.terrain.refresh(source);
        TripReplay.check(floorRed(game,"blocked",0,1.5f,-7,5.5f)==dark,"Light crossed solid stone");
        w.mine(door);
        game.terrain.refresh(door);
        TripReplay.check(game.terrain.modelLight(item)==unlit+BlockLight.RANGE-2,"Moving model missed nearby torch");
        int lit=floorRed(game,"open",0,1.5f,-7,5.5f);
        TripReplay.check(lit>dark+60 && floorRed(game,"open",12,1.5f,-7,5.5f)==lit,"Expected steady torchlight");
        TripReplay.check(floorRed(game,"far",0,3.5f,-7,5.5f)<lit,"Missing falloff");
        double previous=w.x;
        w.x=120;
        game.terrain.stream();
        TripReplay.check(!game.terrain.loaded.containsKey(game.terrain.column(1,5)),"Room still loaded");
        w.x=previous;
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
        TripReplay.check(floorRed(game,"reload",0,1.5f,-7,5.5f)==lit,"Reload lost torchlight");
        w.mine(source);
        game.terrain.refresh(source);
        TripReplay.check(floorRed(game,"removed",0,1.5f,-7,5.5f)==dark,"Stale light after mining");
        for (int y=-6;y<=6;y++) w.mine(new TripWorld.Cell(1,y,5));
        game.terrain.refresh(new TripWorld.Cell(1,-6,5));
        for (int x : new int[]{1,5}) {
            String name=x==1 ? "shaft" : "meadow";
            float y=x==1 ? -7 : 10;
            int noon=floorRed(game,name,12,x+.5f,y,5.5f);
            int dusk=floorRed(game,name,18,x+.5f,y,5.5f);
            int night=floorRed(game,name,0,x+.5f,y,5.5f);
            TripReplay.check(noon>dusk && dusk>night && night>dark,"Expected sky exposure in "+name);
        }
    }

    private static void report(String label,long[] ns) {
        java.util.Arrays.sort(ns);
        int n=ns.length;
        System.out.printf(java.util.Locale.ROOT,
            "%s (%d edits) median %.2f ms, p95 %.2f ms, max %.2f ms%n",
            label,n,ns[n/2-1]/1e6,ns[n*95/100-1]/1e6,ns[n-1]/1e6);
    }

    private void repeatedEdits(TripDesktop game) {
        var w=game.world;
        w.timeOfDay=0;
        var source=new TripWorld.Cell(-1,7,0);
        w.bag.add(TripWorld.TORCH,1);
        w.equip(TripWorld.TORCH);
        var camera=game.camera;
        camera.direction.set(0,-1,0);
        camera.up.set(1,0,0);
        long[] edits=new long[160], visible=new long[edits.length];
        int[] reference={-1,-1};
        for (int i=-40;i<edits.length;i++) {
            boolean place=(i&1)==0;
            camera.position.set(-.5f,10,.5f);
            camera.update();
            long start=System.nanoTime();
            var target=game.edit(place,w.lastIntent+1);
            long edited=System.nanoTime();
            TripReplay.check(source.equals(target) && w.tile(source)==(place ? TripWorld.TORCH : 0)
                && w.bag.count(TripWorld.TORCH)==(place ? 0 : 1),"Failed corner edit "+i);
            // Observe the floor in the neighboring column, away from the torch model.
            camera.position.set(.5f,10,.5f);
            camera.update();
            game.drawScene();
            var sample=Pixmap.createFromFrameBuffer(400,225,1,1);
            int pixel=sample.getPixel(0,0);
            long end=System.nanoTime();
            sample.dispose();
            if (i<0) reference[i&1]=pixel;
            else {
                TripReplay.check(pixel==reference[i&1],"Stale light after edit "+i);
                edits[i]=edited-start;
                visible[i]=end-start;
            }
        }
        TripReplay.check((reference[0]>>>24)>(reference[1]>>>24)+60,"No change across border");
        report("Synchronous edit",edits);
        report("Edit through pixel readback",visible);
    }

    private void partialNeighbors(TripWorld w) {
        var source=new TripWorld.Cell(-1,7,0);
        for (int edge : new int[]{8,16}) for (boolean alongX : new boolean[]{false,true}) {
            var terrain=new TripTerrain(w,1,edge);
            try {
                // Only two columns are resident. The source column is still pending.
                for (int i=-1;i<=0;i++) {
                    var key=alongX ? new TripTerrain.Column(i,-1) : new TripTerrain.Column(0,i);
                    terrain.publish(terrain.prepare(key));
                }
                var stale=terrain.prepare(terrain.column(source.x(),source.z()));
                TripReplay.check(w.place(source,TripWorld.TORCH),"Partial load placement");
                terrain.refresh(source);
                TripReplay.check(!terrain.publish(stale),"Published stale source mesh");
                for (var entry : terrain.loaded.entrySet()) {
                    var shared=(BlockLight.Interior)entry.getValue().userData;
                    var single=terrain.prepare(entry.getKey());
                    var expected=(BlockLight.Interior)single.mesh().userData;
                    single.mesh().model.dispose();
                    TripReplay.check(java.util.Arrays.equals(shared.values(),expected.values()),
                        "Partial light differs at "+entry.getKey()+" edge "+edge);
                }
                var near=(BlockLight.Interior)terrain.loaded.get(terrain.column(0,-1)).userData;
                TripReplay.check(near.sample(0,7,-1)==BlockLight.RANGE-2,"Missing source in unloaded column");
                w.mine(source);
                terrain.refresh(source);
                near=(BlockLight.Interior)terrain.loaded.get(terrain.column(0,-1)).userData;
                TripReplay.check(near.sample(0,7,-1)==0,"Stale light after unloaded source removal");
            } finally {
                terrain.dispose();
            }
        }
    }

    private int flakes(TripDesktop game,ExpeditionSky sky) {
        Gdx.gl.glClearColor(0,0,0,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        game.hud.setProjectionMatrix(game.hudProjection);
        sky.precipitation(game.hud,game.world,game.prefs);
        var frame=Pixmap.createFromFrameBuffer(0,0,800,450);
        int bright=0;
        for(int x=0;x<800;x++) for(int y=0;y<450;y++)
            if((frame.getPixel(x,y)>>>24)>150) bright++;
        frame.dispose();
        return bright;
    }

    private void checkSnow(TripDesktop game) {
        var w=game.world;
        w.x=-29.5; w.y=46; w.z=186.5;
        w.timeOfDay=12*TripWorld.HOUR+Math.floorMod(w.seed,3*TripWorld.HOUR);
        var sky=new ExpeditionSky();
        try {
            TripReplay.check(w.snow()==1 && !w.sheltered(),"Snow route");
            int visible=flakes(game,sky);
            TripReplay.check(visible>200,"Missing snowflakes");
            game.prefs.adjust(PlayerSettings.Option.REDUCED,1);
            TripReplay.check(flakes(game,sky)==0 && w.snow()==1,"Reduced motion snow");
            game.prefs.adjust(PlayerSettings.Option.REDUCED,1);
            game.prefs.adjust(PlayerSettings.Option.PARTICLES,1);
            TripReplay.check(flakes(game,sky)==0,"Disabled particles");
            game.prefs.adjust(PlayerSettings.Option.PARTICLES,1);
            w.setTile(new TripWorld.Cell(-30,49,186),TripWorld.RUSH_PANEL);
            TripReplay.check(w.sheltered() && flakes(game,sky)==0,"Indoor snow");
            System.out.println("Snow pixels "+visible+", reduced motion, particles off and roof passed.");
        } finally { sky.dispose(); }
    }

    public void render() {
        var game=new TripDesktop(new String[0],folder.resolve(index+".save"));
        game.seed=seeds[index];
        game.exploration=true;
        game.create();
        game.resize(800,450);
        var w=game.world;
        TripReplay.check(w.version==TripWorld.CURRENT,"Unexpected generator");
        w.x=8.5; w.z=12.5; w.y=35;
        game.yaw=.92; game.pitch=-.57;
        game.updateCamera();
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
        Gdx.gl.glClearColor(.57f,.76f,.87f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        game.models.begin(game.camera);
        for (var mesh : game.terrain.loaded.values()) game.models.render(mesh);
        game.models.end();
        var pix=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        int[] pixels=new int[pix.getWidth()*pix.getHeight()];
        int different=0;
        for (int i=0;i<pixels.length;i++) {
            pixels[i]=pix.getPixel(i%pix.getWidth(),i/pix.getWidth());
            if (reference!=null && pixels[i]!=reference[i]) different++;
        }
        PixmapIO.writePNG(new FileHandle(folder.resolve(index+".png").toFile()),pix,6,true);
        pix.dispose();
        if (index==0) {
            checkDaylight(game);
            repeatedEdits(game);
            partialNeighbors(w);
            System.out.println("Partial lighting updates matched independent 8- and 16-block meshes.");
            w.timeOfDay=12*TripWorld.HOUR;
            checkShaft(game);
            checkLighting(game);
            checkPatrols(game);
            var cave=w.caves.region(-500,-500);
            var source=cave.basins.get(cave.basins.size()-1);
            w.x=source.x()+.5; w.y=source.y()+4; w.z=source.z()+.5;
            do { game.terrain.stream(); } while(!game.terrain.incoming.isEmpty());
            int glow=floorRed(game,"lava",0,(float)w.x,(float)w.y,(float)w.z);
            TripReplay.check(glow>145,"Dark lava "+glow);
            checkSnow(game);
        }
        game.release();
        if (index==0) reference=pixels;
        else if (index==1) TripReplay.check(different>pixels.length/4,"Neighboring seeds look too similar");
        else TripReplay.check(different==0,"Repeated seed changed rendered terrain");
        System.out.println("Seed "+seeds[index]+" changed "+different+" of "+pixels.length+" pixels in "+folder);
        if (++index==seeds.length) Gdx.app.exit();
    }
}
