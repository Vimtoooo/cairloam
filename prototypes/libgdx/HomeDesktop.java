import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import java.nio.file.Path;
import java.io.*;
import java.util.concurrent.ThreadLocalRandom;

/** Owns the main window and switches its input between the menu and the active world. */
class HomeDesktop extends ApplicationAdapter {
    final Path directory;
    HomeMenu menu;
    private MeadowView meadow;
    String page;
    final WorldLibrary library;
    TripDesktop solo;
    SharedDesktop shared;
    MenuHost host;
    int port = 41027;
    private boolean busy, activating;
    final PlayerSettings prefs=new PlayerSettings();
    private SettingsMenu settingsMenu;
    private final String[] startup;
    private InputProcessor worldInput;

    HomeDesktop(Path directory,String... startup) {
        this.startup=startup;
        this.directory = directory;
        library = new WorldLibrary(directory);
    }

    @Override public void pause() {
        if (solo!=null && solo.pack!=null) solo.pack.cancel(solo.world);
        if (shared!=null) shared.pause();
    }

    static void launch(Path directory,String[] args) {
        var home = new HomeDesktop(directory,args);
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Cairloam");
        boolean joining=args.length>0 && args[0].equals("--join-world");
        if (joining) config.setWindowedMode(960,600);
        else config.setWindowedMode(1280,720);
        config.useVsync(true);
        config.setWindowListener(new Lwjgl3WindowAdapter() {
            public boolean closeRequested() { return home.closeRequested(); }
        });
        new Lwjgl3Application(home,config);
    }

    boolean closeRequested() {
        if (busy) return false;
        if (host != null) { confirmStop(true); return false; }
        if (solo != null && !solo.persist()) {
            pauseSolo();
            menu.note(solo.message);
            return false;
        }
        return true;
    }

    public void create() {
        meadow = new MeadowView();
        menu = new HomeMenu();
        settingsMenu=new SettingsMenu(menu,prefs,directory.resolve("settings.properties"),()->{
            if (solo!=null) { solo.audio.refreshMix(); solo.ambience.refreshMix(); }
            if (shared!=null) { shared.audio.refreshMix(); shared.ambience.refreshMix(); }
        });
        settingsMenu.load();
        if (startup.length==0) title();
        else if (startup[0].equals("--seed")) {
            int seed=Integer.parseInt(startup[1]);
            enterSolo(new WorldLibrary.Entry(directory.resolve("ridge-"+seed+".save"),"Ridge "+seed,seed,true,0));
        } else {
            if (startup.length>1) port=Integer.parseInt(startup[1]);
            connect(null,startup.length==3?SharedMining.requestedSeat(startup[2]):0);
        }
    }

    void title() {
        page = "title";
        menu.page("CAIRLOAM",null);
        menu.button("Singleplayer",this::soloMenu);
        menu.button("Multiplayer",this::multiMenu);
        menu.button("Settings",this::settings);
        if (host != null) {
            menu.note("Hosting " + host.world.name());
            menu.button("Rejoin",() -> seats(null));
            menu.button("Stop hosting",() -> confirmStop(false));
        }
        menu.button("Quit",() -> { if (closeRequested()) Gdx.app.exit(); });
    }

    void section(String heading) {
        page = heading;
        menu.page(heading,this::title);
    }

    void soloMenu() {
        section("Singleplayer");
        worldPicker(false);
        menu.button("Back",this::title);
    }

    private void worldPicker(boolean hosted) {
        WorldLibrary.Listing worlds;
        try {
            worlds = library.list(hosted);
        } catch (IOException | java.nio.file.DirectoryIteratorException ex) {
            if (!hosted) menu.button("Create world",this::createSolo);
            menu.note("Cannot read the world list. Reopen this menu to retry.");
            return;
        }
        if (!hosted) {
            try {
                var last = library.last(worlds.entries());
                if (last != null) menu.button("Continue: " + last.name(),() -> enterSolo(last));
            } catch (IOException | IllegalArgumentException ex) {
                menu.note("Continue unavailable. Choose a world below.");
            }
            menu.button("Create world",this::createSolo);
        }
        menu.button("Recently deleted",()->trash(hosted),32);
        int count = worlds.unavailable();
        if (count>0) menu.note(count + (count==1 ? " world unavailable." : " worlds unavailable.")
            + " Check the world files and reopen this menu.");
        for (var entry : worlds.entries()) {
            menu.button(entry.name(),() -> {
                if (hosted) seats(entry);
                else enterSolo(entry);
            });
            menu.note(entry.detail());
            if (entry.save().getParent().equals(directory)) menu.note("Legacy file. Management unavailable.");
            else menu.button("Manage",()->manage(entry,hosted),32);
        }
    }

