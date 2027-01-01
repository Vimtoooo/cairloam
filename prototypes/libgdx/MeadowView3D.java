import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import java.util.*;

final class MeadowView3D {
    private final Map<Integer,ModelInstance> shapes=new HashMap<>();

    private SkinSheet sheet;

    private ModelInstance build(int kind) {
        if (sheet==null) sheet=new SkinSheet(SkinSheet.Style.MEADOW);
        var builder=new ModelBuilder();
        builder.begin();
        var part=builder.part("meadow",GL20.GL_TRIANGLES,PixelAtlas.ATTRIBUTES,sheet.material);
        sheet.use(part,kind==TripWorld.BERRIES?1:2);
        if(kind==-240) {
            part.setColor(.36f,.18f,.09f,1); part.box(0,0,0,.93f,.94f,.93f);
            part.setColor(.76f,.53f,.30f,1); part.box(0,.475f,0,.78f,.025f,.78f);
        } else if(kind==-216 || kind==-215) {
            part.setColor(1,.46f,.08f,1);
            if(kind==-215) {
                for(int side:new int[]{-1,1}) part.box(0,.035f,side*1.27f,.48f,.04f,.06f);
                part.box(0,.042f,0,.22f,.05f,.12f);
            } else {
                part.box(0,.48f,0,.54f,.76f,.48f);
                part.setColor(1,.89f,.34f,1);
                part.box(0,1.01f,0,.28f,.62f,.26f);
            }
        } else if(kind==-214) {
            for(int i=-1;i<=1;i++) {
                float z=.21f*i,x=i==0?.12f:-.07f;
                part.setColor(.16f,.64f,.59f,1);
                part.box(x,0,z,.29f,.095f,.10f);
                part.setColor(1,.68f,.23f,1);
                part.box(x-.17f,.01f,z,.07f,.14f,.045f);
                part.setColor(.08f,.14f,.18f,1);
                part.box(x+.095f,.044f,z,.04f,.03f,.11f);
            }
            part.setColor(.79f,.99f,.97f,1);
            for(int sign:new int[]{-1,1}) {
                part.box(0,.014f,.36f*sign,.41f,.02f,.025f);
                part.box(.36f*sign,.014f,0,.025f,.02f,.42f);
                for(int k:new int[]{-1,1}) part.box(.27f*k,.014f,.29f*sign,.12f,.02f,.03f);
            }
        } else if(kind==-213) {
            part.setColor(.47f,.26f,.1f,1);
            part.box(.42f,1.36f,.42f,.08f,.74f,.08f);
            part.box(.14f,1.68f,.42f,.64f,.08f,.08f);
            part.setColor(1,.73f,.18f,1);
            part.box(-.09f,1.47f,.42f,.22f,.32f,.22f);
            part.box(-.09f,1.31f,.42f,.33f,.09f,.32f);
            part.setColor(.28f,.17f,.06f,1); part.box(-.09f,1.22f,.42f,.09f,.11f,.09f);
        } else if(kind==-211 || kind==-212) {
            part.setColor(.52f,.26f,.08f,1); part.box(-.38f,.46f,0,.62f,.48f,.7f);
            part.setColor(.24f,.18f,.14f,1);
            for(float x:new float[]{-.59f,-.17f}) part.box(x,.46f,0,.065f,.5f,.72f);
            if(kind==-212) { part.setColor(.47f,.54f,.6f,1); part.box(-.38f,.76f,0,.43f,.14f,.52f); }
        } else if(kind==-208) {
            part.setColor(.31f,.17f,.1f,1);
            part.box(0,-.44f,0,4.6f,1.0f,1.35f);
            for(int s:new int[]{1,-1}) {
                part.setColor(.45f,.21f,.09f,1);
                part.box(0,.04f,.7f*s,4.86f,.38f,.14f);
                part.setColor(.13f,.39f,.4f,1);
                part.box(0,.27f,.72f*s,4.98f,.12f,.15f);
                part.setColor(.8f,.48f,.19f,1);
                part.box(0,.38f,.72f*s,5.0f,.1f,.18f);
                part.box(2.5f,.34f,.36f*s,.46f,.56f,.7f);
                part.box(2.8f,.51f,.15f*s,.22f,.58f,.38f);
            }
            for(float cx:new float[]{.31f,1.22f}) {
                part.setColor(.74f,.42f,.14f,1);
                part.box(cx,.69f,0,.83f,.89f,.91f);
                part.setColor(.22f,.16f,.13f,1);
                for(float band:new float[]{-.27f,.27f}) part.box(cx+band,.69f,0,.08f,.93f,.95f);
                part.setColor(.99f,.76f,.25f,1);
                part.box(cx,.79f,-.49f,.18f,.22f,.05f);
            }
            for(int i=-2;i<=2;i++) {
                part.setColor(.65f,.39f,.18f,1);
                part.box(i,.14f,0,.91f,.14f,1.45f);
                part.setColor(.29f,.18f,.12f,1);
                part.box(i,.5f,.67f,.15f,1.1f,.16f);
                if(i!=0) part.box(i,.43f,-.63f,.13f,.63f,.16f);
            }
            part.box(0,.76f,.68f,4.2f,.17f,.12f);
            for(int i=-1;i<=1;i+=2) {
                part.box(i*3.16f,.12f,0,.22f,3.3f,.23f);
                part.setColor(1,.58f,.12f,1);
                part.box(i*3.16f,1.46f,0,.24f,.19f,.25f);
                part.setColor(.29f,.18f,.12f,1);
            }
            part.box(-.8f,1,0,.2f,2.9f,.2f);
            part.setColor(.88f,.27f,.1f,1); part.box(-.1f,2.2f,0,1.3f,.54f,.08f);
        } else if(kind==-209 || kind==-210) {
            part.setColor(.52f,.26f,.12f,1); part.box(0,.3f,0,.9f,.58f,.8f);
            part.setColor(.98f,.71f,.14f,1);
            part.box(0,kind==-209?.69f:.93f,kind==-209?0:.34f,.92f,kind==-209?.19f:.73f,kind==-209?.82f:.12f);
        } else if(kind==-207) {
            part.setColor(1,.24f,.08f,1); part.box(0,.11f,0,.15f,.16f,.15f);
            part.setColor(1,1,.88f,1); part.box(0,.015f,0,.16f,.09f,.16f);
        } else if(kind==-206) {
            part.setColor(.36f,.17f,.08f,1);
            part.box(0,-.05f,0,1.38f,.19f,.82f);
            for(int s:new int[]{-1,1}) {
                part.setColor(.68f,.33f,.13f,1);
                part.box(0,.16f,s*.44f,1.47f,.34f,.1f);
                part.box(s*.72f,.19f,0,.13f,.4f,.78f);
                part.setColor(.09f,.46f,.44f,1);
                part.box(0,.2f,s*.495f,1.47f,.075f,.02f);
                part.setColor(.98f,.66f,.29f,1);
                part.box(0,.35f,s*.44f,1.55f,.065f,.13f);
                part.box(s*.32f,.21f,0,.24f,.07f,.81f);
                part.box(s*.72f,.4f,0,.18f,.05f,.86f);
            }
        } else if (kind==-203 || kind==-204) {
            part.setColor(.35f,.25f,.19f,1);
            part.box(.42f,.42f,.42f,.09f,.84f,.09f);
            if (kind==-204) part.setColor(1,.87f,.19f,1);
            else part.setColor(.23f,.26f,.28f,1);
            part.box(.42f,.92f,.42f,.21f,.23f,.21f);
        } else if (kind==-205) {
            part.setColor(1,.65f,.16f,1);
            part.box(.15f,.13f,0,.44f,.05f,.08f);
            part.box(.31f,.13f,0,.09f,.06f,.25f);
        } else if (kind==-200) {
            part.setColor(.45f,.28f,.13f,1);
            for (float x:new float[]{-.33f,0,.33f}) part.box(x,.025f,0,.13f,.05f,.84f);
            part.setColor(.86f,.55f,.3f,1);
            for (float z:new float[]{-.27f,.27f}) part.box(0,.07f,z,1,.06f,.07f);
        } else if (kind==-201 || kind==-202) {
            part.setColor(.13f,.15f,.18f,1);
            for (float x:new float[]{-.23f,.23f}) part.box(x,.18f,0,.2f,.2f,.65f);
            part.setColor(.42f,.48f,.5f,1); part.box(0,.43f,0,.84f,.41f,.72f);
            part.setColor(.83f,.57f,.25f,1); part.box(0,.63f,0,.9f,.06f,.78f);
            part.setColor(kind==-202?.46f:.1f,.16f,.12f,1);
            part.box(0,.67f,0,.72f,kind==-202?.18f:.03f,.59f);
        } else if (kind==-132) {
            part.setColor(.97f,.81f,.24f,1); part.box(0,0,0,.25f,.14f,.25f);
        } else if (kind==-130 || kind==-131) {
            part.setColor(kind==-130?1:.21f,kind==-130?.65f:.18f,.15f,1);
            for (int i=0;i<12;i++) {
                double angle=i*Math.PI/6;
                part.box(.9f*(float)Math.cos(angle),.06f,.9f*(float)Math.sin(angle),.24f,.08f,.24f);
            }
        } else if (kind<=-102 && kind>=-105) {
            part.setColor(.24f,.2f,.19f,1); part.box(0,.29f,0,.79f,.58f,.7f);
            part.setColor(.97f,.66f,.24f,1);
            if (kind==-102 || kind==-104) {
                part.box(0,.74f,0,.15f,.6f,.15f);
                part.box(0,1,0,.22f,.12f,.89f);
            } else {
                part.box(0,.63f,0,.87f,.14f,.76f);
                part.setColor(.18f,.68f,.74f,1); part.box(0,.82f,0,.46f,.32f,.42f);
            }
        } else if (kind==-17) {
            part.setColor(.35f,.88f,1,1);
            for (int i=0;i<16;i++) {
                double a=i*Math.PI/8;
                part.box(.78f*(float)Math.cos(a),0,.78f*(float)Math.sin(a),.17f,.13f,.17f);
            }
            part.setColor(1,.72f,.24f,1);
            part.box(0,0,0,.18f,1.32f,.18f);
            part.box(0,0,0,1.06f,.18f,.18f);
            part.box(0,0,0,.18f,.18f,1.06f);
        } else if (kind==-20 || kind==-21 || kind==-22 || kind==TripWorld.SQUASH) {
            float h=kind==-20?.15f:.36f;
            part.setColor(.35f,.58f,.15f,1);
            part.box(0,h/2,0,.07f,h,.07f);
            for (int side:new int[]{-1,1}) part.box(side*.13f,h*.67f,0,.23f,.09f,.19f);
            if (kind==-22 || kind==TripWorld.SQUASH) {
                part.setColor(.58f,.77f,.2f,1);
                part.box(0,.13f,0,.49f,.24f,.4f);
                part.setColor(.79f,.9f,.34f,1);
                part.box(0,.17f,0,.19f,.22f,.43f);
            }
        } else if (kind==-16) {
            part.setColor(1,.69f,.13f,1); part.box(0,.4f,0,.16f,.8f,.16f); part.box(0,.54f,0,.62f,.14f,.16f);
        } else if (kind==-4) {
            part.setColor(.8f,.25f,.21f,1); part.box(0,.12f,0,.36f,.19f,.25f);
            part.setColor(1,.75f,.58f,1); part.box(.06f,.205f,0,.17f,.04f,.2f);
        } else if (Meadow.plantableProduce(kind)) {
            boolean corn=kind==TripWorld.MAIZE;
            for(int i=-1;i<=1;i++) {
                float h=(corn?.88f:.46f)-Math.abs(i)*.12f,x=.23f*i,z=i==0?.12f:-.09f;
                part.setColor(.32f,.62f,.16f,1);
                part.box(x,h/2,z,.06f,h,.06f);
                for(int side:new int[]{-1,1}) part.box(x+.09f*side,h*.55f+side*.04f,z,.18f,.07f,.14f);
                if(corn) part.setColor(1,.72f,.12f,1); else part.setColor(.94f,.19f,.38f,1);
                part.box(x,h,z,.16f,corn?.32f:.13f,.15f);
                if(corn) {
                    part.setColor(1,.91f,.49f,1);
                    part.box(x,h+.19f,z,.07f,.11f,.07f);
                }
            }
        } else if (Meadow.seed(kind) || Meadow.crop(kind) || kind==TripWorld.GRAIN || kind<0) {
            float h=kind==-1?.15f:kind==-2?.38f:kind==TripWorld.SEED?.48f:.7f;
            for (int i=-1;i<=1;i++) {
                float x=i*.18f,z=i==0?.14f:-.08f;
                part.setColor(.46f,.64f,.17f,1); part.box(x,h/2,z,.06f,h,.06f);
                part.box(x+.075f,h*.63f,z,.17f,.07f,.08f);
                if (kind>0) {
                    part.setColor(1,kind==TripWorld.GRAIN?.72f:.93f,kind==TripWorld.GRAIN?.13f:.62f,1);
                    if (kind==TripWorld.ROOT || kind==TripWorld.ROOT_SEED) part.setColor(.96f,.29f,.18f,1);
                    if (kind==TripWorld.BEAN || kind==TripWorld.BEAN_SEED) part.setColor(.46f,.89f,.23f,1);
                    part.box(x,h,z,.12f,.2f,.12f);
                }
            }
        } else if (kind==TripWorld.MUSHROOM) {
            for (int i=0;i<2;i++) {
                float x=i*.35f-.18f,h=.17f+i*.11f;
                part.setColor(.98f,.81f,.55f,1); part.box(x,h/2,0,.11f,h,.11f);
                part.setColor(.94f,.43f,.13f,1); part.box(x,h,0,.32f,.11f,.32f);
                part.setColor(1,.68f,.24f,1); part.box(x,h+.08f,0,.19f,.06f,.19f);
            }
        } else {
            part.setColor(.16f,.39f,.14f,1); part.box(0,.14f,0,.63f,.28f,.53f);
            part.setColor(.34f,.57f,.18f,1); part.box(.06f,.32f,0,.42f,.22f,.37f);
            for (int i=0;i<6;i++) {
                part.setColor(.96f,.12f+i*.035f,.27f,1);
                part.box((i%3-1)*.19f,i%3==1?.44f:.28f,i<3?.21f:-.21f,.13f,.13f,.13f);
            }
        }
        return new ModelInstance(builder.end());
    }

