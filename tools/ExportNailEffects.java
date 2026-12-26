import com.nstut.celestialnail.CataclysmTimeline;
import com.nstut.celestialnail.CelestialNailVisuals;
import com.nstut.celestialnail.ImpactSequence;
import com.nstut.celestialnail.client.NailEffects;
import com.nstut.celestialnail.client.ImpactRubble;
import com.nstut.celestialnail.client.NailMeshClipper;
import com.nstut.celestialnail.client.NailSurface;
import com.nstut.celestialnail.client.VaporNoise;
import com.nstut.celestialnail.CinematicDustShape;
import com.nstut.celestialnail.client.NailAudio;
import com.nstut.celestialnail.client.CelestialNailFracture;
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

    private static String vertices(List<Face> mesh,boolean rubble) {
        ByteBuffer data=ByteBuffer.allocate(mesh.size()*4*9*4).order(ByteOrder.LITTLE_ENDIAN);
        NailMeshClipper.emit(mesh,Float.POSITIVE_INFINITY,(f,p,s,t)->{
            var color=NailSurface.sample(f,p,s,t,1,-1);
            float shade=f.emissive()?1:f.shade();
            data.putFloat(p.x()).putFloat(p.y()).putFloat(p.z());
            data.putFloat(color.u()).putFloat(color.v());
            if(rubble) {
                data.putFloat(f.normal().x()).putFloat(f.normal().y()).putFloat(f.normal().z()).putFloat(f.material()==0?.61F:1);
                return;
            }
            data.putFloat(color.red()*shade).putFloat(color.green()*shade)
                    .putFloat(color.blue()*shade).putFloat(color.alpha());
        });
        return Base64.getEncoder().encodeToString(data.array());
    }

    private static void column(ByteBuffer out,Point p,float w) {
        out.putFloat(p.x()).putFloat(p.y()).putFloat(p.z()).putFloat(w);
    }

    // One matrix per live fragment. Its fourth row carries the lighting parameters.
    private static String rubbleFrames() {
        int count=ImpactRubble.PIECES.size();
        ByteBuffer data=ByteBuffer.allocate(count*ImpactRubble.END*3*18*4).order(ByteOrder.LITTLE_ENDIAN);
        for(int k=0;k<ImpactRubble.END*3;k++) {
            for(int id=0;id<count;id++) {
                var piece=ImpactRubble.PIECES.get(id);
                var m=ImpactRubble.motion(piece,k/3f,32,H);
                if(m==null) continue;
                data.putFloat(k).putFloat(id);
                column(data,m.x(),m.scale());
                column(data,m.y(),piece.shade());
                column(data,m.z(),m.heat());
                column(data,m.center(),m.alpha());
            }
        }
        return Base64.getEncoder().encodeToString(Arrays.copyOf(data.array(),data.position()));
    }

    // Show manual removal from hover separately, after the impact example.
    private static final int DEMO=100, REMOVE=DEMO+20, END=REMOVE+110;
    private static final List<CelestialNailFracture.Piece> pieces=java.util.stream.Stream.concat(
            CelestialNailFracture.BODY.stream(),CelestialNailFracture.SHARDS.stream()).toList();

    private static String fractureFrames() {
        int n=3*CelestialNailVisuals.CRUMBLE_TICKS;
        ByteBuffer data=ByteBuffer.allocate(n*pieces.size()*18*4).order(ByteOrder.LITTLE_ENDIAN);
        for(int k=0;k<n;k++) {
            for(int id=0;id<pieces.size();id++) {
                var m=CelestialNailFracture.motion(pieces.get(id),k/3f);
                if(m.alpha()<=0) continue;
                data.putFloat(k).putFloat(id);
                column(data,m.rotateNormal(new Point(1,0,0)),0);
                column(data,m.rotateNormal(new Point(0,1,0)),0);
                column(data,m.rotateNormal(new Point(0,0,1)),0);
                column(data,m.apply(new Point(0,0,0)),m.alpha());
            }
        }
        return Base64.getEncoder().encodeToString(Arrays.copyOf(data.array(),data.position()));
    }

    private static String pose(List<Face> mesh,float y,float w,float h,float rotation,float alpha) {
        int id=0;
        while(meshes.get(id)!=mesh) id++;
        return Arrays.toString(new float[]{id,y,w,h,rotation,alpha});
    }

    private static String frame(float age,float hit) {
        boolean demo=age>=hit+DEMO;
        float crumble=Math.max(-1,age-hit-REMOVE);
        if(crumble>=CelestialNailVisuals.CRUMBLE_TICKS) return "[]";
        float launch=demo||age<LAUNCH?-1:age-LAUNCH, impact=demo||age<hit?-1:age-hit;
        if(demo) age=200+age-hit-DEMO;
        float step=Math.max(0,launch-CelestialNailVisuals.CLOSE_TICKS);
        int i=Math.min((int)step,descent.size()-1);
        float tip=descent.get(i)+(descent.get(Math.min(i+1,descent.size()-1))-descent.get(i))*(step-i);
        float emergence=CelestialNailVisuals.emergence(age);
        float y=impact>=0 ? -CataclysmTimeline.pierceDepth(32,H,impact)
                : tip+CelestialNailVisuals.emergenceOffset(SKY-tip,age)
                    +(launch<0?(float)Math.sin(age*.045)*H*.0025f*emergence:0);
        List<String> draws=new ArrayList<>();
        if(age>=CelestialNailVisuals.OPEN_TICKS) {
            float unit=H/HEIGHT, yaw=NailEffects.yaw(age,launch,impact,crumble);
            draws.add(pose(BODY,y,unit,unit,yaw,1));
            draws.add(pose(SHARDS,y,unit,unit,yaw+(age-Math.max(0,crumble))*.8f,1));
        }
        NailEffects.emit(age,launch,impact,crumble,H,SKY-tip,-tip,ImpactSequence.FULL,
                (mesh,dy,w,h,angle,alpha)->draws.add(pose(mesh,tip+dy,w,h,angle,alpha)));
        return draws.toString();
    }

    private record Sound(String name,float gain,int delay,String filter) {}

    /** Render the same one-shots heard by a listener standing 24 blocks from contact. */
    private static String soundtrack(int hit,Path html) throws Exception {
        List<Sound> tracks=new ArrayList<>();
        tracks.add(new Sound("portal_open",.85F,0,""));
        tracks.add(new Sound("presence",.55F,0,",aloop=loop=1:size=480000,afade=t=in:d=2,afade=t=out:st=12:d=1.2"));
        NailAudio cues=new NailAudio();
        for(int tick=0;tick<hit+100;tick++) {
            int delay=tick*50;
            cues.tick(tick,tick-LAUNCH,tick-hit,24,tick<hit?.85F:.96F,
                    (event,gain)->tracks.add(new Sound(event.equals("aftershock")?"shockwave":event,gain,delay,"")));
        }
        // No impact tail should play under the independent removal demonstration.
        double cut=(hit+DEMO)/20.0;
        tracks.add(new Sound("crumble",.9F,(hit+REMOVE)*50,""));
        List<String> command=new ArrayList<>(List.of("ffmpeg","-v","error","-y"));
        StringBuilder filters=new StringBuilder(),inputs=new StringBuilder();
        for(int i=0;i<tracks.size();i++) {
            var t=tracks.get(i);
            command.addAll(List.of("-i","common/src/main/resources/assets/celestial_nail/sounds/"+t.name+".ogg"));
            String transition=t.name.equals("crumble")?"":",afade=t=out:st="+(cut-.45)+":d=0.45,atrim=end="+cut;
            filters.append("["+i+":a]volume="+t.gain+t.filter+",adelay="+t.delay+":all=1"+transition+"[a"+i+"];");
            inputs.append("[a"+i+"]");
        }
        double end=(hit+END)/20.0;
        filters.append(inputs).append("amix=inputs="+tracks.size()+":normalize=0,alimiter=limit=0.89:level=0:latency=1,afade=t=out:st="+(end-.12)+":d=0.12,atrim=end="+end);
        Path wav=html.resolveSibling(html.getFileName().toString()+".wav");
        command.addAll(List.of("-filter_complex",filters.toString(),"-ar","48000",wav.toString()));
        if(new ProcessBuilder(command).inheritIO().start().waitFor()!=0) throw new java.io.IOException("Mix failed");
        Path mp3=html.resolveSibling(html.getFileName().toString()+".mp3");
        if(new ProcessBuilder("ffmpeg","-v","error","-y","-i",wav.toString(),"-c:a","libmp3lame","-q:a","2",mp3.toString())
                .inheritIO().start().waitFor()!=0) throw new java.io.IOException("Encoding failed");
        return Base64.getEncoder().encodeToString(Files.readAllBytes(mp3));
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
        for(var mesh:meshes) geometry.add("\""+vertices(mesh,false)+"\"");
        for(var piece:ImpactRubble.PIECES) geometry.add("\""+vertices(piece.faces(),true)+"\"");
        for(var piece:pieces) geometry.add("\""+vertices(piece.faces(),false)+"\"");
        for(int i=0;i<=3*(hit+END);i++) frames.add(frame(i/3f,hit));
        String atlas=Base64.getEncoder().encodeToString(Files.readAllBytes(Path.of(
                "common/src/main/resources/assets/celestial_nail/textures/entity/celestial_nail.png")));
        String shader=Files.readString(Path.of("common/src/main/resources/assets/celestial_nail/shaders/cinematic/cinematic.fsh"))
                .replace("#version 150","");
        StringJoiner pulses=new StringJoiner(",","[","]");
        for(int i=0;i<=3*(hit+END);i++) {
            float t=i/3f-hit;
            var dust=CinematicDustShape.at(t,32,H);
            pulses.add(Arrays.toString(new float[]{ImpactSequence.stage(t,ImpactSequence.FULL),
                    ImpactSequence.strength(t,ImpactSequence.FULL),dust.front(),dust.width(),dust.curtainHeight(),
                    dust.drop(),dust.plumeRadius(),dust.rise(),dust.span(),dust.top(),
                    com.nstut.celestialnail.CinematicTimeline.dust(t)}));
        }
        String html=Files.readString(Path.of("tools/nail-effects.html")).replace("__ATLAS__",atlas)
                .replace("__MIX__",soundtrack((int)hit,Path.of(args[0])))
                .replace("__SIZE__",Integer.toString(VaporNoise.SIZE))
                .replace("__VAPOR__",Base64.getEncoder().encodeToString(VaporNoise.create()))
                .replace("__POST__",shader).replace("__PULSES__",pulses.toString())
                .replace("__RUBBLE__",rubbleFrames()).replace("__ROCK_START__",Integer.toString(meshes.size()))
                .replace("__FRACTURES__",fractureFrames())
                .replace("__FRAGMENT_START__",Integer.toString(meshes.size()+ImpactRubble.PIECES.size()))
                .replace("__BODY_PARTS__",Integer.toString(CelestialNailFracture.BODY.size()))
                .replace("__DEMO__",Integer.toString(DEMO)).replace("__REMOVE__",Integer.toString(REMOVE))
                .replace("__GEOMETRY__",geometry.toString()).replace("__FRAMES__",frames.toString())
                .replace("__HIT__",Float.toString(hit)).replace("__SKY__",Float.toString(SKY));
        Files.writeString(Path.of(args[0]),html);
    }
}