    private void picker(boolean hosted) { if (hosted) hostMenu(); else soloMenu(); }

    private void manage(WorldLibrary.Entry entry,boolean hosted) {
        page="manage";
        menu.page("Manage world",()->picker(hosted));
        menu.note((hosted ? "Hosted" : "Solo")+"   "+entry.name());
        menu.note(entry.detail());
        showRules(entry);
        var name=menu.field("World name",entry.name());
        menu.button("Rename",()->{
            try { library.rename(entry,hosted,name.getText()); picker(hosted); }
            catch (IOException | IllegalArgumentException ex) { menu.note("Rename failed. "+ex.getMessage()); }
        });
        menu.button("Delete",()->confirmDelete(entry,hosted));
        menu.button("Back",()->picker(hosted));
    }

    private void confirmDelete(WorldLibrary.Entry entry,boolean hosted) {
        Runnable cancel=()->manage(entry,hosted);
        menu.page("Move to trash?",cancel);
        menu.note(entry.name());
        menu.note((hosted ? "Hosted" : "Solo")+"   Seed "+entry.seed());
        menu.note("Restore this world from Recently deleted.");
        menu.button("Cancel",cancel);
        menu.button("Move to trash",()->{
            try { library.relocate(entry,hosted,false); picker(hosted); }
            catch (IOException | IllegalArgumentException ex) { menu.note("Move failed. "+ex.getMessage()); }
        });
    }

    private void trash(boolean hosted) {
        menu.page("Recently deleted",()->picker(hosted));
        menu.button("Back",()->picker(hosted));
        try {
            var list=library.deleted(hosted);
            if (list.entries().isEmpty()) menu.note("No worlds to restore.");
            if (list.unavailable()>0) menu.note("Some world files are unavailable.");
            for (var entry:list.entries()) {
                menu.note(entry.name()+"   "+entry.detail());
                menu.button("Restore",()->{
                    try { library.relocate(entry,hosted,true); picker(hosted); }
                    catch (IOException | IllegalArgumentException ex) { menu.note("Restore failed. "+ex.getMessage()); }
                });
            }
        } catch (IOException ex) { menu.note("Cannot read deleted worlds. "+ex.getMessage()); }
    }

    void createSolo() {
        page = "create";
        menu.page("Create world",this::soloMenu);
        creationFields(false);
        menu.button("Back",this::soloMenu);
    }

    int randomSeed() { return ThreadLocalRandom.current().nextInt(); }

    private void showRules(WorldLibrary.Entry entry) {
        try {
            var rules=WorldLibrary.rules(entry.save());
            menu.note(rules.title()+"   "+rules.death());
            menu.note("Local "+rules.value(1)+"   Roaming "+rules.value(2));
            menu.note("Hunger "+rules.value(3)+"   Storm "+rules.value(4)+"   Fire "+rules.value(5));
        } catch (IOException | IllegalArgumentException ex) { menu.note("Settings unavailable"); }
    }

    private WorldRules creation=WorldRules.defaults(2,0);
    private String pendingName="",pendingSeed="";
    private void creationFields(boolean hosted) {
        boolean restoring=returning;
        returning=false;
        if (!restoring) creation=WorldRules.defaults(2,0);
        var name = menu.field(hosted ? "New meadow name" : "World name","");
        var seed = menu.field("Seed (leave blank for a random seed)","");
        if (restoring) { name.setText(pendingName); seed.setText(pendingSeed); }
        menu.button("Difficulty   "+creation.title(),()->{
            pendingName=name.getText(); pendingSeed=seed.getText();
            Runnable resume=()->{
                returning=true;
                if (hosted) hostMenu(); else createSolo();
            };
            new RulesMenu(menu,creation,false,resume,r->creation=r).open();
        });
        menu.note(creation.death());
        menu.button(hosted ? "Create meadow" : "Create and play",() -> {
            if (name.getText().isBlank()) {
                menu.note("Enter a world name.");
                return;
            }
            try {
                String input = seed.getText().strip();
                int value = input.isEmpty() ? randomSeed() : Integer.parseInt(input);
                var entry = library.create(name.getText(),value,hosted,creation);
                if (hosted) seats(entry);
                else enterSolo(entry);
            } catch (NumberFormatException ex) { menu.note("Enter a whole number between -2147483648 and 2147483647."); }
            catch (IOException ex) { menu.note(ex.getMessage()); }
        });
    }

