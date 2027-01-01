import java.io.*;
import java.util.*;

/** Layout is regenerated before player edits. Only shared outcomes enter the snapshot. */
final class Frontier {
    static final int GROWER=0, SMITH=1;
    static final class Village {
        final TripWorld.Cell center;
        final int side;
        final int[] left={2,2};
        int reputation;
        int planks,stone,dock;
        boolean supply(int k) { return k==TripWorld.PLANKS || k==TripWorld.STONE || k==TripWorld.CU_BAR; }
        String project() {
            return dock!=0?"Loading dock complete":"Dock / "+planks+"/6 planks / "+stone+"/2 stone / 1 copper bar last";
        }
        List<TripWorld.Cell> deck(int side) {
            var cells=new ArrayList<TripWorld.Cell>();
            for (int j=4;j<=6;j++) for (int i=-1;i<=1;i++) cells.add(at(i,0,j*side));
            return cells;
        }
        boolean clear(TripWorld w,int side) {
            for (var c:deck(side)) {
                if (w.edits.containsKey(c) || w.meadow.patches.containsKey(c) ||
                    w.meadow.freight.rails.containsKey(c) || !StageE.clear(w,Pieces.above(c))) return false;
            }
            return true;
        }
        boolean deliver(TripWorld w) {
            if (StageE.night(w) || dock!=0) return false;
            int k=w.bag.kind[w.hand],n=w.bag.quantity[w.hand];
            if (k==TripWorld.PLANKS) {
                n=Math.min(n,6-planks); planks+=n;
            } else if (k==TripWorld.STONE) {
                n=Math.min(n,2-stone); stone+=n;
            } else if (k==TripWorld.CU_BAR && planks==6 && stone==2) {
                dock=clear(w,1)?1:clear(w,-1)?-1:0;
                if (dock==0) { w.stage.notice="Clear a dock lane first"; return false; }
                int i=0;
                for (var c:deck(dock)) {
                    w.setTile(c,i==4?TripWorld.LAMP:i==0 || i==2?TripWorld.STONE:TripWorld.PLANKS);
                    i++;
                }
                n=1;
            } else return false;
            if (n==0) return false;
            w.bag.take(k,n,w.hand); w.selectSlot(w.hand);
            w.stage.notice=project();
            return true;
        }
        final Resident[] people;
        Village(TripWorld.Cell c,int side) {
            center=c; this.side=side;
            people=new Resident[]{new Resident(this,GROWER),new Resident(this,SMITH)};
        }
        TripWorld.Cell at(int x,int y,int z) { return StageE.offset(center,x,y,z); }
        TripWorld.Cell post(int role,boolean night) {
            return at((role==GROWER?-5:5)*side,1,night?5:1);
        }
    }
    Encounters encounters;
    Pasture pasture;
    final List<Vault> vaults=new ArrayList<>();
    boolean flooded(int x,int z) { return !vaults.isEmpty() && (vaults.get(0).flooded(x,z) || vaults.size()>1 && vaults.get(1).flooded(x,z)); }

    int survey; // 0 unknown, 1 purchased, 2 surveyed on foot
    String directions() {
        if (survey==0) return "Smith / offer amber for map";
        var q=vaults.get(1);
        return survey==1?"South square / follow east road":"Quarry X "+(q.x-q.length)+" Z "+q.z;
    }
    boolean buySurvey(TripWorld w) {
        if (survey!=0 || vaults.size()<2 || StageE.night(w) || w.bag.kind[w.hand]!=TripWorld.AMBER) return false;
        w.bag.take(TripWorld.AMBER,1,w.hand);
        w.selectSlot(w.hand);
        survey=1;
        w.stage.notice="Survey shared / "+directions();
        return true;
    }
    final List<Village> villages=new ArrayList<>();

