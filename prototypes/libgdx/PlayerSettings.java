import java.util.*;

/** Preferences belong to this desktop, independently of the world and the host. */
final class PlayerSettings {
    enum Group {
        VIDEO("Video"), AUDIO("Audio"), CONTROLS("Controls"), ACCESSIBILITY("Accessibility"), INTERFACE("Interface");
        final String label;
        Group(String label) { this.label=label; }
    }

    enum Option {
        FULLSCREEN(Group.VIDEO,"fullscreen","Display",false),
        FOV(Group.VIDEO,"fieldOfView","Field of view",70,50,110,5),
        MASTER(Group.AUDIO,"masterVolume","Master volume",100,0,100,10),
        EFFECTS(Group.AUDIO,"effectsVolume","Effects volume",100,0,100,10),
        AMBIENCE(Group.AUDIO,"ambienceVolume","Ambience volume",100,0,100,10),
        SENSITIVITY(Group.CONTROLS,"lookScale","Mouse sensitivity",1,.5,2,.25),
        INVERT(Group.CONTROLS,"invertY","Invert Y",false),
        BOB(Group.ACCESSIBILITY,"handBob","Hand bobbing",true),
        FLASH(Group.ACCESSIBILITY,"lightningFlash","Lightning flash",40,0,100,10),
        PARTICLES(Group.VIDEO,"weatherParticles","Weather particles",true),
        REDUCED(Group.ACCESSIBILITY,"reducedMotion","Reduced motion",false),
        ICON_SIZE(Group.INTERFACE,"iconSize","Survival icon size",100,100,150,25),
        HEALTH_NUMBER(Group.INTERFACE,"healthNumber","Numeric health",false),
        FOOD_NUMBER(Group.INTERFACE,"foodNumber","Numeric food",false),
        CROSSHAIR(Group.INTERFACE,"crosshair","Crosshair",true),
        COORDINATES(Group.INTERFACE,"coordinates","Coordinates",true),
        JOURNAL(Group.INTERFACE,"journalAlerts","Journal alerts",true),
        HINTS(Group.INTERFACE,"gameplayHints","Gameplay hints",true),
        REMINDERS(Group.INTERFACE,"controlReminders","Control reminders",true);

        final Group group;
        final String key,label;
        final double initial,min,max,step;

        Option(Group group,String key,String label,boolean initial) {
            this(group,key,label,initial?1:0,0,1,0);
        }

        Option(Group group,String key,String label,double initial,double min,double max,double step) {
            this.group=group;
            this.key=key;
            this.label=label;
            this.initial=initial;
            this.min=min;
            this.max=max;
            this.step=step;
        }

        double parse(String value) {
            if (step==0) {
                if ("true".equalsIgnoreCase(value)) return 1;
                if ("false".equalsIgnoreCase(value)) return 0;
                throw new IllegalArgumentException();
            }
            double number=Double.parseDouble(value);
            if (!Double.isFinite(number)) throw new IllegalArgumentException();
            if (this==ICON_SIZE && number!=100 && number!=125 && number!=150) throw new IllegalArgumentException();
            return Math.clamp(number,min,max);
        }
    }

    private final EnumMap<Option,Double> values=new EnumMap<>(Option.class);
    double value(Option option) { return values.getOrDefault(option,option.initial); }
    boolean enabled(Option option) { return value(option)!=0; }
    double sensitivity() { return .002*value(Option.SENSITIVITY); }

    float effectsGain() { return (float)(value(Option.MASTER)*value(Option.EFFECTS)/10000); }
    float ambienceGain() { return (float)(value(Option.MASTER)*value(Option.AMBIENCE)/10000); }
    double verticalSensitivity() { return enabled(Option.INVERT)?-sensitivity():sensitivity(); }
    float fieldOfView() { return (float)value(Option.FOV); }
    boolean bobbing() { return enabled(Option.BOB) && !enabled(Option.REDUCED); }
    float swingScale() { return enabled(Option.REDUCED)?.25f:1; }

    void volume(Option option,int percent) {
        if (option.group!=Group.AUDIO) throw new IllegalArgumentException("Expected audio option");
        values.put(option,(double)Math.clamp(percent,0,100));
    }

    void adjust(Option option,int direction) {
        double next=option.step==0 ? 1-value(option) : value(option)+direction*option.step;
        values.put(option,Math.clamp(next,option.min,option.max));
    }

    final KeyBindings keys=new KeyBindings();
    void reset(Group group) {
        if (group==Group.CONTROLS) keys.reset();
        values.keySet().removeIf(option->option.group==group);
    }

    final Set<String> favorites=new TreeSet<>();
    java.nio.file.Path settingsPath;

    String read(Properties props) {
        favorites.clear();
        for (String key:props.getProperty("recipePins","").split(","))
            if (key.matches("[bh][0-9]+(_[a-z0-9]+)+")) favorites.add(key);
        values.clear();
        var warnings=new ArrayList<String>();
        if (!keys.read(props)) warnings.add("Invalid key bindings reset.");
        for (var option:Option.values()) {
            String value=props.getProperty(option.key);
            if (value==null) continue;
            try { values.put(option,option.parse(value.strip())); }
            catch (IllegalArgumentException invalid) {
                String label=option==Option.FULLSCREEN?"display mode":option.label.toLowerCase(Locale.ROOT);
                warnings.add("Invalid "+label+". Using default.");
            }
        }
        return String.join(" ",warnings);
    }

    Properties properties() {
        var result=new Properties();
        keys.write(result);
        for (var option:Option.values())
            result.setProperty(option.key,option.step==0?Boolean.toString(enabled(option)):Double.toString(value(option)));
        if (!favorites.isEmpty()) result.setProperty("recipePins",String.join(",",favorites));
        return result;
    }
}