    void enterSolo(WorldLibrary.Entry entry) {
        var game = new TripDesktop(new String[0],entry.save());
        game.exploration = entry.ridge();
        game.seed = entry.seed();
        game.prefs=prefs;
        try {
            game.create();
            game.resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
            if (!java.nio.file.Files.exists(entry.save()) && !game.persist()) throw new IOException(game.message);
            try { library.remember(entry); }
            catch (IOException ex) { game.message = "World open. Could not update Continue."; }
            solo = game;
            worldInput = Gdx.input.getInputProcessor();
            activating = true;
            page = "playing";
        } catch (IOException | RuntimeException ex) {
            game.release();
            soloMenu();
            String reason = ex instanceof java.nio.channels.OverlappingFileLockException
                ? "This world is already open." : ex.getMessage();
            menu.note("Could not open " + entry.name() + ": " + reason);
        }
    }

    void pauseSolo() {
        solo.dig.cancel();
        page = "pause";
        menu.page("Paused",this::resumeSolo);
        if (solo.exploration) menu.note("Seed " + solo.world.seed);
        menu.button("Resume",this::resumeSolo);
        pauseTools();
        menu.button("Save now",()->{
            solo.persist();
            pauseSolo();
            menu.note(solo.message);
        });
        menu.button("Save and return to title",() -> {
            if (!solo.persist()) { menu.note(solo.message); return; }
            solo.release();
            solo = null; worldInput = null;
            title();
        });
    }

    private void resumeSolo() {
        activating = true;
        page = "playing";
        Gdx.input.setInputProcessor(worldInput);
        Gdx.input.setCursorCatched(true);
    }
    void multiMenu() {
        section("Multiplayer");
        if (host == null) {
            menu.button("Host a world",this::hostMenu);
            menu.button("Join local host",() -> seats(null));
            menu.note("Only the host can manage shared worlds.");
        } else {
            menu.note("Hosting " + host.world.name());
            menu.button("Rejoin",() -> seats(null));
            menu.button("Stop hosting",() -> confirmStop(false));
        }
        menu.button("Back",this::title);
    }

    void hostMenu() {
        page = "host";
        menu.page("Host a world",this::multiMenu);
        creationFields(true);
        worldPicker(true);
        menu.button("Back",this::multiMenu);
    }

    void seats(WorldLibrary.Entry start) {
        page = "seats";
        menu.page("Choose a seat",this::multiMenu);
        if (start!=null) showRules(start);
        if (start != null) menu.note(start.name()+"    Seed "+start.seed());
        menu.button("Player A",() -> connect(start,1));
        menu.button("Player B",() -> connect(start,2));
        menu.button("Back",this::multiMenu);
    }

