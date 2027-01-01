import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.TextureAttribute;
import com.badlogic.gdx.graphics.g3d.utils.*;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import static java.lang.Math.*;

/** Pivots face +X. Re-pose the cached instance before each ModelBatch submission. */
final class MobRig {
    private static final int COAT=-1, FACE=-2, TRIM=-3, INK=0x201925, IVORY=0xffebbf;
    private static final int[] SIDES={-1,1};
    final ModelInstance model;
    private final MobSkin skin;
    private final Texture texture;
    private final Material material;
    private final ModelBuilder builder=new ModelBuilder();
    private MeshPartBuilder mesh;
    private final int dark,light,accent;

    float red;
    record LightCell(int x,int y,int z,float red) {}
    void impact(TripWorld w,int id,double x,double y,double z) {
        var response=w.meadow.combat.response(w,id,x,y,z);
        red=response.red();
        model.transform.trn((float)response.x(),(float)response.y(),(float)response.z());
    }

    MobRig(MobSkin skin) {
        this.skin=skin;
        dark=skin.dark; light=skin.light; accent=skin.accent;
        texture=skin.texture();
        material=new Material(TextureAttribute.createDiffuse(texture));
        builder.begin();
        joint("body",0,0,0);
        switch(skin) {
            case GROWER,SMITH -> resident();
            case KILN -> kiln();
            case CRAB -> crab();
            case CAVE_MOTH,MOTH,GLOW,BEE,BEETLE -> insect();
            case DUCK,FINCH,WING,EAGLE -> bird();
            case HEN -> hen();
            case FROG -> {
                box(COAT,0,.13,0,.43,.22,.36);
                joint("head",.16,.2,0);
                box(FACE,0,0,0,.25,.19,.41);
                box(light,.025,-.08,0,.23,.09,.39);
                eyes(.11,.1,.14,.095,true);
                for(int s:SIDES) {
                    joint("back"+s,-.13,.1,s*.19);
                    box(TRIM,0,0,0,.24,.18,.13);
                    box(light,.09,-.07,0,.25,.05,.13);
                }
            }
            case THORN -> flower();
            case SENTINEL,ELDER -> guardian();
            default -> mammal();
        }
        model=new ModelInstance(builder.end()) {
            private final Vector3 origin=new Vector3();

            @Override public void getRenderables(Array<Renderable> out,Pool<Renderable> pool) {
                // Capture one cell before joint motion. The batch may queue this rig again
                // at a different position before drawing the first animal.
                transform.getTranslation(origin);
                userData=new LightCell(TripWorld.floor(origin.x),TripWorld.floor(origin.y+.1f),TripWorld.floor(origin.z),red);
                super.getRenderables(out,pool);
            }
        };
        var head=model.getNode("head");
        for(int s:SIDES) {
            var ear=model.getNode("ear"+s);
            if(ear!=null) {
                model.nodes.removeValue(ear,true);
                head.addChild(ear);
            }
        }
        pose(0,0,0,false);
    }

    private void joint(String name,double x,double y,double z) {
        var node=builder.node();
        node.id=name;
        node.translation.set((float)x,(float)y,(float)z);
        mesh=builder.part(name,GL20.GL_TRIANGLES,PixelAtlas.ATTRIBUTES,material);
    }

    private void box(int color,double x,double y,double z,double w,double h,double d) {
        int tile=color<0?-1-color:3;
        float u=(tile%2)*.5f,v=(tile/2)*.5f;
        mesh.setUVRange(u+.015625f,v+.015625f,u+.484375f,v+.484375f);
        int c=color<0?0xffffff:color;
        mesh.setColor((c>>16)/255f,(c>>8&255)/255f,(c&255)/255f,1);
        mesh.box((float)x,(float)y,(float)z,(float)w,(float)h,(float)d);
    }

    private void eyes(double x,double y,double z,double size,boolean bright) {
        for(int s:SIDES) {
            box(INK,x,y,s*z,size,size*1.2,size);
            box(bright?accent:0xffffff,x+size*.31,y+size*.19,s*(z+size*.31),
                size*.53,size*.57,size*.53);
        }
    }

