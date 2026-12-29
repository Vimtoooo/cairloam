/** Compass and progression cues shared by solo and hosted expeditions. */
final class ExpeditionGuide {
    private ExpeditionGuide() {}

    static String expedition(TripWorld w) {
        if (w.version>=TripWorld.REGIONS) {
            var beetle=TripWorld.Patrol.BEETLE;
            var moth=TripWorld.Patrol.MOTH;
            if (Math.abs(w.z-2.5)<7) {
                if (Math.abs(w.x-25)<6 && beetle.active(w))
                    return "Jump over the rust beetle. Set a cobalt lamp at X 23, Z 1.";
                if (Math.abs(w.x-37)<6 && moth.active(w))
                    return "Crouch under the dusk moth. Set a cobalt lamp at X 35, Z 1.";
            }
            if (w.bag.count(TripWorld.RIDGEGLASS)>0 || w.bag.count(TripWorld.TRAIL_MARKER)>0) return null;
            if (w.bag.count(TripWorld.LAMP)>0 && (!beetle.lit(w) || !moth.lit(w))) {
                var spot=(!beetle.lit(w) ? beetle : moth).beacon(w);
                return "Protect the crossing: place a lamp at "+destination(w,spot.x(),spot.z())+"  Y "+spot.y();
            }
            if (w.bag.count(TripWorld.COBALT)>0 && !beetle.lit(w) && !moth.lit(w))
                return w.bag.count(TripWorld.WOOD)+w.bag.count(TripWorld.PLANKS)==0
                    ? "Night watch: gather alder wood for lamp bases. Try X -14, Z 5."
                    : "Split wood by hand. At a bench, place cobalt above a plank for a lamp.";
            if (w.x>17 && w.x<44 && Math.abs(w.z)<8 && (beetle.lit(w) || moth.lit(w)))
                return beetle.lit(w) && moth.lit(w) ? "Night watch complete. Both crossings are lit."
                    : "One crossing protected. Light the other with a cobalt lamp.";
        }
        if (w.version<TripWorld.ORES || !w.pick || w.chiselEquipped || w.bag.count(TripWorld.RIDGEGLASS)>0
                || w.bag.count(TripWorld.TRAIL_MARKER)>0) return null;
        if (!w.copperPick && w.bag.count(TripWorld.COPPER)>0)
            return "Bench upgrade: 2 copper + 1 stone. Copper at X 24-26, Z 2.";
        if(w.caves!=null && w.copperPick && !w.stage.cobalt && w.selected!=TripWorld.IRON_PICK)
            return "Seek iron below Y -6. Smelt three bars for an iron pick.";
        if (w.copperPick && w.bag.count(TripWorld.COBALT)==0 && w.tile(new TripWorld.Cell(36,w.height(36,2),2))==TripWorld.COBALT)
            return "Mine blue cobalt at X 36, Z 2. Ridgeglass lies east at X 102.";
        return null;
    }

    static String flint(TripWorld world,boolean shared) { return flint(world,shared,"U","F"); }
    static String flint(TripWorld world,boolean shared,String pick,String collect) {
        if (world.beltTools) {
            for (int k:new int[]{FieldBag.PICK,FieldBag.COPPER,FieldBag.COBALT,FieldBag.BRACED,FieldBag.SWIFT,TripWorld.IRON_PICK,TripWorld.RUBY_PICK,TripWorld.STAR_PICK})
                if (world.bag.first(k)>=0) return "Select a pick in the hotbar to mine stone.";
            if (world.bag.count(TripWorld.FLINT)>0) return "Open "+pick+" to craft a flint pick and put it in the hotbar.";
        }
        if (world.bag.count(TripWorld.FLINT)>0) return "Press "+pick+" to make a flint pick.";
        var seam=world.tile(world.flintCell)==TripWorld.FLINT ? world.flintCell : null;
        var other=world.secondFlint;
        if (other!=null && world.tile(other)==TripWorld.FLINT
                && (seam==null || distance(world,other)<distance(world,seam))) seam=other;
        if (seam!=null)
            return "Pale flint "+destination(world,seam.x(),seam.z())+"   |   Hold left mouse to mine, then press "+pick+".";
        return shared ? "Check shared storage or mine placed flint."
            : collect+" collects dropped flint at your feet. Check boxes or mine placed flint.";
    }

    static String missingRidgeglass(TripWorld world) { return missingRidgeglass(world,"F"); }
    static String missingRidgeglass(TripWorld world,String collect) {
        int x=TripWorld.floor(world.x), y=TripWorld.floor(world.y), z=TripWorld.floor(world.z);
        TripWorld.Cell nearest=null;
        double best=Double.POSITIVE_INFINITY;
        for (var entry : world.piles.entrySet()) {
            if (entry.getValue()[TripWorld.RIDGEGLASS]==0) continue;
            var cell=entry.getKey();
            double dx=cell.x()-x, dy=cell.y()-y, dz=cell.z()-z;
            double squared=dx*dx+dy*dy+dz*dz;
            if (squared==0) return world.bag.first(0)<0
                ? "Free a slot, then press "+collect+" to collect ridgeglass."
                : "Press "+collect+" to collect ridgeglass at your feet.";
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
