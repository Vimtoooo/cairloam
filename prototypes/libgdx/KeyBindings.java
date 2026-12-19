import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import java.util.*;

final class KeyBindings {
    private final EnumMap<Bind,Integer> codes=new EnumMap<>(Bind.class);
    int code(Bind action) { return codes.getOrDefault(action,action.initial); }
    String name(Bind action) { return Keys.toString(code(action)); }
    String movement() { return name(Bind.FORWARD)+" "+name(Bind.LEFT)+" "+name(Bind.BACK)+" "+name(Bind.RIGHT); }
    boolean pressed(Bind action) { return Gdx.input.isKeyPressed(code(action)); }
    boolean tap(Bind action) { return Gdx.input.isKeyJustPressed(code(action)); }
    static boolean valid(int code) {
        return code>0 && code<=255 && code!=Keys.ESCAPE && Keys.toString(code)!=null;
    }
    void reset() { codes.clear(); }

    // Swap all affected actions across the two keys, including actions shared by two screens.
    Set<Bind> conflicts(Bind action,int key) {
        var affected=EnumSet.of(action);
        int old=code(action);
        if (old!=key) {
            boolean changed;
            do {
                changed=false;
                for (var other:Bind.values()) {
                    if (affected.contains(other) || code(other)!=old && code(other)!=key) continue;
                    if (affected.stream().anyMatch(a->(a.contexts&other.contexts)!=0 && code(a)!=code(other)))
                        changed|=affected.add(other);
                }
            } while (changed);
        }
        affected.remove(action);
        return affected;
    }
    void assign(Bind action,int key) {
        if (!valid(key)) throw new IllegalArgumentException("Reserved key");
        int old=code(action);
        for (var other:conflicts(action,key)) codes.put(other,code(other)==key?old:key);
        codes.put(action,key);
    }

    boolean read(Properties props) {
        reset();
        boolean clean=true;
        for (var action:Bind.values()) {
            String value=props.getProperty("key."+action.name());
            if (value==null) continue;
            try {
                int key=Integer.parseInt(value);
                if (valid(key)) codes.put(action,key);
                else clean=false;
            } catch (NumberFormatException e) { clean=false; }
        }
        // A fallback to a default can expose another conflict in a saved swap.
        boolean changed;
        do {
            changed=false;
            for (var a:Bind.values()) for (var b:Bind.values())
                if (a!=b && (a.contexts&b.contexts)!=0 && code(a)==code(b)) {
                    codes.remove(a);
                    codes.remove(b);
                    clean=false;
                    changed=true;
                }
        } while (changed);
        return clean;
    }
    void write(Properties props) {
        for (var a:Bind.values()) if (code(a)!=a.initial)
            props.setProperty("key."+a.name(),Integer.toString(code(a)));
    }
}
