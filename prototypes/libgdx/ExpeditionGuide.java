/** Compass and progression cues shared by solo and hosted expeditions. */
final class ExpeditionGuide {
    private ExpeditionGuide() {}

    static String flint(TripWorld world,boolean shared) {
        if (world.bag.count(TripWorld.FLINT)>0) return "Press U to make a flint pick.";
        var seam=world.tile(world.flintCell)==TripWorld.FLINT ? world.flintCell : null;
        var other=world.secondFlint;
        if (other!=null && world.tile(other)==TripWorld.FLINT
                && (seam==null || distance(world,other)<distance(world,seam))) seam=other;
        if (seam!=null)
            return "Pale flint "+destination(world,seam.x(),seam.z())+"   |   Left-click to mine, then press U.";
        return shared ? "Check shared storage or mine placed flint."
            : "F collects dropped flint at your feet. Check boxes or mine placed flint.";
    }

    static String missingRidgeglass(TripWorld world) {
        int x=TripWorld.floor(world.x), y=TripWorld.floor(world.y), z=TripWorld.floor(world.z);
        TripWorld.Cell nearest=null;
        double best=Double.POSITIVE_INFINITY;
        for (var entry : world.piles.entrySet()) {
            if (entry.getValue()[TripWorld.RIDGEGLASS]==0) continue;
            var cell=entry.getKey();
            double dx=cell.x()-x, dy=cell.y()-y, dz=cell.z()-z;
            double squared=dx*dx+dy*dy+dz*dz;
            if (squared==0) return world.bag.first(0)<0
                ? "Free a slot, then press F to collect ridgeglass."
                : "Press F to collect ridgeglass at your feet.";
            if (squared<best) {
                best=squared;
                nearest=cell;
            }
        }
        if (nearest==null) return "Check boxes or mine placed ridgeglass with your pick.";
        if (nearest.x()==x && nearest.z()==z)
            return "Dropped ridgeglass "+(nearest.y()>y ? "above" : "below")+"   Y "+nearest.y();
        return "Dropped ridgeglass "+destination(world,nearest.x(),nearest.z())+"  Y "+nearest.y();
    }

    private static double distance(TripWorld world,TripWorld.Cell cell) {
        return Math.hypot(cell.x()+.5-world.x,cell.z()+.5-world.z);
    }

    static String destination(TripWorld world,int x,int z) {
        double dx = x+.5-world.x, dz = z+.5-world.z;
        String direction = TripWorld.floor(world.x)==x && TripWorld.floor(world.z)==z ? "here" : bearing(Math.atan2(dz,dx));
        return direction+"   X "+x+"  Z "+z;
    }

    static String bearing(double angle) {
        int direction = Math.floorMod((int)Math.round(angle * 4 / Math.PI),8);
        return switch (direction) {
            case 0 -> "E"; case 1 -> "SE"; case 2 -> "S"; case 3 -> "SW";
            case 4 -> "W"; case 5 -> "NW"; case 6 -> "N"; default -> "NE";
        };
    }
}
