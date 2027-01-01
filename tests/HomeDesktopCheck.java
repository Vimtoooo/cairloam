import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import java.nio.file.Files;
import java.nio.file.Path;

public class HomeDesktopCheck extends HomeDesktop {
    int frames;
    boolean reopening;
    String savedScale, savedDisplay;
    boolean direct;
    int fixturePort;
    HomeDesktopCheck(Path directory,String... startup) {
        super(directory,startup);
        direct=startup.length>0;
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960,600);
        Path directory=Path.of(args[0]);
        if (args.length>1 && args[1].equals("join")) {
            try (var server=new MenuHost(benchWorld(directory),0)) {
                var client=new HomeDesktopCheck(directory,"--join-world",Integer.toString(server.port()),"B");
                client.fixturePort=server.port();
                new Lwjgl3Application(client,config);
            } catch (java.io.IOException ex) { throw new RuntimeException(ex); }
            return;
        }
        boolean seeded=args.length>1 && args[1].equals("seed");
        config.disableAudio(!seeded);
        var game = seeded?new HomeDesktopCheck(directory,"--seed","123"):new HomeDesktopCheck(directory);
        game.reopening = args.length > 1 && args[1].equals("reopen");
        if (args.length > 1 && args[1].equals("settings")) {
            game.savedScale=args[2];
            game.savedDisplay=args[3];
        }
        new Lwjgl3Application(game,config);
    }

    private static WorldLibrary.Entry benchWorld(Path directory) throws java.io.IOException {
        var entry=new WorldLibrary(directory).create("Quartz",123,true);
        try (var save=new SharedSave(entry.save(),n->{});
             var source=HomeDesktopCheck.class.getResourceAsStream("/m1-trip.json")) {
            var fixture=new com.badlogic.gdx.utils.JsonReader().parse(source);
            var a=new TripWorld(fixture,123,TripWorld.CURRENT);
            var b=new TripWorld(fixture,123,TripWorld.CURRENT);
            a.x=-1.5; b.x=.5; a.z=b.z=-.5; a.y=b.y=7;
            b.pick=true;
            b.pickWear=63;
            b.bag.add(TripWorld.WOOD,20);
            b.bag.add(TripWorld.SHALE,3);
            b.bag.add(TripWorld.IRON_BAR,1);
            b.giveGear(FieldBag.AXE,50);
            b.bag.add(TripWorld.RAW_MEAT,1);
            b.bag.add(TripWorld.SQUASH,1);
            b.bag.add(TripWorld.BEAN,1);
            b.food=2;
            var fire=new SharedEdit(new TripWorld.Cell(2,7,-1),TripWorld.CAMPFIRE);
            var bench=new SharedEdit(new TripWorld.Cell(0,7,1),TripWorld.BENCH);
            var cabinet=new TripWorld.Cell(0,7,-3);
            var stock=new int[TripWorld.BLOCK_NAMES.length];
            stock[TripWorld.SOIL]=864;
            stock[TripWorld.CLAY]=3;
            a.boxes.put(cabinet,stock);
            a.stage.land.labels.put(cabinet,"Kiln");
            save.commit(new TripWorld[]{a,b},new int[2],java.util.List.of(bench,fire,new SharedEdit(cabinet,TripWorld.CABINET)));
        }
        return entry;
    }

    void clickBench(int x,int y) {
        float scale=Math.min(Gdx.graphics.getWidth()/820f,Gdx.graphics.getHeight()/470f);
        shared.pack.click(shared.world,Math.round(Gdx.graphics.getWidth()/2f+(x+(x>=230 ? 188 : 0)-405)*scale),
            Math.round(Gdx.graphics.getHeight()/2f-(y-177)*scale),false);
    }

    void sharpenGuestPick() throws java.io.IOException {
        var w=shared.world;
        shared.pendingBelt=w.bag.first(FieldBag.PICK);
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(w.pick && w.pickRemaining()==1,"Guest did not recover worn pick");
        shared.yaw=Math.PI/2;
        shared.pitch=Math.atan2(-1.1,2);
        shared.exchange(0,SharedDesktop.Interaction.PLACE);
        TripReplay.check(shared.pack.open,"Bench not reachable");
        shared.pack.preview(w,shared.pack.output(TripWorld.PLANKS));
        shared.pack.submit(w,80,false,-2);
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(w.bag.count(TripWorld.WOOD)==0 && w.bag.amount==0 &&
            w.bag.token(9)==TripWorld.PLANKS*256+32 && w.bag.token(10)==TripWorld.PLANKS*256+8,
            "Host batch did not split 40 planks");
        shared.pack.preview(w,TripWorld.Recipe.SHARPEN);
        clickBench(400,184);
        TripReplay.check(shared.pack.pendingRecipe==TripWorld.Recipe.SHARPEN,"Missing sharpening pattern");
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(w.pickRemaining()==64 && w.bag.count(TripWorld.SHALE)==1,"Host sharpening failed");
        shared.pendingBelt=w.bag.first(FieldBag.AXE);
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        shared.pack.preview(w,TripWorld.Recipe.IRON_EDGE);
        clickBench(400,184);
        TripReplay.check(shared.pack.pendingRecipe==TripWorld.Recipe.IRON_EDGE,"Guest iron edge pattern");
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(w.edgeTier()==1 && w.equipmentDetail().equals("Iron axe 64/64") &&
            w.bag.count(TripWorld.IRON_BAR)==0 && w.bag.count(TripWorld.SHALE)==0,"Host axe upgrade");
        shared.pack.toggleInventory();
        shared.pack.container=null;
        shared.yaw=0;
        shared.exchange(0,SharedDesktop.Interaction.PLACE);
        TripReplay.check(shared.pack.open && w.tile(shared.pack.container)==TripWorld.CAMPFIRE,"Open guest fire");
        shared.pack.preview(w,TripWorld.Recipe.GRILL);
        clickBench(400,184);
        TripReplay.check(shared.pack.pendingRecipe==TripWorld.Recipe.GRILL,"Roasting menu");
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(w.bag.held==TripWorld.ROAST && w.bag.amount==1,"Guest pickup");
        clickBench(30+39*w.bag.first(0),34);
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(w.bag.count(TripWorld.RAW_MEAT)==0 && w.bag.count(TripWorld.ROAST)==1,"Guest cooking");
        for (var r:java.util.List.of(TripWorld.Recipe.BOWL,TripWorld.Recipe.GARDEN))
            TripReplay.check(java.util.Collections.frequency(shared.pack.recipes(w),r)==1,"Guest menu "+r.title);
        for (int i=0;i<2;i++) {
            shared.pack.submit(w,w.bag.first(i==0?TripWorld.SQUASH:TripWorld.BEAN),false,-1);
            shared.exchange(0,SharedDesktop.Interaction.LOOK);
            shared.pack.submit(w,FieldBag.GRID+i,false,-1);
            shared.exchange(0,SharedDesktop.Interaction.LOOK);
        }
        clickBench(400,184);
        TripReplay.check(shared.pack.pendingRecipe==TripWorld.Recipe.BOWL,"Guest squash pattern");
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(!w.bag.staged() && w.bag.held==TripWorld.SQUASH_MEAL && w.bag.amount==1,"Guest squash pickup");
        shared.pack.submit(w,w.bag.first(0),false,-1);
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check(w.bag.count(TripWorld.SQUASH_MEAL)==1,"Guest squash storage");
        shared.pack.toggleInventory();
        shared.pack.container=null;
        shared.pendingBelt=w.bag.first(TripWorld.ROAST);
        shared.exchange(0,SharedDesktop.Interaction.EAT);
        TripReplay.check(w.food==5 && w.bag.count(TripWorld.ROAST)==0,"Guest ate roast");
    }

    void cabinetSearch() throws java.io.IOException {
        var pack=shared.pack;
        TripReplay.check(pack.cabinets.search("clay").isEmpty(),"Unopened cabinet disclosed");
        shared.yaw=-Math.PI/2;
        shared.pitch=Math.atan2(-1.1,2);
        shared.exchange(0,SharedDesktop.Interaction.PLACE);
        TripReplay.check(pack.open && pack.pages==2 && pack.chestPage==0,"Cabinet not reachable");
        pack.move=new SharedMining.Move(0,0,0,false,SharedMining.RENAME,java.util.Map.of(),"Expedition supplies");
        shared.exchange(0,SharedDesktop.Interaction.LOOK);
        TripReplay.check("Expedition supplies".equals(shared.world.stage.land.labels.get(pack.container)),"Shared rename");
        pack.toggleInventory();
        pack.container=null;
        pauseShared();
        choose("Camp supplies");
        var fields=menu.rows.getChildren().select(actor -> actor instanceof TextField).iterator();
        ((TextField)fields.next()).setText("clay");
        choose("Search");
        expectNote("Expedition supplies");
        choose("Marsh clay   x3");
        shared.exchange(0,SharedDesktop.Interaction.PLACE);
        TripReplay.check(pack.chestPage==1 && pack.contents[0]==TripWorld.CLAY*256+3,"Wrong stock page");
        pack.toggleInventory();
        pack.container=null;
        var peer=new SharedDesktop(fixturePort,1);
        try {
            peer.prepare();
            peer.pack=new PlayerPack(true);
            peer.yaw=-Math.PI/4;
            peer.pitch=Math.atan2(-1.1,Math.sqrt(8));
            peer.exchange(0,SharedDesktop.Interaction.PLACE);
            TripReplay.check(peer.pack.chestPage==0,"Shared private destination");
            peer.pack.chestPage=1;
            peer.exchange(0,SharedDesktop.Interaction.LOOK);
            peer.pack.submit(peer.world,36,false);
            peer.exchange(0,SharedDesktop.Interaction.LOOK);
            TripReplay.check(peer.world.bag.amount==3,"Peer withdrawal");
            TripReplay.check(pack.cabinets.search("clay").size()==1,"Live remote inventory leak");
            shared.exchange(0,SharedDesktop.Interaction.PLACE);
            TripReplay.check(pack.open && pack.cabinets.search("clay").isEmpty() && shared.world.bag.amount==0,"Stale stock");
            pack.toggleInventory();
            pack.container=null;
        } finally {
            peer.closeSocket();
            if (peer.pack!=null) peer.pack.dispose();
        }
    }

    int draws, drawnSeed;

    @Override int randomSeed() {
        draws++;
        drawnSeed=super.randomSeed();
        return drawnSeed;
    }

    void expectNote(String prefix) {
        for (Actor actor : menu.rows.getChildren())
            if (actor instanceof Label label && label.getText().toString().startsWith(prefix)) return;
        throw new AssertionError("Missing "+prefix+" on "+page);
    }

    TextField nameWorld(String value) {
        expectNote("Seed (leave blank for a random seed)");
        var fields=menu.rows.getChildren().select(actor -> actor instanceof TextField).iterator();
        ((TextField)fields.next()).setText(value);
        var seed=(TextField)fields.next();
        TripReplay.check(seed.getText().isEmpty(),"Prefilled seed");
        return seed;
    }

    void choose(String text) {
        for (Actor actor : menu.rows.getChildren()) {
            if (actor instanceof TextButton b && b.getText().toString().equals(text)) {
                menu.stage.setKeyboardFocus(b);
                menu.stage.keyDown(Input.Keys.ENTER);
                return;
            }
        }
        throw new AssertionError("Missing action " + text + " on " + page);
    }

    void clickButton(String text) {
        for (Actor actor : menu.rows.getChildren()) {
            if (actor instanceof TextButton b && b.getText().toString().equals(text)) {
                var point = b.localToScreenCoordinates(new com.badlogic.gdx.math.Vector2(b.getWidth()/2,b.getHeight()/2));
                menu.stage.touchDown((int)point.x,(int)point.y,0,Input.Buttons.LEFT);
                menu.stage.touchUp((int)point.x,(int)point.y,0,Input.Buttons.LEFT);
                return;
            }
        }
        throw new AssertionError("Missing button " + text);
    }

    void soloTrip() throws Exception {
        choose("Singleplayer");
        choose("Create world");
        choose("Back");
        choose("Create world");
        choose("Create and play");
        expectNote("Enter a world name.");
        var seed=nameWorld("Fern");
        seed.setText("2147483648");
        choose("Create and play");
        TripReplay.check(page.equals("create") && library.list(false).entries().isEmpty() && draws==0,"Invalid world created");
        seed.setText(" 19 ");
        choose("Difficulty   Standard");
        choose("Challenging"); choose("Customize"); choose("Keep Inventory    Off");
        choose("Back"); choose("Review changes"); choose("Apply");
        choose("Create and play");
        TripReplay.check(solo.world.seed==19 && draws==0,"Typed seed replaced");
        TripReplay.check(solo.prefs.sensitivity() == .002 * 1.25,"Solo sensitivity");
        TripReplay.check(solo.world.version==TripWorld.CURRENT,"New solo world used old terrain");
        var landmark = solo.world.landscape.at(-151,93);
        solo.world.mine(solo.world.resources.get(0));
        Path first = solo.save;
        pauseSolo();
        TripReplay.check(solo.world.rules().roaming() && solo.world.rules().keep(),"Creation rules");
        choose("World Settings"); choose("Standard"); choose("Cancel"); choose("Back");
        TripReplay.check(solo.world.rules().keep(),"Cancelled preset replaced custom rules");
        choose("World Settings"); choose("Standard"); choose("Use Standard");
        choose("Review changes"); choose("Apply");
        TripReplay.check(WorldLibrary.rules(solo.save).equals(WorldRules.defaults(2,1)),"Paused world settings");
        solo.world.stage.sightings=1<<8;
        choose("Field journal"); choose("Field guide    1 / 10");
        choose("Vault sentinel"); expectNote("Charge! Dodge, then strike.");
        choose("Back"); choose("Settlement    Outpost");
        expectNote("Mill batches   0 / 3");
        choose("Track   Settlement");
        expectNote("Tracking   Settlement");
        expectNote("Hopper bars   0 / 2");
        choose("Stop tracking"); choose("Homestead    0 / 4");
        choose("Track   Collect a furnace product");
        expectNote("Tracking   Collect a furnace product");
        choose("View recipe   "+TripWorld.BLOCK_NAMES[TripWorld.FURNACE]);
        TripReplay.check(solo.pack.open && solo.pack.plan.goal==1 && !solo.world.bag.staged(),"Journal preview");
        solo.pack.draw(solo.hud,solo.font,solo.world);
        solo.pack.toggleInventory();
        solo.pack.resetPattern();
        pauseSolo();
        choose("Field journal"); choose("Stop tracking"); choose("Back");
        var survey=solo.world.survey;
        survey.explore(solo.world);
        survey.add(TripWorld.floor(solo.world.x),TripWorld.floor(solo.world.z),"Start",0);
        survey.add(240,240,"Unseen",0);
        solo.pack.plan.track(solo.world,6);
        choose("Field journal");
        for (Actor actor:menu.rows.getChildren()) if (actor instanceof TextButton button)
            TripReplay.check(!button.getText().toString().contains("Unseen"),"Unsighted pin link");
        choose("Map   Start");
        TripReplay.check(solo.map.open && survey.pins.size()==2,"Map navigation changed pins");
        solo.map.open=false;
        solo.pack.plan.clear();
        var progress=solo.world.stage;
        var ridge=progress.sites.keySet().stream().filter(progress::observatory).findFirst().orElseThrow();
        var camp=progress.sites.keySet().stream().filter(c->"Reed camp".equals(progress.sites.get(c))).findFirst().orElseThrow();
        progress.visited.add(ridge); progress.visited.add(camp);
        progress.land.restored.add(ridge);
        solo.world.bag.add(TripWorld.COMPASS,1);
        pauseSolo();
        choose("Compass"); choose("Pin   Start");
        TripReplay.check(solo.pack.compass.resolve(solo.world).label().equals("Start"),"Compass target");
        solo.world.bag.take(TripWorld.COMPASS,1,0);
        choose("Bearings");
        expectNote("Ridge observatory");
        expectNote(ExpeditionGuide.bearing(Math.atan2(camp.z()-ridge.z(),camp.x()-ridge.x()))+"   ");
        for (Actor actor:menu.rows.getChildren()) if (actor instanceof Label label)
            TripReplay.check(!label.getText().toString().contains("cistern"),"Unvisited bearing");
        choose("Back");
        progress.land.restored.remove(ridge);
        progress.visited.remove(ridge); progress.visited.remove(camp);
        int pausedTime=solo.world.timeOfDay;
        var session=solo;
        choose("Controls guide");
        menu.stage.keyDown(Input.Keys.ESCAPE);
        choose("Settings"); choose("Controls"); choose("Increase sensitivity");
        renderHome();
        TripReplay.check(solo==session && solo.world.timeOfDay==pausedTime && solo.prefs.sensitivity()==.003,"Solo changed while paused");
        choose("Decrease sensitivity");
        choose("Keyboard bindings"); choose("Classic shortcuts: off"); choose("Use   G");
        menu.stage.keyDown(Input.Keys.J); choose("Cancel");
        TripReplay.check(prefs.keys.code(Bind.EAT)==Input.Keys.G,"Cancel changed binding");
        choose("Use   G"); menu.stage.keyDown(Input.Keys.J); choose("Swap");
        TripReplay.check(prefs.keys.code(Bind.EAT)==Input.Keys.J && prefs.keys.code(Bind.JOURNAL)==Input.Keys.G,"Swap failed");
        choose("Use   J"); menu.stage.keyDown(Input.Keys.ESCAPE);
        choose("Use   J"); menu.stage.keyDown(Input.Keys.G); choose("Swap"); choose("Classic shortcuts: on"); choose("Back");
        choose("Invert Y: Off");
        TripReplay.check(solo.prefs.verticalSensitivity()<0,"Invert Y ignored");
        choose("Back"); choose("Video"); choose("Increase field of view");
        choose("Back"); choose("Accessibility");
        choose("Reduced motion: Off");
        TripReplay.check(!solo.hands.prefs.bobbing() && solo.hands.prefs.swingScale()==.25f,"Reduced motion");
        choose("Restore defaults"); choose("Cancel");
        TripReplay.check(!prefs.bobbing(),"Cancelled reset changed motion");
        choose("Restore defaults"); choose("Restore defaults");
        TripReplay.check(prefs.bobbing() && prefs.fieldOfView()==75 && prefs.verticalSensitivity()<0,"Cross-category reset");
        choose("Back"); choose("Audio"); renderHome();
        menu.stage.keyDown(Input.Keys.LEFT);
        var effects=(com.badlogic.gdx.scenes.scene2d.ui.Slider)menu.rows.findActor("effectsVolume");
        effects.setValue(80);
        choose("Mute ambience volume");
        TripReplay.check(prefs.ambienceGain()==0 && prefs.effectsGain()==.72f,"Channel mute");
        choose("Unmute ambience volume");
        var ambience=(com.badlogic.gdx.scenes.scene2d.ui.Slider)menu.rows.findActor("ambienceVolume");
        ambience.setValue(90);
        TripReplay.check(solo.audio.prefs.effectsGain()==.72f && solo.ambience.prefs.ambienceGain()==.81f,"Live audio settings");
        choose("Back"); choose("Interface");
        choose("Coordinates: On"); choose("Crosshair: On");
        choose("Gameplay hints: On"); choose("Control reminders: On");
        TripReplay.check(!prefs.enabled(PlayerSettings.Option.HINTS) && !prefs.enabled(PlayerSettings.Option.REMINDERS)
            && !prefs.enabled(PlayerSettings.Option.COORDINATES) && !prefs.enabled(PlayerSettings.Option.CROSSHAIR),"Interface toggles");
        choose("Restore defaults"); choose("Restore defaults");
        menu.stage.keyDown(Input.Keys.ESCAPE);
        menu.stage.keyDown(Input.Keys.ESCAPE);
        TripReplay.check(page.equals("pause"),"Settings returned to title");
        choose("Resume"); solo.updateCamera();
        TripReplay.check(solo.camera.fieldOfView==75 && Gdx.input.isCursorCatched(),"Camera or capture lost");
        pauseSolo();
        choose("Save now"); expectNote("Saved.");
        TripReplay.check(solo==session && page.equals("pause"),"Save now closed session");
        Path stage = first.resolveSibling("world.save.tmp");
        Files.createDirectory(stage);
        choose("Save now"); expectNote("Save failed");
        choose("Save and return to title");
        TripReplay.check(solo != null && page.equals("pause"),"Save failure lost world");
        Files.delete(stage);
        choose("Save and return to title");
        var originalWorld=library.last(library.list(false).entries());
        var beforeTrash=Files.readAllBytes(first);
        try {
            library.relocate(originalWorld,false,false,()->{ throw new java.io.IOException("Interrupted"); });
            throw new AssertionError("Interrupted move succeeded");
        } catch (java.io.IOException expected) {
            TripReplay.check(library.last(java.util.List.of(originalWorld))!=null && Files.exists(first),"Move rollback");
        }
        library.relocate(originalWorld,false,false);
        TripReplay.check(Files.notExists(first) && library.last(java.util.List.of(originalWorld))==null,"Stale Continue");
        var deleted=library.deleted(false).entries().getFirst();
        Files.createDirectory(first.getParent());
        try { library.relocate(deleted,false,true); throw new AssertionError("Restore collision"); }
        catch (java.io.IOException expected) { }
        Files.delete(first.getParent());
        library.relocate(deleted,false,true);
        TripReplay.check(java.util.Arrays.equals(beforeTrash,Files.readAllBytes(first)),"Restore changed save");
        library.remember(originalWorld);
        try { library.relocate(originalWorld,true,false); throw new AssertionError("Wrong group"); }
        catch (java.io.IOException expected) { }
        var duplicate=library.create("Fern",19,false);
        try { library.rename(originalWorld,false,"  "); throw new AssertionError("Blank rename"); }
        catch (java.io.IOException expected) { }
        library.rename(originalWorld,false,"Fern ridge");
        var renamed=library.last(library.list(false).entries());
        TripReplay.check(renamed.save().equals(first) && renamed.name().equals("Fern ridge")
            && library.list(false).entries().stream().anyMatch(e->e.save().equals(duplicate.save()) && e.name().equals("Fern")),
            "Rename changed identity or duplicate");
        library.rename(renamed,false,"Fern");
        library.rename(duplicate,false,"Other fern");
        var broken=library.create("Slate",37,false);
        Path metadata=broken.save().resolveSibling("world.properties");
        byte[] original=Files.readAllBytes(metadata);
        String invalid="name=Slate\nseed=invalid\n";
        Files.writeString(metadata,invalid);
        choose("Singleplayer");
        choose("Continue: Fern");
        TripReplay.check(solo.world.bag.count(TripWorld.AMBER)==1 && solo.world.tile(solo.world.resources.get(0))==0,"Continue lost edit");
        pauseSolo(); choose("Save and return to title");
        choose("Singleplayer");
        expectNote("1 world unavailable");
        choose("Create world");
        choose("Back");
        TripReplay.check(Files.readString(metadata).equals(invalid) && Files.notExists(broken.save()),
            "Picker rewrote the unavailable world");
        Files.write(metadata,original);
        choose("Back");
        choose("Singleplayer");
        choose("Slate");
        TripReplay.check(solo.world.seed==37,"Repaired entry did not return");
        pauseSolo(); choose("Save and return to title");
        var shortcut=directory.resolve("continue.properties");
        Files.writeString(shortcut,"world=" + (char)92 + "uXXXX");
        choose("Singleplayer");
        expectNote("Continue unavailable");
        for (var actor : menu.rows.getChildren()) if (actor instanceof TextButton button)
            TripReplay.check(!button.getText().toString().startsWith("Continue:"),"Guessed a replacement world");
        choose("Fern");
        TripReplay.check(solo.save.equals(first),"Opened a different world");
        pauseSolo(); choose("Save and return to title");
        choose("Singleplayer"); choose("Continue: Fern");
        TripReplay.check(solo.save.equals(first),"Continue not restored");
        pauseSolo(); choose("Save and return to title");
        Files.delete(shortcut);
        Files.createDirectory(shortcut);
        choose("Singleplayer");
        expectNote("Continue unavailable");
        choose("Fern");
        TripReplay.check(solo != null && solo.save.equals(first) && solo.message.contains("Could not update Continue"),
            "Unwritable shortcut blocked play or failed silently");
        pauseSolo(); choose("Save and return to title");
        Files.delete(shortcut);
        var second = library.create("Fern",19,false);
        enterSolo(second);
        TripReplay.check(solo.world.landscape.at(-151,93).equals(landmark),"Same seed changed terrain");
        TripReplay.check(!first.equals(solo.save) && solo.world.bag.count(TripWorld.AMBER)==0,"Same seed shared progress");
        pauseSolo(); choose("Save and return to title");
        try (var channel = java.nio.channels.FileChannel.open(first.resolveSibling("world.save.lock"),
                 java.nio.file.StandardOpenOption.WRITE); var lock = channel.lock()) {
            try { library.relocate(originalWorld,false,false); throw new AssertionError("Active delete"); }
            catch (java.io.IOException expected) { }
            try { library.rename(originalWorld,false,"Busy"); throw new AssertionError("Active rename"); }
            catch (java.io.IOException expected) { }
            enterSolo(library.list(false).entries().stream().filter(w -> w.save().equals(first)).findFirst().orElseThrow());
            TripReplay.check(solo == null && page.equals("Singleplayer"),"Locked world opened");
        }
        var legacy = directory.resolve("ridge-19.save");
        try (var stream = TripWorld.class.getResourceAsStream("/m1-trip.json")) {
            var old = new TripWorld(new com.badlogic.gdx.utils.JsonReader().parse(stream),19,2);
            old.mine(old.resources.get(0));
            old.save(legacy, () -> {});
        }
        soloMenu(); choose("Ridge 19");
        TripReplay.check(solo.world.version==2 && solo.world.bag.count(TripWorld.AMBER)==1,"Legacy progress missing");
        TripReplay.check(solo.survivalHint().contains("X 14"),"Legacy flint missing");
        solo.world.mine(solo.world.flintCell);
        solo.world.equip(TripWorld.FLINT);
        solo.world.act(solo.world.lastIntent+1,"drop",null);
        TripReplay.check(solo.survivalHint().contains("F collects") && !solo.survivalHint().contains("X 16"),
            "Legacy expedition advertised a nonexistent second seam");
        pauseSolo(); choose("Save and return to title");
    }

    void randomTrip() throws Exception {
        choose("Singleplayer");
        choose("Create world");
        nameWorld("Zero").setText("0");
        choose("Create and play");
        TripReplay.check(solo.world.seed==0 && draws==0,"Zero was treated as a blank seed");
        pauseSolo();
        choose("Save and return to title");
        choose("Singleplayer");
        choose("Create world");
        nameWorld("Moss");
        TripReplay.check(draws==0,"Seed drawn before submission");
        choose("Create and play");
        TripReplay.check(draws==1 && solo.world.seed==drawnSeed,"Wrong random seed");
        solo.world.mine(solo.world.resources.get(0));
        pauseSolo();
        expectNote("Seed "+drawnSeed);
        choose("Save and return to title");
        Files.writeString(directory.resolve("expected-seed.txt"),Integer.toString(drawnSeed));
    }

    void checkSettingsRecovery() throws java.io.IOException {
        boolean badDisplay=savedDisplay.equals("invalid");
        double expected=badDisplay ? 1.5 : 1;
        boolean fullscreen=savedDisplay.equals("true");
        TripReplay.check(prefs.value(PlayerSettings.Option.SENSITIVITY)==expected && Gdx.graphics.isFullscreen()==fullscreen,
            "A broken setting changed the other preference");
        choose("Settings");
        String warning=badDisplay ? "Invalid display mode" : "Invalid mouse sensitivity";
        expectNote(warning);
        Path file=directory.resolve("settings.properties");
        TripReplay.check(Files.readAllLines(file).equals(java.util.List.of("lookScale="+savedScale,"fullscreen="+savedDisplay)),
            "Opening settings rewrote preferences");
        choose("Controls"); choose("Increase sensitivity");
        var saved=WorldLibrary.read(file);
        TripReplay.check(Double.toString(expected+.25).equals(saved.getProperty("lookScale"))
            && Boolean.toString(fullscreen).equals(saved.getProperty("fullscreen")),"Corrected settings lost");
        for (Actor actor : menu.rows.getChildren()) if (actor instanceof Label label)
            TripReplay.check(!label.getText().toString().startsWith(warning),"Stale settings warning");
        Path backup=Files.move(file,file.resolveSibling("original.properties"));
        Files.createDirectory(file);
        try {
            choose("Decrease sensitivity");
            expectNote("Could not save settings.");
            choose("Back"); choose("Audio");
            choose("Mute effects volume");
            expectNote("Could not save settings.");
            TripReplay.check(prefs.effectsGain()==0 && prefs.ambienceGain()==1,"Failed write lost session volume");
            choose("Unmute effects volume");
            choose("Back"); choose("Controls");
            TripReplay.check(prefs.value(PlayerSettings.Option.SENSITIVITY)==expected,"Session settings discarded");
        } finally {
            Files.delete(file);
            Files.move(backup,file);
        }
        choose("Increase sensitivity");
        TripReplay.check(WorldLibrary.read(file).equals(prefs.properties()),"Settings retry failed");
    }

    void renderHome() { super.render(); }

    public void render() {
        renderHome();
        if (direct && page.equals("connecting")) return;
        if (++frames == 120) {
            if (direct) {
                if (solo!=null) {
                    TripReplay.check(solo.world.seed==123,"Direct seed");
                    prefs.adjust(PlayerSettings.Option.CROSSHAIR,1);
                    prefs.adjust(PlayerSettings.Option.REDUCED,1);
                    CrackCheck.check(solo.models);
                    pauseSolo();
                } else {
                    TripReplay.check(shared!=null && shared.player==2 && shared.world.seed==123,"Direct join");
                    try { sharpenGuestPick(); cabinetSearch(); }
                    catch (java.io.IOException ex) { throw new RuntimeException(ex); }
                    pauseShared();
                }
                choose("Settings"); choose("Audio");
                choose("Mute master volume");
                TripReplay.check(prefs.ambienceGain()==0 && prefs.effectsGain()==0,"Master mute");
                choose("Restore defaults"); choose("Restore defaults");
                menu.stage.keyDown(Input.Keys.ESCAPE);
                menu.stage.keyDown(Input.Keys.ESCAPE);
                choose(solo!=null?"Save and return to title":"Leave session");
                TripReplay.check(page.equals("title"),"Direct launch exit");
                Gdx.app.exit();
                return;
            }
            if (savedScale != null) {
                try { checkSettingsRecovery(); }
                catch (java.io.IOException ex) { throw new RuntimeException(ex); }
                Gdx.app.exit();
                return;
            }
            if (reopening) {
                TripReplay.check(prefs.value(PlayerSettings.Option.SENSITIVITY) == 1.25 && Gdx.graphics.isFullscreen(),"Settings lost on restart");
                TripReplay.check(prefs.fieldOfView()==75 && prefs.verticalSensitivity()<0,"Comfort preferences lost on restart");
                TripReplay.check(prefs.effectsGain()==.72f && prefs.ambienceGain()==.81f,"Audio settings lost on restart");
                choose("Settings"); choose("Video"); choose("Display: Fullscreen"); choose("Back");
                TripReplay.check(!Gdx.graphics.isFullscreen(),"Could not restore windowed mode");
                choose("Back");
                choose("Singleplayer");
                int expected;
                try { expected=Integer.parseInt(Files.readString(directory.resolve("expected-seed.txt"))); }
                catch (java.io.IOException ex) { throw new RuntimeException(ex); }
                expectNote("Seed "+expected+"   /");
                choose("Continue: Moss");
                TripReplay.check(draws==0 && solo.world.seed==expected && solo.world.bag.count(TripWorld.AMBER)==1
                    && solo.world.tile(solo.world.resources.get(0))==0,"Continue changed random world");
                pauseSolo();
                expectNote("Seed "+expected);
                choose("Save and return to title");
                System.out.println("Blank solo seed and edit survived a fresh JVM.");
                Gdx.app.exit();
                return;
            }
            String capture = System.getProperty("cairloam.titleCapture");
            if (capture != null) {
                var pix = com.badlogic.gdx.graphics.Pixmap.createFromFrameBuffer(0,0,
                    Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
                com.badlogic.gdx.graphics.PixmapIO.writePNG(Gdx.files.absolute(capture),pix,6,true);
                pix.dispose();
            }
            TripReplay.check(page.equals("title") && !Files.exists(directory),"Title created a world");
            clickButton("Singleplayer");
            TripReplay.check(page.equals("Singleplayer"),"Title mouse navigation");
            menu.stage.keyDown(Input.Keys.ESCAPE);
            menu.stage.keyDown(Input.Keys.DOWN);
            menu.stage.keyDown(Input.Keys.ENTER);
            TripReplay.check(page.equals("Multiplayer"),"Title keyboard navigation");
            menu.stage.keyDown(Input.Keys.ESCAPE);
            choose("Settings");
            choose("Controls"); choose("Increase sensitivity");
            choose("Back"); choose("Video"); choose("Display: Windowed"); choose("Back");
            TripReplay.check(prefs.value(PlayerSettings.Option.SENSITIVITY) == 1.25 && Gdx.graphics.isFullscreen(),"Settings not applied");
            choose("Back");
            TripReplay.check(page.equals("title"),"Return to title");
            try { soloTrip(); randomTrip(); }
            catch (Exception ex) { throw new RuntimeException(ex); }
            Gdx.app.exit();
        }
    }
}
