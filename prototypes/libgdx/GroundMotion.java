/** Swept movement in substeps, with velocity in blocks per tick. */
final class GroundMotion {
    static boolean blocked(TripWorld w,double x,double y,double z,double radius,double height) {
        for(int i=TripWorld.floor(x-radius);i<=TripWorld.floor(x+radius-1e-8);i++)
            for(int k=TripWorld.floor(z-radius);k<=TripWorld.floor(z+radius-1e-8);k++)
                for(int j=TripWorld.floor(y);j<=TripWorld.floor(y+height-1e-8);j++) {
                    var c=new TripWorld.Cell(i,j,k);
                    if(!w.inside(c) || !w.passable(c)) return true;
                }
        return false;
    }

    static void walk(TripWorld w,Wildlife.Actor a,double speed,double radius,double height) {
        double dx=speed*Math.cos(a.angle),dz=speed*Math.sin(a.angle);
        boolean grounded=blocked(w,a.x,a.y-.001,a.z,radius,height);
        if(grounded && a.vy<=0 && blocked(w,a.x+dx,a.y,a.z+dz,radius,height)) {
            if(!blocked(w,a.x,a.y+1,a.z,radius,height) &&
               !blocked(w,a.x+dx,a.y+1,a.z+dz,radius,height)) a.vy=.112;
            else a.angle+=2.1;
        }
        a.vy=Math.max(-.36,a.vy-.005);
        int steps=Math.max(1,(int)Math.ceil(Math.max(Math.abs(a.vy),speed)/.045));
        for(int i=0;i<steps;i++) {
            double y=a.y+a.vy/steps;
            if(blocked(w,a.x,y,a.z,radius,height)) {
                double landing=a.vy<0?Math.floor(a.y+.000001):Math.ceil(a.y+height-.000001)-height;
                if(Math.abs(landing-a.y)<.05 && !blocked(w,a.x,landing,a.z,radius,height)) a.y=landing;
                a.vy=0;
            } else a.y=y;
            double x=a.x+dx/steps,z=a.z+dz/steps;
            if(!blocked(w,x,a.y,z,radius,height) && !w.water(TripWorld.floor(x),TripWorld.floor(a.y),TripWorld.floor(z))) {
                a.x=x; a.z=z;
            }
        }
    }
}
