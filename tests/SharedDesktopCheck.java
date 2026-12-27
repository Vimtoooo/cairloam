import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.BufferUtils;
import java.io.*;
import java.nio.file.Path;
import java.lang.reflect.Proxy;
import java.nio.file.Files;

/** Two JVMs drive normal graphical inputs and inspect the displayed meadow independently. */
public class SharedDesktopCheck extends SharedDesktop {
    private final Path signals;
    private final long deadline = System.nanoTime() + 65_000_000_000L;
    private boolean click, rightClick, back, westSent, eastSent;
    private int amberPixel, inventoryFrames;
    private boolean centered, toggle, sprint, jump, knap, crouch;
    private int step, mouseX, mouseY;

    private final String mode;
    private long stoppedAt;

    SharedDesktopCheck(int port, Path signals, int seat, String mode) {
        super(port, seat);
        this.signals = signals;
        this.mode = mode;
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(640,480);
        config.disableAudio(true);
        config.setIdleFPS(30);
        new Lwjgl3Application(new SharedDesktopCheck(Integer.parseInt(args[0]),Path.of(args[1]),
            Integer.parseInt(args[2]), args[3]),config);
    }

    public void create() {
        super.create();
        if (mode.equals("outward")) prefs.keys.classic=true;
        var original = Gdx.input;
        Gdx.input = (Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "isCursorCatched" -> true;
                case "isButtonPressed" -> !pack.open && (click && args[0].equals(Input.Buttons.LEFT) || rightClick && args[0].equals(Input.Buttons.RIGHT));
                case "isButtonJustPressed" -> click && args[0].equals(Input.Buttons.LEFT)
                    || rightClick && args[0].equals(Input.Buttons.RIGHT);
                case "setCursorPosition" -> { centered = args[0].equals(Gdx.graphics.getWidth()/2)
                    && args[1].equals(Gdx.graphics.getHeight()/2); yield null; }
                case "isKeyJustPressed" -> knap && args[0].equals(Input.Keys.U) || ((inventoryFrames < 2 || toggle) && args[0].equals(Input.Keys.E)) || mode.equals("play") && revision >= 2
                    && args[0].equals(Input.Keys.NUM_1 + player + 2);
                case "isKeyPressed" -> crouch && args[0].equals(Input.Keys.SHIFT_LEFT) || back && args[0].equals(Input.Keys.S)
                    || sprint && (args[0].equals(Input.Keys.W) || args[0].equals(Input.Keys.CONTROL_LEFT))
                    || jump && args[0].equals(Input.Keys.SPACE);
                case "getX" -> mouseX;
                case "getY" -> mouseY;
                case "getDeltaX", "getDeltaY" -> 0;
                default -> method.invoke(original,args);
            });
    }

    @Override void exchange(int keys, Interaction action) throws IOException {
        super.exchange(keys,action);
        while (action==Interaction.MINE && dig.progress>0) {
            if (System.nanoTime()>deadline) throw new AssertionError("Held mining timed out");
            java.util.concurrent.locks.LockSupport.parkNanos(35_000_000);
            super.exchange(keys,action);
        }
    }

    private int terrainPixel() {
        var pixel = BufferUtils.newByteBuffer(4);
        Gdx.gl.glReadPixels(Gdx.graphics.getBackBufferWidth()/2+8, Gdx.graphics.getBackBufferHeight()/2,
            1,1,GL20.GL_RGBA,GL20.GL_UNSIGNED_BYTE,pixel);
        return (pixel.get(0)&255)<<16 | (pixel.get(1)&255)<<8 | pixel.get(2)&255;
    }

    private boolean seen(String event) { return Files.exists(signals.resolve(event)); }
    private void mark(String event) {
        try { Files.writeString(signals.resolve(event),""); }
        catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    private String playerState() {
        return world.x + "/" + world.y + "/" + world.z + "/" + world.hand + "/"
            + java.util.Arrays.toString(world.bag.kind) + "/" + java.util.Arrays.toString(world.bag.quantity);
    }

    private void recordOrCheck(boolean record) {
        var path = signals.resolve("state" + player);
        try {
            if (record) Files.writeString(path, playerState());
            else TripReplay.check(Files.readString(path).equals(playerState()), "Wrong recovered miner: " + playerState());
        } catch (IOException ex) { throw new UncheckedIOException(ex); }
    }

    private void aimAtSoil(int x) {
        double dx = x + .5 - world.x, dz = .5 - world.z;
        yaw = Math.atan2(dz, dx);
        pitch = Math.atan2(-1.61, Math.hypot(dx, dz));
        click = true;
    }

    private void buildAtCamp() {
        var support = world.resources.get(0);
        var target = new TripWorld.Cell(support.x(), support.y()+1, support.z());
        click = rightClick = false;
        if (player == 1 && revision == 0 && seen("camp-ready1") && seen("camp-ready2")) aimAtSoil(-2);
        if (player == 1 && revision == 1) {
            TripReplay.check(world.bag.kind[0] == TripWorld.SOIL && world.bag.quantity[0] == 1,
                "Soil missing from the selected stack");
            double dx = target.x()+.5-world.x, dz = target.z()+.5-world.z;
            yaw = Math.atan2(dz,dx);
            pitch = Math.atan2(-1.61,Math.hypot(dx,dz));
            rightClick = true;
        }
        super.render();
        int pixel = terrainPixel();
        if (revision == 0 && peerPresent && (pixel >> 16) > 180 && (pixel & 255) < 85) {
            amberPixel = pixel;
            if (!seen("camp-ready"+player)) mark("camp-ready"+player);
        }
        if (revision != 2) return;
        TripReplay.check(world.tile(target) == TripWorld.SOIL && world.tile(support) == TripWorld.AMBER
            && world.bag.count(TripWorld.SOIL) == 0 && !world.overlaps(target),
            "Incorrect camp placement or pack");
        int red = pixel >> 16, green = (pixel >> 8) & 255, blue = pixel & 255;
        // Wait for the brown soil face, including on the first frame after rejoining.
        if (pixel == amberPixel || red < 50 || red >= 160 || red <= green || green <= blue) return;
        if (player == 2) { mark(mode.equals("visit") ? "visited" : "built"); Gdx.app.exit(); }
        else if (seen("visited")) Gdx.app.exit();
    }

    private void packClick(int x, int y) {
        float scale = Math.min(Gdx.graphics.getWidth()/820f,Gdx.graphics.getHeight()/470f);
        mouseX = Math.round(Gdx.graphics.getWidth()/2f+(x+(x>=230 ? 188 : 0)-405)*scale);
        mouseY = Math.round(Gdx.graphics.getHeight()/2f-(y-177)*scale);
        click = true;
    }

    private void takeOutput() {
        if (pack.container==null) packClick(366,203); else packClick(400,184);
        super.render();
        TripReplay.check(world.bag.amount>0,"Host did not deliver result to pointer");
        int i=world.bag.first(0);
        packClick(30+i%9*39,i<9 ? 34 : 218-(i/9-1)*39);
    }

    private void recipe(TripWorld.Recipe r) {
        int i=pack.reveal(world,r);
        packClick(457+i%4*39,217-i/4*39);
    }

    private void aim(int x, int y, int z) {
        double dx = x+.5-world.x, dz = z+.5-world.z;
        yaw = Math.atan2(dz,dx);
        pitch = Math.atan2(y+.99-world.y-1.6,Math.hypot(dx,dz));
    }

    private void shareBox() {
        toggle = click = rightClick = false;
        var box = new TripWorld.Cell(-1,7,0);
        if (player == 1) {
            switch (step) {
                case 0 -> { aim(-2,7,-2); rightClick = true; }
                case 1 -> recipe(TripWorld.Recipe.LEGACY_CRATE); // Storage box at the bench
                case 2 -> takeOutput();
                case 3 -> {
                    TripReplay.check(world.bag.kind[1]==TripWorld.BOX && world.bag.count(TripWorld.SOIL)==7,
                        "Storage recipe cost or output");
                    pendingBelt=1;
                }
                case 4 -> toggle = true;
                case 5 -> { aim(-1,6,0); rightClick = true; }
                case 6 -> { aim(-1,7,0); rightClick = true; }
                case 7 -> {
                    TripReplay.check(box.equals(pack.container), "Builder could not open box");
                    if (!seen("box-open")) { super.render(); return; }
                    packClick(35,30);
                    click = false;
                    rightClick = true;
                }
                case 8 -> packClick(35,287);
                default -> {
                    super.render();
                    if (world.tile(box)==0) {
                        TripReplay.check(pack.container==null && pack.open && world.bag.count(TripWorld.SOIL)==3,
                            "Removed box still open or wrong personal inventory");
                        Gdx.app.exit();
                    }
                    return;
                }
            }
        } else {
            switch (step) {
                case 0 -> {
                    if (world.tile(box)!=TripWorld.BOX) { super.render(); return; }
                    aim(-1,7,0);
                    rightClick = true;
                }
                case 1 -> {
                    TripReplay.check(box.equals(pack.container), "Observer could not open box");
                    if (!seen("box-open")) mark("box-open");
                    if (world.boxes.get(box)[TripWorld.SOIL]!=4) { super.render(); return; }
                    packClick(35,287);
                }
                case 2 -> packClick(35,30);
                case 3 -> {
                    TripReplay.check(world.bag.count(TripWorld.SOIL)==4 && world.boxes.get(box)[TripWorld.SOIL]==0,
                        "Observer withdrawal did not empty the box");
                    toggle = true;
                }
                case 4 -> click = true;
            }
        }
        super.render();
        if (player==1 && step==8)
            TripReplay.check(world.boxes.get(box)[TripWorld.SOIL]==4, "Half transfer failed");
        if (player==2 && step==4) {
            TripReplay.check(world.tile(box)==0 && world.bag.count(TripWorld.BOX)==1, "Empty box not recovered");
            Gdx.app.exit();
        }
        step++;
    }

    private void craftAtCamp() {
        toggle = click = rightClick = false;
        var bench = new TripWorld.Cell(-1,7,0);
        if (player == 1) {
            switch (step) {
                case 0,1,2,3 -> { aim(-2,6,step == 3 ? -2 : step); click = true; }
                case 4,7 -> toggle = true;
                case 5 -> recipe(TripWorld.Recipe.TABLE); // Field bench
                case 6 -> takeOutput();
                case 8 -> {
                    TripReplay.check(world.bag.kind[0]==TripWorld.BENCH, "No bench in belt");
                    if (!seen("amber-ready")) { super.render(); return; }
                    aim(-1,6,0);
                    rightClick = true;
                }
                default -> {
                    if (!seen("masonry-made")) { super.render(); return; }
                    TripReplay.check(world.bag.count(TripWorld.MASONRY)==0, "Peer output leaked");
                    aim(-1,7,0);
                    click = true;
                }
            }
        } else {
            switch (step) {
                case 0,1 -> { aim(-step,6,1); click = true; }
                case 2 -> {
                    TripReplay.check(world.bag.count(TripWorld.AMBER)==2, "Missing amber");
                    if (!seen("amber-ready")) mark("amber-ready");
                    if (world.tile(bench)!=TripWorld.BENCH) { super.render(); return; }
                    aim(-1,7,0);
                    rightClick = true;
                }
                case 3 -> {
                    TripReplay.check(pack.open && bench.equals(pack.container), "Could not use peer bench");
                    packClick(30,34);
                }
                case 4 -> {
                    TripReplay.check(world.bag.amount==2,"Lift both amber");
                    packClick(245,140);
                    click=false; rightClick=true;
                }
                case 5 -> {
                    TripReplay.check(world.bag.amount==1 && world.bag.cells[6]==513,"Place one amber");
                    packClick(284,140);
                }
                case 6 -> takeOutput();
                default -> {
                    TripReplay.check(world.bag.count(TripWorld.MASONRY)==1 && world.bag.count(TripWorld.AMBER)==0,
                        "Incorrect masonry result");
                    if (!seen("masonry-made")) mark("masonry-made");
                    super.render();
                    if (world.tile(bench)==0) {
                        TripReplay.check(pack.open && pack.container==null, "Stale bench UI");
                        Gdx.app.exit();
                    }
                    return;
                }
            }
        }
        super.render();
        if (player==2 && step==5) SupplyPreview.check(true);
        if (player==2 && step==6) SupplyPreview.check();
        if (player==1 && step==9) {
            TripReplay.check(world.tile(bench)==0 && world.bag.count(TripWorld.BENCH)==1, "Bench removal failed");
            Gdx.app.exit();
        }
        step++;
    }

    private void travel(boolean east) {
        yaw = east ? 0 : Math.PI;
        pitch = -.15;
        sprint = true;
        jump = world.x > 16;
    }

    private void expedition(boolean returning) {
        toggle = click = rightClick = sprint = jump = knap = false;
        var bench = new TripWorld.Cell(0,7,-2);
        var marker = new TripWorld.Cell(-1,7,0);
        var ridge = terrain.column(102,2);
        var camp = terrain.column(0,0);
        TripReplay.check(world.seed==-3 && world.tile(world.secondFlint)==TripWorld.FLINT, "Wrong map");
        if (returning && step==0 && stoppedAt==0) {
            stoppedAt=System.nanoTime();
            TripReplay.check(world.pickWear==(player==1?1:0) && world.pick==(player==1) && world.tile(world.glassCell)==0
                && world.tile(bench)==TripWorld.BENCH && (player==1 ? world.x>99 : world.x<1)
                && world.bag.count(TripWorld.RIDGEGLASS)==(player==1 ? 1 : 0), "Lost expedition state");
            if (player==2) {
                TripReplay.check(routeHint().contains("X 16"),"Returning player sent to depleted flint");
                if (!seen("camp-resumed")) mark("camp-resumed");
            }
        }
        if (player==2) {
            if (returning) {
                super.render();
                if (world.tile(marker)==TripWorld.TRAIL_MARKER) Gdx.app.exit();
                return;
            }
            if (step==0 && (!peerPresent || peerX<82)) { super.render(); return; }
            switch (step) {
                case 0,1,2,3 -> { aim(1,6,step==3 ? -2 : step); click=true; }
                case 4,7 -> toggle=true;
                case 5 -> recipe(TripWorld.Recipe.TABLE);
                case 6 -> takeOutput();
                case 8 -> { aim(0,6,-2); rightClick=true; }
                default -> {
                    super.render();
                    TripReplay.check(world.tile(bench)==TripWorld.BENCH && !terrain.loaded.containsKey(ridge),
                        "Camp did not stay independent");
                    if (world.tile(world.glassCell)==0) Gdx.app.exit();
                    return;
                }
            }
        } else if (!returning) {
            switch (step) {
                case 0 -> {
                    TripReplay.check(destination(102,2).startsWith("E "), "Wrong outbound bearing");
                    if (world.x<12.5) { travel(true); super.render(); return; }
                }
                case 1 -> { aim(14,6,1); click=true; }
                case 2 -> {
                    TripReplay.check(world.bag.count(TripWorld.FLINT)==1 && routeHint().contains("craft a flint pick"),"Missed flint or pick cue");
                    if (world.x<100.5) { travel(true); super.render(); return; }
                    stoppedAt=System.nanoTime();
                }
                case 3 -> {
                    if (System.nanoTime()-stoppedAt<1_000_000_000L) { super.render(); return; }
                    TripReplay.check(terrain.loaded.containsKey(ridge) && !terrain.loaded.containsKey(camp),
                        "Ridge did not replace camp");
                    TripReplay.check(destination(0,0).startsWith("W ")
                        && destination(14,1).startsWith("W "), "Wrong return bearing");
                    aim(102,14,2);
                    click=true;
                }
                case 4 -> {
                    TripReplay.check(world.tile(world.glassCell)==TripWorld.RIDGEGLASS && !world.pick,
                        "Bare hands harvested ridgeglass");
                    knap=true;
                }
                case 5 -> {
                    TripReplay.check(world.pick && world.bag.count(TripWorld.FLINT)==0,"Pick craft failed");
                    click=true;
                }
                default -> {
                    super.render();
                    TripReplay.check(world.pickWear==1 && world.bag.count(TripWorld.RIDGEGLASS)==1,"Missed ridgeglass at "+world.x);
                    if (world.tile(bench)==TripWorld.BENCH) Gdx.app.exit();
                    return;
                }
            }
        } else {
            switch (step) {
                case 0 -> { if (world.x > -1.25) { travel(false); super.render(); return; } }
                case 1,2 -> { aim(step-2,6,1); click=true; }
                case 3 -> { aim(0,7,-2); rightClick=true; }
                case 4 -> {
                    TripReplay.check(bench.equals(pack.container) && terrain.loaded.containsKey(camp)
                        && !terrain.loaded.containsKey(ridge),"Could not revisit camp");
                    recipe(TripWorld.Recipe.MASON);
                }
                case 5,7 -> takeOutput();
                case 6 -> recipe(pack.output(TripWorld.TRAIL_MARKER)); // Trail marker
                case 8 -> {
                    pendingBelt=world.bag.first(TripWorld.TRAIL_MARKER);
                    TripReplay.check(pendingBelt>=0 && pendingBelt<FieldBag.QUICK && world.bag.kind[0]==FieldBag.PICK,"Marker craft displaced pick");
                    toggle=true;
                }
                case 9 -> { aim(-1,6,0); rightClick=true; }
                default -> {
                    TripReplay.check(world.tile(marker)==TripWorld.TRAIL_MARKER,"Missing marker at camp");
                    Gdx.app.exit();
                    return;
                }
            }
        }
        super.render();
        step++;
    }

    private void characters() {
        yaw=player==1 ? 0 : Math.PI;
        pitch=player==1 ? -.16 : 0;
        if (player==2) {
            crouch=seen("portrait") && !seen("low");
            back=seen("low") && !seen("stride");
            jump=seen("stride") && !seen("air");
            if (seen("air") && !peerAirborne && !seen("dug") && world.y==7 && revision==0) {
                aim(TripWorld.floor(world.x),6,0);
                click=true;
            } else click=false;
            super.render();
            if (seen("dug")) Gdx.app.exit();
            return;
        }
        if (step==1) yaw=Math.PI;
        var wall = new TripWorld.Cell(-1,8,-1);
        if (step==2) world.setTile(wall,TripWorld.SOIL);
        super.render();
        if (seen("dug") && !peerPresent) {
            TripReplay.check(!peer.labelVisible,"Offline nameplate");
            Gdx.app.exit();
        }
        if (!peerPresent) return;
        if (step==0 && peer.labelVisible && Math.abs(peerYaw)>3 && terrain.loaded.size()>20) {
            TripReplay.check(peer.name.equals("Player B"),"Wrong seat label");
            var pix = com.badlogic.gdx.graphics.Pixmap.createFromFrameBuffer(0,0,640,480);
            int stripe=pix.getPixel((int)peer.labelX,(int)peer.labelY+1);
            TripReplay.check((stripe>>>24)>220 && ((stripe>>>16)&255)>140,"Missing nameplate stripe");
            var capture=signals.resolve("miner.png");
            com.badlogic.gdx.graphics.PixmapIO.writePNG(Gdx.files.absolute(capture.toString()),pix,6,true);
            pix.dispose();
            step++;
        } else if (step==1) {
            TripReplay.check(!peer.labelVisible,"Label behind camera");
            step++;
        } else if (step==2) {
            TripReplay.check(!peer.labelVisible,"Label through a solid wall");
            world.setTile(wall,0);
            mark("portrait"); step++;
        } else if (step==3 && peerCrouched && peer.labelVisible) { mark("low"); step++; }
        else if (step==4 && Math.abs(peer.stepAngle)>5) { mark("stride"); step++; }
        else if (step==5 && peerAirborne) { mark("air"); step++; }
        else if (step==6 && peer.swingAngle>10) { mark("dug"); step++; }
    }

    private void lighting() {
        // Each seat sights a different grass block adjacent to x=-1.
        aimAtSoil(player==1 ? -2 : 0);
        click=rightClick=false;
        if (player==1 && revision==0 && seen("dark1") && seen("dark2")) {
            aimAtSoil(-1);
            click=false;
            rightClick=true;
        } else if (player==2 && revision==1 && seen("lit1") && seen("lit2")) {
            aimAtSoil(-1);
        }
        super.render();
        if (click || rightClick || terrain.loaded.size()<12) return;
        int red=terrainPixel()>>16;
        if (revision==0 && !seen("dark"+player)) {
            TripReplay.check(red>25 && red<90,"Expected moonlit grass "+red);
            amberPixel=red;
            mark("dark"+player);
        } else if (revision==1 && !seen("lit"+player)) {
            TripReplay.check(red>amberPixel+60,"Missing torchlight for seat "+player+" "+red);
            mark("lit"+player);
        } else if (revision==2) {
            TripReplay.check(red==amberPixel,"Light remained on seat "+player);
            Gdx.app.exit();
        }
    }

    public void render() {
        if (inventoryFrames < 2) {
            super.render();
            TripReplay.check(centered && pack.open == (inventoryFrames == 0),"Shared inventory pointer");
            inventoryFrames++;
            return;
        }
        if (System.nanoTime() > deadline)
            throw new AssertionError("Player " + player + " timed out at step "+step+" X "+world.x+" revision " + revision);
        if (mode.equals("lighting")) { lighting(); return; }
        if (mode.equals("characters")) { characters(); return; }
        if (mode.equals("outward") || mode.equals("return")) { expedition(mode.equals("return")); return; }
        if (mode.equals("storage")) { shareBox(); return; }
        if (mode.equals("craft")) { craftAtCamp(); return; }
        if (mode.equals("build") || mode.equals("visit")) { buildAtCamp(); return; }
        if (!mode.equals("play")) {
            super.render();
            recordOrCheck(false);
            TripReplay.check(revision == 4 && world.tile(world.resources.get(0)) == 0
                && world.tile(world.resources.get(1)) == 0 && world.tile(new TripWorld.Cell(1,6,0)) == 0
                && world.tile(new TripWorld.Cell(2,6,0)) == 0, "Incomplete recovered terrain");
            mark(mode + player);
            if (seen("restart1") && seen("restart2") || mode.equals("live")) Gdx.app.exit();
            return;
        }
        click = false;
        if (!westSent && seen("ready"+player)) {
            // Freeze each rendered view until both have seen the intact target.
            if (!seen("ready1") || !seen("ready2")) return;
            click = true; westSent = true;
        }
        if (revision == 1 && world.bag.count(TripWorld.AMBER) == 0 && !eastSent && seen("changed1") && seen("changed2")) {
            double dx = .5 - world.x, dz = 1.5 - world.z;
            yaw = Math.atan2(dz, dx);
            pitch = Math.atan2(-1.61, Math.hypot(dx,dz));
            click = true; eastSent = true;
        }
        back = player == 1 && revision >= 2 && world.z > -1.5;
        if (player == 2 && revision == 2 && seen("moved")) aimAtSoil(1);
        if (player == 2 && revision == 3 && !peerPresent) aimAtSoil(2);
        super.render();
        int pixel = terrainPixel();
        if (revision == 0 && peerPresent && (pixel >> 16) > 180 && (pixel & 255) < 85) {
            amberPixel = pixel;
            if (!seen("ready"+player)) mark("ready"+player);
        }
        if (westSent && revision == 1 && !seen("changed"+player) && amberPixel != 0 && pixel != amberPixel) {
            TripReplay.check(world.tile(world.resources.get(0)) == 0 && world.tile(world.resources.get(1)) == TripWorld.AMBER,
                "Wrong seam edit");
            TripReplay.check((pixel >> 16) < 160 && (pixel & 255) < 140, "Unexpected exposed terrain pixel " + pixel);
            TripReplay.check(world.bag.count(TripWorld.AMBER) + peerAmber == 1 && world.bag.count(TripWorld.SOIL) == 0, "Incorrect authoritative awards");
            mark("changed"+player);
        }
        if (revision == 2) {
            TripReplay.check(world.tile(world.resources.get(1)) == 0 && world.bag.count(TripWorld.AMBER) == 1 && peerAmber == 1,
                "Second seam or pack mismatch");
            if (player == 2 && peerZ < -1.35 && world.z == -.5) {
                mark("moved");
            }
        }
        if (player == 1 && revision == 3 && !back && world.hand == 3) {
            if (stoppedAt == 0) stoppedAt = System.nanoTime();
            if (System.nanoTime() - stoppedAt > 500_000_000L) {
                recordOrCheck(true);
                Gdx.app.exit();
            }
        }
        if (player == 2 && revision == 4) {
            TripReplay.check(world.hand == 4 && world.bag.kind[0] == TripWorld.AMBER
                && world.bag.kind[1] == TripWorld.SOIL && world.bag.quantity[1] == 2, "Wrong ordered pack");
            if (!seen("away")) { recordOrCheck(true); mark("away"); }
            if (seen("live1")) Gdx.app.exit();
        }
    }
}
