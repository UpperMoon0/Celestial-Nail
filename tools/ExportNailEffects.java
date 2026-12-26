import com.nstut.celestialnail.CataclysmTimeline;
import com.nstut.celestialnail.CelestialNailVisuals;
import com.nstut.celestialnail.ImpactSequence;
import com.nstut.celestialnail.client.NailEffects;
import com.nstut.celestialnail.client.NailMeshClipper;
import com.nstut.celestialnail.client.NailSurface;
import com.nstut.celestialnail.client.VaporNoise;
import com.nstut.celestialnail.CinematicDustShape;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import static com.nstut.celestialnail.client.CelestialNailMesh.*;

/** Run after :common:classes. Only the standalone local viewer consumes this data. */
public final class ExportNailEffects {
    private static final List<List<Face>> meshes=List.of(BODY,SHARDS,PORTAL_CORE,PORTAL_RIM,
            PORTAL_HALO,PORTAL_SPARKS,PORTAL_BEAM,CONSTELLATIONS,PLUNGE,IMPACT_COLUMN,IMPACT_RAYS,SHOCK_SURFACE);
    private static final float H=CelestialNailVisuals.DEFAULT_HEIGHT, TIP=96, LAUNCH=240;
    private static final float SKY=TIP+CelestialNailVisuals.portalHeight(H);
    private static final List<Float> descent=new ArrayList<>();

    private static String vertices(List<Face> mesh) {
        ByteBuffer data=ByteBuffer.allocate(mesh.size()*4*9*4).order(ByteOrder.LITTLE_ENDIAN);
        NailMeshClipper.emit(mesh,Float.POSITIVE_INFINITY,(f,p,s,t)->{
            var color=NailSurface.sample(f,p,s,t,1,-1);
            float shade=f.emissive()?1:f.shade();
            data.putFloat(p.x()).putFloat(p.y()).putFloat(p.z());
            data.putFloat(color.u()).putFloat(color.v());
            data.putFloat(color.red()*shade).putFloat(color.green()*shade)
                    .putFloat(color.blue()*shade).putFloat(color.alpha());
        });
        return Base64.getEncoder().encodeToString(data.array());
    }

    private static String pose(List<Face> mesh,float y,float w,float h,float rotation,float alpha) {
        int id=0;
        while(meshes.get(id)!=mesh) id++;
        return Arrays.toString(new float[]{id,y,w,h,rotation,alpha});
    }

    private static String frame(float age,float hit) {
        float launch=age<LAUNCH?-1:age-LAUNCH, impact=age<hit?-1:age-hit;
        float step=Math.max(0,launch-CelestialNailVisuals.CLOSE_TICKS);
        int i=Math.min((int)step,descent.size()-1);
        float tip=descent.get(i)+(descent.get(Math.min(i+1,descent.size()-1))-descent.get(i))*(step-i);
        float emergence=CelestialNailVisuals.emergence(age);
        float y=impact>=0 ? -CataclysmTimeline.pierceDepth(32,H,impact)
                : tip+CelestialNailVisuals.emergenceOffset(SKY-tip,age)
                    +(launch<0?(float)Math.sin(age*.045)*H*.0025f*emergence:0);
        List<String> draws=new ArrayList<>();
        if(age>=CelestialNailVisuals.OPEN_TICKS) {
            float unit=H/HEIGHT, yaw=NailEffects.yaw(age,launch,impact,-1);
            draws.add(pose(BODY,y,unit,unit,yaw,1));
            draws.add(pose(SHARDS,y,unit,unit,yaw+age*.8f,1));
        }
        NailEffects.emit(age,launch,impact,-1,H,SKY-tip,-tip,ImpactSequence.FULL,
                (mesh,dy,w,h,angle,alpha)->draws.add(pose(mesh,tip+dy,w,h,angle,alpha)));
        return draws.toString();
    }

    public static void main(String[] args) throws Exception {
        double speed=0;
        descent.add(TIP);
        while(descent.get(descent.size()-1)>0) {
            speed=CataclysmTimeline.nextDescentSpeed(speed);
            descent.add((float)Math.max(0,descent.get(descent.size()-1)-speed));
        }
        float hit=LAUNCH+CelestialNailVisuals.CLOSE_TICKS+descent.size()-1;
        StringJoiner geometry=new StringJoiner(",","[","]"), frames=new StringJoiner(",","[","]");
        for(var mesh:meshes) geometry.add("\""+vertices(mesh)+"\"");
        for(int i=0;i<=3*(hit+100);i++) frames.add(frame(i/3f,hit));
        String atlas=Base64.getEncoder().encodeToString(Files.readAllBytes(Path.of(
                "common/src/main/resources/assets/celestial_nail/textures/entity/celestial_nail.png")));
        String shader=Files.readString(Path.of("common/src/main/resources/assets/celestial_nail/shaders/cinematic/cinematic.fsh"))
                .replace("#version 150","");
        StringJoiner pulses=new StringJoiner(",","[","]");
        for(int i=0;i<=3*(hit+100);i++) {
            float t=i/3f-hit;
            var dust=CinematicDustShape.at(t,32,H);
            pulses.add(Arrays.toString(new float[]{ImpactSequence.stage(t,ImpactSequence.FULL),
                    ImpactSequence.strength(t,ImpactSequence.FULL),dust.front(),dust.width(),dust.curtainHeight(),
                    dust.drop(),dust.plumeRadius(),dust.rise(),dust.span(),dust.top(),
                    com.nstut.celestialnail.CinematicTimeline.dust(t)}));
        }
        String html=Files.readString(Path.of("tools/nail-effects.html")).replace("__ATLAS__",atlas)
                .replace("__SIZE__",Integer.toString(VaporNoise.SIZE))
                .replace("__VAPOR__",Base64.getEncoder().encodeToString(VaporNoise.create()))
                .replace("__POST__",shader).replace("__PULSES__",pulses.toString())
                .replace("__GEOMETRY__",geometry.toString()).replace("__FRAMES__",frames.toString())
                .replace("__HIT__",Float.toString(hit)).replace("__SKY__",Float.toString(SKY));
        Files.writeString(Path.of(args[0]),html);
    }
}
