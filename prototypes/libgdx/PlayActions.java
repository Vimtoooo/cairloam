/** Resolve once per press. The host recomputes the target before committing. */
final class PlayActions {
    record Aim(Frontier.Target actor, ReedHare hare) {
        int id() { return actor!=null ? actor.id() : hare!=null ? hare.id : -1; }
        boolean living() {
            return actor!=null ? !Livestock.animal(actor.kind()) && (actor.kind()<Vault.VALVE || actor.kind()>=Frontier.ENEMY) : hare!=null && hare.alive();
        }
        boolean hostile() { return actor!=null && (actor.kind()==Frontier.ENEMY || actor.kind()>=Encounters.BURROW); }
        boolean use(TripWorld w) {
            return use(w,null);
        }
        boolean use(TripWorld w,TripWorld peer) {
            if (actor!=null) return !hostile() && w.meadow.frontier.use(w,actor,peer);
            return hare!=null && (hare.dropped || hare.feeding(w)) && hare.interact(w);
        }
        boolean attack(TripWorld w) {
            if (!living()) return false;
            double x=actor==null?hare.px():actor.x(),z=actor==null?hare.pz():actor.z();
            return Math.hypot(x-w.x,z-w.z)<=Math.max(3,Frontier.reach(w)) && w.meadow.combat.hit(w,actor,hare);
        }
        String prompt(TripWorld w) {
            if (id()<0) return "";
            if (hare!=null && hare.tame && w.version>=TripWorld.KARST) {
                return (hare.readyToFeed(w)?"Right: ":"")+hare.action(w);
            }
            if(Underground.boss(id())) return actor.label()+"  "+w.meadow.combat.hp(id(),actor.kind())+" HP";
            String use=actor!=null ? actor.label() : hare.action(w);
            return (living()?"Left: attack  "+w.meadow.combat.hp(actor==null?id():Combat.key(actor),actor==null?-1:actor.kind())+" HP  ":"")+(hostile() || hare!=null && living() && !hare.feeding(w) ? "" : "Right: "+use);
        }
    }
    static Aim aim(TripWorld w,double yaw,double pitch) {
        var a=w.meadow.frontier.aim(w,yaw,pitch);
        var h=w.meadow.target(w,yaw,pitch);
        if (a!=null && h!=null) {
            double dx=Math.cos(yaw)*Math.cos(pitch),dz=Math.sin(yaw)*Math.cos(pitch);
            double lift=a.kind()==Livestock.HEN?.35:a.kind()==Pasture.BEE || a.kind()==Pasture.FINCH || a.kind()==Pasture.OTTER ? .25 : .85;
            if ((a.x()-h.px())*dx+(a.z()-h.pz())*dz+
                (a.y()+lift-h.y-(h.dropped?.16:.37+h.hop()))*Math.sin(pitch)>0) a=null;
        }
        return new Aim(a,a==null?h:null);
    }
    static String prompt(TripWorld w,double yaw,double pitch,KeyBindings keys) {
        var aim=aim(w,yaw,pitch);
        if (aim.id()<0) {
            if (Bucket.held(w)) return Bucket.prompt(w,yaw,pitch,keys.useName());
            var boat=Skiff.prompt(w,yaw,pitch,keys.useName(),keys.name(Bind.CROUCH));
            if(!boat.isEmpty()) return boat;
            var track=rail(w,yaw,pitch);
            if (track!=null) return keys.useName()+"  "+w.meadow.freight.hint(track);
            String prompt=w.meadow.prompt(w,yaw,pitch,keys.useName());
            if (!prompt.isEmpty()) return prompt;
            if (restore(w)) return keys.useName()+"  Restore ridge";
            if (food(w,yaw,pitch)) return keys.useName()+"  Eat";
            if (secondary(w,yaw,pitch)) return keys.useName()+"  "+switch(w.offhand>>>8) {
                case FieldBag.SHIELD -> "Guard";
                case TripWorld.TORCH -> "Place torch";
                default -> "Eat";
            };
            return "";
        }
        return aim.prompt(w).replace("Left:","@primary@").replace("Right:",keys.useName()+":").replace("@primary@",keys.primaryName()+":");
    }
    private int slot=-1, guarding=-1;
    boolean continueGuard(TripWorld w,boolean press,boolean held,boolean free) {
        if (!held || !free || w.offhand>>>8!=FieldBag.SHIELD) guarding=-1;
        else if (press) guarding=w.hand;
        else if (guarding!=w.hand) guarding=-1;
        return guarding>=0 && !press && w.guardTicks<12;
    }
    void cancel() { slot=guarding=-1; }
    boolean mine(boolean press,boolean held,int hand,boolean occupied) {
        if (!held || occupied) slot=-1;
        else if (press) slot=hand;
        else if (slot!=hand) cancel();
        return slot>=0;
    }
    static boolean restore(TripWorld w) {
        if (w.bag.kind[w.hand]!=TripWorld.TILE || !w.crouched) return false;
        var ridge=w.stage.nearbyRidge(w);
        return ridge!=null && !w.stage.land.restored.contains(ridge);
    }
    static boolean food(TripWorld w,double yaw,double pitch) {
        return (TripWorld.nutrition(w.bag.kind[w.hand])>0 || w.bag.kind[w.hand]==TripWorld.LEAVES && w.bag.count(TripWorld.LEAVES)>=2 && w.food<TripWorld.FULL) && free(w,yaw,pitch);
    }
    static boolean secondary(TripWorld w,double yaw,double pitch) {
        int k=w.bag.kind[w.hand];
        return w.offhand!=0 && (k==0 || FieldBag.gear(k) || k==TripWorld.SPEAR || k==TripWorld.SWORD || k==TripWorld.CINDER_BLADE || k>=TripWorld.MACE && k<=TripWorld.STAR_BLADE ||
            k==TripWorld.BOW || k==TripWorld.SHEARS) && free(w,yaw,pitch);
    }
    static TripWorld.Cell rail(TripWorld w,double yaw,double pitch) {
        var ray=w.trace((float)w.x,(float)w.y+(w.crouched?.78f:1.6f),(float)w.z,
            (float)(Math.cos(yaw)*Math.cos(pitch)),(float)Math.sin(pitch),(float)(Math.sin(yaw)*Math.cos(pitch)));
        return ray!=null && w.meadow.freight.handles(w,ray.cell())?ray.cell():null;
    }
    static boolean free(TripWorld w,double yaw,double pitch) {
        var ray=w.trace((float)w.x,(float)w.y+(w.crouched?.78f:1.6f),(float)w.z,
            (float)(Math.cos(yaw)*Math.cos(pitch)),(float)Math.sin(pitch),(float)(Math.sin(yaw)*Math.cos(pitch)));
        if (ray==null || w.crouched) return true;
        int k=w.tile(ray.cell());
        return !TripWorld.storage(k) && k!=TripWorld.BED && k!=TripWorld.BENCH && k!=TripWorld.FURNACE &&
            k!=TripWorld.DOOR && k!=TripWorld.CAMPFIRE && !w.meadow.handles(w,ray.cell());
    }
}