    static void put(TripWorld w,TripWorld.Cell c,int kind) {
        w.stage.terrain.put(c,kind);
    }
    void generate(TripWorld w) {
        var rng=new Random(w.seed*713L+4391);
        for (int sign:new int[]{-1,1}) {
            // Prefer low, gentle approaches within the gap between the old site bands.
            int x=0,z=0,score=Integer.MAX_VALUE;
            for (int attempt=0;attempt<48;attempt++) {
                int bx=rng.nextInt(-65,31),bz=sign*rng.nextInt(46,74);
                int cost=Math.abs(bx)/5+Math.abs(bz)-46;
                for (int i=-15;i<=21;i+=6) for (int j=-6;j<=6;j+=6)
                    cost+=Math.abs(w.height(bx+i,bz+j)-8);
                if (cost<score) { score=cost; x=bx; z=bz; }
            }
            int[] road=new int[26];
            for (int j=25;j>=8;j--) {
                int h=7;
                for (int i=-1;i<=1;i++) h=Math.max(h,w.height(x+i,z-sign*j));
                road[j]=j==25?h:Math.max(h,road[j+1]-1);
            }
            int y=Math.max(road[8]-1,w.height(x,z));
            for (int i=-9;i<=9;i++) for (int j=-7;j<=8;j++)
                y=Math.max(y,w.height(x+i,z+j)-5);
            var v=new Village(new TripWorld.Cell(x,y,z),rng.nextBoolean()?1:-1);
            villages.add(v);
            if (w.version>=TripWorld.VAULTS) vaults.add(new Vault(w,v,vaults.size()));
            int wall=y>=11?TripWorld.SLATE:TripWorld.PLANKS;
            // Level the square, preserving ground underneath raised lots.
            for (int i=-9;i<=9;i++) for (int j=-7;j<=8;j++) {
                int h=w.height(x+i,z+j);
                int base=w.water(x+i,6,z+j)?7:h;
                for (int k=Math.min(base-y,0);k<=Math.max(6,h+12-y);k++)
                    put(w,v.at(i,k,j),k>0?0:k<0?TripWorld.STONE:j==0 || i==0?TripWorld.MASONRY:TripWorld.SOIL);
            }
            for (int role=0;role<2;role++) {
                var home=v.post(role,true);
                for (int i=-2;i<=2;i++) for (int j=-2;j<=2;j++) {
                    boolean door=i==0 && j==-2;
                    if (!door && (Math.abs(i)==2 || Math.abs(j)==2)) {
                        int frame=Math.abs(i)==2 && Math.abs(j)==2?TripWorld.WOOD:wall;
                        put(w,StageE.offset(home,i,0,j),frame);
                        put(w,StageE.offset(home,i,1,j),i==0 || j==0 || j==-2 && Math.abs(i)==1?TripWorld.GLASS:frame);
                    }
                    put(w,StageE.offset(home,i,-1,j),TripWorld.PLANKS);
                    put(w,StageE.offset(home,i,2,j),TripWorld.WOOD);
                }
                // Stepped gables, deep eaves and a chimney distinguish the smith from the granary.
                int roof=role==SMITH?TripWorld.TILE:TripWorld.CLAY;
                for (int i=-3;i<=3;i++) for (int j=-3;j<=3;j++) {
                    int rise=3-Math.abs(i);
                    for (int k=0;k<rise;k++) if (Math.abs(j)==2)
                        put(w,StageE.offset(home,i,2+k,j),TripWorld.PLANKS);
                    put(w,StageE.offset(home,i,2+rise,j),roof);
                }
                for (int end:new int[]{-1,1}) {
                    for (int k=0;k<2;k++) put(w,StageE.offset(home,2*end,k,-3),TripWorld.FENCE);
                    put(w,StageE.offset(home,2*end,2,-3),TripWorld.WOOD);
                }
                if (role==SMITH) for (int k=0;k<=5;k++)
                    put(w,StageE.offset(home,-1,k,1),TripWorld.MASONRY);
                put(w,StageE.offset(home,1,0,1),role==SMITH?TripWorld.BENCH:TripWorld.PLANKS);
                put(w,StageE.offset(home,0,3,-2),TripWorld.LAMP);
                put(w,StageE.offset(home,0,2,-3),TripWorld.LAMP);
                for (int i=-2;i<=2;i++) put(w,StageE.offset(home,i,-1,-4),TripWorld.MASONRY);
            }
            for (int i=3;i<=7;i++) for (int j=-5;j<=-4;j++)
                w.meadow.patches.put(v.at(-i*v.side,0,j),new Meadow.Patch(TripWorld.GRAIN,0));
            int level=y;
            for (int j=8;j<=25;j++) {
                int row=z-sign*j;
                level+=Integer.signum(road[j]-level);
                boolean crossing=false;
                for (int i=-1;i<=1;i++) crossing|=w.water(x+i,6,row);
                boolean bridge=crossing || j>=11 && j<=15;
                for (int i=-1;i<=1;i++) {
                    int h=w.height(x+i,row);
                    for (int k=level+1;k<=Math.max(level+3,h+12);k++)
                        put(w,new TripWorld.Cell(x+i,k,row),0);
                    if (bridge) {
                        // Keep the natural water sources and lake bed under raised spans.
                        int bottom=crossing?Math.max(7,level-2):level-2;
                        for (int k=bottom;k<level;k++) put(w,new TripWorld.Cell(x+i,k,row),0);
                        if (!crossing) put(w,new TripWorld.Cell(x+i,level-3,row),TripWorld.STONE);
                    }
                    else for (int k=h;k<level;k++) put(w,new TripWorld.Cell(x+i,k,row),TripWorld.STONE);
                    put(w,new TripWorld.Cell(x+i,level,row),bridge?TripWorld.PLANKS:
                        j>18 && (i+j)%3==0?TripWorld.SOIL:TripWorld.MASONRY);
                    if (bridge && i!=0) put(w,new TripWorld.Cell(x+i,level+1,row),TripWorld.FENCE);
                }
            }
        }
        if (w.version>=TripWorld.ENCOUNTERS) encounters=new Encounters();
        if (w.version>=TripWorld.PASTURES) {
            pasture=new Pasture(w,this);
            pasture.stock.populate(w,pasture.village);
        }
    }

