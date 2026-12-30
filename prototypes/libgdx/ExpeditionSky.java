import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector3;
import java.util.Random;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import com.badlogic.gdx.graphics.g3d.utils.DefaultShaderProvider;
import com.badlogic.gdx.graphics.g3d.utils.RenderContext;

/** Draw the distant sky before opaque geometry, then light opaque faces before the HUD. */
final class ExpeditionSky {
    private final Texture pixel;
    private final Vector3 point=new Vector3();
    private final Vector3[] stars=new Vector3[340];
    private final Color top=new Color(), horizon=new Color(), band=new Color();
    private static final Color NIGHT=new Color(0x111634ff), DAY=new Color(0x478ed1ff),
        DAWN=new Color(0x86558aff), NIGHT_EDGE=new Color(0x536497ff),
        DAY_EDGE=new Color(0xc6ecf4ff), DAWN_EDGE=new Color(0xff995aff);
    private float darkness, warmth;

    ExpeditionSky() {
        var dot=new Pixmap(1,1,Pixmap.Format.RGBA8888);
        dot.setColor(Color.WHITE);
        dot.fill();
        pixel=new Texture(dot);
        dot.dispose();
        var random=new Random(41027);
        for (int i=0;i<stars.length;i++) {
            double angle=random.nextDouble()*2*Math.PI;
            double y=random.nextDouble(), radius=Math.sqrt(1-y*y);
            stars[i]=new Vector3((float)(Math.cos(angle)*radius),(float)y,(float)(Math.sin(angle)*radius));
        }
    }

    private boolean project(Camera camera) {
        if (point.dot(camera.direction)<.15f) return false;
        camera.project(point.scl(80).add(camera.position));
        return point.x>=-100 && point.x<=camera.viewportWidth+100
            && point.y>=-100 && point.y<=camera.viewportHeight+100;
    }

