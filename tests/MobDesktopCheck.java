import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import java.util.*;

public class MobDesktopCheck extends ApplicationAdapter {
    private static final int W=1100,H=960;
    private static final String[] names={"Reed hare","Tame hare","Reed duck","Terrace goat","Glow moth",
        "Stoneback","Dusk prowler","Moss ram","Orchard bee","Fen otter","Hill yak","Lantern finch",
        "Shale burrower","Thorn spitter","Mire lurker","Vault sentinel","Ashwing","Grower","Smith",
        "Ridge grazer","Rust beetle","Dusk moth","Rock crab","Cave moth","Kilnheart","Bear","Wolf","Deer","Fox","Frog","Eagle","Briar Elder","Copper hen","Belted cow","Yak with panniers","Young hare"};
    private static String folder;
    public static void main(String[] args) {
        folder=args[0];
        var config=new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(W,H);
        config.disableAudio(true);
        config.setTitle("Cairloam | Field guide");
        new Lwjgl3Application(new MobDesktopCheck(),config);
    }

    private static long state(MobRig rig) {
        long hash=0;
        for(var node:rig.model.nodes) if(!node.id.equals("body"))
            hash=31*hash+Arrays.hashCode(node.globalTransform.val);
        return hash;
    }

    private static void orbit(Map<MobSkin,MobRig> rigs) {
        var fixture=new com.badlogic.gdx.utils.JsonReader().parse(MobDesktopCheck.class.getResourceAsStream("/m1-trip.json"));
        var world=new TripWorld(fixture,41027,TripWorld.CURRENT);
        world.x=world.z=5.5;
        for(int x=3;x<=7;x++) for(int z=3;z<=7;z++)
            world.setTile(new TripWorld.Cell(x,31,z),TripWorld.STONE);
        for(int y=-10;y<=-8;y++) world.setTile(new TripWorld.Cell(5,y,5),0);
        var terrain=new TripTerrain(world,0);
        terrain.stream();
        var sky=new ExpeditionSky();
        var batch=sky.models(terrain);
        var goat=rigs.get(MobSkin.GOAT);
        int width=Gdx.graphics.getBackBufferWidth(), height=Gdx.graphics.getBackBufferHeight();
        Gdx.gl.glClearColor(.35f,.55f,.75f,1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        for(int row=0;row<2;row++) {
            goat.pose(row==0?26:77,0,0,false);
            goat.model.transform.setToTranslation(5.5f,32,5.5f);
            for(int i=0;i<4;i++) {
                double angle=i*Math.PI*.5;
                var camera=new OrthographicCamera(2.1f,4.2f*height/width);
                camera.position.set(5.5f+(float)Math.sin(angle)*4,33,5.5f+(float)Math.cos(angle)*4);
                camera.lookAt(5.5f,32.6f,5.5f);
                camera.update();
                Gdx.gl.glViewport(i*width/4,(1-row)*height/2,width/4,height/2);
                batch.begin(camera);
                batch.render(goat.model);
                batch.end();
            }
        }
        Gdx.gl.glViewport(0,0,width,height);
        var image=Pixmap.createFromFrameBuffer(0,0,width,height);
        PixmapIO.writePNG(new FileHandle(folder+"/orbit.png"),image,-1,true);
        // Sample the two broad flanks away from the head and legs.
        for(int x:new int[]{width/8,5*width/8}) {
            int high=image.getPixel(x,3*height/4)>>>24;
            int low=image.getPixel(x,height/4)>>>24;
            if(high<80 || low<80) throw new AssertionError("Dark goat flank "+high+"/"+low);
        }
        image.dispose();
        batch.dispose();
        sky.dispose();

        var parts=new com.badlogic.gdx.utils.Array<Renderable>();
        var pool=new com.badlogic.gdx.utils.Pool<Renderable>() {
            protected Renderable newObject() { return new Renderable(); }
        };
        for(var entry:rigs.entrySet()) for(int frame:new int[]{26,77}) {
            var rig=entry.getValue();
            rig.pose(frame,1,0,true);
            // Queue the same rig twice before reading either set of parts.
            rig.model.transform.setToTranslation(5.5f,32,5.5f);
            rig.model.getRenderables(parts,pool);
            int split=parts.size;
            rig.model.transform.setToTranslation(5.5f,-10,5.5f);
            rig.model.getRenderables(parts,pool);
            for(int i=0;i<parts.size;i++) {
                var part=parts.get(i);
                int light=terrain.modelLight(part);
                if(i<split?light!=0:light!=BlockLight.RANGE*BlockLight.RADIX)
                    throw new AssertionError(entry.getKey()+" "+frame+" "+part.meshPart.id+" light "+light);
            }
            pool.freeAll(parts);
            parts.clear();
        }
        terrain.dispose();
    }

    public void create() {
        var rigs=new EnumMap<MobSkin,MobRig>(MobSkin.class);
        var hashes=new HashSet<Integer>();
        for(var skin:MobSkin.values()) {
            int hash=1;
            for(int y=0;y<32;y++) for(int x=0;x<32;x++) hash=hash*31+skin.pixel(x,y);
            if(!hashes.add(hash)) throw new AssertionError("Repeated coat "+skin);
            var rig=new MobRig(skin);
            rigs.put(skin,rig);
            rig.pose(1,0,0,false);
            long start=state(rig);
            rig.pose(17,0,0,false);
            if(start==state(rig)) throw new AssertionError("Frozen "+skin);
            rig.pose(1,0,0,false);
            if(start!=state(rig)) throw new AssertionError("Pose leak "+skin);
        }
        orbit(rigs);
        var yak=rigs.get(MobSkin.YAK);
        var pack=yak.model.getNode("pack").parts.first();
        for(boolean fitted:new boolean[]{false,true,false}) {
            yak.pose(9,0,0,fitted);
            if(pack.enabled!=fitted) throw new AssertionError("Panniers");
        }
        for(var role:new MobSkin[]{MobSkin.GROWER,MobSkin.SMITH}) {
            var resident=rigs.get(role);
            resident.pose(9,0,0,false);
            if(!resident.model.getNode("step1").rotation.isIdentity()) throw new AssertionError("Idle gait");
            resident.pose(9,1,0,false);
            if(resident.model.getNode("step1").rotation.isIdentity()) throw new AssertionError("Missing stride");
        }
        for(int kind=Encounters.BURROW;kind<=Encounters.WING;kind++) {
            var enemy=rigs.get(MeadowView3D.targetSkin(kind));
            enemy.pose(4,0,0,false);
            long idle=state(enemy);
            enemy.pose(4,0,1,false);
            if(idle==state(enemy)) throw new AssertionError("Missing warning "+kind);
        }
        var models=new ModelBatch();
        var env=new Environment();
        env.set(new ColorAttribute(ColorAttribute.AmbientLight,.68f,.68f,.72f,1));
        env.add(new com.badlogic.gdx.graphics.g3d.environment.DirectionalLight().set(.55f,.55f,.5f,-.6f,-1,-.22f));
        var labels=new SpriteBatch();
        var font=new BitmapFont();
        var layout=new GlyphLayout();
        int w=Gdx.graphics.getBackBufferWidth(),h=Gdx.graphics.getBackBufferHeight();
        int[] pixels=new int[names.length];
        for(int frame=0;frame<2;frame++) {
            Gdx.gl.glClearColor(.09f,.15f,.18f,1);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
            for(int i=0;i<names.length;i++) {
                boolean fitted=i==names.length-2, young=i==names.length-1;
                var skin=fitted?MobSkin.YAK:young?MobSkin.TAME:MobSkin.values()[i];
                var rig=rigs.get(skin);
                boolean attack=switch(skin) {
                    case BURROW,THORN,MIRE,SENTINEL,WING,STONE,CRAB,KILN,PROWLER -> true;
                    default -> false;
                };
                rig.pose(frame==0?2:15,1,attack?frame:0,fitted);
                float size=switch(skin) {
                    case ELDER,EAGLE -> 3f;
                    case KILN -> 3.5f;
                    case GROWER,SMITH,SENTINEL,WING -> 2.38f;
                    case HARE,TAME,DUCK,BEE -> 1.36f;
                    default -> 1.92f;
                };
                float center=switch(skin) {
                    case KILN,GROWER,SMITH,SENTINEL -> .85f;
                    case CAVE_MOTH,MOTH,GLOW,BEE,BEETLE -> 0;
                    case OTTER,BURROW,MIRE,FINCH,WING,DUCK -> .28f;
                    default -> .5f;
                };
                var camera=new OrthographicCamera(size,size);
                camera.position.set(7,4.8f,10);
                camera.lookAt(0,0,0);
                camera.update();
                rig.model.transform.setToTranslation(0,-center,0);
                if(young) rig.model.transform.setToTranslation(0,-.25f,0).scale(.57f,.57f,.57f);
                if(skin==MobSkin.RAM && frame==1) rig.model.transform.scale(1,.84f,.8f);
                Gdx.gl.glViewport(i%6*w/6,(5-i/6)*h/6+h/32,w/6,h*8/58);
                models.begin(camera);
                models.render(rig.model,env);
                models.end();
            }
            Gdx.gl.glViewport(0,0,w,h);
            labels.begin();
            for(int i=0;i<names.length;i++) {
                layout.setText(font,names[i]);
                font.draw(labels,layout,(i%6+.5f)*W/6-layout.width/2,(5-i/6)*H/6+27);
            }
            labels.end();
            var image=Pixmap.createFromFrameBuffer(0,0,w,h);
            PixmapIO.writePNG(new FileHandle(folder+"/mobs-"+frame+".png"),image,-1,true);
            for(int i=0;i<names.length;i++) {
                int hash=0;
                for(int x=i%6*w/6;x<(i%6+1)*w/6;x++)
                    for(int y=(5-i/6)*h/6;y<(6-i/6)*h/6;y++) hash=31*hash+image.getPixel(x,y);
                if(frame==1 && pixels[i]==hash) throw new AssertionError("Static render "+names[i]);
                pixels[i]=hash;
            }
            image.dispose();
        }
        font.dispose(); labels.dispose(); models.dispose();
        for(var rig:rigs.values()) rig.dispose();
        System.out.println("Mob gallery passed, "+hashes.size()+" distinct skins");
        Gdx.app.exit();
    }
}