    record Target(int id,int kind,double x,double y,double z,String label) {}
    List<Target> targets(TripWorld w) {
        var out=new ArrayList<Target>();
        for (int i=0;i<villages.size();i++) {
            var v=villages.get(i);
            if (StageE.distance(w,v.center)>48*48) continue;
            for (int role=0;role<2;role++) {
                var r=v.people[role];
                out.add(new Target(100+i*2+role,role,r.x(),r.cell.y(),r.z(),r.label(w)));
            }
        }
        for (int i=0;i<vaults.size();i++) vaults.get(i).targets(out,i);
        for (var mob:w.stage.land.wildlife.actors)
            out.add(new Target(enemyId(mob),ENEMY,mob.x,mob.y,mob.z,switch(mob.kind) { case Wildlife.ELDER -> mob.charge<0?"Briar Elder / strike":"Briar Elder / sidestep"; case Wildlife.KILN -> mob.charge<0?"Kilnheart / strike":"Kilnheart / sidestep"; case Wildlife.CRAB -> "Rock crab"; case Wildlife.CAVE_MOTH -> "Cave moth"; case Wildlife.DUCK -> "Duck"; case Wildlife.GOAT -> "Goat"; default -> "Wildlife"; }));
        if (pasture!=null) pasture.targets(w,out);
        if (encounters!=null) for (var m:encounters.mobs)
            out.add(new Target(m.id,m.kind,m.x(),m.y(),m.z(),m.label()));
        if (w.version>=TripWorld.CAMP) {
            if (Math.abs(w.x-w.grazerX())<16)
                out.add(new Target(GRAZER,ENEMY,w.grazerX(),w.standingY(TripWorld.floor(w.grazerX()),2)-.3,
                    TripWorld.GRAZER_Z,"Ridge grazer"));
            for (var p:TripWorld.Patrol.values()) if (Math.abs(w.x-p.x(w))<16 && p.active(w))
                out.add(new Target(PATROL+p.ordinal(),ENEMY,p.x(w),p.y(w)-.85,2.5,p.name));
        }
        out.replaceAll(a->w.meadow.combat.shifted(w,a));
        out.removeIf(a->w.meadow.combat.dead(Combat.key(a)));
        return out;
    }

