import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.net.*;

/** Graphical client of the M4 host. All terrain edits and player positions come from host frames. */
class SharedDesktop extends ApplicationAdapter {
    private final int port, seat;
    int pendingBelt = -1;
    PlayerSettings prefs=new PlayerSettings();
    private final Socket socket = new Socket();
    private DataInputStream in;
    private DataOutputStream out;
    int player, revision, peerAmber;
    boolean peerPresent;
    double peerX, peerY, peerZ, yaw, pitch;
    boolean peerCrouched, peerAirborne;
    float peerYaw, peerPitch;
    int peerGesture;
    float peerRed;
    private int lastIntent;
    private long nextPoll;
    String disconnected;
    TripWorld world;
    TripTerrain terrain;
    final LooseItems drops=new LooseItems();
    private ExpeditionSky sky;
    private PerspectiveCamera camera;
    private ModelBatch models;
    FieldMiner peer;
    private RidgeGrazer grazer;
    private SpriteBatch hud;
    private NightWatch watch;
    WorldDust dust;
    final FieldMap map=new FieldMap();
    final MeadowView3D meadowView=new MeadowView3D();
    final Dig dig=new Dig();
    final Ambience ambience=new Ambience();
    final MaterialAudio audio=new MaterialAudio();
    private boolean live;
    private FirstPerson hands;
    private BitmapFont font;
    PlayerPack pack;
    SharedMining.Move fieldAction;

    void requestRestoration() {
        fieldAction=new SharedMining.Move(-3,0,world.bag.pointer(),false,SharedMining.RESTORE);
    }
    private final Matrix4 projection = new Matrix4();

    SharedDesktop(int port, int seat) { this.port = port; this.seat = seat; }

