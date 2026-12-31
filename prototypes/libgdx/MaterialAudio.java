import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import java.io.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** One listener per desktop world. No audio resources on the simulation host. */
final class MaterialAudio {
    PlayerSettings prefs=new PlayerSettings();
    interface Sink { void play(String key, float volume); }
    Sink sink=this::play;
    private final Map<String,Sound[]> samples=new HashMap<>();
    private final Map<String,Integer> previous=new HashMap<>();
    private final long[] heard=new long[3];

    void load() {
        if (Gdx.audio==null) return;
        try {
            samples.put("pier-bell",new Sound[]{Gdx.audio.newSound(Gdx.files.classpath("sounds/pier-bell.wav"))});
            for (String material : List.of("soil","stone","wood"))
                for (String action : List.of("step","break","place")) {
                    String key=material+"-"+action;
                    Sound[] variants=new Sound[3];
                    samples.put(key,variants);
                    for (int i=0;i<3;i++)
                        variants[i]=Gdx.audio.newSound(Gdx.files.classpath("sounds/"+key+i+".wav"));
                }
        } catch (RuntimeException unavailable) {
            close();
            Gdx.app.log("Audio","Material sounds unavailable");
        }
    }

    int variation(String key) {
        int last=previous.getOrDefault(key,-1);
        var rng=ThreadLocalRandom.current();
        int next=last<0 ? rng.nextInt(3) : (last+1+rng.nextInt(2))%3;
        previous.put(key,next);
        return next;
    }

    private void play(String key,float volume) {
        var variants=samples.get(key);
        if (variants==null) return;
        var rng=ThreadLocalRandom.current();
        variants[variants.length==1?0:variation(key)].play(volume*rng.nextFloat(.93f,1f),rng.nextFloat(.96f,1.04f),0);
    }

    private boolean charging;
    private long nextCall;
    private long heardBite=-1,heardThrough=-1;
    void arrivals(TripWorld w) {
        long now=w.meadow.ticks;
        if(heardThrough>=0 && now>heardThrough) for(var e:w.meadow.freight.rails.entrySet()) {
            var t=e.getValue();
            if(!t.bell || t.arrival<=heardThrough || t.arrival>now) continue;
            var c=e.getKey();
            float volume=(float)Math.max(0,1-Math.hypot(w.x-c.x()-.5,w.z-c.z()-.5)/48);
            if(volume>0 && prefs.effectsGain()>0) sink.play("pier-bell",volume*prefs.effectsGain());
        }
        heardThrough=now;
    }
    record Echo(String key,float gain,long due) {}
    final ArrayDeque<Echo> echoes=new ArrayDeque<>();
    void echoes(TripWorld w) {
        while(!echoes.isEmpty() && echoes.peek().due<=w.meadow.ticks) {
            var echo=echoes.remove();
            if(w.y<0 && prefs.effectsGain()>0) sink.play(echo.key,echo.gain*prefs.effectsGain());
        }
    }
    void warning(TripWorld world) {
        echoes(world);
        arrivals(world);
        if(world.fishing.dipping(world) && heardBite!=world.fishing.bite) {
            heardBite=world.fishing.bite;
            if(samples.containsKey("wood-place") && prefs.effectsGain()>0)
                samples.get("wood-place")[1].play(.65f*prefs.effectsGain(),1.8f,0);
        }
        var pasture=world.meadow.frontier.pasture;
        if (pasture!=null && pasture.dusk(world) && world.meadow.ticks>=nextCall &&
            StageE.distance(world,pasture.entry)<144 && prefs.effectsGain()>0 && samples.containsKey("wood-step")) {
            samples.get("wood-step")[0].play(.35f*prefs.effectsGain(),2f,0);
            nextCall=world.meadow.ticks+180;
        }
        boolean active=false;
        var encounters=world.meadow.frontier.encounters;
        if (encounters!=null) for (var mob:encounters.mobs)
            if (mob.timer>15 && mob.distance(world)<10) active=true;
        for (var a:world.stage.land.wildlife.actors)
            if (a.charge>30 && a.range(world)<9) active=true;
        if (active && !charging && prefs.effectsGain()>0 && samples.containsKey("stone-break")) {
            var sounds=samples.get("stone-break");
            sounds[variation("stone-break")].play(.8f*prefs.effectsGain(),.55f,0);
        }
        charging=active;
    }

    void refreshMix() {
        if (prefs.effectsGain()==0)
            for (var variants:samples.values()) for (Sound sound:variants) sound.stop();
    }

    void close() {
        for (var variants : samples.values())
            for (Sound sound : variants) if (sound!=null) {
                sound.stop();
                sound.dispose();
            }
        previous.clear();
        samples.clear();
    }

    private void emit(int kind,String action,double x,double y,double z,float gain,TripWorld listener) {
        float effects=prefs.effectsGain();
        if (gain==0 || effects==0) return;
        String family=switch (kind) {
            case TripWorld.SOIL,TripWorld.CLAY,TripWorld.SAND,TripWorld.LEAVES -> "soil";
            case TripWorld.STONE,TripWorld.SLATE,TripWorld.SHALE,TripWorld.BASALT,TripWorld.TILE,
                TripWorld.MASONRY,TripWorld.GLASS,TripWorld.STAIRS,TripWorld.SLAB -> "stone";
            case TripWorld.WOOD,TripWorld.PLANKS,TripWorld.FENCE,TripWorld.DOOR -> "wood";
            default -> null;
        };
        if (family==null) return;
        double distance=Math.hypot(Math.hypot(x-listener.x,z-listener.z),y-listener.y);
        if(distance<16) {
            String key=family+"-"+action;
            float volume=gain*(float)(1-distance/16);
            // Store the unscaled reflection so playback uses the current gain once.
            sink.play(key,volume*effects);
            if(listener.y<0 && y<0 && echoes.size()<12)
                echoes.add(new Echo(key,volume*.32f,listener.meadow.ticks+9));
        }
    }

    void step(int seat,TripWorld.Step step,TripWorld listener,boolean live) {
        if (step.number()<=heard[seat]) return;
        heard[seat]=step.number();
        if (!live) return;
        int surface=switch(step.material()) {
            case TripWorld.WOOL -> TripWorld.SOIL;
            case TripWorld.PINE,TripWorld.WILLOW,TripWorld.ROSE_PANEL,TripWorld.RUSH_PANEL -> TripWorld.WOOD;
            case TripWorld.FISSURE,TripWorld.CRYSTAL,TripWorld.AMBER,TripWorld.FLINT,TripWorld.COPPER,
                TripWorld.COBALT,TripWorld.VEINSTONE,TripWorld.RIDGEGLASS -> TripWorld.STONE;
            default -> step.material();
        };
        emit(surface,"step",step.x(),step.y(),step.z(),step.quiet()?.13f:.34f,listener);
    }

    void edit(TripWorld.Cell cell,int before,int after,TripWorld listener) {
        if (before==after) return;
        emit(after==0?before:after,after==0?"break":"place",
             cell.x()+.5,cell.y()+.5,cell.z()+.5,.62f,listener);
    }

    static void write(DataOutput out,TripWorld.Step step) throws IOException {
        out.writeLong(step.number());
        out.writeByte(step.material());
        out.writeDouble(step.x());
        out.writeDouble(step.y());
        out.writeDouble(step.z());
        out.writeBoolean(step.quiet());
    }

    static TripWorld.Step read(DataInput in) throws IOException {
        return new TripWorld.Step(in.readLong(),in.readUnsignedByte(),in.readDouble(),
                                  in.readDouble(),in.readDouble(),in.readBoolean());
    }
}
