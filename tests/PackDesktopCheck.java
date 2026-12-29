import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;

/** Feed one input frame at a time through the packaged client's normal play and render methods. */
public class PackDesktopCheck extends ApplicationAdapter {
    private final Path folder;
    private TripDesktop game;
    private int frame, key, button, mouseX, mouseY, beforePhase;
    private boolean captured;
    private final boolean firstTrip, flint, skiff, river;

    PackDesktopCheck(Path folder, String mode) {
        this.folder = folder;
        firstTrip = mode.equals("first-trip");
        flint = mode.equals("flint");
        skiff = mode.equals("skiff");
        river = mode.equals("river");
    }

    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory(Path.of(args[0]), "pack-check-");
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(1280,720); config.disableAudio(true);
        new Lwjgl3Application(new PackDesktopCheck(folder,args.length > 1 ? args[1] : "pack"),config);
        if (args.length<2 || !args[1].equals("flint")) System.out.println("Inventory input, crafting, live world and placement passed. Captures in " + folder);
    }

    public void create() {
        Input original = Gdx.input;
        Gdx.input = (Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isKeyJustPressed" -> args[0].equals(key);
                case "isKeyPressed" -> args[0].equals(key) || frame==89 && args[0].equals(Input.Keys.CONTROL_LEFT);
                case "isButtonPressed" -> (game.pack==null || !game.pack.open) ? args[0].equals(button)
                    : ((frame>=62 && frame<=64 || frame>=81 && frame<=83) && args[0].equals(Input.Buttons.LEFT)
                    || frame>=67 && frame<=69 && args[0].equals(Input.Buttons.RIGHT));
                case "isButtonJustPressed" -> args[0].equals(button);
                case "justTouched" -> button >= 0;
                case "isCursorCatched" -> captured;
                case "setCursorCatched" -> { captured = (boolean)args[0]; yield null; }
                case "setCursorPosition" -> {
                    TripReplay.check(!captured,"Center only after releasing capture");
                    mouseX=(int)args[0]; mouseY=(int)args[1]; yield null;
                }
                case "getDeltaX", "getDeltaY" -> 0;
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                default -> method.invoke(original,args);
            });
        game = new TripDesktop(new String[0],folder.resolve("trip.save"));
        game.exploration = !firstTrip;
        game.create();
        if(river) {
            var w=game.world;
            for(int x:new int[]{13,21}) {
                var c=new TripWorld.Cell(x,6,-32);
                w.x=x+.5; w.z=-31.5; w.y=7; w.survey.explore(w);
                w.setTile(c,TripWorld.PLANKS);
                var t=new Freight.Track(); t.plate=true; t.bell=true;
                w.meadow.freight.rails.put(c,t);
            }
            w.x=13.5; game.yaw=0; game.pitch=-.55;
            w.bag.add(TripWorld.ROD,1); w.equip(TripWorld.ROD);
            do { game.terrain.stream(); } while(!game.terrain.incoming.isEmpty());
            return;
        }
        if(skiff) {
            var w=game.world;
            w.x=13.5; w.y=7; w.z=-31.5;
            w.setTile(new TripWorld.Cell(13,6,-32),TripWorld.STONE);
            w.bag.add(TripWorld.SKIFF,1); w.equip(TripWorld.SKIFF);
            game.yaw=0; game.pitch=-.69;
            do { game.terrain.stream(); } while(!game.terrain.incoming.isEmpty());
            return;
        }
        // This scripted inventory route starts beside the original marker.
        game.world.x=-16.5; game.world.y=7; game.world.z=.5;
        game.pitch = -1;
        if (flint) { game.prefs.keys.classic=true; return; }
        game.world.bag.add(TripWorld.SOIL,firstTrip ? 3 : 4);
        game.world.bag.add(TripWorld.AMBER,2);
        game.world.bag.add(TripWorld.FLINT,1);
        do { game.terrain.stream(); } while (!game.terrain.incoming.isEmpty());
    }

    public void resize(int width,int height) { game.resize(width,height); }

    private void click(float x, float y) { clickPanel(x+(x>=230 ? 188 : 0),y); }
    private void clickPanel(float x,float y) {
        float scale = Math.min(Gdx.graphics.getWidth()/820f,Gdx.graphics.getHeight()/470f);
        mouseX = Math.round(Gdx.graphics.getWidth()/2f + (x-405)*scale);
        mouseY = Math.round(Gdx.graphics.getHeight()/2f - (y-177)*scale);
        button = Input.Buttons.LEFT;
    }
    private void capture(String name) {
        var p = Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(new FileHandle(folder.resolve(name).toFile()),p,-1,true);
        p.dispose();
    }
    private void pattern(TripWorld.Recipe recipe) {
        int i=game.pack.reveal(game.world,recipe);
        click(457+i%4*39,217-i/4*39);
    }
    private void output() {
        if (game.pack.container==null) click(366,203); else click(400,184);
        renderAction();
        var bag=game.world.bag;
        button=-1;
        if (bag.amount==0) return;
        int i=bag.first(0);
        check(i>=0,"No destination for output");
        click(30+39*(i%9),i<9 ? 34 : 218-39*(i/9-1));
    }
    private void choose(int kind) { int i=game.world.bag.first(kind); click(30+39*(i%9),i<9 ? 34 : 218-39*(i/9-1)); }
    private void check(boolean test,String message) { TripReplay.check(test,message); }

    private void renderAction() {
        game.render();
        long end=System.nanoTime()+3_000_000_000L;
        while (game.dig.cell!=null) {
            check(System.nanoTime()<end,"Held mining timed out");
            java.util.concurrent.locks.LockSupport.parkNanos(35_000_000);
            game.render();
        }
    }

    private void flintRoute() {
        var w=game.world;
        switch (frame) {
            case 0 -> key=Input.Keys.U;
            case 1,4 -> {
                w.x=frame==1 ? 14.5 : 16.5;
                w.z=.5;
                game.yaw=Math.PI/2;
                game.pitch=Math.atan2(-1.61,1);
                button=Input.Buttons.LEFT;
            }
            case 2,5 -> { w.equip(TripWorld.FLINT); key=Input.Keys.Q; }
            case 3 -> w.x=20.5;
            case 6 -> key=Input.Keys.F;
            case 7 -> key=Input.Keys.U;
        }
        renderAction();
        String hint=game.survivalHint();
        switch (frame++) {
            case 0 -> {
                check(!w.pick && hint.contains("E ") && hint.contains("X 14"),"Missing first flint cue");
                w.x=16.5;
                w.z=1.5;
                check(game.survivalHint().contains("here   X 16"),"Ignored closer seam");
            }
            case 1,4,6 -> check(w.bag.count(TripWorld.FLINT)==1 && hint.contains("craft a flint pick"),"Missing pick shortcut");
            case 2 -> check(hint.contains("16"),"Missing remaining flint seam: "+hint);
            case 3 -> check(hint.contains("W ") && hint.contains("16"),"Wrong return bearing: "+hint);
            case 5 -> check(hint.contains("F ") && !hint.contains("16"),"Missing pickup cue: "+hint);
            case 7 -> {
                check(w.pick && w.bag.count(TripWorld.FLINT)==0 && hint.contains("102"),"Missing ridge cue");
                System.out.println("Both flint seams, return bearing, pickup and pick shortcut passed.");
                Gdx.app.exit();
            }
        }
    }

    public void render() {
        var w=game.world;
        key=button=-1;
        if(river) {
            if(frame==1) button=Input.Buttons.RIGHT;
            if(frame==3 || frame==15) key=Input.Keys.M;
            if(frame==4 || frame==13) key=Input.Keys.F;
            if(frame>=5 && frame<=12) key=Input.Keys.RIGHT;
            if(frame==16) {
                var b=w.barges.get(0); var c=b.chest();
                w.x=c.x()+.5; w.y=c.y()+3; w.z=c.z()+.5-b.side()*4;
                w.setTile(new TripWorld.Cell(c.x(),c.y()+2,c.z()-b.side()*4),TripWorld.PLANKS);
                game.yaw=b.side()*Math.PI/2; game.pitch=-.37;
                do { game.terrain.stream(); } while(!game.terrain.incoming.isEmpty());
            }
            renderAction();
            if(frame==2) { check(w.fishing.floatAt!=null,"Desktop cast"); capture("float.png"); }
            if(frame==14) {
                check(w.meadow.freight.rails.get(new TripWorld.Cell(13,6,-32)).partner!=null,"Desktop ferry link");
                capture("ferry.png");
            }
            if(frame==19) { capture("barge.png"); Gdx.app.exit(); }
            frame++;
            return;
        }
        if(skiff) {
            if(frame==1 || frame==3) button=Input.Buttons.RIGHT;
            renderAction();
            if(frame==2) {
                check(w.meadow.skiffs.size()==1 && w.bag.count(TripWorld.SKIFF)==0,"Desktop launch");
                capture("skiff.png");
            }
            if(frame==4) {
                check(Skiff.aboard(w)!=null,"Desktop boarding");
                Gdx.app.exit();
            }
            frame++;
            return;
        }
        if (flint) { flintRoute(); return; }
        if (firstTrip) {
            switch (frame) {
                case 0,5 -> key=Input.Keys.E;
                case 1,6 -> pattern(TripWorld.Recipe.LEGACY_TABLE);
                case 2,7 -> output();
                case 3 -> key=Input.Keys.ESCAPE;
                case 4 -> button=Input.Buttons.LEFT;
            }
            renderAction();
            switch (frame++) {
                case 2 -> check(w.bag.count(TripWorld.SOIL)==3 && w.bag.count(TripWorld.BENCH)==0,"Short craft");
                case 5 -> check(w.bag.count(TripWorld.SOIL)==4,"Fourth soil missing");
                case 7 -> {
                    check(w.bag.count(TripWorld.SOIL)==0 && w.bag.count(TripWorld.BENCH)==1,"Four-soil recipe");
                    capture("first-trip-bench.png"); Gdx.app.exit();
                }
            }
            return;
        }
        switch (frame) {
            case 0 -> {
                check(!game.pack.details && !game.pack.journalOpen,"HUD defaults");
                w.health=2; w.food=3;
                renderAction(); capture("vitals.png");
                game.prefs.keys.assign(Bind.DETAILS,Input.Keys.K);
                key=Input.Keys.F3; renderAction();
                check(!game.pack.details,"Old details key still active");
                key=Input.Keys.K; renderAction();
                check(game.pack.details,"Details key");
                renderAction();
                check(!game.pack.details,"Hide details");
                game.prefs.keys.assign(Bind.JOURNAL,Input.Keys.Y);
                key=Input.Keys.Y; renderAction();
                check(game.pack.journalOpen,"Journal key");
                capture("journal.png");
                renderAction();
                check(!game.pack.journalOpen,"Close journal");
                game.prefs.keys.assign(Bind.EAT,Input.Keys.B);
                w.bag.add(TripWorld.LEAVES,2);
                w.equip(TripWorld.LEAVES); key=Input.Keys.B; renderAction();
                check(w.food==5 && w.bag.count(TripWorld.LEAVES)==0,"Rebound greens");
                game.prefs.keys.assign(Bind.SLOT2,Input.Keys.N);
                key=Input.Keys.N; renderAction();
                check(w.hand==1,"Rebound belt");
                w.selectSlot(0);
                game.prefs.keys.reset();
                game.pack.open=true;
                game.pack.typing=true;
                key=Input.Keys.E;
                game.play();
                check(game.pack.open && game.pack.typing,"Search triggered pack action");
                game.pack.typing=false;
                var cabinet=new TripWorld.Cell(TripWorld.floor(w.x)+2,TripWorld.floor(w.y),TripWorld.floor(w.z));
                w.bag.add(TripWorld.CABINET,1);
                check(w.place(cabinet,TripWorld.CABINET),"Test cabinet");
                game.pack.container=cabinet;
                game.pack.refresh(w);
                key=Input.Keys.R; game.play();
                check(game.pack.naming,"Open cabinet editor");
                String label="Expedition supplies";
                for (char c:label.toCharArray()) game.pack.browserInput.keyTyped(c);
                key=Input.Keys.ENTER; game.play();
                check(label.equals(w.stage.land.labels.get(cabinet)),"Truncated cabinet label");
                key=Input.Keys.R; game.play();
                for (int i=0;i<40;i++) game.pack.browserInput.keyTyped('W');
                check(game.pack.query.length()==32,"Cabinet limit");
                key=-1; renderAction();
                capture("cabinet-limit.png");
                key=Input.Keys.J;
                game.play();
                check(!game.pack.journalOpen && game.pack.typing,"Cabinet fired journal");
                key=Input.Keys.ESCAPE; game.play();
                check(label.equals(w.stage.land.labels.get(cabinet)),"Cancel rename");
                game.pack.resetPattern();
                game.pack.container=null;
                game.pack.open=false;
                game.pack.cabinets.select(new CabinetIndex.Result(cabinet,1,"W".repeat(32),TripWorld.CLAY,3));
                key=-1; renderAction();
                capture("cabinet-reminder.png");
                game.pack.cabinets.clear();
                w.mine(cabinet);
                w.bag.take(TripWorld.CABINET,1,0);
                game.prefs.keys.assign(Bind.MAP,Input.Keys.B);
                key=Input.Keys.B;
                game.play();
                check(game.map.open,"Map key");
                w.survey.explore(w);
                key=Input.Keys.P; game.play();
                key=Input.Keys.R; game.play();
                key=Input.Keys.B; game.play();
                check(game.map.open,"Pin typing closed map");
                key=Input.Keys.ENTER; game.play();
                key=Input.Keys.B; game.play();
                check(!game.map.open,"Map did not close");
                key=-1;
                game.pack.toggleInventory();
                w.bag.cells[0]=TripWorld.GLASS*256+1;
                pattern(game.pack.output(TripWorld.WINDOW));
                button=Input.Buttons.RIGHT; renderAction();
                check(game.pack.listOpen,"Missing shopping list");
                clickPanel(466,315); renderAction(); renderAction();
                check(game.pack.shopping.target==3 && game.pack.shopping.sand(w.bag).total()==2,"Three windows");
                capture("shopping.png");
                button=-1; key=Input.Keys.ESCAPE; renderAction();
                check(!game.pack.listOpen && game.pack.open && w.bag.cells[0]==TripWorld.GLASS*256+1,"List spent staged glass");
                w.bag.cells[0]=0;
                game.pack.toggleInventory();
                game.pack.resetPattern();
                game.prefs.keys.reset();
                w.health=TripWorld.MAX_HEALTH; w.food=TripWorld.FULL;
                key=-1;
            }
            case 1,14 -> key=Input.Keys.E;
            case 2 -> pattern(TripWorld.Recipe.MASON);
            case 3,5,16,22,29,31 -> output();
            case 4 -> pattern(TripWorld.Recipe.PICK);
            case 6 -> w.equip(TripWorld.SOIL);
            case 7 -> { beforePhase=w.grazerPhase; game.accumulator=1.0/60; key=Input.Keys.W; }
            case 8,18,24,33,38 -> key=Input.Keys.ESCAPE;
            case 9,19,20,27,34,35 -> button=Input.Buttons.RIGHT;
            case 10 -> key=Input.Keys.NUM_2;
            case 11,13 -> button=Input.Buttons.MIDDLE;
            case 12 -> { w.bag.take(TripWorld.SOIL,3,w.hand); key=Input.Keys.NUM_2; }
            case 15 -> { w.bag.add(TripWorld.PLANKS,4); pattern(TripWorld.Recipe.TABLE); }
            case 17 -> w.equip(TripWorld.BENCH);
            case 21 -> pattern(TripWorld.Recipe.CHISEL);
            case 23 -> { w.bag.add(TripWorld.SHALE,3); output(); }
            case 25 -> {
                w.equip(FieldBag.CHISEL);
                w.x=104.5; w.z=2.5; w.y=w.height(104,2)+1; game.pitch=-1.52;
                button=Input.Buttons.LEFT;
            }
            case 26 -> { w.x=-16.5; w.z=.5; w.y=7; game.pitch=-1; }
            case 28 -> pattern(TripWorld.Recipe.REPAIR);
            case 30 -> { w.bag.add(TripWorld.PLANKS,2); pattern(TripWorld.Recipe.CRATE); }
            case 32 -> w.equip(TripWorld.BOX);
            case 36 -> { beforePhase=w.grazerPhase; game.accumulator=1.0/60; w.bag.add(TripWorld.PLANKS,3); choose(TripWorld.PLANKS); button=Input.Buttons.RIGHT; renderAction(); click(35,287); }
            case 37 -> { click(35,287); button=Input.Buttons.RIGHT; renderAction(); choose(TripWorld.PLANKS); }
            case 39 -> { key=Input.Keys.Q; w.equip(TripWorld.PLANKS); }
            case 40 -> key=Input.Keys.F;
            case 41 -> key=Input.Keys.E;
            case 42 -> choose(TripWorld.PLANKS);
            case 43 -> click(32,218);
            case 44 -> { w.bag.add(TripWorld.PLANKS,2); choose(TripWorld.PLANKS); }
            case 45 -> click(245,218);
            case 46 -> {
                click(245,218); button=Input.Buttons.RIGHT; renderAction();
                check(w.bag.amount==2 && w.bag.cells[0]==4354,"Grid split");
                click(284,218); button=Input.Buttons.RIGHT;
            }
            case 47 -> click(245,179);
            case 48 -> {
                click(245,218); button=Input.Buttons.RIGHT; renderAction();
                click(284,179);
            }
            case 49 -> output();
            case 51,53 -> output();
            case 50 -> pattern(TripWorld.Recipe.LIGHT); // Torch, no soil or amber.
            case 52 -> {
                w.bag.add(TripWorld.STICK,33);
                w.bag.swap(w.bag.first(TripWorld.STICK),10);
                w.bag.add(TripWorld.AMBER,1);
            }
            case 54 -> { click(252,218); button=Input.Buttons.RIGHT; }
            case 55 -> choose(TripWorld.TORCH);
            case 56 -> { click(187,140); button=-1; }
            case 57 -> click(187,140);
            case 58 -> { click(187,140); button=-1; }
            case 71 -> {
                w.bag.recover();
                game.pack.prefs.settingsPath=folder.resolve("settings.properties");
                int i=game.pack.reveal(w,TripWorld.Recipe.CUT);
                click(468+i%4*39,228-i/4*39);
            }
            case 72 -> click(264,30);
            case 73 -> { click(30,34); button=-1; key=Input.Keys.U; }
            case 74 -> pattern(TripWorld.Recipe.TABLE);
            case 75 -> click(369,261);
            case 76,77 -> click(460,24);
            case 78 -> { click(30,218); button=-1; key=Input.Keys.L; }
            case 79 -> clickPanel(349,259);
            case 80 -> click(30,34);
            case 81 -> click(245,218);
            case 82 -> { click(284,218); button=-1; }
            case 83 -> key=Input.Keys.ESCAPE;
            case 84 -> {
                game.pack.resetPattern(); game.pack.container=null;
                w.bag.copyFrom(new FieldBag());
                w.bag.cells[0]=TripWorld.AMBER*256+7; w.bag.cells[1]=TripWorld.AMBER*256+5;
                key=Input.Keys.SHIFT_LEFT; click(366,203);
            }
            case 85 -> { key=Input.Keys.SHIFT_RIGHT; click(30,218); }
            case 86 -> {
                var box=new TripWorld.Cell(TripWorld.floor(w.x)+2,TripWorld.floor(w.y),TripWorld.floor(w.z));
                w.setTile(box,TripWorld.BOX); w.boxes.put(box,new int[TripWorld.BLOCK_NAMES.length]);
                game.pack.container=box; game.pack.resetPattern();
                w.bag.cells[0]=0;
            }
            case 87 -> { key=Input.Keys.SHIFT_LEFT; click(30,34); }
            case 88 -> { key=Input.Keys.SHIFT_LEFT; click(30,164); }
            case 89 -> { key=Input.Keys.SHIFT_LEFT; click(30,34); }
            case 90 -> { key=Input.Keys.SHIFT_LEFT; click(30,285); }
            case 59 -> key=Input.Keys.ESCAPE;
            case 60 -> {
                w.bag.copyFrom(new FieldBag());
                w.bag.add(17,5); w.bag.kind[9]=17; w.bag.quantity[9]=2;
                click(30,34);
            }
            case 61 -> click(30,34);
            case 62 -> click(30,218);
            case 63,68 -> { click(69,218); button=-1; }
            case 64,65,69,70 -> { click(108,218); button=-1; }
            case 66 -> { w.bag.recover(); w.bag.copyFrom(new FieldBag()); w.bag.add(17,7); click(30,34); }
            case 67 -> { click(30,218); button=Input.Buttons.RIGHT; }
        }
        if (frame==19) { w.x=-12.5; w.y=7; } // Separate the bench from the earlier placed soil.
        if (frame==26) w.x=-12.5;
        if (frame==34) { w.x=-8.5; w.y=7; }
        renderAction();
        switch (frame++) {
            case 0 -> capture("hotbar.png");
            case 1,14,41 -> check(mouseX==Gdx.graphics.getWidth()/2 && mouseY==Gdx.graphics.getHeight()/2,
                "E did not center the pointer");
            case 6 -> {
                check(w.bag.count(TripWorld.MASONRY)==1 && w.bag.first(FieldBag.PICK)>=0 && !w.pick && w.selected==TripWorld.SOIL,"Hand recipes");
                capture("inventory.png");
            }
            case 7 -> check(w.x==-16.5 && w.grazerPhase!=beforePhase,"Pack froze world or leaked movement");
            case 9 -> check(w.bag.count(TripWorld.SOIL)==3,"Placement");
            case 11 -> check(w.selected==TripWorld.SOIL,"Middle-click selection");
            case 13 -> check(w.selected==TripWorld.MASONRY,"Unowned selection");
            case 22 -> { SupplyPreview.check(false); check(game.pack.open && w.chiselUses==-1,"Bench shortage"); capture("workbench.png"); }
            case 23 -> check(w.bag.count(FieldBag.CHISEL)==4 && w.bag.count(TripWorld.SHALE)==1,"Bench output");
            case 25 -> check(w.chiselUses==3 && w.bag.count(TripWorld.VEINSTONE)==1,"Camera harvest");
            case 29 -> check(w.chiselUses==4 && w.bag.count(TripWorld.SHALE)==0,"Repair");
            case 31 -> check(w.bag.count(TripWorld.BOX)==1 && w.bag.count(TripWorld.MASONRY)==0,"Storage recipe");
            case 35 -> check(game.pack.open && w.tile(game.pack.container)==TripWorld.BOX,"Open storage");
            case 36 -> {
                check(w.grazerPhase!=beforePhase,"Storage froze");
                check(w.boxes.get(game.pack.container)[TripWorld.PLANKS]==2,"Deposit half");
                capture("storage.png");
                key=Input.Keys.U; button=-1; renderAction();
                check(game.pack.usesOnly && game.pack.recipes(w).contains(TripWorld.Recipe.TABLE),"Chest uses");
                key=-1; clickPanel(655,26); renderAction();
                check(!game.pack.usesOnly && game.pack.container!=null,"Chest return");
                w.bag.kind[35]=17; w.bag.quantity[35]=5;
                clickPanel(621,194); renderAction();
                check(w.bag.token(35)==0 && w.boxes.get(game.pack.container)[17]==7,"Deposit action");
                w.chest(game.pack.container).put(0,4354);
            }
            case 37 -> check(w.bag.count(TripWorld.PLANKS)==2,"Withdraw half");
            case 39 -> check(w.bag.count(TripWorld.PLANKS)==1 && !w.piles.isEmpty(),"Drop");
            case 40 -> check(w.bag.count(TripWorld.PLANKS)==2 && w.piles.isEmpty(),"Collect");
            case 42 -> check(w.bag.kind[w.hand]==0 && w.bag.amount==2,"Swap into empty reserve");
            case 43 -> check(w.bag.quantity[9]==2 && w.bag.amount==0 && game.pack.tooltip.equals("Planks"),"Stack name only");
            case 44 -> check(w.bag.amount==4 && game.pack.tooltip.equals(""),"Lift four");
            case 45 -> check(w.bag.amount==0 && w.bag.cells[0]==4356,"Left-click did not place stack in grid");
            case 48 -> {
                SupplyPreview.check(true);
                check(w.bag.amount==0 && w.bag.count(TripWorld.BENCH)==0,"Premature craft");
                capture("manual-result.png");
            }
            case 49 -> {
                check(w.bag.count(TripWorld.BENCH)==1 && w.bag.count(TripWorld.PLANKS)==0,"Hand-drawn pattern");
                check(!w.bag.staged(),"Grid inputs remained after craft");
            }
            case 50,51 -> {
                SupplyPreview.check(false,false);
                check(w.bag.count(TripWorld.TORCH)==0,"Short craft granted torch");
            }
            case 52 -> {
                SupplyPreview.check(true,true);
                var costs=TripWorld.Recipe.LIGHT.ingredients(w.bag);
                check(costs.size()==2 && costs.get(0).counts().equals("1/1")
                    && costs.get(1).counts().equals("33/1"),"Split stacks or recipe totals");
                capture("torch-ready.png");
            }
            case 53 -> {
                check(w.bag.count(TripWorld.TORCH)==1 && w.bag.count(TripWorld.STICK)==32,"Torch result");
                SupplyPreview.check(false,true);
                capture("torch-made.png");
            }
            case 54 -> SupplyPreview.check();
            case 55 -> check(w.bag.amount==1 && w.bag.held==TripWorld.TORCH,"Drag start");
            case 56 -> check(w.bag.kind[31]==TripWorld.TORCH && w.bag.amount==0,"Drag release once");
            case 58 -> check(w.bag.kind[31]==0 && w.bag.amount==1,"Click release stays held");
            case 59 -> {
                check(game.pack.open && w.bag.kind[31]==TripWorld.TORCH && w.bag.amount==0,"Cancel before close");
            }
            case 61 -> check(w.bag.amount==7 && w.bag.kind[9]==0,"Double-click collection");
            case 64,69 -> check(w.bag.amount==7 && w.bag.kind[9]==0,"Preview moved items");
            case 65 -> check(w.bag.amount==1 && w.bag.quantity[9]==2 && w.bag.quantity[10]==2 && w.bag.quantity[11]==2,"Even drag");
            case 70 -> {
                check(w.bag.amount==4 && w.bag.quantity[9]==1 && w.bag.quantity[10]==1 && w.bag.quantity[11]==1,"Right drag");
            }
            case 71 -> check(game.pack.recipes(w).get(0)==TripWorld.Recipe.CUT,"Pinned first");
            case 72 -> {
                check(game.pack.recipes(w).equals(java.util.List.of(TripWorld.Recipe.CUT)),"Favorite variant filter");
                var fresh=new PlayerSettings();
                try { fresh.read(WorldLibrary.read(folder.resolve("settings.properties"))); }
                catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
                check(fresh.favorites.equals(java.util.Set.of(TripWorld.Recipe.CUT.id)),"Device preferences");
                capture("favorites.png");
            }
            case 73 -> check(game.pack.usesOnly && game.pack.recipes(w).contains(TripWorld.Recipe.TABLE),"U on planks");
            case 74 -> capture("uses.png");
            case 75 -> check(game.pack.recipes(w).isEmpty(),"Workbench has no direct uses");
            case 76 -> check(game.pack.recipes(w).contains(TripWorld.Recipe.TABLE),"Restore plank uses");
            case 77 -> check(game.pack.favoritesOnly && !game.pack.usesOnly,"Restore favorites");
            case 78 -> check(w.bag.locked(9),"Lock hovered slot");
            case 79 -> {
                check(w.bag.token(9)==4353 && w.bag.token(10)==4354 && w.bag.token(11)==0,"Sort around lock");
            }
            case 83 -> {
                check(game.pack.open && !w.bag.staged() && w.bag.amount==4,"Escape committed or recovered preview");
            }
            case 84 -> check(w.bag.amount==0 && w.bag.cells[0]==514 && w.bag.cells[1]==0 &&
                w.bag.token(9)==TripWorld.MASONRY*256+5,"Shift result");
            case 85 -> check(w.bag.quantity[0]==5 && w.bag.kind[9]==0,"Shift to belt");
            case 87 -> check(w.bag.quantity[9]==5 && w.bag.kind[0]==0,"Chest open to reserve");
            case 88 -> {
                check(w.bag.quantity[0]==5 && w.bag.kind[9]==0,"Chest open to belt");
            }
            case 89 -> check(w.bag.count(TripWorld.MASONRY)==0 &&
                w.chest(game.pack.container).totals[TripWorld.MASONRY]==5,"Direct chest deposit");
            case 90 -> {
                check(w.bag.count(TripWorld.MASONRY)==5 &&
                    w.chest(game.pack.container).totals[TripWorld.MASONRY]==0,"Direct chest retrieval");
                Gdx.app.exit();
            }
        }
    }
    public void dispose() { game.dispose(); }
}