    private void mammal() {
        boolean hare=skin==MobSkin.HARE || skin==MobSkin.TAME;
        boolean low=skin==MobSkin.OTTER || skin==MobSkin.MIRE || skin==MobSkin.BURROW;
        boolean heavy=skin==MobSkin.BEAR || skin==MobSkin.YAK || skin==MobSkin.STONE || skin==MobSkin.RAM || skin==MobSkin.COW;
        double len=hare?.55:low?.88:1.04, width=hare?.36:heavy?.74:low?.45:.55;
        double legs=hare?.19:low?.15:heavy?.36:.34, height=hare?.34:low?.32:heavy?.64:.49;
        double mid=legs+height*.37, top=mid+height/2, face=hare?.32:heavy?.49:low?.34:.41;
        box(COAT,0,mid,0,len,height,width);
        box(light,.08,legs,0,len*.63,height*.34,width*.83);
        switch(skin) {
            case TAME -> box(accent,.2,.36,0,.08,.19,.38);
            case COW -> {
                box(light,-.03,mid,0,.28,height+.012,width+.014);
                box(accent,-.25,legs-.1,0,.24,.16,.27);
            }
            case STONE,BURROW -> {
                for(int i=-1;i<=1;i++) {
                    box(TRIM,i*.31,top-.04,0,.29,.2-abs(i)*.07,width+.08);
                    box(accent,i*.31,top-.075,0,.055,.06,width+.1);
                }
            }
            case MIRE -> {
                for(int i=-2;i<=2;i++) box(dark,i*.16,top,0,.1,.19-abs(i)*.04,.11);
            }
            case YAK -> {
                box(FACE,.29,top-.04,0,.52,.33,width+.03);
                for(int s:SIDES) for(int i=-2;i<=2;i++) box(dark,i*.2,legs,s*.35,.16,.36,.08);
            }
            case RAM -> {
                for(int i=-1;i<=1;i++) box(COAT,i*.32,top-.08,0,.33,.25-abs(i)*.06,.64);
            }
            default -> {}
        }
        joint("head",len*.45,top-(low?.11:.01),0);
        box(FACE,.04,0,0,face,face,face);
        box(light,face*.55,-face*.24,0,face*.52,face*.44,face*.7);
        box(INK,face*.8,-face*.14,0,face*.12,face*.15,face*.28);
        eyes(face*.53,face*.09,face*.445,face*.205,skin==MobSkin.PROWLER || low || skin==MobSkin.STONE);
        for(int s:SIDES) {
            double z=s*face*.38;
            switch(skin) {
                case BEAR -> box(dark,-.06,.24,z,.16,.16,.14);
                case COW -> {
                    box(dark,-.045,.12,s*.29,.16,.11,.22);
                    box(IVORY,-.055,.26,s*.24,.09,.17,.09);
                    box(accent,.34,-.116,0,.15,.18,.38);
                    box(INK,.419,-.105,s*.09,.02,.055,.05);
                }
                case DEER -> {
                    box(accent,-.04,.33,z,.065,.35,.065);
                    box(accent,-.04,.39,z+s*.08,.065,.066,.19);
                    box(accent,-.04,.46,z+s*.16,.065,.18,.065);
                }
                case WOLF,FOX -> {
                    box(dark,-.06,.25,z,.14,.18,.12);
                    box(accent,-.06,.36,z,.09,.08,.08);
                }
                case RAM -> {
                    box(accent,-.09,.22,s*.31,.38,.12,.15);
                    box(accent,-.24,.07,s*.31,.105,.28,.15);
                    box(IVORY,-.12,-.09,s*.31,.31,.103,.15);
                    box(IVORY,.01,-.035,s*.31,.09,.1,.14);
                }
                case YAK,GRAZER,GOAT -> {
                    double reach=skin==MobSkin.YAK?.55:.22;
                    box(dark,-.035,face*.43,z,.15,.12,reach);
                    box(IVORY,-.065,face*.65,s*(abs(z)+reach*.41),.105,skin==MobSkin.GOAT?.34:.21,.09);
                    if(skin==MobSkin.YAK) box(light,.085,.21,z*.56,.46,.14,.24);
                    if(skin==MobSkin.GOAT) box(light,.22,-.26,z*.26,.12,.18,.07);
                }
                case BURROW,STONE -> box(IVORY,.26,-.09,z,.08,.24,.07);
                case MIRE -> {
                    box(dark,-.01,.17,z,.13,.13,.09);
                    box(light,.18,-.078,z,.27,.05,.086);
                    box(IVORY,.227,-.12,z,.038,.08,.04);
                }
                case OTTER -> {
                    for(int i:SIDES) box(IVORY,.21,-.086+i*.026,s*.15,.018,.013,.217);
                }
                case PROWLER -> box(IVORY,.251,-.18,z,.05,.14,.05);
                default -> {}
            }
        }
        if(hare || skin==MobSkin.PROWLER || skin==MobSkin.OTTER) for(int s:SIDES) {
            joint("ear"+s,-.035,face*.42,s*face*.29);
            double h=hare?.32:low?.085:.18;
            box(dark,0,h/2,0,.1,h,.1);
            box(hare?0xffb296:light,.05,h*.52,0,.024,h*.67,.052);
        }
        if(skin==MobSkin.YAK) {
            joint("pack",-.15,mid,0);
            box(0x522f2c,0,.31,0,.26,.08,.8);
            for(int s:SIDES) {
                box(0xb05d2e,0,.1,s*.43,.51,.4,.18);
                box(0x673832,0,.21,s*.43,.54,.12,.21);
                box(accent,0,.14,s*.54,.09,.1,.03);
            }
        }
        joint("tail",-len*.46,mid+.04,0);
        double tail=skin==MobSkin.FOX?.66:skin==MobSkin.WOLF?.49:hare?.17:low || skin==MobSkin.PROWLER?.48:.25;
        box(hare?light:FACE,-tail*.45,0,0,tail,.14,.15);
        box(hare || skin==MobSkin.FOX?light:dark,-tail*.94,.03,0,.09,.1,.12);
        for(int i:SIDES) for(int s:SIDES) {
            joint((i*s>0?"step":"back")+s,len*.31*i,legs,width*.36*s);
            double thick=heavy?.18:hare?.095:.135;
            box(FACE,0,-legs*.39,0,thick,legs*.92,thick);
            box(dark,.025,-legs*.86,0,hare && i<0?.23:thick+.045,legs*.28,thick+.01);
        }
    }

