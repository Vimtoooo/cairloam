import java.io.*;
import java.util.*;

/** A built piece keeps its original material. The stairs carrier uses the shaped collision path. */
final class Joinery {
    enum Form {
        STAIRS, SLAB, FENCE, WALL, PILLAR, ARCH,
        CHAIR, TABLE, BOOKCASE, WARDROBE, WEAPON_RACK,
        DOUBLE_DOOR, TRAPDOOR, SHUTTER, GATE, PANE,
        HANGING_LANTERN, CANDLE, CHANDELIER, COLORED_LAMP, SIGN, BANNER, BLOCK, GRAVEL, LOOSE_ROCK;
        boolean light() { return ordinal()>=HANGING_LANTERN.ordinal() && ordinal()<=COLORED_LAMP.ordinal(); }
        boolean hinged() { return ordinal()>=DOUBLE_DOOR.ordinal() && ordinal()<=GATE.ordinal(); }
        String label() { return name().replace('_',' '); }
    }
    static final int BUILD=20, USE=21, TURN=22, RESHAPE=23, REMOVE=24, MARK=25, COPY=26, PRINT=27, PAINT=28;
    static final int[] colors={0xf9cb62ff,0xdf534aff,0x76c6ffff,0x59c999ff,0xc08ceaff,0xfff5dfff};
    static boolean material(int k) {
        return switch(k) {
            case TripWorld.SOIL,TripWorld.MASONRY,TripWorld.SHALE,TripWorld.STONE,TripWorld.WOOD,
                TripWorld.PLANKS,TripWorld.SAND,TripWorld.GLASS,TripWorld.CLAY,TripWorld.SLATE,
                TripWorld.TILE,TripWorld.ROSE_PANEL,TripWorld.RUSH_PANEL,TripWorld.BASALT,
                TripWorld.FISSURE,TripWorld.CRYSTAL,TripWorld.PINE,TripWorld.WILLOW,TripWorld.WOOL,
                TripWorld.LEAVES,TripWorld.AMBER,TripWorld.FLINT,TripWorld.COPPER,TripWorld.COBALT,
                TripWorld.VEINSTONE,TripWorld.RIDGEGLASS -> true;
            default -> false;
        };
    }
    record Part(Form form,int material,int turn,boolean open,int dye,int pattern,String text,int item) {
        Part empty() { return new Part(form,material,turn,false,dye,pattern,text,0); }
        boolean lit() { return form.light() && !open; }
        boolean porous() { return form.hinged() && open || form==Form.FENCE || form==Form.ARCH; }
        List<Pieces.Box> boxes() {
            var list=new ArrayList<Pieces.Box>();
            switch(form) {
                case GRAVEL -> {
                    box(list,0,0,0,16,12,16);
                    for(int x:new int[]{0,8}) for(int z:new int[]{0,8}) box(list,x,12,z,x+7,14+(x+z)/8,z+7);
                }
                case LOOSE_ROCK -> { box(list,1,0,1,15,10,15); box(list,3,10,3,13,15,13); }
                case BLOCK -> box(list,0,0,0,16,16,16);
                case STAIRS -> { box(list,0,0,0,16,8,16); box(list,8,8,0,16,16,16); }
                case SLAB -> box(list,0,0,0,16,8,16);
                case PILLAR -> { box(list,3,0,3,13,16,13); for(int y:new int[]{0,14}) box(list,1,y,1,15,y+2,15); }
                case WALL -> { box(list,5,0,0,11,14,16); box(list,4,14,0,12,16,16); }
                case ARCH -> { box(list,0,12,0,16,16,16); for(int z:new int[]{0,13}) box(list,0,8,z,16,12,z+3); }
                case FENCE,GATE -> {
                    for(int z:new int[]{0,14}) box(list,7,0,z,9,16,z+2);
                    for(int y:new int[]{4,11}) if(open) box(list,0,y,0,8,y+3,2); else box(list,7,y,0,9,y+3,16);
                }
                case CHAIR,TABLE -> {
                    int h=form==Form.CHAIR?8:12;
                    box(list,1,h-2,1,15,h,15);
                    for(int x:new int[]{2,12}) for(int z:new int[]{2,12}) box(list,x,0,z,x+2,h-2,z+2);
                    if(form==Form.CHAIR) box(list,14,8,1,15,16,15);
                    if(item!=0) box(list,5,12,5,11,16,11);
                }
                case WARDROBE,BOOKCASE,WEAPON_RACK -> {
                    box(list,13,0,0,16,16,16);
                    for(int z:new int[]{0,14}) box(list,6,0,z,13,16,z+2);
                    if(form==Form.WARDROBE) for(int z:new int[]{0,8}) box(list,4,0,z,6,16,z+7);
                    else for(int y:new int[]{0,7,14}) box(list,5,y,0,13,y+2,16);
                    if(form==Form.BOOKCASE) for(int y:new int[]{2,9}) for(int z=2;z<13;z+=3)
                        box(list,6,y,z,12,y+4+(z+y)%2,z+2);
                    if(form==Form.WARDROBE) for(int z:new int[]{5,9}) box(list,3,7,z,4,9,z+1);
                    if(item!=0) box(list,3,2,6,6,14,10);
                }
                case DOUBLE_DOOR -> {
                    if(open) for(int z:new int[]{0,15}) box(list,0,0,z,8,16,z+1);
                    else {
                        for(int z:new int[]{0,8}) box(list,7,0,z,9,16,z+8);
                        for(int z:new int[]{5,10}) box(list,6,7,z,10,9,z+1);
                    }
                }
                case TRAPDOOR -> { if(open) box(list,14,0,0,16,16,16); else box(list,0,0,0,16,2,16); }
                case SHUTTER -> { if(open) box(list,0,0,0,15,16,2); else for(int y=0;y<16;y+=4) box(list,7,y,0,9,y+3,16); }
                case PANE -> box(list,7,0,0,9,16,16);
                case CANDLE -> { box(list,6,0,6,10,7,10); if(lit()) box(list,7,7,7,9,10,9); }
                case HANGING_LANTERN,CHANDELIER -> {
                    box(list,7,8,7,9,16,9);
                    if(form==Form.CHANDELIER) {
                        box(list,6,7,1,10,9,15);
                        for(int z:new int[]{1,6,11}) box(list,6,3,z,10,7,z+4);
                    } else box(list,4,2,4,12,10,12);
                }
                case COLORED_LAMP -> {
                    box(list,2,0,2,14,3,14); box(list,3,3,3,13,13,13);
                    box(list,2,13,2,14,15,14);
                    for(int x:new int[]{2,12}) for(int z:new int[]{2,12}) box(list,x,3,z,x+2,13,z+2);
                }
                case SIGN,BANNER -> {
                    box(list,7,0,7,9,16,9);
                    box(list,5,form==Form.SIGN?7:2,1,7,15,15);
                    for(int i=0;i<=pattern;i++) box(list,4,8+i*2,2,5,9+i*2,14);
                }
            }
            return list;
        }
        void box(List<Pieces.Box> list,int x,int y,int z,int a,int b,int d) {
            list.add(new Pieces.Box(x/16f,y/16f,z/16f,a/16f,b/16f,d/16f).turn(turn));
        }
    }
    final Map<TripWorld.Cell,Part> parts=new LinkedHashMap<>();
    final Map<TripWorld.Cell,Part> plan=new LinkedHashMap<>();
    final Set<TripWorld.Cell> changes=new LinkedHashSet<>();
    final TripWorld.Cell[] corner=new TripWorld.Cell[3];
    boolean lit(TripWorld.Cell c) { var p=parts.get(c); return p!=null && p.lit(); }
    void put(TripWorld w,TripWorld.Cell c,Part p) {
        if(!parts.containsKey(c)) {
            w.setTile(c,TripWorld.STAIRS);
            changes.add(c);
        }
        parts.put(c,p);
        if(Dynamics.loose(w,c)) w.pieces.dynamics.falling.add(c);
        w.pieces.dirty.add(c);
        w.runoff.edit(c,p.porous()?0:TripWorld.STAIRS);
    }
    static boolean blocked(TripWorld w,TripWorld peer,TripWorld.Cell c) {
        return !w.inside(c) || w.overlaps(c) || peer!=null && peer.overlaps(c) || w.meadow.occupied(c);
    }
    static boolean label(String text) { return text.length()<=24 && text.matches("[a-zA-Z0-9 !?.-]*"); }
    static boolean pay(FieldBag bag,int k,int slot) {
        if(bag.count(k)==0) return false;
        bag.take(k,1,slot); return true;
    }
    static Map<Integer,Integer> cost(Map<TripWorld.Cell,Part> design) {
        var totals=new LinkedHashMap<Integer,Integer>();
        for(var p:design.values()) {
            totals.merge(p.material,1,Integer::sum);
            if(p.form.light()) totals.merge(TripWorld.TORCH,1,Integer::sum);
        }
        return totals;
    }
    String supplies(FieldBag bag) {
        if(plan.isEmpty()) return "No design";
        for(var entry:cost(plan).entrySet()) {
            int missing=entry.getValue()-bag.count(entry.getKey());
            if(missing>0) return "Need "+missing+" "+TripWorld.BLOCK_NAMES[entry.getKey()];
        }
        return "Supplies ready";
    }
    boolean build(TripWorld w,TripWorld peer,TripWorld.Cell anchor,Map<TripWorld.Cell,Part> design) {
        if(anchor==null || design.isEmpty() || parts.size()+design.size()>4096) return false;
        var required=cost(design);
        for(var e:required.entrySet()) if(w.bag.count(e.getKey())<e.getValue()) return false;
        var batch=new LinkedHashMap<TripWorld.Cell,Part>();
        for(var entry:design.entrySet()) {
            var d=entry.getKey(); var p=entry.getValue();
            var c=Runoff.shift(anchor,d.x(),d.y(),d.z());
            if(blocked(w,peer,c) || w.tile(c)!=0 || w.water(c.x(),c.y(),c.z()) || w.lava(c.x(),c.y(),c.z()) ||
                w.piles.containsKey(c) || w.meadow.patches.containsKey(Runoff.shift(c,0,-1,0))) return false;
            batch.put(c,p);
        }
        required.forEach((k,n)->w.bag.take(k,n,w.hand));
        batch.forEach((c,p)->put(w,c,p));
        return true;
    }
    boolean remove(TripWorld w,TripWorld.Cell c) {
        var p=parts.get(c);
        if(p==null || p.item!=0) return false;
        var trial=new FieldBag(); trial.copyFrom(w.bag);
        if(trial.add(p.material,1)!=1 || p.form.light() && trial.add(TripWorld.TORCH,1)!=1) return false;
        w.bag.copyFrom(trial);
        w.setTile(c,0);
        w.pieces.dirty.add(c);
        return true;
    }
    void execute(TripWorld w,TripWorld peer,TripWorld.RayHit ray,Survey.Command cmd,double yaw) {
        w.survey.notice="Done";
        if(!action(w,peer,ray,cmd,yaw)) w.survey.notice="Check target, space and materials";
    }
    boolean action(TripWorld w,TripWorld peer,TripWorld.RayHit ray,Survey.Command cmd,double yaw) {
        if(w.version<TripWorld.KARST || ray==null || cmd.id()<0 || cmd.id()>=Form.values().length ||
           cmd.x()<0 || cmd.x()>=colors.length || cmd.z()<0 || cmd.z()>3 || !label(cmd.name())) return false;
        var c=ray.cell(); var p=parts.get(c);
        var form=Form.values()[cmd.id()];
        int held=w.bag.kind[w.hand];
        int seat=w.seat;
        switch(cmd.op()) {
            case BUILD -> {
                if(!material(held)) return false;
                var part=new Part(form,held,Freight.facing(yaw),false,cmd.x(),cmd.z(),cmd.name(),0);
                return build(w,peer,ray.previous(),Map.of(new TripWorld.Cell(0,0,0),part));
            }
            case MARK -> { corner[seat]=c; return true; }
            case COPY -> {
                var a=corner[seat];
                if(a==null || Math.abs(c.x()-a.x())>7 || Math.abs(c.y()-a.y())>7 || Math.abs(c.z()-a.z())>7) return false;
                var draft=new LinkedHashMap<TripWorld.Cell,Part>();
                for(int x=Math.min(a.x(),c.x());x<=Math.max(a.x(),c.x());x++)
                    for(int y=Math.min(a.y(),c.y());y<=Math.max(a.y(),c.y());y++)
                        for(int z=Math.min(a.z(),c.z());z<=Math.max(a.z(),c.z());z++) {
                            var cell=new TripWorld.Cell(x,y,z);
                            var part=parts.get(cell);
                            if(part==null && w.edits.containsKey(cell) && material(w.tile(cell)))
                                part=new Part(Form.BLOCK,w.tile(cell),0,false,0,0,"",0);
                            if(part!=null) draft.put(new TripWorld.Cell(x-Math.min(a.x(),c.x()),y-Math.min(a.y(),c.y()),z-Math.min(a.z(),c.z())),part.empty());
                        }
                if(draft.isEmpty() || draft.size()>64) return false;
                plan.clear(); plan.putAll(draft); return true;
            }
            case PRINT -> { return build(w,peer,ray.previous(),plan); }
            case REMOVE -> { if(!remove(w,c)) return false; changes.add(c); return true; }
        }
        if(p==null || blocked(w,peer,c)) return false;
        switch(cmd.op()) {
            case TURN -> put(w,c,new Part(p.form,p.material,(p.turn+1)%4,p.open,p.dye,p.pattern,p.text,p.item));
            case PAINT -> put(w,c,new Part(p.form,p.material,p.turn,p.open,cmd.x(),cmd.z(),cmd.name(),p.item));
            case RESHAPE -> {
                if(p.item!=0 || p.form.light()!=form.light()) return false;
                put(w,c,new Part(form,p.material,p.turn,false,p.dye,p.pattern,p.text,0));
            }
            case USE -> {
                if(p.form.hinged() || p.form.light()) {
                    if(p.form==Form.DOUBLE_DOOR) for(int dy:new int[]{1,-1}) {
                        var n=Runoff.shift(c,0,dy,0);
                        var other=parts.get(n);
                        if(other==null || other.form!=p.form || other.turn!=p.turn || other.material!=p.material) continue;
                        if(blocked(w,peer,n)) return false;
                        put(w,n,new Part(other.form,other.material,other.turn,!p.open,other.dye,other.pattern,other.text,0));
                        break;
                    }
                    put(w,c,new Part(p.form,p.material,p.turn,!p.open,p.dye,p.pattern,p.text,p.item));
                } else if(p.form==Form.CHAIR) {
                    if(w.blocked(c.x()+.5,c.y()+.5,c.z()+.5)) return false;
                    w.x=c.x()+.5; w.y=c.y()+.5; w.z=c.z()+.5; w.verticalSpeed=0; w.crouched=true;
                } else if(p.form==Form.SIGN || p.form==Form.BANNER) {
                    w.survey.notice=p.text;
                } else {
                    int next=0;
                    if(p.item!=0) { if(w.bag.add(p.item,1)!=1) return false; }
                    else {
                        if(held==0 || FieldBag.gear(held) || p.form==Form.WEAPON_RACK && !weapon(held) ||
                            !storage(p.form) || !pay(w.bag,held,w.hand)) return false;
                        next=held;
                    }
                    put(w,c,new Part(p.form,p.material,p.turn,false,p.dye,p.pattern,p.text,next));
                }
            }
            default -> { return false; }
        }
        return true;
    }
    static boolean storage(Form f) { return f==Form.TABLE || f==Form.BOOKCASE || f==Form.WARDROBE || f==Form.WEAPON_RACK; }
    static boolean weapon(int k) {
        return k==TripWorld.SWORD || k==TripWorld.MACE || k==TripWorld.BOW || k==TripWorld.SPEAR ||
            k==TripWorld.RUBY_BLADE || k==TripWorld.STAR_BLADE || k==TripWorld.CINDER_BLADE;
    }