    void prepare() {
        try (var source = SharedDesktop.class.getResourceAsStream("/m1-trip.json")) {
            var fixture = new JsonReader().parse(source);
            socket.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 2000);
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(2000);
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            out.writeByte(SharedMining.EXTENDED);
            out.writeByte(SharedMining.WEAR_VERSION);
            player = SharedMining.connect(in, out, seat | SharedMining.AUDIO | SharedMining.EXPLORER | SharedMining.CHARACTERS | SharedMining.CLOCK | SharedMining.LIGHT | SharedMining.ORES);
            lastIntent = in.readInt();
            world = new TripWorld(fixture,in.readInt(),in.readInt());
            world.seat=player; world.sharedCrew=true;
            terrain = new TripTerrain(world, fixture.require("benchmark_world").getInt("visible_radius_chunks"));
            yaw = Math.atan2(2, player == 1 ? 1 : -1);
            pitch = Math.atan2(-1.61, Math.sqrt(5));
            exchange(0, Interaction.LOOK);
            live=true;
        } catch (IOException ex) {
            closeSocket();
            throw new IllegalStateException("Could not join the shared meadow on port " + port, ex);
        }
    }

    public void create() {
        if (world == null) prepare();
        sky = new ExpeditionSky();
        models = sky.models(terrain);
        hands=new FirstPerson(player);
        hands.prefs=prefs;
        audio.prefs=ambience.prefs=prefs;
        peer = new FieldMiner(3-player);
        grazer = new RidgeGrazer();
        if (world.version>=TripWorld.REGIONS) watch=new NightWatch();
        dust=new WorldDust();
        audio.load();
        ambience.start();
        camera = new PerspectiveCamera(70, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near = .05f;
        camera.far = 180;
        hud = new SpriteBatch();
        font = new BitmapFont();
        pack=new PlayerPack(true);
        if (world.version>=TripWorld.CAMP && !world.beltTools) {
            pack.move=new SharedMining.Move(-3,0,world.bag.pointer(),false,SharedMining.ENABLE);
            idleFrame();
        }
        Gdx.input.setInputProcessor(pack.browserInput);
        pack.prefs=prefs;
        map.keys=prefs.keys;
    }

    enum Interaction { LOOK, MINE, PLACE, EAT, DUEL, ATTACK, USE }

    Survey.Command command;

    void exchange(int keys, Interaction action) throws IOException {
        float dx = (float)(Math.cos(yaw)*Math.cos(pitch));
        float dy = (float)Math.sin(pitch);
        float dz = (float)(Math.sin(yaw)*Math.cos(pitch));
        var ray = action==Interaction.MINE || action==Interaction.PLACE ? world.trace((float)world.x, (float)world.y + (world.crouched ? .78f : 1.6f),
            (float)world.z, dx, dy, dz) : null;
        if (action == Interaction.PLACE && ray != null && !world.crouched
                && (world.tile(ray.cell())==TripWorld.FURNACE || world.tile(ray.cell()) == TripWorld.BENCH || TripWorld.storage(world.tile(ray.cell())) || world.tile(ray.cell())==TripWorld.CAMPFIRE)) {
            pack.resetPattern();
            pack.container = ray.cell();
            actions.cancel();
            pack.toggleInventory();
            ray = null;
            keys = 0;
            action = Interaction.LOOK;
        }
        if (action==Interaction.MINE) {
            if (dig.target(world,ray,prefs.keys.name(Bind.TOOL))) dig.cell=ray.cell();
            else ray=null;
        } else dig.cancel();
        boolean craft = pack != null && pack.pendingRecipe != null;
        boolean swap = fieldAction!=null || pack != null && pack.move != null;
        boolean box = pack != null && pack.container != null && TripWorld.storage(world.tile(pack.container));
        boolean transfer = box && swap;
        boolean gather=action==Interaction.PLACE && ray!=null && !world.crouched && world.meadow.handles(world,ray.cell());
        boolean plant=gather && !world.meadow.patches.containsKey(ray.cell());
        int frame;
        if (command!=null) frame=SharedMining.MAP_FRAME;
        else if (box) frame=SharedMining.BOX_FRAME;
        else if (craft) frame=SharedMining.CRAFT_FRAME;
        else if (swap) frame=SharedMining.SWAP_FRAME;
        else if (plant) frame=SharedMining.PLANT_FRAME;
        else if (gather) frame=SharedMining.GATHER_FRAME;
        else frame=switch(action) {
            case DUEL, ATTACK, USE -> SharedMining.HUNT_FRAME;
            case EAT -> SharedMining.EAT_FRAME;
            case PLACE -> SharedMining.PLACE_FRAME;
            case MINE -> ray!=null ? SharedMining.HOLD_FRAME : SharedMining.EDIT_FRAME;
            case LOOK -> SharedMining.EDIT_FRAME;
        };
        out.writeByte(frame);
        out.writeInt(command!=null || frame==SharedMining.HUNT_FRAME || frame==SharedMining.EAT_FRAME || transfer || craft || swap || ray != null ? ++lastIntent : 0);
        out.writeByte(keys);
        out.writeDouble(yaw); out.writeDouble(pitch);
        out.writeInt(revision);
        int hand = pendingBelt < 0 ? world.hand : pendingBelt;
        out.writeByte(pendingBelt);
        pendingBelt = -1;
        if (command!=null) { command.write(out); command=null; }
        else if (frame==SharedMining.HUNT_FRAME) {
            var aim=PlayActions.aim(world,yaw,pitch);
            out.writeInt(action==Interaction.DUEL ? Integer.MIN_VALUE : action==Interaction.ATTACK ? -2-aim.id() :
                aim.id()<0 ? -1 : 10000000+aim.id());
        }
        else if (box) {
            var cell = pack.container;
            out.writeInt(cell.x()); out.writeInt(cell.y()); out.writeInt(cell.z());
            boolean find=!transfer && pack.identity==0 && pack.cabinets.request(cell)<0;
            out.writeInt(find?pack.cabinets.request(cell):pack.chestPage);
            out.writeLong(find?pack.cabinets.identity(cell):pack.identity);
            if (transfer) { pack.move.write(out); pack.move=null; }
        } else if (craft) {
            var station = pack.container;
            out.writeBoolean(station != null);
            if (station != null) {
                out.writeInt(station.x()); out.writeInt(station.y()); out.writeInt(station.z());
            }
            out.writeByte((pack.bulk?2:0) | (world.bag.staged()?1:0));
            for (int kind : pack.pattern(world)) out.writeByte(kind);
        } else if (swap) {
            out.writeByte(255);
            if (fieldAction!=null) { fieldAction.write(out); fieldAction=null; }
            else { pack.move.write(out); pack.move=null; }
        } else if (ray != null) {
            out.writeInt(ray.cell().x()); out.writeInt(ray.cell().y()); out.writeInt(ray.cell().z());
            if (frame == SharedMining.PLACE_FRAME) {
                var cell = ray.previous();
                out.writeInt(cell.x()); out.writeInt(cell.y()); out.writeInt(cell.z());
                out.writeByte(world.tile(ray.cell())); out.writeByte(world.bag.kind[hand]);
            }
        }
        out.flush();
        if (box) {
            if (in.readBoolean()) {
                pack.identity=in.readLong(); pack.chestPage=in.readInt(); pack.pages=in.readInt();
                for (int i=0;i<27;i++) pack.contents[i]=in.readUnsignedShort();
                int[] contents = world.boxes.computeIfAbsent(pack.container, cell -> new int[TripWorld.BLOCK_NAMES.length]);
                for (int k=1; k<=world.storageLimit(); k++) contents[k] = in.readInt();
            } else {
                pack.move=null;
                leaveContainer();
            }
        }
        if (craft) pack.craftReply(in.readBoolean());
        for (int i = 1; i <= 2; i++) {
            boolean present = in.readBoolean();
            double x = in.readDouble(), y = in.readDouble(), z = in.readDouble();
            boolean crouched = in.readBoolean();
            int amber = in.readInt();
            if (i == player) {
                world.x = x; world.y = y; world.z = z;
                world.crouched = crouched;
            } else {
                peerPresent = present; peerX = x; peerY = y; peerZ = z;
                peerCrouched = crouched; peerAmber = amber;
            }
        }
        world.health = in.readInt();
        world.grazerPhase = in.readInt();
        world.pick = in.readBoolean();
        world.copperPick = in.readBoolean();
        world.readWear(in);
        world.timeOfDay = TripWorld.readTime(in);
        peerYaw = in.readFloat(); peerPitch = in.readFloat();
        peerAirborne = in.readBoolean(); peerGesture = in.readInt();
        int belt = in.readUnsignedByte();
        world.bag.read(in); world.bag.readPointer(in); world.bag.readGrid(in); world.bag.readLocks(in);
        world.selectSlot(belt);
        for (int seat=1; seat<=2; seat++)
            audio.step(seat,MaterialAudio.read(in),world,live && (seat==player || peerPresent));
        if (world.version>=TripWorld.WATERWAYS) world.readFood(in);
        dig.progress=frame==SharedMining.HOLD_FRAME ? in.readFloat() : 0;
        int edits = in.readInt();
        for (int i = 0; i < edits; i++) {
            var edit = SharedEdit.read(in,true);
            // The first exchange applies history before graphical resources exist.
            if (dust!=null && edit.kind()==0) dust.chips(edit.cell(),world.tile(edit.cell()));
            if (live) audio.edit(edit.cell(),world.tile(edit.cell()),edit.kind(),world);
            world.setTile(edit.cell(),edit.kind());
            if(world.version>=TripWorld.KARST) world.pieces.dirty.add(edit.cell());
            else terrain.refresh(edit.cell());
            revision++;
        }
        if (world.version>=TripWorld.HOMESTEAD) { world.meadow.read(in,world); world.fishing.read(in,world); world.stage.land.habitat.read(in,world); }
        if (world.version>=TripWorld.EXPANSION) { world.pieces.read(in,world); world.runoff.read(in,world); world.storm.read(in,world); if(world.version>=TripWorld.WILDS) world.caves.read(in);
            world.survey.read(in,world); world.survey.notice=in.readUTF(); }
        if(world.version>=TripWorld.WATERWAYS && world.version<TripWorld.EXPANSION) world.runoff.read(in,world);
        world.readHit(in,live);
        peerRed=in.readFloat();
        world.managedRules=in.readBoolean();
        if (world.managedRules) {
            world.stage.land.read(in,world); world.stage.read(in,world); world.readGuard(in);
            if (world.beltTools) world.selectSlot(belt);
            world.stage.readRestored(in,world);
            world.stage.notice=in.readUTF(); world.stage.resting=in.readBoolean();
            world.stage.land.online=in.readUnsignedByte();
            world.stage.land.ready.clear();
            if (world.stage.resting) world.stage.land.ready.add(world.stage.home);
        }
        if (box && pack.container!=null) pack.rememberCabinet(world);
        if (!box && pack != null && pack.container != null && world.tile(pack.container)!=TripWorld.FURNACE && world.tile(pack.container) != TripWorld.BENCH && world.tile(pack.container)!=TripWorld.CAMPFIRE)
            leaveContainer();
    }

    private void leaveContainer() {
        world.boxes.clear();
        pack.container = null;
        pack.resetPattern();
    }

    private int pressed(int key, int mask) { return Gdx.input.isKeyPressed(key) ? mask : 0; }

    final PlayActions actions=new PlayActions();
    final Hammer hammer=new Hammer();
    private void input() {
        if(disconnected==null && !pack.open && !map.open && hammer.input(world)) {
            actions.cancel(); command=hammer.pending;
            if(command!=null || System.nanoTime()>=nextPoll) { idleFrame(); nextPoll=System.nanoTime()+33_333_333L; }
            return;
        }
        pack.hudKeys(world,map.open);
        if (pack.open || map.open || !Gdx.input.isCursorCatched()) actions.cancel();
        if (disconnected != null) return;
        if (!pack.open && map.input(world,true)) {
            command=map.pending;
            map.pending=null;
            if (command!=null || System.nanoTime()>=nextPoll) {
                idleFrame();
                nextPoll=System.nanoTime()+33_333_333L;
                if (disconnected!=null) map.open=false;
            }
            return;
        }
        if (pack.textInput(world)) { if (System.nanoTime()>=nextPoll) { idleFrame(); nextPoll=System.nanoTime()+33_333_333L; } return; }
        boolean toggle=prefs.keys.tap(Bind.PACK) || !pack.open && prefs.keys.tap(Bind.CRAFT);
        if (toggle || (pack.open && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))) {
            if (pack.open && world.bag.amount!=0 && !toggle) {
                pack.cancel(world);
                idleFrame();
                return;
            }
            if (pack.open) pack.returnInputs(world);
            leaveContainer();
            actions.cancel();
            pack.toggleInventory();
            if (pack.move!=null) idleFrame();
            return;
        }
        if (pack.open) pack.shortcuts(world);
        else for (int i=0;i<FieldBag.QUICK;i++) if (prefs.keys.tap(Bind.slot(i))) pendingBelt = i;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) Gdx.input.setCursorCatched(false);
        if (!pack.open && pack.wheel!=0) {
            pendingBelt=Math.floorMod(world.hand+pack.wheel,FieldBag.QUICK);
            pack.wheel=0;
        }
        boolean captured = !pack.open && Gdx.input.isCursorCatched();
        boolean click = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean rightClick = Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);
        if (pack.open) pack.release(world);
        if (pack.open && (click || rightClick)) {
            int hand = world.hand;
            pack.click(world,Gdx.input.getX(),Gdx.input.getY(),rightClick);
            if (world.hand != hand) pendingBelt = world.hand;
        }
        int keys = 0;
        if (captured) {
            yaw += Gdx.input.getDeltaX() * prefs.sensitivity();
            pitch = Math.clamp(pitch - Gdx.input.getDeltaY() * prefs.verticalSensitivity(), -1.52, 1.52);
            keys = pressed(prefs.keys.code(Bind.FORWARD), 1) | pressed(prefs.keys.code(Bind.BACK), 2)
                | pressed(prefs.keys.code(Bind.RIGHT), 4) | pressed(prefs.keys.code(Bind.LEFT), 8)
                | pressed(prefs.keys.code(Bind.SPRINT), 16) | pressed(prefs.keys.code(Bind.CROUCH), 32)
                | pressed(prefs.keys.code(Bind.JUMP), 64);
        } else if (click && !pack.open) Gdx.input.setCursorCatched(true);
        if (captured && !click && !rightClick && (prefs.keys.tap(Bind.PICK) || !world.beltTools && Gdx.input.isKeyJustPressed(prefs.keys.code(Bind.PICK)))
                && TripWorld.Recipe.PICK.blockedReason(world).isEmpty()) pack.requestPick();
        if (captured && world.version>=TripWorld.CAMP && prefs.keys.tap(Bind.TOOL)) pack.move=new SharedMining.Move(-3,0,world.bag.pointer(),false,SharedMining.TOOL);
        if (captured && prefs.keys.tap(Bind.RESTORE)) requestRestoration();
        if (captured && prefs.keys.tap(Bind.GUARD)) pack.move=new SharedMining.Move(-3,0,world.bag.pointer(),false,SharedMining.GUARD);
        if (captured && prefs.keys.tap(Bind.DROP)) pack.move=new SharedMining.Move(-3,world.bag.token(world.hand),world.bag.pointer(),prefs.keys.pressed(Bind.SPRINT),SharedMining.DROP);
        if (captured && prefs.keys.tap(Bind.COLLECT)) pack.move=new SharedMining.Move(-3,0,world.bag.pointer(),false,SharedMining.RECOVER);
        if (captured) {
            click=Gdx.input.isButtonJustPressed(prefs.keys.primary()) || prefs.keys.tap(Bind.HUNT);
            rightClick=Gdx.input.isButtonJustPressed(prefs.keys.use()) || prefs.keys.tap(Bind.EAT);
        }
        boolean holding=captured && (Gdx.input.isButtonPressed(prefs.keys.primary()) || prefs.keys.pressed(Bind.HUNT));
        var aim=PlayActions.aim(world,yaw,pitch);
        boolean peer=peerPresent && Double.isFinite(Combat.peer(world,yaw,pitch,peerX,peerY,peerZ,peerCrouched));
        boolean mine=actions.mine(click,holding,pendingBelt<0?world.hand:pendingBelt,peer || aim.id()>=0);
        rightClick|=actions.continueGuard(world,rightClick,captured && (Gdx.input.isButtonPressed(prefs.keys.use()) || prefs.keys.pressed(Bind.EAT)),
            !holding && aim.id()<0 && PlayActions.secondary(world,yaw,pitch));
        boolean released=!mine && (dig.progress>0 || !dig.hint.isEmpty());
        if (!released && System.nanoTime() < nextPoll && !click && !rightClick && pack.pendingRecipe == null && pack.move==null && fieldAction==null) return;
        try {
            Interaction action = Interaction.LOOK;
            if (captured && click && peer && aim.id()<0) action=Interaction.DUEL;
            else if (captured && click && aim.living()) action=Interaction.ATTACK;
            else if (mine) action = Interaction.MINE;
            else if (captured && rightClick && aim.id()>=0) action=Interaction.USE;
            else if (captured && rightClick && Bucket.held(world))
                pack.move=new SharedMining.Move(Bucket.targetKey(world,yaw,pitch),world.bag.token(world.hand),0,false,SharedMining.BUCKET);
            else if (captured && rightClick && Skiff.key(world,yaw,pitch)!=0)
                fieldAction=new SharedMining.Move(Skiff.key(world,yaw,pitch),world.bag.token(world.hand),0,world.crouched,SharedMining.SKIFF);
            else if (captured && rightClick && PlayActions.rail(world,yaw,pitch)!=null) {
                var c=PlayActions.rail(world,yaw,pitch);
                pack.move=new SharedMining.Move(Freight.location(c),world.meadow.freight.revision&65535,world.bag.token(world.hand),world.crouched,SharedMining.RAIL);
            }
            else if (captured && rightClick && PlayActions.restore(world)) requestRestoration();
            else if (captured && rightClick && PlayActions.food(world,yaw,pitch)) action=Interaction.EAT;
            else if (captured && rightClick && PlayActions.secondary(world,yaw,pitch))
                pack.move=new SharedMining.Move(world.bag.token(world.hand),world.offhand,world.bag.pointer(),false,SharedMining.SECONDARY);
            else if (captured && rightClick) action = Interaction.PLACE;
            if (action==Interaction.PLACE) hands.swing(false);
            exchange(keys,action);
            if (dig.progress>0) hands.holdStroke();
            nextPoll = System.nanoTime() + 16_666_667L;
        } catch (IOException ex) {
            disconnected = "Host disconnected. Close this window to leave.";
            closeSocket();
            Gdx.input.setCursorCatched(false);
        }
    }

    String routeHint() {
        String mining=dig.detail(world);
        if (!mining.isEmpty()) return mining;
        if (world.swimming()) return "Swimming   |   "+prefs.keys.name(Bind.JUMP)+" to surface or climb out   |   "+prefs.keys.name(Bind.CROUCH)+" to dive";
        String progress=ExpeditionGuide.expedition(world);
        if (progress!=null) return progress;
        if (world.bag.count(TripWorld.TRAIL_MARKER)>0) return "Place your blue marker at camp.";
        if (world.bag.count(TripWorld.RIDGEGLASS)>0)
            return "Camp "+destination(0,0)+"   |   Bench: ridgeglass + masonry makes a marker.";
        if (!world.pick) return ExpeditionGuide.flint(world,true,world.beltTools?prefs.keys.name(Bind.PACK):prefs.keys.name(Bind.PICK),prefs.keys.name(Bind.COLLECT));
        return world.tile(world.glassCell)==TripWorld.RIDGEGLASS
            ? "Ridgeglass "+destination(world.glassCell.x(),world.glassCell.z())+(world.version>=TripWorld.ORES && !world.copperPick ? "   |   Copper: X 24, Z 2" : "   |   Watch the grazer.")
            : "Ridgeglass collected. Bring shale to a bench for masonry.";
    }

    String destination(int x,int z) {
        return ExpeditionGuide.destination(world,x,z);
    }

    public void render() {
        input();
        terrain.stream();
        camera.position.set((float)world.x,(float)world.y + (world.crouched ? .78f : 1.6f),(float)world.z);
        camera.direction.set((float)(Math.cos(yaw)*Math.cos(pitch)),(float)Math.sin(pitch),
            (float)(Math.sin(yaw)*Math.cos(pitch))).nor();
        camera.up.set(0,1,0);
        camera.normalizeUp();
        camera.fieldOfView=prefs.fieldOfView();
        camera.update();
        Gdx.gl.glClearColor(.57f,.76f,.87f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        hud.setProjectionMatrix(projection);
        ambience.update(world,Gdx.graphics.getDeltaTime());
        if (sky != null) sky.draw(hud,camera,world.timeOfDay);
        models.begin(camera);
        for (var entry : terrain.loaded.entrySet())
            if (terrain.visible(camera,entry.getKey())) models.render(entry.getValue());
        if (peerPresent && disconnected==null) peer.draw(models,this,Gdx.graphics.getDeltaTime());
        else peer.hide();
        grazer.position(world);
        if (!world.meadow.combat.dead(Frontier.GRAZER)) models.render(grazer.model);
        audio.warning(world);
        meadowView.draw(models,world);
        drops.draw(models,world,terrain);
        dust.weather=prefs.enabled(PlayerSettings.Option.PARTICLES) && !prefs.enabled(PlayerSettings.Option.REDUCED);
        dust.draw(models,camera,world);
        if (watch!=null) watch.draw(models,world,terrain);
        if (!pack.open) dig.draw(models);
        models.end();
        if (sky!=null) sky.precipitation(hud,world,prefs);
        if (!pack.open && disconnected==null) hands.draw(world,terrain.atlas(),models);
        hud.setProjectionMatrix(projection);
        hud.begin();
        if (peerPresent && disconnected==null) peer.label(camera,this,hud,font);
        if (pack.details || disconnected!=null) {
            int top = Gdx.graphics.getHeight();
            if (!peer.covers(top-14)) font.draw(hud,"Player " + (player==1 ? "A" : "B") + "   |   Health " + world.health
                + "   |   " + world.toolName() + "   |   Seed " + world.seed + "   |   " + world.clockLabel()+world.regionLabel(),14,top-14);
            String partner = peerPresent ? "Partner "+destination(TripWorld.floor(peerX),TripWorld.floor(peerZ))
                +"  ("+Math.round(Math.hypot(peerX-world.x,peerZ-world.z))+" blocks, "+peerAmber+" amber)" : "Partner offline";
            String position=prefs.enabled(PlayerSettings.Option.COORDINATES)
                ? ExpeditionGuide.bearing(yaw)+"   X "+TripWorld.floor(world.x)+"  Y "+TripWorld.floor(world.y)+"  Z "+TripWorld.floor(world.z)+"     |     " : "";
            if (!peer.covers(top-38)) font.draw(hud,position+partner,14,top-38);
            if ((!dig.hint.isEmpty() || prefs.enabled(PlayerSettings.Option.HINTS)) && !peer.covers(top-62))
                font.draw(hud,routeHint(),14,top-62);
            String controls = Gdx.input.isCursorCatched() ? prefs.keys.movement()+" move   "+prefs.keys.name(Bind.JUMP)+" jump   "+prefs.keys.primaryName()+" attack/mine   "+prefs.keys.useName()+" place/use   Esc pause"
                : "Click to control this miner";
            if (disconnected!=null || (prefs.enabled(PlayerSettings.Option.REMINDERS) && !peer.covers(top-86))) font.draw(hud,disconnected == null ? controls : disconnected,14,top-86);
            if (world.version>=TripWorld.WATERWAYS && !peer.covers(top-110)) font.draw(hud,world.foodLabel(prefs.enabled(PlayerSettings.Option.HINTS),prefs.enabled(PlayerSettings.Option.REMINDERS),prefs.keys.useName()+" mouse"),14,top-110);
        }
        if (prefs.enabled(PlayerSettings.Option.REMINDERS))
            font.draw(hud,PlayActions.prompt(world,yaw,pitch,prefs.keys),Gdx.graphics.getWidth()/2f+14,Gdx.graphics.getHeight()/2f+24);
        if (prefs.enabled(PlayerSettings.Option.CROSSHAIR)) font.draw(hud,"+",Gdx.graphics.getWidth()/2f-4,Gdx.graphics.getHeight()/2f+5);
        if(!pack.open && !map.open) hammer.draw(world,yaw,pitch,hud,font,pack.pixel);
        hud.end();
        if (!map.open) pack.draw(hud,font,world,yaw);
        if (!pack.open) {
            hud.setProjectionMatrix(projection);
            map.draw(hud,font,pack.pixel,world,yaw,true);
        }
    }

    public void resize(int width, int height) {
        if (height < 1) return;
        pack.resize(width,height);
        camera.viewportWidth = width; camera.viewportHeight = height;
        projection.setToOrtho2D(0,0,width,height);
    }

    public void pause() { if (pack!=null) pack.cancel(world); Gdx.input.setCursorCatched(false); }

    void idleFrame() {
        live=false;
        try { exchange(0,Interaction.LOOK); }
        catch (IOException ex) { disconnected = "Host disconnected."; closeSocket(); }
        finally { live=true; }
    }

    void closeSocket() {
        try { socket.close(); } catch (IOException ignored) {}
    }

    public void dispose() {
        meadowView.dispose();
        drops.dispose();
        dig.dispose();
        ambience.close();
        audio.close();
        closeSocket();
        terrain.dispose(); models.dispose(); peer.dispose(); grazer.dispose();
        if (watch!=null) watch.dispose();
        if (dust!=null) dust.dispose();
        if (hands!=null) hands.dispose();
        sky.dispose(); hud.dispose(); font.dispose(); pack.dispose();
    }
}
