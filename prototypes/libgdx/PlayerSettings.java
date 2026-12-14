import java.util.*;

/** Preferences belong to this desktop, independently of the world and the host. */
final class PlayerSettings {
    enum Group {
        VIDEO("Video"), CONTROLS("Controls");
        final String label;
        Group(String label) { this.label=label; }
    }

    enum Option {
        FULLSCREEN(Group.VIDEO,"fullscreen","Display",false),
        SENSITIVITY(Group.CONTROLS,"lookScale","Mouse sensitivity",1,.5,2,.25);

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
            return Math.clamp(number,min,max);
        }
    }

    private final EnumMap<Option,Double> values=new EnumMap<>(Option.class);
    double value(Option option) { return values.getOrDefault(option,option.initial); }
    boolean enabled(Option option) { return value(option)!=0; }
    double sensitivity() { return .002*value(Option.SENSITIVITY); }

    void adjust(Option option,int direction) {
        double next=option.step==0 ? 1-value(option) : value(option)+direction*option.step;
        values.put(option,Math.clamp(next,option.min,option.max));
    }

    void reset(Group group) {
        values.keySet().removeIf(option->option.group==group);
    }

    String read(Properties props) {
        values.clear();
        var warnings=new ArrayList<String>();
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
        for (var option:Option.values())
            result.setProperty(option.key,option.step==0?Boolean.toString(enabled(option)):Double.toString(value(option)));
        return result;
    }
}
