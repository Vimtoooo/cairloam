import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;

public final class TripDesktop extends ApplicationAdapter {
    TripWorld world;
    TripTerrain terrain;
    private ExpeditionSky sky;
    PerspectiveCamera camera;
    ModelBatch models;
    SpriteBatch hud;
    BitmapFont font;
    PlayerPack pack;
    LooseItems looseItems;
    FirstPerson hands;
    final com.badlogic.gdx.math.Matrix4 hudProjection = new com.badlogic.gdx.math.Matrix4();
    final Path save;
    final String[] args;
    DesktopReplay replay;
    RidgeReplay ridgeReplay;
    RidgeGrazer grazer;
    private NightWatch watch;
    WorldDust dust;
    final FieldMap map=new FieldMap();
    final MeadowView3D meadowView=new MeadowView3D();
    final Dig dig=new Dig();
    final Ambience ambience=new Ambience();
    final MaterialAudio audio=new MaterialAudio();
    boolean exploration;
    int seed = 41027;
    FileChannel lockChannel;
    String message = "";
    boolean ready;
    PlayerSettings prefs=new PlayerSettings();
    TripWorld.Cell lastPickupCell;
    double yaw, pitch = -0.12, accumulator;

    TripDesktop(String[] args, Path save) { this.args = args; this.save = save; }

    public static void main(String[] args) {
        if (args.length > 0 && (args[0].equals("--host") || args[0].equals("--join"))) {
            SharedMining.main(args);
            return;
        }
        boolean join=args.length>=1 && args.length<=3 && args[0].equals("--join-world");
        boolean seeded=args.length==2 && args[0].equals("--seed");
        if (args.length==0 || seeded || join) {
            String local=System.getenv("LOCALAPPDATA");
            Path directory=Path.of(local==null?System.getProperty("user.home"):local,"Cairloam");
            HomeDesktop.launch(directory,args);
            return;
        }
        if (args.length!=3 || !(args[0].equals("run") || args[0].equals("reopen")
                || args[0].equals("ridge") || args[0].equals("mesh-order")))
            throw new IllegalArgumentException("Expected [--seed INTEGER], --join-world [port [A|B]] or replay mode");
        Path save=Path.of(args[1]).toAbsolutePath();
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Cairloam");
        config.setWindowedMode(1280,720);
        config.disableAudio(true);
        config.useVsync(true);
        var game = new TripDesktop(args, save);
        game.exploration=args[0].equals("ridge");
        new Lwjgl3Application(game, config);
    }