    static final int ENEMY=6, GRAZER=400, PATROL=401;
    static int enemyId(Wildlife.Actor mob) {
        if(mob.kind==Wildlife.ELDER) return Outposts.guardian(mob.home);
        if(mob.kind==Wildlife.KILN)
            return Underground.FIRST_BOSS+((mob.home.x()+512)>>7)*8+((mob.home.z()+512)>>7);
        if(mob.kind>=Wildlife.CRAB)
            return 6000000+((mob.home.x()+512)*1024+mob.home.z()+512)*2+mob.kind-Wildlife.CRAB;
        return 10000+(mob.home.x()+512)*5120+(mob.home.z()+512)*5+mob.kind;
    }
    static int reach(TripWorld w) {
        return switch (w.bag.kind[w.hand]) {
            case TripWorld.SPEAR -> 5;
            case TripWorld.SWORD, TripWorld.MACE, TripWorld.RUBY_BLADE, TripWorld.STAR_BLADE, TripWorld.CINDER_BLADE -> 3;
            case TripWorld.BOW -> 14;
            default -> 0;
        };
    }
    static boolean armed(TripWorld w) {
        if (reach(w)==0) { w.stage.notice="Equip a weapon"; return false; }
        if (w.bag.kind[w.hand]==TripWorld.BOW) {
            if (w.bag.count(TripWorld.FLINT)==0) { w.stage.notice="Need flint"; return false; }
            w.bag.take(TripWorld.FLINT,1,w.hand);
        }
        return true;
    }
    Target aim(TripWorld w,double yaw,double pitch) {
        if (w.version<TripWorld.CAMP) return null;
        double dx=Math.cos(yaw)*Math.cos(pitch),dy=Math.sin(pitch),dz=Math.sin(yaw)*Math.cos(pitch);
        double eye=w.y+(w.crouched?.78:1.6),best=15;
        Target result=null;
        for (var a:targets(w)) {
            double lift=switch(a.kind) {
                case Livestock.HEN -> .35;
                case Pasture.BEE,Pasture.FINCH,Pasture.OTTER -> .25;
                default -> .85;
            };
            double x=a.x-w.x,y=a.y+lift-eye,z=a.z-w.z,t=dx*x+dy*y+dz*z;
            int range=Math.max(4,reach(w));
            if (t>range) continue;
            if (t<=0 || t>best || x*x+y*y+z*z-t*t>.38) continue;
            if (w.trace((float)w.x,(float)eye,(float)w.z,(float)dx,(float)dy,(float)dz,(float)t)!=null) continue;
            result=a; best=t;
        }
        return result;
    }

    static boolean exchange(TripWorld w,int item,int amount,int reward,int count) {
        if (w.bag.count(item)<amount) { w.stage.notice="Need "+amount+" "+TripWorld.BLOCK_NAMES[item]; return false; }
        var trial=new FieldBag();
        trial.copyFrom(w.bag);
        trial.take(item,amount,w.hand);
        if (trial.add(reward,count)!=count) { w.stage.notice="Make room in pack"; return false; }
        w.bag.copyFrom(trial); w.selectSlot(w.hand);
        return true;
    }

