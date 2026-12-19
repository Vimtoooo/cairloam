/** Read-only projection of a recipe onto carried and real staged stacks. */
final class ShoppingList {
    record Need(int total,int pack,int staged) {
        int missing() { return Math.max(0,total-pack-staged); }
    }
    final TripWorld.Recipe recipe;
    int target=1;
    ShoppingList(TripWorld.Recipe recipe) { this.recipe=recipe; }
    void adjust(int delta) { target=Math.clamp(target+delta,1,999); }
    int batches() { return (target+recipe.amount-1)/recipe.amount; }
    private static Need count(FieldBag bag,int kind,int total) {
        int staged=0;
        for (int token:bag.cells) if ((token>>>8)==kind) staged+=token&255;
        return new Need(total,bag.count(kind),staged);
    }
    Need need(FieldBag bag,int kind) { return count(bag,kind,batches()*recipe.cost[kind]); }
    Need sand(FieldBag bag) {
        return count(bag,TripWorld.SAND,need(bag,TripWorld.GLASS).missing()+batches()*recipe.cost[TripWorld.SAND]);
    }
    String station() {
        return recipe.smelting()?"Furnace":recipe.cooking()?"Campfire":recipe.bench?"Workbench":"Hand grid";
    }
    static String fuel(int heat) {
        int logs=(heat+1)/2;
        return logs+(logs==1?" log or ":" logs or ")+heat+(heat==1?" plank":" planks");
    }
    String route(TripWorld w) {
        if (recipe.smelting()) return "Furnace fuel from cold   "+fuel(batches());
        if (recipe.output==TripWorld.GLASS || recipe.cost[TripWorld.GLASS]>0) {
            int heat=recipe.output==TripWorld.GLASS?batches():need(w.bag,TripWorld.GLASS).missing();
            if (heat==0) return "Glass ready";
            return "Campfire   no fuel"+(w.version>=TripWorld.CAMP?"     /     Furnace   "+fuel(heat):"");
        }
        int heat=0;
        if (w.version>=TripWorld.CAMP) for (int k=1;k<recipe.cost.length;k++) {
            int product=StageE.Furnace.output(k);
            if (product>0 && recipe.cost[product]>0) heat+=need(w.bag,product).missing();
        }
        if (heat>0) return "Refine missing materials in a furnace   "+fuel(heat);
        return recipe.cooking()?"Campfire   no fuel":"";
    }
}
