package com.nstut.celestialnail.client;

import com.nstut.celestialnail.CataclysmTimeline;
import com.nstut.celestialnail.CelestialNailVisuals;
import java.util.EnumSet;

/** One sound clock per tracked Nail. The contact snap is local, the pressure front travels. */
public final class NailAudio {
    public enum Cue {
        SKY("sky_crack",.74F), HALO("halo",.78F), CLOSE("portal_close",.88F),
        DROP("plunge",.83F), HIT("contact",.91F), BOOM("impact_boom",1),
        DUST("dust_front",.76F), SETTLE("aftershock",.48F);
        public final String event;
        public final float gain;
        Cue(String event,float gain) {this.event=event;this.gain=gain;}
    }
    private final EnumSet<Cue> played=EnumSet.noneOf(Cue.class);

    @FunctionalInterface public interface Play { void sound(String event,float gain); }

    private void trigger(Cue cue,float elapsed,float grace,float gain,Play play) {
        if(elapsed>=0 && played.add(cue) && elapsed<grace) play.sound(cue.event,gain*cue.gain);
    }

    public void tick(float age,float launch,float impact,double distance,float gain,Play play) {
        if(impact>=0) {
            float wave=impact-CataclysmTimeline.arrival(distance);
            trigger(Cue.HIT,impact,5,gain,play);
            trigger(Cue.BOOM,wave,20,gain,play);
            trigger(Cue.DUST,wave-2,10,gain,play);
            trigger(Cue.SETTLE,wave-80,10,gain,play);
        } else if(launch>=0) {
            trigger(Cue.CLOSE,launch,6,gain,play);
            trigger(Cue.DROP,launch-CelestialNailVisuals.CLOSE_TICKS,5,gain,play);
        } else {
            trigger(Cue.SKY,age,12,gain,play);
            trigger(Cue.HALO,age-CelestialNailVisuals.READY_TICKS,10,gain,play);
        }
    }
}
