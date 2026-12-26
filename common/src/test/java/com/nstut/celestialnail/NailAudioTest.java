package com.nstut.celestialnail;

import com.nstut.celestialnail.client.NailAudio;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NailAudioTest {
    @Test void contactIsImmediateAndPressureTravels() {
        var audio=new NailAudio();
        var heard=new ArrayList<String>();
        NailAudio.Play play=(cue,gain)->heard.add(cue);
        for(int t=0;t<=284;t++) audio.tick(t,t-240,t-284,24,1,play);
        assertEquals(List.of("sky_crack","halo","portal_close","plunge","contact"),heard);
        heard.clear();
        for(int t=0;t<10;t++) audio.tick(t+284,t+44,t,24,1,play);
        assertTrue(heard.isEmpty());
        for(int t=10;t<120;t++) {
            audio.tick(t+284,t+44,t,24,1,play);
            audio.tick(t+284,t+44,t,24,1,play);
        }
        assertEquals(List.of("impact_boom","dust_front","aftershock"),heard);
    }

    @Test void oldEventsAreNotReplayedOnTrackingOrMovingAway() {
        var audio=new NailAudio();
        NailAudio.Play unexpected=(name,gain)->fail(name);
        audio.tick(220,-1,-1,24,1,unexpected);
        audio.tick(290,50,-1,24,1,unexpected);
        audio.tick(425,185,141,24,1,unexpected);
        audio.tick(426,186,142,640,1,unexpected);
    }
}