    void draw(ModelBatch batch,TripWorld w) {
        for(var tree:w.pieces.dynamics.trees) {
            var c=tree.base();
            if(tree.age()==0 || Math.hypot(w.x-c.x(),w.z-c.z())>w.mobRange) continue;
            var log=shapes.computeIfAbsent(-240,this::build);
            float angle=(float)Math.toDegrees(tree.angle());
            for(int i=1;i<=tree.length();i++) {
                log.transform.setToTranslation(c.x()+.5f,c.y()+.5f,c.z()+.5f)
                    .rotate(tree.dz(),0,-tree.dx(),angle).translate(0,i,0);
                batch.render(log);
            }
        }
        for(var wreck:w.barges) {
            var c=wreck.chest();
            if(Math.hypot(w.x-c.x(),w.z-c.z())>w.mobRange) continue;
            var hull=shapes.computeIfAbsent(-208,this::build);
            hull.transform.setToTranslation(c.x()+.5f,wreck.bankY()+.32f,c.z()+.5f+3*wreck.side())
                .rotate(com.badlogic.gdx.math.Vector3.Y,wreck.side()>0?0:180);
            batch.render(hull);
            var chest=shapes.computeIfAbsent(wreck.empty(w)?-210:-209,this::build);
            chest.transform.setToTranslation(c.x()+.5f,c.y(),c.z()+.5f);
            batch.render(chest);
        }
        for(var group:List.of(w.stage.land.habitat.schools,w.stage.land.habitat.refuges)) for(var c:group) {
            if(StageE.distance(w,c)>w.mobRange*w.mobRange || w.depth(c)==0) continue;
            var fish=shapes.computeIfAbsent(-214,this::build);
            double phase=w.meadow.ticks*.055+c.x();
            fish.transform.setToTranslation(c.x()+.5f,(float)(c.y()+w.depth(c)+.025+.018*Math.sin(phase)),c.z()+.5f)
                .rotate(com.badlogic.gdx.math.Vector3.Y,(float)(18*Math.sin(phase*.5)));
            batch.render(fish);
        }
        var bob=w.fishing.floatAt;
        if(bob!=null) {
            var model=shapes.computeIfAbsent(-207,this::build);
            double rise=w.fishing.dipping(w)?-.14:.035*Math.sin(w.meadow.ticks*.11);
            model.transform.setToTranslation(bob.x()+.5f,(float)(bob.y()+w.depth(bob)+rise),bob.z()+.5f);
            batch.render(model);
        }
        for(var h:w.meadow.skiffs) {
            if(Math.hypot(h.x-w.x,h.z-w.z)>w.mobRange) continue;
            var boat=shapes.computeIfAbsent(-206,this::build);
            boat.transform.setToTranslation((float)h.x,(float)h.y,(float)h.z)
                .rotate(com.badlogic.gdx.math.Vector3.Y,(float)-Math.toDegrees(h.yaw));
            batch.render(boat);
            if(h.box) {
                var cargo=shapes.computeIfAbsent(h.cargo==0?-211:-212,this::build);
                cargo.transform.set(boat.transform); batch.render(cargo);
            }
        }
        for (var entry:w.meadow.freight.rails.entrySet()) {
            var c=entry.getKey();
            if (Math.hypot(c.x()-w.x,c.z()-w.z)>w.mobRange) continue;
            var t=entry.getValue();
            var rail=shapes.computeIfAbsent(-200,this::build);
            rail.transform.setToTranslation(c.x()+.5f,c.y()+1f,c.z()+.5f).rotate(com.badlogic.gdx.math.Vector3.Y,90*t.axis);
            batch.render(rail);
            if (t.plate) {
                var signal=shapes.computeIfAbsent(t.cart==null && !t.lit(w.meadow.ticks)?-203:-204,this::build);
                signal.transform.set(rail.transform);
                batch.render(signal);
                if(t.bell) {
                    var bell=shapes.computeIfAbsent(-213,this::build);
                    bell.transform.set(rail.transform); batch.render(bell);
                }
            }
            if (t.route>=0) {
                var arrow=shapes.computeIfAbsent(-205,this::build);
                arrow.transform.setToTranslation(c.x()+.5f,c.y()+1f,c.z()+.5f).rotate(com.badlogic.gdx.math.Vector3.Y,-90*t.route);
                batch.render(arrow);
            }
            if (t.cart!=null) {
                var cart=shapes.computeIfAbsent(t.cart.cargo==0?-201:-202,this::build);
                cart.transform.set(rail.transform);
                batch.render(cart);
            }
        }
        var encounters=w.meadow.frontier.encounters;
        if (encounters!=null) for (var mob:encounters.mobs) if (mob.timer>0 && mob.distance(w)<=w.mobRange) {
            var ring=shapes.computeIfAbsent(mob.kind==Encounters.WING?-131:-130,this::build);
            ring.transform.setToTranslation((float)mob.tx,(float)mob.home.y()+.04f,(float)mob.tz);
            batch.render(ring);
            if (mob.kind==Encounters.THORN && mob.timer<=15) {
                var thorn=shapes.computeIfAbsent(-132,this::build);
                double t=mob.phase();
                for (int i=-1;i<=1;i++) {
                    thorn.transform.setToTranslation((float)(mob.x()+t*(mob.tx-mob.x())),
                        (float)mob.y()+1+i*.15f,(float)(mob.z()+t*(mob.tz-mob.z())));
                    batch.render(thorn);
                }
            }
        }
        for (var a:w.meadow.frontier.targets(w)) {
            if (a.kind()==Frontier.ENEMY || Math.hypot(a.x()-w.x,a.z()-w.z)>w.mobRange) continue;
            var skin=targetSkin(a.kind());
            if (skin!=null) {
                drawTarget(batch,w,a,skin);
                continue;
            }
            var m=shapes.computeIfAbsent(-100-a.kind(),this::build);
            m.transform.setToTranslation((float)a.x(),(float)a.y(),(float)a.z())
                .rotate(com.badlogic.gdx.math.Vector3.Y,90);
            if (a.kind()==Vault.PUMP && w.meadow.frontier.vaults.get(0).repaired)
                m.transform.rotate(com.badlogic.gdx.math.Vector3.Y,w.meadow.ticks%360);
            batch.render(m);
        }
        for (var c:w.stage.land.restored) {
            if (!w.stage.visited.contains(c) || StageE.distance(w,c)>48*48) continue;
            var beacon=shapes.computeIfAbsent(-17,this::build);
            beacon.transform.setToTranslation(c.x()-.5f,c.y()+4.5f,c.z()-.5f)
                .rotate(com.badlogic.gdx.math.Vector3.Y,w.meadow.ticks%360);
            batch.render(beacon);
        }
        for (var c:w.stage.graves.keySet()) {
            var marker=shapes.computeIfAbsent(-16,this::build);
            marker.transform.setToTranslation(c.x()+.5f,c.y(),c.z()+.5f);
            batch.render(marker);
        }
        for(var a:w.stage.land.habitat.fauna.animals) {
            if(a.range(w)>w.mobRange) continue;
            var skin=MobSkin.valueOf(RegionalFauna.kinds[a.kind].name());
            var rig=rigs.computeIfAbsent(skin,MobRig::new);
            rig.pose(w.meadow.ticks,a.charge==0?.8:0,a.charge==1?1:a.charge==2?-1.5:0,false);
            rig.model.transform.setToTranslation((float)a.x,(float)a.y,(float)a.z)
                .rotate(com.badlogic.gdx.math.Vector3.Y,(float)-Math.toDegrees(a.angle));
            if(skin==MobSkin.FOX) rig.model.transform.scale(.73f,.73f,.73f);
            batch.render(rig.model);
        }
        for(var a:w.stage.land.habitat.otters) {
            if(a.range(w)>w.mobRange) continue;
            var rig=rigs.computeIfAbsent(MobSkin.OTTER,MobRig::new);
            rig.pose(w.meadow.ticks,a.step==null?0:.65,0,false);
            rig.model.transform.setToTranslation((float)a.x,(float)(a.y+Math.max(0,w.depth(Habitat.cell(a))-.21)),(float)a.z)
                .rotate(com.badlogic.gdx.math.Vector3.Y,(float)-Math.toDegrees(a.angle));
            batch.render(rig.model);
        }
        for (var a:w.stage.land.wildlife.actors) {
            if (a.range(w)>w.mobRange) continue;
            var skin=switch(a.kind) {
                case Wildlife.ELDER -> MobSkin.ELDER;
                case Wildlife.KILN -> MobSkin.KILN;
                case Wildlife.CRAB -> MobSkin.CRAB;
                case Wildlife.CAVE_MOTH -> MobSkin.CAVE_MOTH;
                case Wildlife.DUCK -> MobSkin.DUCK;
                case Wildlife.GOAT -> MobSkin.GOAT;
                case Wildlife.GLOW -> MobSkin.GLOW;
                case Wildlife.STONE -> MobSkin.STONE;
                case Wildlife.PROWLER -> MobSkin.PROWLER;
                default -> throw new IllegalArgumentException("Wildlife kind");
            };
            var rig=rigs.computeIfAbsent(skin,MobRig::new);
            double time=w.meadow.ticks+Math.floorMod(a.home.hashCode(),251);
            rig.pose(time,a.charge>30 || Wildlife.resting(w,a)?0:a.charge>0?1.35:.64,a.charge>30 || Wildlife.boss(a.kind) && a.charge>0?1:0,false);
            var model=rig.model;
            float lift=a.kind==Wildlife.DUCK?(float)Math.max(0,w.depth(Habitat.cell(a))-.18):a.kind==Wildlife.CAVE_MOTH?1.1f+.17f*(float)Math.sin(time*.08):a.kind==2?1.52f+.14f*(float)Math.sin(w.meadow.ticks*.12):0;
            model.transform.setToTranslation((float)a.x,(float)a.y+lift,(float)a.z)
                .rotate(com.badlogic.gdx.math.Vector3.Y,(float)-Math.toDegrees(a.angle));
            rig.impact(w,Frontier.enemyId(a),a.x,a.y,a.z);
            if(Wildlife.boss(a.kind) && (a.charge>0 || a.charge<=-100)) {
                var cue=shapes.computeIfAbsent(a.charge>0?-215:-216,this::build);
                for(float t=1;t<10;t+=.65f) {
                    float cx=(float)(a.x+t*Math.cos(a.angle)),cz=(float)(a.z+t*Math.sin(a.angle));
                    if(!w.passable(new TripWorld.Cell(TripWorld.floor(cx),(int)a.y+1,TripWorld.floor(cz)))) break;
                    cue.transform.setToTranslation(cx,(float)a.y,cz).rotate(com.badlogic.gdx.math.Vector3.Y,(float)-Math.toDegrees(a.angle));
                    batch.render(cue);
                }
            }
            if (a.charge>30 && !Wildlife.boss(a.kind)) model.transform.scale(1.18f,.72f,1.25f);
            batch.render(model);
        }
        for (var h:w.meadow.hares) {
            if (h==null || Math.abs(w.x-h.x)>32 || Math.abs(w.z-h.z)>32) continue;
            if (!h.alive() && !h.dropped) continue;
            ModelInstance model;
            if (h.dropped) model=shapes.computeIfAbsent(-4,this::build);
            else {
                var rig=rigs.computeIfAbsent(h.tame?MobSkin.TAME:MobSkin.HARE,MobRig::new);
                rig.pose(w.meadow.ticks+37*h.id,h.hop()*6,h.fedUntil>w.meadow.ticks?1:0,false);
                model=rig.model;
            }
            model.transform.setToTranslation((float)h.px(),h.y+(h.dropped?0:h.hop()),(float)h.pz())
                .rotate(com.badlogic.gdx.math.Vector3.Y,-90*h.heading);
            if(!h.dropped) rigs.get(h.tame?MobSkin.TAME:MobSkin.HARE).impact(w,h.id,h.px(),h.y,h.pz());
            if (h.adultAt>w.meadow.ticks) model.transform.scale(.57f,.57f,.57f);
            batch.render(model);
        }
        for (var entry:w.meadow.patches.entrySet()) {
            var c=entry.getKey();
            var p=entry.getValue();
            if (Math.abs(w.x-c.x())>32 || Math.abs(w.z-c.z())>32 || w.meadow.stage(p)==0 || !Meadow.clear(w,c)) continue;
            var model=shapes.computeIfAbsent(w.meadow.stage(p),this::build);
            model.transform.setToTranslation(c.x()+.5f,c.y()+1,c.z()+.5f);
            batch.render(model);
        }
    }

