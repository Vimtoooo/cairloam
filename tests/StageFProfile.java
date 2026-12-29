import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.backends.lwjgl3.*;
import java.io.*;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.*;

/** Repeat the same desktop workload without reading physical controls or a player's saves. */
public class StageFProfile extends ApplicationAdapter {
    private final Path folder;
    private TripDesktop game;
    private static final int WARMUP=120, SAMPLES=180;
    private static final String[] scenes={"camp","cistern","rush","ridge","return"};
    private final long[] timings=new long[SAMPLES*scenes.length];
    private int frame=-WARMUP;
    private long previous;
    private TripWorld w;
    private int seam, tap, hold;
    private TripWorld.Cell vault, ridge, bed;
    private Wildlife.Actor prowler;
    private boolean warned;

    static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    StageFProfile(Path folder) { this.folder=folder; }

    public static void main(String[] args) throws IOException {
        var path=java.nio.file.Files.createDirectory(Path.of(args[0]).toAbsolutePath());
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(1280,720);
        config.useVsync(true);
        new Lwjgl3Application(new StageFProfile(path),config);
    }

    public void create() {
        game=new TripDesktop(new String[0],folder.resolve("world.save"));
        game.exploration=true;
        game.create();
        game.resize(1280,720);
        var input=Gdx.input;
        Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},
            (proxy,method,args)->switch (method.getName()) {
                case "isCursorCatched" -> true;
                case "isKeyJustPressed" -> args[0].equals(tap);
                case "isKeyPressed" -> args[0].equals(hold);
                case "isButtonPressed","justTouched","isButtonJustPressed" -> false;
                case "getDeltaX","getDeltaY" -> 0;
                default -> method.invoke(input,args);
            });
        w=game.world;
        w.stage.land.rules=WorldRules.defaults(3,0);
        w.timeOfDay=10*TripWorld.HOUR;
        vault=site("Underground cistern");
        ridge=site("Ridge observatory");
        checkpoint("fresh");
        while (seam<380 && w.landscape.at(seam,48).region().equals(w.landscape.at(seam+1,48).region())) seam++;
        check(seam<380,"No region boundary");
        for (int x=-10;x<=10;x++) for (int z=-5;z<=5;z++) w.setTile(camp(x,-1,z),TripWorld.PLANKS);
        stand(camp(-1,0,0));
        bed=camp(-5,0,0);
        w.bag.add(TripWorld.BED,1);
        check(w.place(bed,TripWorld.BED),"Camp bed");
        w.stage.bed(w,bed);
        var bench=camp(1,0,1);
        w.setTile(bench,TripWorld.BENCH);
        for (var recipe:List.of(TripWorld.Recipe.DIAL,TripWorld.Recipe.LADDER,TripWorld.Recipe.LADDER,TripWorld.Recipe.SHIELD)) {
            for (int i=1;i<recipe.cost.length;i++) if (recipe.cost[i]>0) w.bag.add(i,recipe.cost[i]);
            check(w.applyRecipe(bench,recipe),recipe.title);
        }
        var plan=game.pack.plan;
        plan.track(w,3);
        var chair=TripWorld.Recipe.catalog.stream().filter(r->r.output==plan.recipe()).findFirst().orElseThrow();
        var list=new ShoppingList(chair);
        for (int k=1;k<chair.cost.length;k++) if (chair.cost[k]>0)
            w.bag.add(k,list.need(w.bag,k).missing());
        check(!plan.hint(w).isEmpty() && w.applyRecipe(bench,chair),"Furnishing plan");
        check(w.place(camp(0,0,1),TripWorld.CHAIR) && plan.hint(w).isEmpty(),"Dismiss completed plan");
        for (int i=0;i<32;i++) {
            var c=camp(i%16-8,0,i<16?3:-3);
            w.bag.add(TripWorld.CABINET,1);
            check(w.place(c,TripWorld.CABINET),"Cabinet");
            var chest=w.chest(c);
            for (int j=0;j<64;j++) chest.put(j*2L,256*(j%2==0?TripWorld.CLAY:TripWorld.SLATE)+1);
            w.stage.land.labels.put(c,"Supplies "+i);
            game.pack.cabinets.observe(c,chest.id,"Supplies "+i,chest.totals);
        }
        var matches=game.pack.cabinets.search("clay");
        check(matches.size()==32,"Cabinet search");
        game.pack.cabinets.select(matches.get(0));
        game.pack.cabinets.clear();
        check(game.pack.cabinets.selected()==null,"Dismiss location");
        for (int k:new int[]{TripWorld.TILE,TripWorld.GLASS,TripWorld.CO_BAR}) w.bag.add(k,1);
        game.yaw=Math.PI/2;
        game.pitch=-.24;
        checkpoint("camp");
    }

    TripWorld.Cell site(String name) {
        return w.stage.sites.entrySet().stream().filter(e->e.getValue().equals(name)).findFirst().orElseThrow().getKey();
    }
    TripWorld.Cell camp(int x,int y,int z) { return new TripWorld.Cell(seam+x,40+y,48+z); }
    void stand(TripWorld.Cell c) {
        w.x=c.x()+.5; w.y=c.y(); w.z=c.z()+.5;
        w.verticalSpeed=0;
    }
    void checkpoint(String label) {
        try {
            w.save(game.save,()->{});
            System.out.println(label+" bytes "+java.nio.file.Files.size(game.save));
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    // Jump between distant sites. Use the simulation for the descent, rush and last walk home.
    void scene(int n) {
        if (n==1) {
            var roof=StageE.offset(vault,-2,3,0);
            w.setTile(roof,0);
            for (int i=0;i<4;i++) check(w.place(StageE.offset(roof,0,-i,0),TripWorld.ROPE),"Ladder "+i);
            stand(Pieces.above(roof));
            game.yaw=0;
            game.pitch=-1.1;
        } else if (n==2) {
            check(w.stage.visited.contains(vault) && w.y<vault.y()+.2,"Cistern descent "+w.y);
            w.timeOfDay=22*TripWorld.HOUR;
            stand(StageE.offset(vault,-2,0,-1));
            game.pitch=-.45;
            prowler=new Wildlife.Actor(Wildlife.PROWLER,StageE.offset(vault,-1,0,-1));
            w.stage.land.wildlife.actors.add(prowler);
        } else if (n==3) {
            check(warned && w.shield==7 && w.health==TripWorld.MAX_HEALTH,"Prowler guard "+w.shield);
            w.timeOfDay=10*TripWorld.HOUR;
            stand(StageE.offset(ridge,-1,0,0));
            game.yaw=-Math.PI/2;
            game.pitch=1.23;
        } else if (n==4) {
            check(w.stage.land.restored.contains(ridge) && w.bag.count(TripWorld.STAR)==1,"Repair");
            stand(camp(6,0,0));
            w.equip(TripWorld.COMPASS);
            game.pitch=-.5;
        }
    }

    public void render() {
        long now=System.nanoTime();
        if (frame>0) timings[frame-1]=now-previous;
        previous=now;
        if (frame==timings.length) {
            check(w.x<seam && game.pack.compass.resolve(w).distance(w)<=2,"Return "+w.x);
            check(w.place(camp(-3,0,1),TripWorld.STAR),"Display reward");
            report();
            checkpoint("returned");
            Gdx.app.exit();
            return;
        }
        int n=Math.max(frame,0)/SAMPLES;
        tap=hold=-1;
        if (frame>=0 && frame%SAMPLES==0) scene(n);
        if (n==1 && w.y>vault.y()+.05) hold=Input.Keys.SHIFT_LEFT;
        if (n==2 && w.stage.notice.contains("Prowler rush")) warned=true;
        if (n==2 && prowler.charge>30 && prowler.charge<=40 && w.cooldown==0) tap=Input.Keys.V;
        if (n==3 && w.stage.visited.contains(ridge) && !w.stage.land.restored.contains(ridge)) tap=Input.Keys.B;
        if (n==4) {
            var target=game.pack.compass.resolve(w);
            game.yaw=target.angle(w,0);
            if (target.distance(w)>2) hold=Input.Keys.W;
        }
        // Guarantee progress even on displays faster than 120 Hz.
        if (hold!=-1) w.playerStep(hold==Input.Keys.W?1:0,0,game.yaw,false,hold==Input.Keys.SHIFT_LEFT,false);
        if (n==2 && prowler.charge>40) w.advanceClock();
        game.render();
        check(!game.pack.details,"Unexpected diagnostics");
        if (Boolean.getBoolean("cairloam.captureRoute") && frame%SAMPLES==150) {
            var image=Pixmap.createFromFrameBuffer(0,0,1280,720);
            try {
                PixmapIO.writePNG(Gdx.files.absolute(folder.resolve(scenes[n]+".png").toString()),image,6,true);
            } finally { image.dispose(); }
        }
        frame++;
    }

    private void report() {
        try (var out=new PrintWriter(folder.resolve("frames.csv").toFile())) {
            out.println("scene,interval_ns");
            for (int i=0;i<scenes.length;i++) {
                var values=Arrays.copyOfRange(timings,i*SAMPLES,(i+1)*SAMPLES);
                for (long value:values) out.println(scenes[i]+","+value);
                Arrays.sort(values);
                System.out.printf(Locale.ROOT,"%s p50 %.2f p95 %.2f p99 %.2f max %.2f ms%n",scenes[i],
                    values[89]/1e6,values[170]/1e6,values[178]/1e6,values[179]/1e6);
            }

            if (out.checkError()) throw new IOException("Could not write timings");
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    public void dispose() { game.release(); }
}
