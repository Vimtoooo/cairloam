import java.util.*;

/** A reach is a cross section. Adjacent sections overlap even on a tight bend. */
final class RiverMap {
    static final int MAX_LEVEL=33;
    record Reach(int x,int z,int level,int radius,int dx,int dz,boolean spring,boolean lake) {}
    final Map<Integer,Reach> channel=new HashMap<>(), banks=new HashMap<>();
    final List<Reach> springs=new ArrayList<>();
    static int key(int x,int z) { return (x+512)*1024+z+512; }
    Reach at(int x,int z) { return channel.get(key(x,z)); }

    RiverMap(WildTerrain land) {
        // Sample uncarved heights before installing this map. Leave the tutorial corridor intact.
        var rng=land.streams();
        for (int band:new int[]{-324,0,324}) for (int row:new int[]{-310,270}) {
            int cx=land.varied?band+rng.nextInt(-31,32):band;
            int cz=land.varied?Integer.signum(row)*rng.nextInt(162,414):row;
            int dir=land.at(cx-120,cz).height()>land.at(cx+120,cz).height()?1:-1;
            int start=cx-dir*(land.varied?rng.nextInt(89,132):126);
            int end=cx+dir*(land.varied?rng.nextInt(98,132):116);
            int source=extreme(land,start,cz,true), lake=extreme(land,end,cz,false);
            int high=Math.clamp(land.at(start,source).height(),16,MAX_LEVEL-2);
            int low=Math.clamp(land.at(end,lake).height(),4,high-8);
            int junction=extreme(land,cx,cz,false);
            if(land.varied) source=Math.clamp(source,junction-Math.abs(cx-start)+1,junction+Math.abs(cx-start)-1);
            arm(land,start,source,cx,junction,dir,high,low+4,2);
            int fork=source<cz?cz+62:cz-62;
            if(land.varied) fork=Math.clamp(fork,junction-Math.abs(cx-start)+1,junction+Math.abs(cx-start)-1);
            arm(land,start,fork,cx,junction,dir,high+2,low+4,1);
            arm(land,cx,junction,end,lake,dir,low+4,low,land.varied?rng.nextInt(3,6):3);
            paint(new Reach(end,lake,low,land.varied?rng.nextInt(8,18):12,0,0,false,true));
        }
    }

    int extreme(WildTerrain land,int x,int z,boolean high) {
        int best=z;
        for (int i=z-46;i<=z+46;i+=2)
            if (high?land.at(x,i).height()>land.at(x,best).height():
                land.at(x,i).height()<land.at(x,best).height()) best=i;
        return best;
    }

    void arm(WildTerrain land,int x,int z,int end,int goal,int dir,int high,int low,int width) {
        int length=Math.abs(end-x);
        for(int i=0;i<length;i++,x+=dir) {
            int left=length-i;
            int dz=Integer.signum(goal-z);
            if (Math.abs(goal-z)<left-1) {
                double best=Double.MAX_VALUE;
                for(int step=-1;step<=1;step++) {
                    int candidate=z+step;
                    if (Math.abs(candidate-goal)>=left) continue;
                    double score=land.at(x+dir*3,candidate+3*step).height()
                            +.45*Math.abs(candidate-goal)+.65*Math.abs(step);
                    if(score<best) { best=score; dz=step; }
                }
            }
            int level=low+(high-low-2)*left/length+(i<length/2?2:0);
            var r=new Reach(x,z,level,width,dir,dz,i==0 && width<3,false);
            if(r.spring) springs.add(r);
            paint(r);
            z+=dz;
        }
    }

    void paint(Reach r) {
        int span=r.radius+10;
        for(int i=-span;i<=span;i++) for(int j=-span;j<=span;j++) {
            int d=i*i+j*j;
            if(d>span*span) continue;
            int k=key(r.x+i,r.z+j);
            if(d<=r.radius*r.radius) {
                var old=channel.get(k);
                if(old==null || r.lake || d<squared(old,r.x+i,r.z+j)) channel.put(k,r);
            } else {
                var old=banks.get(k);
                if(old==null || d<squared(old,r.x+i,r.z+j)) banks.put(k,r);
            }
        }
    }
    static int squared(Reach r,int x,int z) { return (r.x-x)*(r.x-x)+(r.z-z)*(r.z-z); }

    WildTerrain.Column carve(WildTerrain.Column c) {
        int x=c.x(),z=c.z(), k=key(x,z);
        var r=channel.get(k);
        if(r!=null) {
            int depth=1+Math.min(3,r.radius-(int)Math.sqrt(squared(r,x,z)));
            // Expose a vertical curtain where the channel steps down.
            for(int[] d:Runoff.sides) {
                var n=at(x+d[0],z+d[1]);
                if(n!=null) depth=Math.max(depth,r.level-n.level+1);
            }
            return new WildTerrain.Column(x,z,r.level-depth,TripWorld.SAND,c.grass(),0,0,r.lake?"Lake":"River");
        }
        r=banks.get(k);
        if(r==null) return c;
        double t=Math.clamp((Math.sqrt(squared(r,x,z))-r.radius-1)/9,0,1);
        int h=(int)Math.round(r.level+1+t*(c.height()-r.level-1));
        return new WildTerrain.Column(x,z,h,TripWorld.SOIL,c.grass(),0,0,c.region());
    }
}