    private void wings(double y,double span,double width) {
        for(int s:SIDES) {
            joint("wing"+s,0,y,s*.1);
            box(TRIM,-.08,0,s*span*.42,width,.055,span*.84);
            box(TRIM,.04,.012,s*span*.82,width*.61,.06,span*.47);
            box(accent,.06,.047,s*span*.82,width*.24,.018,span*.18);
            box(dark,-.12,-.015,s*span*.54,width*.89,.055,span*.21);
        }
    }

    private void crab() {
        box(COAT,0,.31,0,.68,.3,.8);
        box(TRIM,-.04,.5,0,.48,.12,.58);
        eyes(.31,.51,.19,.12,true);
        for(int s:SIDES) {
            for(int i=-1;i<=1;i++) {
                joint((i==0?"back":"step")+i+"_"+s,.21*i,.25,s*.34);
                box(dark,0,-.025,s*.12,.09,.09,.32);
                box(light,0,-.135,s*.24,.085,.22,.09);
            }
            joint("arm"+s,.25,.32,s*.32);
            box(dark,.13,0,s*.09,.35,.12,.13);
            box(TRIM,.32,.04,s*.11,.26,.23,.25);
            box(accent,.48,.12,s*.12,.16,.075,.12);
            box(IVORY,.48,-.035,s*.12,.18,.06,.1);
        }
    }

    private void insect() {
        boolean beetle=skin==MobSkin.BEETLE;
        box(COAT,-.07,0,0,.57,.29,.32);
        if(beetle) {
            for(int s:SIDES) box(TRIM,-.09,.075,s*.157,.68,.32,.29);
        } else wings(.1,skin==MobSkin.BEE?.35:.61,.4);
        joint("head",.27,.02,0);
        box(dark,0,0,0,.28,.31,.34);
        eyes(.13,.028,.127,.098,true);
        for(int s:SIDES) {
            box(dark,.035,.19,s*.1,.032,.18,.032);
            box(accent,.035,.286,s*.1,.056,.055,.055);
            joint("step"+s,0,-.07,s*.18);
            for(int i=-1;i<=1;i++) box(INK,.21*i,-.09,s*.075,.07,.18,.15);
        }
    }

