import java.io.*;
import java.util.*;

/** Each seat owns its own survey. A share copies one pin, never the visited cells. */
final class Survey {
    static final int CELL=4, LIMIT=32;
    static final int ADD=1, RENAME=2, COLOR=3, TRACK=4, DELETE=5, SHARE=6, FERRY=7;
    record Pin(int id,int x,int z,String name,int color,boolean track) {}
    record Command(int op,int id,int x,int z,String name) {
        void write(DataOutput out) throws IOException {
            out.writeByte(op); out.writeInt(id); out.writeInt(x); out.writeInt(z); out.writeUTF(name);
        }
        static Command read(DataInput in) throws IOException {
            return new Command(in.readUnsignedByte(),in.readInt(),in.readInt(),in.readInt(),in.readUTF());
        }
    }

    final BitSet seen=new BitSet();
    final Map<Integer,Pin> pins=new LinkedHashMap<>();
    static final int CAVERN=8, DEEP=9;
    final BitSet[] layers={seen,new BitSet(),new BitSet()};
    final Map<Integer,Integer> depths=new HashMap<>();
    int layer(int id) { return depths.getOrDefault(id,0); }
    boolean known(TripWorld w,int x,int z,int layer) {
        int key=index(w,x,z);
        return key>=0 && layers[layer].get(key);
    }
    int sequence,exposure;
    String notice="";
    static int width(TripWorld w) { return (w.maxX-w.minX+1)/CELL; }
    static int index(TripWorld w,int x,int z) {
        if (x<w.minX || x>w.maxX || z<w.minZ || z>w.maxZ) return -1;
        return (z-w.minZ)/CELL*width(w)+(x-w.minX)/CELL;
    }
    boolean known(TripWorld w,int x,int z) {
        int key=index(w,x,z);
        return key>=0 && seen.get(key);
    }
    static int depth(TripWorld w) {
        return w.version<TripWorld.WILDS || w.y>=0?0:w.y>=-30?1:2;
    }
    void explore(TripWorld w) {
        for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) {
            if (x*x+z*z>5) continue;
            int key=index(w,TripWorld.floor(w.x)+x*CELL,TripWorld.floor(w.z)+z*CELL);
            if(key>=0) {
                int layer=depth(w);
                layers[layer].set(key);
            }
        }
    }

    static boolean valid(String name) { return !name.isBlank() && name.matches("[a-zA-Z0-9 -]{1,18}"); }
    void add(int x,int z,String label,int color) {
        int id=++sequence;
        pins.put(id,new Pin(id,x,z,label,color,false));
    }
    void apply(TripWorld w,Command cmd,Survey peer) {
        notice="";
        if(cmd.op==FERRY) { Ferry.pair(w,cmd.id,cmd.x,cmd.z); return; }
        if (cmd.op==ADD || w.version>=TripWorld.WILDS && (cmd.op==CAVERN || cmd.op==DEEP)) {
            int layer=cmd.op==ADD?0:cmd.op==CAVERN?1:2;
            if (!known(w,cmd.x,cmd.z,layer)) notice="Explore here first";
            else if (pins.size()>=LIMIT) notice="Waypoint limit reached";
            else {
                var c=w.stage.land.habitat.localRefuge(w);
                if(layer!=0) { add(cmd.x,cmd.z,"Depth "+(sequence+1),sequence%5); depths.put(sequence,layer); }
                else if(c!=null && cmd.x==c.x() && cmd.z==c.z()) add(cmd.x,cmd.z,"Fen refuge",1);
                else add(cmd.x,cmd.z,"Pin "+(sequence+1),sequence%5);
            }
            return;
        }
        var p=pins.get(cmd.id);
        if (p==null) return;
        switch(cmd.op) {
            case DELETE -> { pins.remove(p.id); depths.remove(p.id); }
            case RENAME -> {
                if (valid(cmd.name)) pins.put(p.id,new Pin(p.id,p.x,p.z,cmd.name,p.color,p.track));
            }
            case TRACK -> pins.put(p.id,new Pin(p.id,p.x,p.z,p.name,p.color,!p.track));
            case COLOR -> pins.put(p.id,new Pin(p.id,p.x,p.z,p.name,(p.color+1)%5,p.track));
            case SHARE -> {
                if (peer==null) return;
                if (peer.pins.size()>=LIMIT) notice="Partner map is full";
                else {
                    peer.add(p.x,p.z,p.name,p.color);
                    peer.depths.put(peer.sequence,layer(p.id));
                    notice="Shared a copy of "+p.name;
                }
            }
        }
    }

    void write(DataOutput out) throws IOException {
        byte[] bits=seen.toByteArray();
        boolean extended=exposure!=0 || !layers[1].isEmpty() || !layers[2].isEmpty() || !depths.isEmpty();
        out.writeInt(extended?~bits.length:bits.length); out.write(bits);
        if(extended) for(int i=1;i<=2;i++) {
            var cells=layers[i].toByteArray();
            out.writeInt(cells.length); out.write(cells);
        }
        if(extended) out.writeByte(exposure);
        out.writeInt(sequence); out.writeByte(pins.size());
        for (var p:pins.values()) {
            out.writeInt(p.id); out.writeInt(p.x); out.writeInt(p.z); out.writeUTF(p.name);
            out.writeByte(p.color+8*layer(p.id)); out.writeBoolean(p.track);
        }
    }
    void read(DataInput in,TripWorld w) throws IOException {
        int size=in.readInt();
        boolean extended=size<0;
        if(extended) size=~size;
        if (size<0 || size>width(w)*(w.maxZ-w.minZ+1)/CELL/8) throw new IOException("Survey size");
        byte[] bits=new byte[size];
        in.readFully(bits);
        seen.clear(); seen.or(BitSet.valueOf(bits));
        depths.clear();
        for(int i=1;i<=2;i++) {
            layers[i].clear();
            if(!extended) continue;
            int length=in.readInt();
            if(length<0 || length>width(w)*(w.maxZ-w.minZ+1)/CELL/8) throw new IOException("Layer size");
            byte[] cells=new byte[length]; in.readFully(cells);
            layers[i].or(BitSet.valueOf(cells));
        }
        exposure=extended?in.readByte():0;
        sequence=in.readInt();
        int n=in.readUnsignedByte();
        if (sequence<0 || n>LIMIT) throw new IOException("Waypoint count");
        pins.clear();
        for (int i=0;i<n;i++) {
            var p=new Pin(in.readInt(),in.readInt(),in.readInt(),in.readUTF(),in.readUnsignedByte(),in.readBoolean());
            if(extended && p.color>=8 && p.color<24) {
                depths.put(p.id,p.color/8);
                p=new Pin(p.id,p.x,p.z,p.name,p.color%8,p.track);
            }
            if (p.id<=0 || p.id>sequence || !valid(p.name) || index(w,p.x,p.z)<0 || p.color>=5 ||
                pins.put(p.id,p)!=null) throw new IOException("Waypoint data");
        }
    }
}
