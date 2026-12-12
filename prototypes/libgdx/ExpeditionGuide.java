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
