import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import java.util.concurrent.ThreadLocalRandom;

final class Ambience {
    PlayerSettings prefs=new PlayerSettings();
    private float rainfall,callVolume;
    private long calling=-1;
    private Sound wind, leaves, call, rain, thunder;
    private long played=-1,rumble=-1;
    private float thunderLevel;
    private long breeze, rustle, shower;
    private float scan, delay=4, cover, foliage, targetCover, targetFoliage;

    static float fade(float value,float target,float seconds) {
        return value+(target-value)*(float)-Math.expm1(-seconds/.14);
    }

    private Sound sample(String name) {
        return Gdx.audio.newSound(Gdx.files.classpath("sounds/"+name+".wav"));
    }

    void start() {
        if (Gdx.audio==null) return;
        try {
            wind=sample("wind");
            leaves=sample("leaves");
            call=sample("call");
            rain=sample("rain");
            thunder=sample("thunder");
            shower=rain.loop(0);
            breeze=wind.loop(0);
            rustle=leaves.loop(0);
        } catch (RuntimeException unavailable) { close(); }
    }

    static float night(int tick) {
        double sun=Math.sin((tick/(double)TripWorld.DAY-.25)*2*Math.PI);
        return Math.clamp((float)(-sun*4),0,1);
    }

    static boolean foliageNear(TripWorld w) {
        int x=TripWorld.floor(w.x), y=TripWorld.floor(w.y), z=TripWorld.floor(w.z);
        for (int dx=-3;dx<=3;dx++)
            for (int dz=-3;dz<=3;dz++)
                for (int dy=-1;dy<=6;dy++)
                    if (w.tile(new TripWorld.Cell(x+dx,y+dy,z+dz))==TripWorld.LEAVES) return true;
        return false;
    }

    void update(TripWorld w,float delta) {
        if (wind==null) return;
        if ((scan-=delta)<=0) {
            scan=.5f;
            targetFoliage=foliageNear(w)?1:0;
            targetCover=w.sheltered()?.15f:1;
        }
        cover=fade(cover,w.submerged()?.08f:targetCover,delta);
        foliage=fade(foliage,targetFoliage,delta);
        rainfall=w.rain();
        var s=w.storm;
        if (s.impact!=null && played!=s.struck) {
            double distance=Math.hypot(w.x-s.impact.x(),w.z-s.impact.z());
            long age=w.meadow.ticks-s.struck;
            int lag=3+(int)(distance*1.3);
            if (age>=lag) {
                played=s.struck;
                thunderLevel=(float)(.8/(1+distance/24));
                if (age<lag+20) rumble=thunder.play(thunderLevel*prefs.ambienceGain());
            }
        }
        mixLoops();
        if ((delay-=delta)<=0) {
            callVolume=.12f*night(w.timeOfDay)*cover;
            float gain=callVolume*prefs.ambienceGain();
            calling=-1;
            if (gain>.005f) calling=call.play(gain,ThreadLocalRandom.current().nextFloat(.88f,1.05f),0);
            delay=ThreadLocalRandom.current().nextFloat(9,24);
        }
    }

    private void mixLoops() {
        float gain=cover*prefs.ambienceGain();
        rain.setVolume(shower,.24f*rainfall*gain);
        wind.setVolume(breeze,.1f*gain);
        leaves.setVolume(rustle,.11f*gain*foliage);
    }

    void refreshMix() {
        if (wind==null) return;
        mixLoops();
        if (rumble!=-1) thunder.setVolume(rumble,thunderLevel*prefs.ambienceGain());
        if (calling!=-1) call.setVolume(calling,callVolume*prefs.ambienceGain());
    }

    void close() {
        for (var s : new Sound[]{wind,leaves,call,rain,thunder}) if (s!=null) {
            s.stop();
            s.dispose();
        }
        wind=leaves=call=rain=thunder=null;
    }
}