    private final Map<MobSkin,MobRig> rigs=new EnumMap<>(MobSkin.class);

    static MobSkin targetSkin(int kind) {
        return switch(kind) {
            case Frontier.GROWER -> MobSkin.GROWER;
            case Frontier.SMITH -> MobSkin.SMITH;
            case Pasture.RAM -> MobSkin.RAM;
            case Livestock.HEN -> MobSkin.HEN;
            case Livestock.COW -> MobSkin.COW;
            case Pasture.YAK -> MobSkin.YAK;
            case Pasture.OTTER -> MobSkin.OTTER;
            case Pasture.BEE -> MobSkin.BEE;
            case Pasture.FINCH -> MobSkin.FINCH;
            case Encounters.BURROW -> MobSkin.BURROW;
            case Encounters.THORN -> MobSkin.THORN;
            case Encounters.MIRE -> MobSkin.MIRE;
            case Encounters.SENTINEL -> MobSkin.SENTINEL;
            case Encounters.WING -> MobSkin.WING;
            default -> null; // Vault machinery and caches
        };
    }

    private void drawTarget(ModelBatch batch,TripWorld w,Frontier.Target a,MobSkin skin) {
        var rig=rigs.computeIfAbsent(skin,MobRig::new);
        var frontier=w.meadow.frontier;
        double orbit=w.meadow.ticks*.025, stride=0, action=0;
        float facing=90,lift=0,scale=1;
        switch(skin) {
            case HEN,COW -> {
                var stock=frontier.pasture.stock.herd.get(a.id()-Livestock.FIRST);
                facing=(float)-Math.toDegrees(stock.body.angle);
                stride=stock.walking?1:0;
                if(!stock.walking) action=Math.max(0,Math.sin(orbit+a.id()));
                if(stock.adultAt>w.meadow.ticks) scale=.58f;
            }
            case GROWER,SMITH -> {
                var r=frontier.villages.get((a.id()-100)/2).people[a.kind()];
                facing=r.facing(w);
                stride=r.progress>0?1:0;
                lift=.055f*(float)Math.sin(Math.PI*r.progress/Resident.STEP);
            }
            case RAM,OTTER -> {
                facing=Math.cos(orbit)<0?180:0;
                stride=.65;
            }
            case FINCH,BEE -> facing=(float)(-90-Math.toDegrees(orbit));
            case YAK -> stride=frontier.pasture.leading(w)?1:0;
            default -> {
                for(var mob:frontier.encounters.mobs) if(mob.id==a.id()) {
                    if(mob.timer!=0) facing=(float)-Math.toDegrees(Math.atan2(
                        mob.tz-mob.home.z()-.5,mob.tx-mob.home.x()-.5));
                    action=mob.timer>0?1:0;
                    stride=mob.phase();
                    break;
                }
            }
        }
        rig.pose(w.meadow.ticks+a.id()*13.0,stride,action,skin==MobSkin.YAK && frontier.pasture.fitted);
        rig.red=w.meadow.combat.response(w,Combat.key(a),a.x(),a.y(),a.z()).red();
        var transform=rig.model.transform;
        transform.setToTranslation((float)a.x(),(float)a.y()+lift,(float)a.z())
            .rotate(com.badlogic.gdx.math.Vector3.Y,facing).scale(scale,scale,scale);
        if(skin==MobSkin.YAK) transform.scale(1.25f,1.25f,1.25f);
        if(skin==MobSkin.RAM && frontier.pasture.woolAt>w.meadow.ticks) transform.scale(1,.84f,.8f);
        batch.render(rig.model);
    }

    void dispose() {
        for(var rig:rigs.values()) rig.dispose();
        for (var shape:shapes.values()) shape.model.dispose();
        if (sheet!=null) sheet.dispose();
    }
}
