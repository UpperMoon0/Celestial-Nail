package com.nstut.celestialnail.client;

import com.nstut.celestialnail.CataclysmTimeline;
import com.nstut.celestialnail.CelestialNailVisuals;
import com.nstut.celestialnail.ImpactSequence;
import java.util.List;

import static com.nstut.celestialnail.CelestialNailVisuals.smooth;
import static com.nstut.celestialnail.client.CelestialNailMesh.*;

/** Stateless poses shared by the three render adapters and offline viewer.
 * All translations are relative to the tracked entity, in blocks. */
public final class NailEffects {
    private NailEffects() {}

    @FunctionalInterface
    public interface Layer {
        void draw(List<Face> mesh, float y, float width, float height, float yaw, float alpha);
    }

    public static boolean sigil(List<Face> mesh) {
        return mesh==PORTAL_CORE || mesh==PORTAL_HALO || mesh==PORTAL_RIM || mesh==PORTAL_SPARKS;
    }

    public record Removal(double tip,float span) {}

    /** Freeze the anchor at removal. Only the part below the rift can shed dust. */
    public static Removal removal(double y,double portal,double hit,float height,float power,
                                  float summoned,float impact,float crumble) {
        if(impact>=0) return new Removal(hit-CataclysmTimeline.pierceDepth(power,height,
                Math.max(0,impact-crumble)),height);
        float offset=(float)(portal-y);
        float hidden=CelestialNailVisuals.emergenceOffset(offset,summoned-crumble);
        return new Removal(y+hidden,Math.min(height,Math.max(0,offset-hidden)));
    }

    public static double priority(float intensity,double distance,double facing) {
        return intensity*(.05+.95*Math.max(0,facing))/(1+distance/256);
    }

    public static float yaw(float age,float launch,float impact,float crumble) {
        float elapsed=Math.max(0,age-Math.max(0,crumble));
        if(launch<0) return elapsed*.12F;
        float flight=Math.max(0,launch-Math.max(0,Math.max(impact,crumble)));
        return (age-launch)*.12F + flight*.12F + .75F*flight*smooth(flight/30);
    }

    public static void emit(float age,float launch,float impact,float crumble,float height,
                            float portalY,float hitY,int mode,Layer out) {
        float charge=CataclysmTimeline.charge(launch);
        float open=CelestialNailVisuals.opening(age,launch)*(crumble<0?1:1-smooth(crumble/15));
        if(open>.001F && impact<0) {
            // Hold the emblem steady during charge, then contract as the tip releases.
            float size=height*.31F*smooth(age/20)*(1-smooth((launch-24)/6));
            float light=smooth(age/10)*(1-smooth((launch-26)/4))*(crumble<0?1:1-smooth(crumble/15));
            float flare=1-smooth((age-5)/18);
            float spin=15+age*.12F+charge*30;
            float core=size*(.17F+.25F*flare+.40F*charge+.024F*(float)Math.cos(age*.075));
            out.draw(PORTAL_HALO,portalY,size,size,spin,light);
            out.draw(PORTAL_CORE,portalY,core,core,0,light);
            out.draw(PORTAL_RIM,portalY,size,size,spin,light);
            out.draw(PORTAL_SPARKS,portalY,size,size,-spin*1.32F,light*.86F);
        }
        if(crumble>=0) return;
        if(impact<0) {
            float drift=smooth((age-CelestialNailVisuals.READY_TICKS+16)/20)*(1-charge);
            if(drift>.001F) {
                float y=(float)Math.sin(age*.034)*height*.018F;
                out.draw(CONSTELLATIONS,y,height,height,age*.37F,.86F*drift);
            }
            if(charge>0) {
                out.draw(PLUNGE,0,height,height,age*1.4F,.69F*charge);
                float width=height*(.06F+.12F*charge);
                out.draw(PORTAL_BEAM,height*.014F,width,width*.45F,-age,charge);
            }
            return;
        }
        float emphasis=mode==ImpactSequence.FULL?1:mode==ImpactSequence.REDUCED?.32F:0;
        if(impact<28 && emphasis>0) {
            float fade=1-smooth(impact/28);
            float spread=.12F+.94F*smooth(impact/24);
            out.draw(IMPACT_COLUMN,hitY,height*spread,height*(.02F+1.8F*smooth(impact/7)),0,fade*emphasis);
            out.draw(IMPACT_RAYS,hitY,height*spread,height*(.013F+.86F*impact*(28-impact)/196),
                    0,fade*emphasis);
        }
        float radius=CataclysmTimeline.shockRadius(impact);
        if(radius>0 && impact<70) {
            out.draw(SHOCK_SURFACE,hitY+1,radius/.9F,1,0,1-impact/70);
        }
        if(impact>24) {
            float fade=.52F*smooth((impact-24)/48)*CataclysmTimeline.aftermath(impact);
            if(fade>.001F) out.draw(CONSTELLATIONS,hitY,height,height*.51F,age*.16F,fade);
        }
    }
}