    private void hen() {
        box(COAT,0,.33,0,.52,.38,.41);
        box(light,.09,.26,0,.37,.22,.38);
        joint("head",.21,.55,0);
        box(FACE,0,0,0,.28,.3,.28);
        box(accent,.182,-.04,0,.12,.08,.13);
        box(0xb82d34,.13,-.12,0,.07,.12,.08);
        for(int i=-1;i<=1;i++) box(0xda3540,i*.066,.17,0,.071,i==0?.15:.1,.075);
        eyes(.12,.02,.133,.065,false);
        joint("tail",-.215,.44,0);
        for(int i=-1;i<=1;i++) box(dark,-.081,.05,i*.07,.13,i==0?.32:.21,.07);
        for(int s:SIDES) {
            joint("fin"+s,0,.39,s*.19);
            box(TRIM,-.06,-.046,0,.33,.22,.08);
            joint("step"+s,0,.2,s*.105);
            box(accent,0,-.08,0,.045,.18,.045);
            box(accent,.04,-.17,0,.15,.052,.086);
        }
    }

    private void bird() {
        boolean duck=skin==MobSkin.DUCK, ash=skin==MobSkin.WING;
        box(COAT,0,.18,0,.65,.37,.42);
        box(light,.12,.09,0,.39,.19,.36);
        joint("head",.24,.4,0);
        box(skin==MobSkin.EAGLE?IVORY:FACE,0,0,0,.33,.32,.34);
        box(ash?dark:accent,.215,-.078,0,duck?.23:.15,duck?.074:.12,duck?.245:.13);
        if(!duck) box(accent,-.09,.17,0,.14,.084,.1);
        eyes(.136,.015,.156,.073,ash);
        joint("tail",-.27,.21,0);
        box(TRIM,-.105,0,0,duck?.26:.46,.093,.24);
        if(duck) for(int s:SIDES) {
            joint("fin"+s,0,.26,s*.19);
            box(TRIM,-.058,-.063,0,.42,.19,.094);
            joint("step"+s,0,.06,s*.11);
            box(accent,-.04,-.092,0,.17,.075,.1);
        } else if(skin==MobSkin.EAGLE) wings(.28,1.22,.56);
        else wings(.28,ash?.91:.41,ash?.66:.41);
    }

    private void flower() {
        box(COAT,0,.35,0,.32,.7,.32);
        for(int s:SIDES) {
            box(TRIM,-.08,.15,s*.26,.58,.17,.31);
            joint("bud"+s,0,.59,s*.18);
            box(accent,0,.17,0,.49,.51,.13);
            box(light,0,.44,0,.3,.09,.1);
        }
        joint("head",0,.83,0);
        box(FACE,0,0,0,.43,.4,.43);
        box(accent,.27,-.065,0,.2,.23,.21);
        box(INK,.37,-.065,0,.03,.16,.15);
        eyes(.195,.08,.18,.08,true);
    }

    private void kiln() {
        box(dark,0,.16,0,1.38,.32,1.38);
        box(COAT,0,.64,0,1.08,.75,1.12);
        box(light,0,1.08,0,1.19,.15,1.24);
        box(accent,.56,.76,0,.09,.46,.48);
        box(IVORY,.62,.76,0,.04,.26,.25);
        joint("head",0,1.55,0);
        box(TRIM,0,0,0,.9,.78,1);
        box(INK,.46,0,0,.06,.28,.94);
        box(accent,.5,0,0,.06,.12,.78);
        for(int s:SIDES) box(light,-.12,.48,s*.41,.21,.48,.22);
        for(int s:SIDES) {
            joint("arm"+s,0,1.29,s*.85);
            box(dark,0,-.28,0,.35,.8,.34);
            box(COAT,0,-.66,0,.57,.53,.52);
            box(accent,.28,-.67,0,.055,.16,.39);
            box(TRIM,0,.08,0,.69,.39,.62);
        }
    }

