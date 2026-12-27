import java.io.*;
import java.util.*;

/** Immutable world settings. Values are stored even when a preset supplied them. */
record WorldRules(int revision,int preset,boolean keep,int local,boolean roaming,int hunger,
                  boolean lightning,boolean fires,boolean pvp) {
    WorldRules(int revision,int preset,boolean keep,int local,boolean roaming,int hunger,boolean lightning,boolean fires) {
        this(revision,preset,keep,local,roaming,hunger,lightning,fires,false);
    }
    static final String[] LEVELS={"Peaceful","Easy","Standard","Challenging"};
    static final String[] LOCAL={"Off","Reduced","Normal","High"}, FOOD={"Off","Slow","Normal"};
    static final String[] LABELS={"Keep Inventory","Local threats","Roaming threats","Hunger","Storm damage","Wildfires","Player vs player"};
    static WorldRules defaults(int level,int revision) {
        return new WorldRules(revision,level,level<2,level<2?level:3,level==3,Math.min(level,2),level>=2,level>=2);
    }
    boolean custom() { return !equals(defaults(preset,revision)); }
    String title() { return LEVELS[preset]+(custom()?" (Custom)":""); }
    String death() { return keep?"Keep inventory on death":"Recover items at your grave"; }
    int[] values() { return new int[]{keep?1:0,local,roaming?1:0,hunger,lightning?1:0,fires?1:0,pvp?1:0}; }
    String value(int i) { return i==1?LOCAL[local]:i==3?FOOD[hunger]:values()[i]==1?"On":"Off"; }
    WorldRules cycle(int i) {
        var v=values();
        v[i]=(v[i]+1)%(i==1?4:i==3?3:2);
        return new WorldRules(revision,preset,v[0]==1,v[1],v[2]==1,v[3],v[4]==1,v[5]==1,v[6]==1);
    }
    WorldRules next() { return new WorldRules(revision+1,preset,keep,local,roaming,hunger,lightning,fires,pvp); }
    void write(DataOutput out) throws IOException {
        out.writeInt(revision); // High bit makes older readers reject an enabled PvP world.
        out.writeByte(preset | (pvp?128:0));
        var settings=values();
        for (int i=0;i<6;i++) out.writeByte(settings[i]);
    }
    static WorldRules read(DataInput in) throws IOException {
        int r=in.readInt(),p=in.readUnsignedByte();
        boolean pvp=(p&128)!=0; p&=127;
        int[] v=new int[6];
        if (r<0 || p>3) throw new IOException("World difficulty");
        for (int i=0;i<6;i++) {
            v[i]=in.readUnsignedByte();
            if (v[i]>(i==1?3:i==3?2:1)) throw new IOException("Invalid world rule");
        }
        return new WorldRules(r,p,v[0]==1,v[1],v[2]==1,v[3],v[4]==1,v[5]==1,pvp);
    }
}