    // Only the handshake and filesystem work run off the GL thread.
    private void connect(WorldLibrary.Entry start,int seat) {
        busy = true;
        page = "connecting";
        menu.page("Connecting",null);
        final int target = host == null ? port : host.port();
        Thread.startVirtualThread(() -> {
            MenuHost started = null;
            try {
                if (start != null) started = new MenuHost(start,port);
                var client = new SharedDesktop(started == null ? target : started.port(),seat);
                client.prepare();
                MenuHost owned = started;
                Gdx.app.postRunnable(() -> {
                    if (owned != null) host = owned;
                    busy = false;
                    shared = client;
                    shared.prefs=prefs;
                    activating = true;
                    shared.create();
                    shared.resize(Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
                    page = "shared";
                    Gdx.input.setInputProcessor(shared.pack.browserInput);
                });
            } catch (IOException | RuntimeException ex) {
                MenuHost owned = started;
                Gdx.app.postRunnable(() -> {
                    if (owned != null) host = owned;
                    busy = false;
                    multiMenu();
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    menu.note("Could not connect: " + cause.getMessage());
                });
            }
        });
    }

    void pauseShared() {
        page = "shared pause";
        menu.page("Shared meadow",this::resumeShared);
        menu.note("Seed " + shared.world.seed);
        menu.note("The shared world keeps running.");
        menu.button("Resume",this::resumeShared);
        pauseTools();
        menu.button("Leave session",this::leaveShared);
    }

    private void resumeShared() {
        activating = true;
        page = "shared";
        Gdx.input.setInputProcessor(shared.pack.browserInput);
        Gdx.input.setCursorCatched(true);
    }

    void leaveShared() {
        shared.dispose();
        shared = null;
        title();
    }

    void confirmStop(boolean quit) {
        Runnable cancel = () -> {
            if (solo != null) pauseSolo();
            else if (shared != null) pauseShared();
            else title();
        };
        page = "confirm";
        menu.page("Stop hosting?",cancel);
        menu.note("Both players will disconnect from " + host.world.name() + ".");
        menu.button("Keep hosting",cancel);
        menu.button(quit ? "Save and quit" : "Save and stop hosting",() -> {
            if (solo != null && !solo.persist()) { pauseSolo(); menu.note(solo.message); return; }
            if (shared != null) leaveShared();
            try { host.close(); }
            catch (IOException ex) {
                host = null; cancel.run(); menu.note(ex.getMessage()); return;
            }
            host = null;
            if (quit) Gdx.app.exit(); else title();
        });
    }
    private void returnToMenu() {
        if (solo!=null) pauseSolo();
        else if (shared!=null) pauseShared();
        else title();
    }

    void settings() {
        page="Settings";
        settingsMenu.open(this::returnToMenu);
    }

    private boolean returning;
    private void worldSettings() {
        var w=solo!=null ? solo.world : shared.world;
        new RulesMenu(menu,w.rules(),solo==null && host==null,this::returnToMenu,draft->{
            if (solo==null) { host.session.applyRules(draft); return; }
            var old=w.rules();
            var fires=new java.util.HashMap<>(w.storm.fires);
            w.stage.land.rules=draft.next();
            if (!draft.fires()) w.storm.fires.clear();
            if (!solo.persist()) {
                w.stage.land.rules=old;
                w.storm.fires.putAll(fires);
                throw new IOException("Save failed. Original rules retained.");
            }
        }).open();
    }

    private void journal() {
        var w=solo!=null?solo.world:shared.world;
        var pack=solo!=null?solo.pack:shared.pack;
        var s=w.stage;
        var plan=pack.plan;
        menu.page("Field journal",this::returnToMenu);
        String tip=plan.hint(w);
        if (!tip.isEmpty()) {
            menu.note("Tracking   "+plan.title());
            menu.note(tip);
            menu.button("Stop tracking",()->{ plan.clear(); journal(); });
            int kind=plan.recipe();
            if (kind!=0) menu.button("View recipe   "+TripWorld.BLOCK_NAMES[kind],()->{
                if (solo!=null) resumeSolo(); else resumeShared();
                pack.openRecipe(w,kind);
            });
            else for (var pin:w.survey.pins.values()) {
                if (!w.survey.known(w,pin.x(),pin.z(),w.survey.layer(pin.id()))) continue;
                menu.button("Map   "+pin.name(),()->{
                    var current=w.survey.pins.get(pin.id());
                    if (current==null || !w.survey.known(w,current.x(),current.z(),w.survey.layer(current.id()))) { journal(); return; }
                    if (solo!=null) resumeSolo(); else resumeShared();
                    (solo!=null?solo.map:shared.map).showPin(current,w.survey.layer(current.id()));
                });
            }
        }
        for (int i=0;i<3;i++) {
            int path=i;
            int done=Integer.bitCount(s.journal&StageE.MASK[i]);
            String progress=done+" / "+Integer.bitCount(StageE.MASK[i]);
            menu.button(StageE.PATHS[i]+"    "+(s.complete(i)?"Pin unlocked":progress),()->{
                menu.page(StageE.PATHS[path],this::journal);
                String hint="";
                for (int j=path*4;j<Math.min(path*4+4,StageE.GOALS.length);j++) {
                    boolean earned=(s.journal&(1<<j))!=0;
                    if (!earned && hint.isEmpty()) hint=StageE.GOALS[j];
                    int bit=j;
                    if (earned) menu.note("[+]  "+StageE.GOALS[j]);
                    else menu.button("Track   "+StageE.GOALS[j],()->{ plan.track(w,bit); journal(); });
                }
                menu.note(hint.isEmpty()?"Your map pins now carry this emblem.":"Next   "+hint);
                menu.button("Back",this::journal);
            });
        }
        if (w.version>=TripWorld.SETTLEMENT) {
            var works=w.meadow.workshop;
            menu.button("Settlement    "+works.tier(),()->{
                menu.page("Settlement",this::journal);
                menu.note("Shared progress   /   "+works.tier());
                menu.note(works.barGoal());
                menu.note("Move furnace bars into storage by hopper.");
                menu.note(works.millGoal());
                menu.note("Use wind to mill stone into sand.");
                if (works.complete()) menu.note("Trade post complete");
                else menu.button("Track   Settlement",()->{ plan.track(w,TripPlan.PRODUCTION); journal(); });
                menu.button("Back",this::journal);
            });
        }
        if (s.guide) menu.button("Field guide    "+Integer.bitCount(s.sightings)+" / 10",()->{
            menu.page("Field guide",this::journal);
            menu.note("Approach wildlife to record observations.");
            for (int i=0;i<Encounters.NAMES.length;i++) {
                int page=i;
                if ((s.sightings&(1<<i))!=0) menu.button(Encounters.NAMES[i],()->{
                    menu.page(Encounters.NAMES[page],this::journal);
                    menu.note(Encounters.TIPS[page]);
                    menu.button("Back",this::journal);
                });
            }
            menu.button("Back",this::journal);
        });
        if(w.version>=TripWorld.CAMP) menu.button("River habitats",()->{
            menu.page("River habitats",this::journal);
            for(int i=0;i<3;i++) menu.note(((s.journal&(StageE.OTTER<<i))!=0?"[+]  ":"[ ]  ")+StageE.RIVER_NOTES[i]);
            menu.note(w.stage.land.habitat.conditions(w));
            menu.note("Look for ripples by a quiet bank.");
            menu.note("Dig a two-block pocket beside a shallow channel to a school.");
            menu.note("Open the map near a feeding refuge to pin it.");
            menu.button("Back",this::journal);
        });
        menu.note("Toggle journal alerts in Interface settings.");
        menu.button("Back",this::returnToMenu);
    }

    private void supplies(String query,int offset) {
        var index=(solo!=null?solo.pack:shared.pack).cabinets;
        menu.page("Camp supplies",this::returnToMenu);
        var field=menu.field("Item or cabinet name",query);
        menu.button("Search",()->supplies(field.getText(),0));
        if (index.selected()!=null) menu.button("Clear destination",()->{ index.clear(); supplies(query,offset); });
        var results=index.search(query);
        menu.note(results.isEmpty()?"No matches. Open a named cabinet first.":"Last seen   /   Open the cabinet to check stock.");
        for (int i=offset;i<Math.min(offset+8,results.size());i++) {
            var row=results.get(i);
            menu.note(row.location());
            if (row.kind()==0) menu.note("Empty");
            else menu.button(row.item(),()->{
                index.select(row);
                if (solo!=null) resumeSolo(); else resumeShared();
            });
        }
        if (offset>0) menu.button("Previous results",()->supplies(query,offset-8));
        if (offset+8<results.size()) menu.button("More results",()->supplies(query,offset+8));
        menu.button("Back",this::returnToMenu);
    }

    private void bearings() {
        var stage=(solo!=null?solo.world:shared.world).stage;
        menu.page("Bearings",this::returnToMenu);
        menu.note("Directions start at each restored ridge. Visit more sites to add routes.");
        for (var from:stage.land.restored) if (stage.visited.contains(from)) {
            menu.note("Ridge observatory   "+from.x()+", "+from.z());
            for (var to:stage.sites.keySet()) if (!to.equals(from) && stage.visited.contains(to)) {
                int dx=to.x()-from.x(),dz=to.z()-from.z();
                menu.note(ExpeditionGuide.bearing(Math.atan2(dz,dx))+"   "+Math.round(Math.hypot(dx,dz))+" m   "+stage.sites.get(to));
            }
        }
        menu.button("Back",this::returnToMenu);
    }

    private void compass() {
        var w=solo!=null?solo.world:shared.world;
        var dial=(solo!=null?solo.pack:shared.pack).compass;
        menu.page("Compass",this::returnToMenu);
        menu.note("Hold the compass with details off. Gold points toward your target.");
        if (w.stage.home!=0 && w.stage.land.beds.containsValue(w.stage.home))
            menu.button("Bound bed",()->{ dial.bed(); returnToMenu(); });
        for (var pin:w.survey.pins.values())
            menu.button("Pin   "+pin.name(),()->{ dial.pin(pin.id()); returnToMenu(); });
        for (var c:w.stage.graves.keySet()) {
            long meters=Math.round(Math.hypot(c.x()+.5-w.x,c.z()+.5-w.z));
            menu.button("Recovery   "+meters+" m",()->{ dial.cache(c); returnToMenu(); });
        }
        menu.button("Clear target",()->{ dial.clear(); returnToMenu(); });
        menu.button("Back",this::returnToMenu);
    }

    private void pauseTools() {
        if ((solo!=null ? solo.world : shared.world).version>=TripWorld.CAMP) {
            menu.button("Field journal",this::journal,34);
            if ((solo!=null?solo.world:shared.world).bag.count(TripWorld.COMPASS)>0) menu.button("Compass",this::compass,34);
            var stage=(solo!=null?solo.world:shared.world).stage;
            if (stage.land.restored.stream().anyMatch(stage.visited::contains)) menu.button("Bearings",this::bearings,34);
            menu.button("Camp supplies",()->supplies("",0),34);
        }
        if ((solo!=null ? solo.world : shared.world).hasRules())
            menu.button("World Settings",this::worldSettings);
        menu.button("Settings",this::settings);
        menu.button("Controls guide",()->{
            page="guide";
            menu.page("Controls guide",this::returnToMenu);
            menu.note("Mouse   Look");
            menu.note(prefs.keys.primaryName()+" mouse   Attack or hold to mine");
            menu.note(prefs.keys.useName()+" mouse   Interact, use or place");
            menu.note("Shift-click result   Craft all that fit");
            menu.note("Ctrl + Shift-click   Store in chest");
            menu.note("Change keys in Settings > Controls.");
            for (var a:Bind.values()) {
                if (!prefs.keys.active(a)) continue;
                if (a==Bind.FORWARD) menu.note("Gameplay");
                if (a==Bind.SLOT1) menu.note("Hotbar and slot swaps");
                if (a==Bind.RENAME) menu.note("Inventory");
                if (a==Bind.CENTER) menu.note("Map");
                if (solo==null && (a==Bind.SAVE || a==Bind.CRAFT)) continue;
                if (solo!=null && a==Bind.SHARE) continue;
                menu.note(prefs.keys.name(a)+"   "+a.label);
            }
            var active=solo!=null?solo.world:shared.world;
            if (active.version>=TripWorld.HOMESTEAD) {
                menu.note(prefs.keys.useName()+" mouse on soil to forage, plant seeds or harvest grain.");
                menu.note("Attack a hare and walk over its meat. Open a campfire to cook.");
            }
            menu.note("Esc   Close pack, pause or go back");
            menu.button("Back",this::returnToMenu);
        });
    }

    public void render() {
        // Consume the click or Escape that activated gameplay before polling game controls.
        if (activating) { activating = false; return; }
        if (shared != null) {
            if (page.equals("shared") && !shared.pack.open && !shared.map.open && !shared.hammer.typing &&
                Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) pauseShared();
            if (page.equals("shared")) shared.render(); else shared.idleFrame();
            if (shared.disconnected != null) {
                leaveShared(); menu.note("The host disconnected. Rejoin when the meadow is open.");
            } else if (page.equals("shared")) return;
        }
        if (page.equals("playing")) {
            if (!solo.pack.open && !solo.map.open && !solo.hammer.typing && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) pauseSolo();
            else { solo.render(); return; }
        }
        meadow.draw(); menu.draw();
    }
    public void resize(int w,int h) {
        if (w > 0 && h > 0) {
            menu.stage.getViewport().update(w,h,true);
            if (solo != null) solo.resize(w,h);
            if (shared != null) shared.resize(w,h);
        }
    }
    public void dispose() {
        if (shared != null) shared.dispose();
        if (host != null) try { host.close(); } catch (IOException ex) { System.err.println(ex.getMessage()); }
        if (solo != null) solo.dispose();
        menu.dispose(); meadow.dispose();
    }
}