    public void create() {
        try (var source = TripDesktop.class.getResourceAsStream("/m1-trip.json")) {
            var fixture = new JsonReader().parse(source);
            lockChannel=WorldLibrary.openSession(save);
            world = exploration ? new TripWorld(fixture,seed,TripWorld.soloGenerator(save)) : new TripWorld(fixture);
            if (Files.exists(save)) world.load(save);
            else if (world.version>=TripWorld.CAMP) {
                world.stage.land.rules=WorldLibrary.rules(save);
                if(args.length<3) world.startExpedition(0);
            }
            boolean ridgeBenchmark = args.length == 3 && args[0].equals("ridge");
            int meshEdge = ridgeBenchmark ? Integer.getInteger("cairloam.meshEdge", world.edge) : world.edge;
            terrain = new TripTerrain(world, fixture.require("benchmark_world").getInt("visible_radius_chunks"), meshEdge);
            if (exploration) sky = new ExpeditionSky();
            models = exploration ? sky.models(terrain) : new ModelBatch();
            if (exploration) grazer = new RidgeGrazer();
            if (world.version>=TripWorld.REGIONS) watch=new NightWatch();
            dust=new WorldDust();
            hud = new SpriteBatch();
            font = new BitmapFont();
            pack = new PlayerPack();
            pack.prefs=prefs;
            map.keys=prefs.keys;
            looseItems = new LooseItems();
            hands=new FirstPerson(1);
            hands.prefs=prefs;
            audio.prefs=ambience.prefs=prefs;
            Gdx.input.setInputProcessor(new InputAdapter() {
                public boolean keyTyped(char c) { return pack.browserInput.keyTyped(c); }
                public boolean scrolled(float horizontal, float vertical) {
                    if (pack.open) return pack.browserInput.scrolled(horizontal,vertical);
                    if (Gdx.input.isCursorCatched() && vertical != 0) {
                        world.selectSlot(Math.floorMod(world.hand+(int)Math.signum(vertical),FieldBag.QUICK));
                        return true;
                    }
                    return false;
                }
            });
            camera = new PerspectiveCamera(70, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            camera.near = .05f;
            camera.far = 180;
            if (args.length < 3) Gdx.input.setCursorCatched(true);
            else if (exploration) ridgeReplay = new RidgeReplay(fixture, Path.of(args[2]));
            else replay = new DesktopReplay(fixture, args[0], Path.of(args[2]));
            if (args.length<3) { audio.load(); ambience.start(); }
            ready = true;
            System.out.println("Graphics: " + Gdx.gl.glGetString(GL20.GL_RENDERER) + " / " + Gdx.gl.glGetString(GL20.GL_VERSION));
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    final PlayActions actions=new PlayActions();
    void updateCamera() {
        camera.position.set((float)world.x,(float)world.y+(world.crouched ? .78f : 1.6f),(float)world.z);
        camera.direction.set((float)(Math.cos(yaw)*Math.cos(pitch)),(float)Math.sin(pitch),
            (float)(Math.sin(yaw)*Math.cos(pitch))).nor();
        camera.up.set(Vector3.Y);
        camera.normalizeUp();
        camera.fieldOfView=prefs.fieldOfView();
        camera.update();
    }

    TripWorld.Cell edit(boolean place, int intent) {
        hands.swing(!place);
        return targetBlock(place, false, intent);
    }

    private TripWorld.Cell targetBlock(boolean place, boolean select, int intent) {
        var p = camera.position;
        var d = camera.direction;
        var ray = world.trace(p.x,p.y,p.z,d.x,d.y,d.z);
        if (ray == null) return null;
        var hit = ray.cell();
        var previous = ray.previous();
        if (place && world.tile(hit)==TripWorld.BED && !world.crouched) {
            if (intent>world.lastIntent) { world.lastIntent=intent; world.stage.bed(world,hit); }
            return hit;
        }
        if (place && (world.tile(hit)==TripWorld.DOOR && !world.crouched ||
                world.tile(hit)==TripWorld.SLAB && world.selected==TripWorld.SLAB && world.pieces.at(hit)!=Pieces.TOP)) {
            if (intent>world.lastIntent) {
                world.lastIntent=intent;
                message=world.pieces.interact(world,hit,null)?"":"Move clear of the block.";
            }
            return hit;
        }
        if (place && !world.crouched && world.meadow.handles(world,hit)) {
            if (intent>world.lastIntent) {
                world.lastIntent=intent;
                boolean planting=!world.meadow.patches.containsKey(hit);
                message=world.meadow.gather(world,hit) ? (planting?"Planted.":"Gathered.") : "Not ready or pack full.";
            }
            return hit;
        }
        if (place && (TripWorld.storage(world.tile(hit)) || world.tile(hit)==TripWorld.FURNACE || world.tile(hit) == TripWorld.BENCH || world.tile(hit)==TripWorld.CAMPFIRE) && !world.crouched) {
            pack.resetPattern();
            pack.container = hit;
            pack.open = true;
            Gdx.input.setCursorCatched(false);
            accumulator = 0;
            return hit;
        }
        if (select) {
            int material = world.tile(hit);
            if (material == TripWorld.FOUNDATION) { message = "Solid foundation."; return hit; }
            if (world.bag.count(material) > 0) world.equip(material);
            else message = "No " + TripWorld.BLOCK_NAMES[material] + " in your pack.";
            return hit;
        }
        var target = place ? world.placementCell(hit,previous,world.selected) : hit;
        var partner=place ? StageE.end(target,yaw) : world.stage.partner(target);
        int before = world.tile(target);
        if (place && intent>world.lastIntent) {
            world.lastIntent=intent;
            world.place(target,world.selected,yaw,target.y()<hit.y(),hit);
        } else if (!place) world.act(intent,"mine",target);
        if (world.tile(target) != before) {
            message = "";
            if (replay != null && replay.profile) replay.acceptedNs = System.nanoTime();
            audio.edit(target,before,world.tile(target),world);
            if (!place) dust.chips(target,before);
            terrain.refresh(target);
            if (partner!=null && (before==TripWorld.BED || world.tile(target)==TripWorld.BED)) terrain.refresh(partner);
        } else if (!place && !world.miningHint(before).isEmpty()) message=world.miningHint(before,prefs.keys.name(Bind.TOOL));
        else if (!place && before>=TripWorld.SUPPLIES && before<=TripWorld.RELIQUARY) message=world.stage.notice;
        else if (!place) message = "Pack full. Free a slot to harvest.";
        else if (place) message = world.bag.count(world.selected) == 0 ? "Selected stack is empty." : "No room to place here.";
        return target;
    }

    private void simulate(int forward,int right) {
        accumulator += Math.min(.1, Gdx.graphics.getDeltaTime());
        int previousHealth = world.health;
        while (accumulator >= 1.0/60) {
            if (exploration) {
                world.advanceClock();
                if(world.caves!=null) {
                    for(var c:world.caves.cooled) terrain.refresh(c);
                    world.caves.cooled.clear();
                }
                for (var c:world.storm.burned) terrain.refresh(c);
                world.storm.burned.clear();
            }
            boolean moving=!pack.open && !hammer.typing;
            world.playerStep(forward,right,yaw,moving && prefs.keys.pressed(Bind.SPRINT),
                moving && prefs.keys.pressed(Bind.CROUCH),moving && prefs.keys.pressed(Bind.JUMP));
            audio.step(1,world.stepSound,world,true);
            accumulator -= 1.0/60;
        }
        var feet=new TripWorld.Cell(TripWorld.floor(world.x),TripWorld.floor(world.y),TripWorld.floor(world.z));
        if (!feet.equals(lastPickupCell)) { world.collectAtFeet(); lastPickupCell=feet; }
        if (world.health < previousHealth) message = world.lastContact.equals("Hunger") ? "Lost health to hunger." : world.lastContact+" hit! Step away.";
        if (world.health > previousHealth && world.graceTicks>0) message = world.stage.graves.isEmpty() ? "Respawned." : world.stage.marker(world,prefs.keys.name(Bind.COLLECT));
        updateCamera();
    }

    final Hammer hammer=new Hammer();
    void play() {
        world.enableTools();
        if(!pack.open && !map.open && hammer.input(world)) {
            dig.cancel(); actions.cancel();
            if(hammer.pending!=null) {
                var b=world.pieces.builds;
                b.execute(world,null,Hammer.look(world,yaw,pitch),hammer.pending,yaw);
                b.changes.clear();
                world.selectSlot(world.hand);
            }
            simulate(0,0);
            return;
        }
        pack.hudKeys(world,map.open);
        if (pack.open || map.open || !Gdx.input.isCursorCatched()) actions.cancel();
        if (!pack.open && map.input(world,false)) {
            dig.cancel();
            accumulator=0;
            return;
        }
        if (pack.open) {
            simulate(0,0);
            var c=pack.container;
            if (c!=null && (Math.abs(world.x-c.x()-.5)>6 || Math.abs(world.y-c.y())>6
                    || Math.abs(world.z-c.z()-.5)>6 || world.tile(c)==0)) {
                pack.returnInputs(world);
                pack.container=null;
                pack.resetPattern();
            }
        }
        if (pack.textInput(world)) return;
        boolean escape = Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE);
        if (prefs.keys.tap(Bind.PACK) || (escape && pack.open)) {
            if (pack.open && world.bag.amount!=0 && escape) {
                pack.cancel(world);
                return;
            }
            if (pack.open) pack.returnInputs(world);
            pack.resetPattern();
            pack.container = null;
            dig.cancel();
            actions.cancel();
            pack.toggleInventory();
            accumulator = 0;
            return;
        }
        if (pack.open) pack.shortcuts(world);
        else for (int slot = 1; slot <= FieldBag.QUICK; slot++)
            if (prefs.keys.tap(Bind.slot(slot-1))) world.selectSlot(slot-1);
        if (pack.open) {
            pack.release(world);
            boolean half = Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);
            if (half || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) pack.click(world,Gdx.input.getX(),Gdx.input.getY(),half);
            return;
        }
        world.selectSlot(world.hand);
        if (escape) Gdx.input.setCursorCatched(false);
        boolean captured = Gdx.input.isCursorCatched();
        if (captured) {
            yaw += Gdx.input.getDeltaX() * prefs.sensitivity();
            pitch = Math.clamp(pitch - Gdx.input.getDeltaY() * prefs.verticalSensitivity(), -1.52, 1.52);
        }
        int forward = (prefs.keys.pressed(Bind.FORWARD)?1:0) - (prefs.keys.pressed(Bind.BACK)?1:0);
        int right = (prefs.keys.pressed(Bind.RIGHT)?1:0) - (prefs.keys.pressed(Bind.LEFT)?1:0);
        if (captured && prefs.keys.tap(Bind.RESTORE)) world.stage.restore(world);
        if (prefs.keys.tap(Bind.GUARD)) world.raiseGuard(yaw);
        simulate(forward,right);
        if (prefs.keys.tap(Bind.TOOL)) world.act(world.lastIntent+1,"switchTool",null);
        if (!captured) dig.cancel();
        if (Gdx.input.justTouched() && !captured) Gdx.input.setCursorCatched(true);
        else if (captured) {
            if (prefs.keys.tap(Bind.DROP)) world.act(world.lastIntent+1,
                prefs.keys.pressed(Bind.SPRINT) ? "dropStack" : "drop",null);
            if (prefs.keys.tap(Bind.COLLECT)) world.act(world.lastIntent+1,"collect",null);
            updateCamera();
            boolean press=Gdx.input.isButtonJustPressed(prefs.keys.primary()) || prefs.keys.tap(Bind.HUNT);
            boolean use=Gdx.input.isButtonJustPressed(prefs.keys.use()) || prefs.keys.tap(Bind.EAT);
            boolean held=Gdx.input.isButtonPressed(prefs.keys.primary()) || prefs.keys.pressed(Bind.HUNT);
            var aim=PlayActions.aim(world,yaw,pitch);
            use|=actions.continueGuard(world,use,Gdx.input.isButtonPressed(prefs.keys.use()) || prefs.keys.pressed(Bind.EAT),
                !held && aim.id()<0 && PlayActions.secondary(world,yaw,pitch));
            if (press && aim.living()) {
                hands.swing(true);
                aim.attack(world);
            } else if (use && !held) {
                if (aim.id()>=0) aim.use(world);
                else if (Bucket.held(world)) Bucket.use(world,yaw,pitch);
                else if (Skiff.key(world,yaw,pitch)!=0) Skiff.use(world,yaw,pitch);
                else if (PlayActions.rail(world,yaw,pitch)!=null) world.meadow.freight.use(world,PlayActions.rail(world,yaw,pitch),yaw);
                else if (PlayActions.restore(world)) world.stage.restore(world);
                else if (PlayActions.food(world,yaw,pitch)) world.eat();
                else if (PlayActions.secondary(world,yaw,pitch)) {
                    var p=camera.position; var d=camera.direction;
                    var ray=world.trace(p.x,p.y,p.z,d.x,d.y,d.z);
                    if (world.useOffhand(yaw,ray==null?null:ray.previous(),ray==null?null:ray.cell()) && ray!=null) terrain.refresh(ray.previous());
                }
                else edit(true,world.lastIntent+1);
            }
            if (actions.mine(press,held,world.hand,aim.id()>=0)) {
                var p=camera.position;
                var d=camera.direction;
                var ray=world.trace(p.x,p.y,p.z,d.x,d.y,d.z);
                if (dig.target(world,ray,prefs.keys.name(Bind.TOOL))) {
                    hands.holdStroke();
                    if (dig.hold(world,ray.cell(),world.tile(ray.cell()),System.nanoTime())>=1) {
                        targetBlock(false,false,world.lastIntent+1);
                        dig.cancel();
                    }
                }
            } else dig.cancel();
            if (Gdx.input.isButtonJustPressed(Input.Buttons.MIDDLE)) targetBlock(false,true,0);
        }
        if (prefs.keys.tap(Bind.CRAFT)) { actions.cancel(); dig.cancel(); pack.toggleInventory(); }
        if (exploration && (!world.beltTools && Gdx.input.isKeyJustPressed(prefs.keys.code(Bind.PICK)) || prefs.keys.tap(Bind.PICK))) {
            world.act(world.lastIntent+1,"upgrade",null);
            message = world.bag.first(FieldBag.PICK)>=0 ? "Select the pick in your hotbar." : world.pick ? world.toolName() : "A pick needs one flint.";
        }
        if (prefs.keys.tap(Bind.SAVE)) persist();
    }

    boolean persist() {
        try { world.save(save, () -> {}); message = "Saved."; return true; }
        catch (IOException ex) { message = "Save failed: " + ex.getMessage(); System.err.println(message); return false; }
    }
    public void render() {
        if (replay != null) replay.recordFrameStart();
        updateCamera();
        if (ridgeReplay != null) ridgeReplay.move(this);
        else if (replay == null) play();
        else replay.tick(this);
        terrain.stream();
        drawScene();
        if (ridgeReplay != null) ridgeReplay.observe(this);
        if (replay != null) replay.verifyTerrainPixel();
        if (!pack.open && replay==null && ridgeReplay==null) hands.draw(world,terrain.atlas(),models);
        if (!pack.open) drawStatus();
        if (!map.open) pack.draw(hud,font,world,yaw);
        if (!pack.open) {
            hud.setProjectionMatrix(hudProjection);
            map.draw(hud,font,pack.pixel,world,yaw,false);
        }
        if (replay != null && (replay.profile || replay.meshOrder)) replay.measureVisibleEdit(terrain);
    }

    void drawScene() {
        Gdx.gl.glClearColor(.57f,.76f,.87f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        hud.setProjectionMatrix(hudProjection);
        ambience.update(world,Gdx.graphics.getDeltaTime());
        if (sky != null) sky.draw(hud,camera,world.timeOfDay);
        models.begin(camera);
        for (var entry : terrain.loaded.entrySet()) {
            if (ridgeReplay != null && ridgeReplay.cull && !terrain.visible(camera, entry.getKey())) {
                ridgeReplay.skipped++;
                continue;
            }
            models.render(entry.getValue());
        }
        looseItems.draw(models,world,terrain);
        if (grazer != null && terrain.loaded.containsKey(terrain.column(TripWorld.floor(world.grazerX()), 2))) {
            grazer.position(world);
            if (!world.meadow.combat.dead(Frontier.GRAZER)) models.render(grazer.model);
        }
        audio.warning(world);
        meadowView.draw(models,world);
        dust.weather=prefs.enabled(PlayerSettings.Option.PARTICLES) && !prefs.enabled(PlayerSettings.Option.REDUCED);
        dust.draw(models,camera,world);
        if (watch!=null) watch.draw(models,world,terrain);
        if (!pack.open) dig.draw(models);
        models.end();
        if (sky!=null) sky.precipitation(hud,world,prefs);
    }

    private void drawStatus() {
        hud.setProjectionMatrix(hudProjection);
        hud.begin();
        if (pack.details) {
            String mining=dig.detail(world);
            String objective = !mining.isEmpty() ? mining : world.swimming() ? "Swimming   |   "+prefs.keys.name(Bind.JUMP)+" to surface or climb out   |   "+prefs.keys.name(Bind.CROUCH)+" to dive" : exploration ? survivalHint()
                : "Mine the two amber blocks near x = 0, craft once, then place the block.";
            if (!dig.hint.isEmpty() || prefs.enabled(PlayerSettings.Option.HINTS)) font.draw(hud,objective,14,Gdx.graphics.getHeight()-12);
            String position=prefs.enabled(PlayerSettings.Option.COORDINATES)
                ? (exploration?ExpeditionGuide.bearing(yaw)+"   ":"")+"x "+TripWorld.floor(world.x)+"   y "+TripWorld.floor(world.y)+"   z "+TripWorld.floor(world.z)+"   " : "";
            font.draw(hud,position+"Milestone "+world.milestone+"     "+message,14,Gdx.graphics.getHeight()-35);
            if (prefs.enabled(PlayerSettings.Option.REMINDERS)) font.draw(hud,prefs.keys.name(Bind.SPRINT)+" sprint   "+prefs.keys.name(Bind.CROUCH)+" crouch   "+prefs.keys.name(Bind.JUMP)+" jump   "+prefs.keys.primaryName()+" attack/mine   "+prefs.keys.useName()+" place/open   "+prefs.keys.name(Bind.DROP)+" drop   "+prefs.keys.name(Bind.COLLECT)+" collect",14,Gdx.graphics.getHeight()-81);
            if (exploration) font.draw(hud,"Health " + world.health + "/" + TripWorld.MAX_HEALTH + "   " + world.toolName() + "   " + world.clockLabel()+world.regionLabel()
                + (world.graceTicks > 0 ? "   Recovering" : ""),
                14,Gdx.graphics.getHeight()-58);
            if (world.version>=TripWorld.WATERWAYS) font.draw(hud,world.foodLabel(prefs.enabled(PlayerSettings.Option.HINTS),prefs.enabled(PlayerSettings.Option.REMINDERS),prefs.keys.useName()+" mouse"),14,Gdx.graphics.getHeight()-104);
        }
        if (prefs.enabled(PlayerSettings.Option.REMINDERS))
            font.draw(hud,PlayActions.prompt(world,yaw,pitch,prefs.keys),Gdx.graphics.getWidth()/2f+14,Gdx.graphics.getHeight()/2f+24);
        if (prefs.enabled(PlayerSettings.Option.CROSSHAIR)) font.draw(hud,"+",Gdx.graphics.getWidth()/2f-4,Gdx.graphics.getHeight()/2f+5);
        if(!pack.open && !map.open) hammer.draw(world,yaw,pitch,hud,font,pack.pixel);
        hud.end();
    }
    String survivalHint() {
        String progress=ExpeditionGuide.expedition(world);
        if (progress!=null) return progress;
        if (world.chiselUses >= 0) return "Purple veinstone: x = 104-107, z = 2. Select the chisel in your hotbar. Repair at your workbench.";
        if (world.bag.count(TripWorld.TRAIL_MARKER) > 0) return "Place your blue-capped trail marker where you want to find camp.";
        if (world.bag.count(TripWorld.RIDGEGLASS) > 0) return world.x < 0 ? "Ridgeglass brought home. Open your workbench to find the trail marker pattern." : "Bring your ridgeglass home to the meadow, west of x = 0.";
        if (world.pick) return world.tile(world.glassCell) == TripWorld.RIDGEGLASS
            ? "Blue ridgeglass "+ExpeditionGuide.destination(world,world.glassCell.x(),world.glassCell.z())+(world.version>=TripWorld.ORES && !world.copperPick ? "   |   Copper: X 24, Z 2" : "   |   Give the grazer room.")
            : ExpeditionGuide.missingRidgeglass(world,prefs.keys.name(Bind.COLLECT));
        return ExpeditionGuide.flint(world,false,world.beltTools?prefs.keys.name(Bind.PACK):prefs.keys.name(Bind.PICK),prefs.keys.name(Bind.COLLECT));
    }
    public void resize(int width,int height) {
        if (height < 1 || width < 1) return;
        camera.viewportWidth=width; camera.viewportHeight=height;
        hudProjection.setToOrtho2D(0,0,width,height);
        pack.resize(width,height);
    }
    public void dispose() {
        if (ready && replay == null && ridgeReplay == null) persist();
        release();
    }

    void release() {
        meadowView.dispose();
        dig.dispose();
        ambience.close();
        audio.close();
        if (terrain != null) terrain.dispose();
        if (models != null) models.dispose();
        if (sky != null) sky.dispose();
        if (hud != null) hud.dispose();
        if (font != null) font.dispose();
        if (pack != null) pack.dispose();
        if (looseItems != null) looseItems.dispose();
        if (hands!=null) hands.dispose();
        if (grazer != null) grazer.dispose();
        if (watch!=null) watch.dispose();
        if (dust!=null) dust.dispose();
        try { if (lockChannel != null) lockChannel.close(); }
        catch (IOException ex) { throw new UncheckedIOException(ex); }
    }
}