    void write(DataOutput out) throws IOException {
        for(var map:List.of(parts,plan)) {
            out.writeInt(map.size());
            for(var e:map.entrySet()) {
                Runoff.put(out,e.getKey());
                var p=e.getValue();
                out.writeByte(p.form.ordinal()); out.writeByte(p.material); out.writeByte(p.turn);
                out.writeBoolean(p.open); out.writeByte(p.dye); out.writeByte(p.pattern);
                out.writeUTF(p.text); out.writeByte(p.item);
            }
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        var before=new HashMap<>(parts);
        for(var map:List.of(parts,plan)) {
            map.clear();
            int count=StageE.size(in);
            if(count>(map==parts?4096:64)) throw new IOException("Build limit");
            while(count-->0) {
                var c=Runoff.get(in,w);
                int id=in.readUnsignedByte();
                if(id>=Form.values().length) throw new IOException("Unknown shape");
                var p=new Part(Form.values()[id],in.readUnsignedByte(),in.readUnsignedByte(),in.readBoolean(),
                    in.readUnsignedByte(),in.readUnsignedByte(),in.readUTF(),in.readUnsignedByte());
                if(!material(p.material) || p.turn>3 || p.dye>=colors.length || p.pattern>3 || !label(p.text) ||
                    p.item>=TripWorld.BLOCK_NAMES.length || FieldBag.gear(p.item) ||
                    p.item!=0 && (!storage(p.form) || map==plan) || map.put(c,p)!=null ||
                    map==parts && w.tile(c)!=TripWorld.STAIRS ||
                    map==plan && (c.x()<0 || c.x()>7 || c.y()<0 || c.y()>7 || c.z()<0 || c.z()>7))
                    throw new IOException("Invalid construction");
                if(map==parts && !p.equals(before.remove(c))) w.pieces.dirty.add(c);
            }
        }
        w.pieces.dirty.addAll(before.keySet());
    }
}