    void precipitation(SpriteBatch batch,TripWorld w,PlayerSettings prefs) {
        boolean reduced=prefs.enabled(PlayerSettings.Option.REDUCED);
        float hit=w.red();
        if(hit>0) {
            batch.begin();
            batch.setColor(1,.05f,.03f,.24f*hit*(float)prefs.value(PlayerSettings.Option.FLASH)/100f);
            batch.draw(pixel,0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
            batch.setColor(Color.WHITE);
            batch.end();
        }
        long age=w.meadow.ticks-w.storm.struck;
        if (!reduced && w.storm.impact!=null && age>=0 && age<9 &&
                (w.version<TripWorld.REGIONAL || Math.hypot(w.x-w.storm.impact.x(),w.z-w.storm.impact.z())<48)) {
            batch.begin();
            batch.setColor(.85f,.92f,1,(9-age)/900f*(float)prefs.value(PlayerSettings.Option.FLASH));
            batch.draw(pixel,0,0,Gdx.graphics.getWidth(),Gdx.graphics.getHeight());
            batch.setColor(Color.WHITE);
            batch.end();
        }
        boolean snowy=w.snow()>0;
        float intensity=snowy?w.snow():w.rain();
        boolean submerged=w.submerged();
        if (!submerged && (intensity==0 || w.sheltered())) return;
        int width=Gdx.graphics.getWidth(),height=Gdx.graphics.getHeight();
        batch.begin();
        if (submerged) {
            batch.setColor(.07f,.38f,.55f,.36f);
            batch.draw(pixel,0,0,width,height);
        } else {
            if(snowy) batch.setColor(.78f,.88f,1,.18f*intensity);
            else batch.setColor(.19f,.26f,.38f,.15f*intensity);
            batch.draw(pixel,0,0,width,height);
            if(snowy) batch.setColor(.95f,.98f,1,.86f*intensity);
            else batch.setColor(.75f,.87f,1,.44f*intensity);
            if (!reduced && prefs.enabled(PlayerSettings.Option.PARTICLES)) for (int i=0;i<width*height/3600;i++) {
                int t=w.timeOfDay;
                if(snowy) {
                    int size=2+i%3;
                    int drift=(int)(10*Math.sin(t*.025+i));
                    int x=Math.floorMod(i*7919+t/3+drift,width);
                    int y=Math.floorMod(i*3137-t*size/2,height);
                    batch.draw(pixel,x,y,size,size);
                    continue;
                }
                int x=Math.floorMod(i*7919+t*2,width);
                int y=Math.floorMod(i*3137-t*(10+i%5),height);
                batch.draw(pixel,x,y,1,6+i%8);
                batch.draw(pixel,x+1,y-4,1,4);
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    void draw(SpriteBatch batch, Camera camera, int time) {
        double angle=(time/(double)TripWorld.DAY-.25)*2*Math.PI;
        float altitude=(float)Math.sin(angle);
        darkness=Math.clamp(.5f-altitude*1.8f,0,1);
        warmth=1-Math.min(1,Math.abs(altitude)*3);
        top.set(DAY).lerp(NIGHT,darkness).lerp(DAWN,warmth);
        horizon.set(DAY_EDGE).lerp(NIGHT_EDGE,darkness).lerp(DAWN_EDGE,warmth);
        int w=Gdx.graphics.getWidth(), h=Gdx.graphics.getHeight();
        batch.begin();
        float span=camera instanceof PerspectiveCamera perspective
            ? (float)(2*Math.tan(Math.toRadians(perspective.fieldOfView)*.5)) : 1.4f;
        for (int i=0;i<48;i++) {
            float elevation=camera.direction.y+camera.up.y*span*(i/48f-.5f);
            batch.setColor(band.set(horizon).lerp(top,Math.clamp(elevation*1.25f,0,1)));
            batch.draw(pixel,0,i*h/48,w,(i+1)*h/48-i*h/48);
        }
        if (darkness>.5f) {
            for (int i=0;i<stars.length;i++) {
                point.set(stars[i]);
                if (!project(camera)) continue;
                batch.setColor(.88f,.95f,1,(darkness-.5f)*(1+i%4*.3f));
                int size=i%5==0 ? 3 : 2;
                batch.draw(pixel,point.x,point.y,size,size);
            }
        }
        for (int sign=1;sign>=-1;sign-=2) {
            point.set((float)Math.cos(angle),altitude*.96f,altitude*.28f).scl(sign);
            if (point.y<-.1f || !project(camera)) continue;
            float unit=Math.max(2,Math.round(h/125f));
            float x=Math.round(point.x)-4*unit, y=Math.round(point.y)-4*unit;
            boolean sun=sign==1;
            batch.setColor(1,sun ? .82f : .94f,sun ? .46f : 1,.12f);
            for (int border=1;border<=4;border++)
                batch.draw(pixel,x-border*unit,y-border*unit,(8+2*border)*unit,(8+2*border)*unit);
            batch.setColor(1,1,sun ? .72f : 1,1);
            batch.draw(pixel,x,y,8*unit,8*unit);
            if (!sun) {
                batch.setColor(.64f,.79f,.96f,1);
                batch.draw(pixel,x+unit,y+4*unit,2*unit,2*unit);
                batch.draw(pixel,x+4*unit,y+unit,3*unit,unit);
                batch.draw(pixel,x+5*unit,y+2*unit,unit,unit);
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    ModelBatch models(TripTerrain terrain) {
        var config=new DefaultShader.Config();
        config.vertexShader=String.format(java.util.Locale.ROOT,"""
            attribute vec3 a_position;
            attribute vec4 a_color;
            #ifdef diffuseTextureFlag
            attribute vec2 a_texCoord0;
            varying vec2 uv;
            #endif
            uniform mat4 u_projViewTrans;
            uniform mat4 u_worldTrans;
            uniform vec2 u_twilight;
            uniform float u_modelLight;
            varying vec3 lit;
            varying vec3 position;
            void main() {
                #ifdef diffuseTextureFlag
                uv=a_texCoord0;
                position=a_position;
                #endif
                gl_Position = u_projViewTrans * u_worldTrans * vec4(a_position,1.0);
                float code = u_modelLight + floor((1.0-a_color.a)*%1$d.0+0.5);
                float sky = 1.0-floor(code/%2$d.0)/%3$d.0;
                float torch = mod(code,%2$d.0)/%3$d.0;
                vec3 base = a_color.rgb;
                vec3 daylight = mix(base,vec3(1.0,0.42,0.16),0.16*u_twilight.y);
                daylight = mix(daylight,vec3(0.035,0.065,0.18),0.56*u_twilight.x);
                vec3 ambient = mix(base*0.16,daylight,sky);
                vec3 warm = base*vec3(1.45,1.09,0.72)+vec3(0.12,0.065,0.018);
                lit = max(ambient,warm*torch);
            }
            """,BlockLight.MAX_CODE,BlockLight.RADIX,BlockLight.RANGE);
        config.fragmentShader="""
            uniform float u_fog;
            uniform float u_hit;
            varying vec3 lit;
            varying vec3 position;
            #ifdef diffuseTextureFlag
            varying vec2 uv;
            uniform sampler2D u_diffuseTexture;
            uniform float u_flow;
            #endif
            void main() {
                #ifdef diffuseTextureFlag
                vec4 texel=texture2D(u_diffuseTexture,uv);
                if (texel.a<0.5) discard;
                float liquid=step(0.0,u_flow);
                gl_FragColor=vec4(lit*texel.rgb,u_flow < -1.5 ? .32 : 1.0-.38*liquid);
                #else
                gl_FragColor=vec4(lit,1.0);
                #endif
                gl_FragColor.rgb=mix(gl_FragColor.rgb,vec3(1.0,.08,.06),.68*u_hit);
                gl_FragColor.rgb=mix(gl_FragColor.rgb,vec3(.54,.62,.68),
                    u_fog*smoothstep(4.0,28.0,1.0/gl_FragCoord.w));
            }
            """;
        return new ModelBatch(new DefaultShaderProvider(config) {
            @Override protected Shader createShader(Renderable renderable) {
                return new DefaultShader(renderable,config) {
                    @Override public void begin(Camera camera,RenderContext context) {
                        super.begin(camera,context);
                        program.setUniformf("u_fog",Storm.fog(terrain.world));
                        program.setUniformf("u_twilight",darkness,warmth);
                    }
                    @Override public void render(Renderable model,Attributes attributes) {
                        if (program.hasUniform("u_flow"))
                            program.setUniformf("u_flow","glass".equals(model.meshPart.id) ? -2f : "stream".equals(model.meshPart.id) ? 1f : -1f);
                        program.setUniformf("u_hit",model.userData instanceof MobRig.LightCell cell?cell.red():
                            model.userData instanceof Float red?red:0f);
                        program.setUniformf("u_modelLight",(float)terrain.modelLight(model));
                        super.render(model,attributes);
                    }
                };
            }
        });
    }

    void dispose() { pixel.dispose(); }
}