    private void guardian() {
        if(skin==MobSkin.ELDER) for(int s:SIDES) {
            box(dark,0,1.62,s*.35,.18,.86,.16);
            box(TRIM,0,1.95,s*.49,.37,.34,.46);
            box(accent,0,2.16,s*.58,.12,.18,.12);
        }
        box(COAT,0,.81,0,.62,.71,.68);
        box(accent,.32,.89,0,.07,.21,.21);
        joint("head",0,1.32,0);
        box(TRIM,0,0,0,.56,.46,.56);
        box(dark,.28,0,0,.05,.16,.55);
        box(accent,.31,0,0,.036,.07,.45);
        for(int s:SIDES) {
            joint("arm"+s,0,1,s*.525);
            box(TRIM,0,-.23,0,.38,.68,.33);
            box(dark,0,-.54,0,.42,.22,.35);
            joint("step"+s,0,.51,s*.18);
            box(FACE,0,-.255,0,.43,.51,.31);
        }
    }

    private void resident() {
        boolean grower=skin==MobSkin.GROWER;
        int skinTone=grower?0xf3b079:0xb36a47;
        box(COAT,0,.836,0,.37,.65,.49);
        box(dark,.015,.64,0,.39,.095,.51);
        box(accent,.22,.64,0,.05,.1,.13);
        for(int s:SIDES) box(accent,.19,.96,.16*s,.03,.38,.05);
        joint("head",0,1.37,0);
        box(skinTone,0,0,0,.48,.48,.48);
        box(dark,-.17,.025,0,.17,.46,.51);
        box(dark,-.01,.146,0,.31,.142,.5);
        for(int s:SIDES) box(skinTone,-.049,-.028,s*.25,.097,.108,.062);
        box(skinTone,.255,-.052,0,.09,.105,.095);
        eyes(.222,.025,.108,.07,false);
        if(grower) {
            box(accent,0,.21,0,.73,.08,.73);
            box(0xdd923f,0,.302,0,.47,.14,.5);
            box(0x914631,.239,-.147,0,.015,.022,.116);
            box(dark,0,.265,0,.49,.045,.52);
        } else {
            box(TRIM,0,.197,0,.52,.14,.52);
            box(INK,.2,-.18,0,.14,.2,.42);
            for(int s:SIDES) box(accent,.27,.16,.105*s,.06,.117,.15);
        }
        for(int s:SIDES) {
            joint("step"+s,0,.55,s*.127);
            box(0x393048,0,-.24,0,.245,.49,.219);
            box(0x482c2b,.034,-.48,0,.33,.14,.23);
            joint("arm"+s,0,1.04,s*.35);
            box(TRIM,0,-.11,0,.214,.4,.18);
            box(skinTone,0,-.391,0,.19,.2,.165);
        }
    }

    void pose(double time,double stride,double action,boolean packed) {
        red=0;
        double swing=sin(time*.17)*stride, breath=sin(time*.061);
        for(var n:model.nodes) {
            int side=n.id.endsWith("-1")?-1:1;
            n.rotation.idt();
            if(n.id.equals("body")) n.translation.y=(float)(.012*breath);
            else if(n.id.equals("head")) {
                n.rotation.setFromAxis(Vector3.Z,(float)(6*breath-24*action));
                for(var ear:n.getChildren()) ear.rotation.setFromAxis(Vector3.Z,
                    (float)(10+sin(time*.13+(ear.id.endsWith("-1")?1:0))*12+action*24));
            } else if(n.id.startsWith("wing"))
                n.rotation.setFromAxis(Vector3.X,(float)(side*(sin(time*(skin==MobSkin.BEE?.57:.32))*39-9+28*action)));
            else if(n.id.startsWith("fin")) n.rotation.setFromAxis(Vector3.X,(float)(side*9*breath));
            else if(n.id.startsWith("bud")) n.rotation.setFromAxis(Vector3.X,(float)(side*(54*action+9+breath*6)));
            else if(n.id.startsWith("step") || n.id.startsWith("back"))
                n.rotation.setFromAxis(Vector3.Z,(float)(side*(n.id.startsWith("back")?-1:1)*28*swing));
            else if(n.id.startsWith("arm")) n.rotation.setFromAxis(Vector3.Z,(float)(-side*24*swing+72*action+4*breath));
            else if(n.id.equals("tail")) n.rotation.setFromAxis(Vector3.Y,(float)(19*sin(time*.135)));
            else if(n.id.equals("pack")) n.parts.first().enabled=packed;
        }
        model.calculateTransforms();
    }

    void dispose() { model.model.dispose(); texture.dispose(); }
}