    boolean use(TripWorld w,Target a) {
        return use(w,a,null);
    }
    boolean use(TripWorld w,Target a,TripWorld peer) {
        if (Livestock.animal(a.kind)) return pasture!=null && pasture.stock.use(w,peer,a);
        if (a.kind>=Encounters.BURROW) return encounters.strike(w,a.id);
        if (a.kind>=Pasture.RAM) return pasture.use(w,a.kind);
        if (a.kind==ENEMY) {
            for (var mob:w.stage.land.wildlife.actors) if (Wildlife.hostile(mob.kind) && enemyId(mob)==a.id) {
                if (!armed(w)) return false;
                w.stage.land.wildlife.actors.remove(mob);
                w.stage.notice="Threat defeated";
                return true;
            }
            return false;
        }
        if (a.id>=200) return vaults.get((a.id-200)/10).use(w,a.kind);
        var v=villages.get((a.id-100)/2);
        int role=a.kind;
        if (role==GROWER && w.version>=TripWorld.GALLERIES && v.supply(w.bag.kind[w.hand]))
            return v.deliver(w);
        if (role==SMITH && w.beltTools && w.bag.kind[w.hand]==FieldBag.COPPER) {
            if (StageE.night(w) || w.bag.count(TripWorld.CO_BAR)<1) return false;
            w.bag.take(TripWorld.CO_BAR,1,w.hand);
            w.bag.kind[w.hand]=w.crouched?FieldBag.SWIFT:FieldBag.BRACED;
            if (!w.crouched) w.bag.quantity[w.hand]+=64;
            w.selectSlot(w.hand);
            w.stage.notice=w.equipmentDetail();
            return true;
        }
        if (role==SMITH && w.bag.kind[w.hand]==TripWorld.AMBER && vaults.size()>=2) return buySurvey(w);
        if (StageE.night(w) || v.left[role]==0) { w.stage.notice=a.label; return false; }
        int count=v.reputation>=2?4:2;
        boolean ok=role==GROWER?exchange(w,TripWorld.GRAIN,2,TripWorld.TORCH,count)
            :exchange(w,TripWorld.CU_BAR,1,TripWorld.TILE,count);
        if (!ok) return false;
        v.left[role]--;
        v.reputation=Math.min(4,v.reputation+1);
        w.stage.notice="Delivered / "+count+" received / Trust "+v.reputation+" of 4";
        if (!vaults.isEmpty()) w.stage.notice+=" / "+(v==villages.get(0)?"Vault":"Quarry")+" stair 21 east of square";
        return true;
    }
    void tick(TripWorld w,TripWorld first,TripWorld second) {
        if (survey==1) {
            var q=vaults.get(1);
            for (var player:new TripWorld[]{first,second}) if (player!=null &&
                Math.abs(player.y-q.start-1)<4 && Math.hypot(player.x-q.x+q.length-.5,player.z-q.z-.5)<4) {
                survey=2; player.stage.notice="Quarry entrance mapped";
            }
        }
        if (encounters!=null) encounters.tick(w,first,second);
        if (pasture!=null) pasture.tick(w,first,second);
        for (var v:villages) {
            if (w.meadow.ticks%TripWorld.DAY==0) Arrays.fill(v.left,2);
            for (var r:v.people) r.tick(w,first,second);
        }
    }
    boolean projects() {
        return villages.stream().anyMatch(v->v.planks!=0 || v.stone!=0 || v.dock!=0);
    }
    void write(DataOutput out) throws IOException {
        if (encounters!=null) encounters.write(out);
        if (pasture!=null) pasture.write(out);
        for (var vault:vaults) vault.write(out);
        for (var v:villages) {
            out.writeByte(v.left[0]); out.writeByte(v.left[1]); out.writeByte(v.reputation);
            for (var r:v.people) r.write(out);
            if (projects()) { out.writeByte(v.planks); out.writeByte(v.stone); out.writeByte(v.dock); }
        }
    }
    void read(DataInput in,TripWorld w,int format) throws IOException {
        if (encounters!=null) encounters.read(in,w);
        if (pasture!=null) pasture.read(in,w);
        for (var vault:vaults) vault.read(in,w);
        for (var v:villages) {
            v.left[0]=in.readUnsignedByte(); v.left[1]=in.readUnsignedByte(); v.reputation=in.readUnsignedByte();
            if (format>=9) for (var r:v.people) r.read(in);
            else for (var r:v.people) {
                r.cell=r.next=v.post(r.role,StageE.night(w));
                r.progress=0; r.worked=-1;
            }
            v.planks=v.stone=v.dock=0;
            if (format>=10) {
                v.planks=in.readUnsignedByte(); v.stone=in.readUnsignedByte(); v.dock=in.readByte();
                if (v.planks>6 || v.stone>2 || Math.abs(v.dock)>1 || v.dock!=0 && (v.planks!=6 || v.stone!=2))
                    throw new IOException("Invalid dock");
            }
            if (v.left[0]>2 || v.left[1]>2 || v.reputation>4) throw new IOException("Invalid village ledger");
        }
    }
}
