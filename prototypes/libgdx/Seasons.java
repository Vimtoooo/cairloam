/** One shared clock. First spring keeps the familiar starting conditions. */
final class Seasons {
    static final long LENGTH=TripWorld.DAY*3L;
    static final String[] names={"Spring","Summer","Autumn","Winter"};
    static int season(TripWorld w) { return (int)(w.meadow.ticks/LENGTH%4); }
    static float strength(TripWorld w,int season) {
        if(w.version<TripWorld.WILDS) return 0;
        double phase=(w.meadow.ticks%(4*LENGTH))/(double)LENGTH;
        double distance=Math.abs(phase-season-.5);
        return (float)Math.max(0,1-Math.min(distance,4-distance));
    }
    static float winter(TripWorld w) {
        return w.meadow.ticks<LENGTH?0:strength(w,3);
    }
    static int growth(TripWorld w) {
        long pulse=w.meadow.ticks%60;
        return pulse<winter(w)*60?-1:pulse<strength(w,1)*60?1:0;
    }
    static int exposure(TripWorld w) {
        if(w.version<TripWorld.WILDS || w.y<0) return 0;
        String biome=Storm.region(w,TripWorld.floor(w.x),TripWorld.floor(w.z));
        boolean cold=biome.equals("Snowy Mountains") || winter(w)>.75 && biome.equals("Pine Forest");
        boolean hot=biome.equals("Desert") && w.timeOfDay>=10*TripWorld.HOUR && w.timeOfDay<17*TripWorld.HOUR;
        if(!cold && !hot || w.sheltered()) return 0;
        int slot=cold?1:0;
        if((w.stage.worn&(1<<slot))!=0 && w.stage.armor[slot]>0) return 0;
        if(cold) for(var e:w.edits.entrySet())
            if(e.getValue()==TripWorld.CAMPFIRE && StageE.distance(w,e.getKey())<=16) return 0;
        return cold?-1:1;
    }
    static void tick(TripWorld w) {
        if(w==null || w.version<TripWorld.WILDS || w.meadow.ticks%60!=0) return;
        int danger=exposure(w);
        int age=w.survey.exposure;
        if(danger==0) { w.survey.exposure=age-Integer.signum(age)*Math.min(3,Math.abs(age)); return; }
        if(Integer.signum(age)!=danger) age=0;
        w.survey.exposure=Math.clamp(age+danger,-45,45);
        if(Math.abs(w.survey.exposure)>=45 && w.graceTicks==0) {
            w.recordHit(danger<0?"Cold":"Heat",Float.NaN,false);
            w.damage();
            w.survey.exposure=0;
        }
    }
    static String label(TripWorld w) {
        if(w.version<TripWorld.WILDS) return "";
        int age=w.survey.exposure;
        return "   "+names[season(w)]+(age==0?"":(age<0?"   Cold / vest or fire ":"   Heat / cap or shade ")+Math.abs(age)+"/45");
    }


}
