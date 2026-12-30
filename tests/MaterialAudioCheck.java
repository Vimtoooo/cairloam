import com.badlogic.gdx.utils.JsonReader;
import java.io.*;
import java.util.*;

public class MaterialAudioCheck {
    static void require(boolean ok) { if (!ok) throw new AssertionError(); }

    public static void main(String[] args) throws Exception {
        var fixture=new JsonReader().parse(MaterialAudioCheck.class.getResourceAsStream("/m1-trip.json"));
        var audio=new MaterialAudio();
        int last=audio.variation("soil-step");
        for (int i=0;i<128;i++) {
            audio.variation("stone-place");
            int next=audio.variation("soil-step");
            require(next>=0 && next<3 && next!=last);
            last=next;
        }
        float fade=Ambience.fade(1,.15f,.05f);
        require(fade<1 && fade>.15f && Ambience.fade(fade,1,.05f)>fade);
        require(Math.abs(Ambience.fade(fade,.15f,.05f)-Ambience.fade(1,.15f,.1f))<.0001);
        audio.load(); // headless
        var events=new ArrayList<String>();
        audio.sink=(key,gain)->events.add(key);
        for (String family : List.of("soil","stone","wood"))
            for (String action : List.of("step","break","place"))
                for (int i=0;i<3;i++)
                    require(MaterialAudioCheck.class.getResource("/sounds/"+family+"-"+action+i+".wav")!=null);
        var w=new TripWorld(fixture,41027,2);
        var mixer=new MaterialAudio();
        var gains=new ArrayList<Float>();
        mixer.sink=(key,gain)->gains.add(gain);
        var settings=new Properties();
        settings.setProperty("masterVolume","50");
        settings.setProperty("effectsVolume","40");
        settings.setProperty("ambienceVolume","0");
        settings.setProperty("fieldOfView","Infinity");
        require(mixer.prefs.read(settings).contains("Invalid field of view"));
        require(mixer.prefs.fieldOfView()==70 && mixer.prefs.ambienceGain()==0);
        mixer.step(2,new TripWorld.Step(1,TripWorld.SOIL,w.x,w.y,w.z,false),w,true);
        require(gains.size()==1 && Math.abs(gains.getFirst()-.068f)<.00001);
        settings.setProperty("masterVolume","0");
        settings.setProperty("ambienceVolume","NaN");
        require(mixer.prefs.read(settings).contains("Invalid ambience volume"));
        require(mixer.prefs.ambienceGain()==0 && mixer.prefs.value(PlayerSettings.Option.AMBIENCE)==100);
        mixer.step(2,new TripWorld.Step(2,TripWorld.SOIL,w.x,w.y,w.z,false),w,true);
        mixer.prefs.reset(PlayerSettings.Group.AUDIO);
        mixer.step(2,new TripWorld.Step(2,TripWorld.SOIL,w.x,w.y,w.z,false),w,true);
        require(gains.size()==1 && mixer.prefs.ambienceGain()==1 && mixer.prefs.effectsGain()==1);
        w.x=-10.5; w.y=8; w.z=.5;
        for (int x=-11;x<=4;x++) w.setTile(new TripWorld.Cell(x,7,0),TripWorld.SOIL);
        for (int i=0;i<120;i++) {
            w.playerStep(1,0,0,i>=60,false,false);
            audio.step(1,w.stepSound,w,true);
            if (i==59) require(events.size()==2);
        }
        require(events.equals(Collections.nCopies(6,"soil-step")));
        w.setTile(new TripWorld.Cell(3,8,0),TripWorld.STONE);
        w.stride=0;
        for (int i=0;i<60;i++) w.playerStep(1,0,0,false,false,false);
        for (int i=0;i<60;i++) w.playerStep(0,0,0,false,false,false);
        for (int i=0;i<25;i++) w.playerStep(-1,0,0,false,false,i==0);
        require(w.stepSound.number()==6);
        var data=new ByteArrayOutputStream();
        MaterialAudio.write(new DataOutputStream(data),w.stepSound);
        require(MaterialAudio.read(new DataInputStream(new ByteArrayInputStream(data.toByteArray()))).equals(w.stepSound));
        events.clear();
        audio.step(2,w.stepSound,w,false);
        audio.step(2,w.stepSound,w,true);
        audio.step(2,new TripWorld.Step(7,TripWorld.STONE,w.x+16,w.y,w.z,false),w,true);
        audio.step(2,new TripWorld.Step(8,TripWorld.PLANKS,w.x+5,w.y,w.z,true),w,true);
        var cell=new TripWorld.Cell(0,7,0);
        audio.edit(cell,0,TripWorld.STONE,w);
        audio.edit(cell,TripWorld.STONE,0,w);
        audio.edit(cell,0,0,w);
        audio.edit(cell,TripWorld.AMBER,0,w);
        require(events.equals(List.of("wood-step","stone-place","stone-break")));
        require(Ambience.night(0)==1 && Ambience.night(TripWorld.MORNING)==0);
        require(Ambience.night(19*TripWorld.HOUR)>Ambience.night(18*TripWorld.HOUR));
        require(Ambience.night(5*TripWorld.HOUR)>Ambience.night(6*TripWorld.HOUR));
        require(!Ambience.foliageNear(w));
        var above=new TripWorld.Cell(TripWorld.floor(w.x),TripWorld.floor(w.y)+3,TripWorld.floor(w.z));
        w.setTile(above,TripWorld.LEAVES);
        require(Ambience.foliageNear(w) && !w.sheltered());
        w.setTile(above,TripWorld.STONE);
        require(!Ambience.foliageNear(w) && w.sheltered());
        var dig=new Dig();
        dig.hold(w,cell,TripWorld.SOIL,0);
        require(dig.hold(w,cell,TripWorld.SOIL,250_000_000)<1);
        require(dig.hold(w,above,TripWorld.SOIL,310_000_000)<.01);
        dig.cancel();
        require(dig.hold(w,above,TripWorld.SOIL,500_000_000)<.01);
        require(dig.hold(w,above,TripWorld.SOIL,800_000_000)==1);
        require(dig.hold(w,above,TripWorld.SOIL,1_200_000_000)<.01);
        w.setTile(above,TripWorld.STONE);
        require(dig.blocked(w,above) && dig.progress==0 && dig.hint.contains("pick"));
        w.pick=true;
        require(!dig.blocked(w,above) && dig.hint.isEmpty());
        require(dig.hold(w,above,TripWorld.STONE,1_500_000_000)<.01);
        require(dig.hold(w,above,TripWorld.STONE,1_750_000_000)<.5);
        require(dig.hold(w,above,TripWorld.STONE,2_000_000_000)<1);
        require(dig.hold(w,above,TripWorld.STONE,2_300_000_000L)==1);
        require(w.miningMillis(TripWorld.RIDGEGLASS)==1000 && w.miningMillis(TripWorld.COPPER)==800);
        require(!w.miningHint(TripWorld.COBALT).isEmpty());
        w.copperPick=true;
        require(w.miningMillis(TripWorld.RIDGEGLASS)==650 && w.miningMillis(TripWorld.COBALT)==800);
        require(w.miningMillis(TripWorld.COPPER)==500 && w.miningMillis(TripWorld.SHALE)==500);
        require(w.miningMillis(TripWorld.SOIL)==300 && w.miningMillis(TripWorld.WOOD)==500);
        require(dig.hold(w,above,TripWorld.STONE,2_400_000_000L)<.01);
        require(dig.hold(w,above,TripWorld.STONE,2_650_000_000L)==.5f);
        require(dig.hold(w,above,TripWorld.STONE,2_900_000_000L)==1);
        var lake=new TripWorld(fixture,41027,TripWorld.WATERWAYS);
        require(lake.water(15,6,-32) && lake.water(16,6,-32));
        require(!new TripWorld(fixture,41027,8).water(16,6,-32));
        int river=16;
        while (river<44 && !lake.water(16,6,river)) river++;
        require(river<44);
        lake.x=16.5; lake.z=river+.5; lake.y=6;
        lake.playerStep(0,0,0,false,false,false);
        require(lake.x>16.5 && lake.stepSound.number()==0);
        int bank=-32;
        while (lake.water(16,6,bank)) bank++;
        var channel=new TripWorld.Cell(16,6,bank);
        var lower=new TripWorld.Cell(16,5,bank);
        lake.setTile(channel,0);
        lake.setTile(lower,0);
        require(lake.water(16,5,bank));
        lake.setTile(channel,TripWorld.SOIL);
        require(!lake.water(16,5,bank));
        lake.x=16.5; lake.y=4; lake.z=-31.5;
        int jumps=0;
        for(int i=0;i<180;i++) {
            boolean wet=lake.swimming();
            lake.playerStep(0,0,0,false,false,true);
            if(wet && !lake.swimming()) jumps++;
        }
        require(jumps==1 && lake.swimming() && !lake.submerged());
        double top=lake.y;
        for(int i=0;i<30;i++) lake.playerStep(0,0,0,false,false,false);
        require(top-lake.y>.2 && top-lake.y<.3 && lake.stepSound.number()==0);
        for(int i=0;i<20;i++) lake.playerStep(0,0,0,false,false,true);
        require(!lake.swimming());
        for (int i=0;i<110;i++) lake.playerStep(0,0,0,false,true,false);
        require(lake.submerged() && lake.y>=4);
        var lintel=new TripWorld.Cell(16,8,bank);
        lake.setTile(lintel,TripWorld.STONE);
        for (int i=0;i<260;i++) lake.playerStep(1,0,Math.PI/2,false,false,true);
        require(lake.z<bank && lake.y<7 && !lake.blocked(lake.x,lake.y,lake.z));
        lake.setTile(lintel,0);
        for (int i=0;i<260 && lake.z<bank+.5;i++) lake.playerStep(1,0,Math.PI/2,false,false,true);
        for (int i=0;i<60;i++) lake.playerStep(0,0,0,false,false,false);
        require(!lake.swimming() && lake.y==7 && lake.z>bank && lake.verticalSpeed==0);
        var rain=new TripWorld(fixture,41027,TripWorld.CURRENT);
        var guest=new TripWorld(fixture,41027,TripWorld.CURRENT);
        require(rain.rain()==0);
        rain.timeOfDay=guest.timeOfDay=12*TripWorld.HOUR+Math.floorMod(rain.seed,3*TripWorld.HOUR);
        require(rain.rain()==1 && guest.rain()==rain.rain());
        rain.x=guest.x=-10.5;
        rain.z=guest.z=.5;
        for (int i=-11;i<=0;i++) guest.setTile(new TripWorld.Cell(i,10,0),TripWorld.STONE);
        for (int i=0;i<60;i++) {
            rain.playerStep(1,0,0,true,false,false);
            guest.playerStep(1,0,0,true,false,false);
        }
        require(Math.abs(guest.x-rain.x-1.5)<1e-6);
        require(guest.foodLabel().contains("Sheltered") && rain.foodLabel().contains("Rain slows sprint"));
        require(guest.hungerTicks==rain.hungerTicks && rain.hungerTicks==60);
        rain.timeOfDay+=2*TripWorld.HOUR;
        require(rain.rain()==0);
        audio.close();
        System.out.println("Materials, gait, snapshot baseline, canopy, mining, flow, swimming and rain passed.");
    }
}
