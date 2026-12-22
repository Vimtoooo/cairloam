/** Optional, local aids for one play session. No inventory or journal authority. */
final class TripPlan {
    static final int PRODUCTION=StageE.GOALS.length;
    int goal=-1;
    String title() { return goal==PRODUCTION?"Settlement":StageE.GOALS[goal]; }
    private static final String[] TIPS={
        "Place a bed and use it to bind your return.",
        "Build a furnace and collect its output.",
        "Plant a seed on soil and gather it when ripe.",
        "Place a chair, table, shelf or cabinet.",
        "Explore low ground for Reedfen.",
        "Look for Windscar in the highlands.",
        "Explore for a settlement or ruin.",
        "Visit a site, then return to camp.",
        "Watch for ducks near shallow water.",
        "Look for goats on terraces.",
        "Look near lamps at dusk."
    };

    void track(TripWorld w,int bit) {
        if (bit==PRODUCTION && w.version>=TripWorld.SETTLEMENT && !w.meadow.workshop.complete())
            goal=bit;
        else if (w.version>=TripWorld.CAMP && bit>=0 && bit<StageE.GOALS.length && (w.stage.journal&(1<<bit))==0)
            goal=bit;
    }
    void clear() { goal=-1; }
    int recipe() {
        return switch(goal) {
            case 0 -> TripWorld.BED;
            case 1 -> TripWorld.FURNACE;
            case 3 -> TripWorld.CHAIR;
            default -> 0;
        };
    }
    String hint(TripWorld w) {
        if (goal<0) return "";
        if (goal==PRODUCTION) {
            if (!w.meadow.workshop.complete()) return w.meadow.workshop.nextGoal();
            clear();
            return "";
        }
        if ((w.stage.journal&(1<<goal))!=0) { clear(); return ""; }
        if (goal==1 && w.bag.count(TripWorld.FURNACE)>0) return "Place the furnace. Add ore and alder fuel.";
        if (goal==7 && !w.stage.visited.isEmpty()) return "Return to camp after your discovery.";
        return TIPS[goal];
    }
}
