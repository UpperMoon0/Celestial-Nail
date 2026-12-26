package com.nstut.celestialnail;

import com.nstut.celestialnail.client.NailEffects;
import com.nstut.celestialnail.client.VaporNoise;
import java.util.IdentityHashMap;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.nstut.celestialnail.client.CelestialNailMesh.*;
import static org.junit.jupiter.api.Assertions.*;

class NailEffectsTest {
    @Test void launchAndClosingEmblemFitTheirVerticalBounds() {
        for(var face:PORTAL_BEAM)for(var p:List.of(face.a(),face.b(),face.c(),face.d()))
            assertTrue(.014+p.y()*.45*.18>=-CelestialNailVisuals.LAUNCH_BELOW);
        for(var mesh:List.of(PORTAL_HALO,PORTAL_RIM,PORTAL_SPARKS,PORTAL_CORE))
            for(var f:mesh)for(var p:List.of(f.a(),f.b(),f.c(),f.d()))
                assertTrue(.31*Math.sqrt(p.x()*p.x()+p.y()*p.y()+p.z()*p.z())<CelestialNailVisuals.SIGIL_ABOVE);
    }

    @Test void removalFreezesFlightAndOnlyBreaksExposedStone() {
        assertEquals(NailEffects.yaw(280,40,-1,0),NailEffects.yaw(300,60,-1,20),.0001F);
        assertEquals(0,NailEffects.removal(96,204,0,72,32,30,-1,20).span());
        var partial=NailEffects.removal(96,204,0,72,32,120,-1,20);
        assertEquals(54,partial.span(),.001);
        assertEquals(204,partial.tip()+partial.span(),.001);
        assertEquals(-CataclysmTimeline.pierceDepth(32,72,5),
                NailEffects.removal(96,204,0,72,32,300,25,20).tip(),.001);
    }

    @Test void cameraFacingNailWinsWhenEqualStrengthEventsOverlap() {
        assertTrue(NailEffects.priority(1,120,1)>NailEffects.priority(1,80,-1));
        assertTrue(NailEffects.priority(1,80,1)>NailEffects.priority(1,120,1));
    }

    private static IdentityHashMap<List<Face>, Float> layers(float age, float launch, float impact, int mode) {
        var result = new IdentityHashMap<List<Face>, Float>();
        NailEffects.emit(age, launch, impact, -1, 72, 108, 0, mode, (mesh,y,w,h,yaw,alpha) -> {
            assertFalse(mesh.isEmpty());
            assertTrue(Float.isFinite(y) && Float.isFinite(yaw));
            assertTrue(w > 0 && h > 0 && Float.isFinite(w+h));
            assertTrue(alpha >= 0 && alpha <= 1);
            result.put(mesh, alpha);
        });
        return result;
    }

    @Test void openingHoverAndPlungeHaveDistinctLayers() {
        var opening = layers(24,-1,-1,2);
        assertTrue(opening.containsKey(PORTAL_RIM));
        assertFalse(opening.containsKey(CONSTELLATIONS));
        var hover = layers(200,-1,-1,2);
        assertTrue(hover.containsKey(CONSTELLATIONS));
        assertFalse(hover.containsKey(PLUNGE));
        var flight = layers(280,40,-1,2);
        assertFalse(flight.containsKey(PORTAL_RIM));
        assertTrue(flight.containsKey(PLUNGE));
        for (int i=0; i<500; i++) layers(i,i-240,i-284,2);
    }

    @Test void emblemStaysWithinClearSkyAndHoldsThroughCharge() {
        for(int tick=20;tick<=264;tick++) {
            int[] layers={0};
            NailEffects.emit(tick,tick-240,-1,-1,72,108,0,2,(mesh,y,w,h,yaw,alpha)->{
                if(!NailEffects.sigil(mesh)) return;
                assertEquals(108,y);
                assertEquals(mesh==PORTAL_SPARKS?.86F:1F,alpha,.001);
                if(mesh==PORTAL_RIM) assertEquals(.31F*72,w,.001);
                layers[0]++;
            });
            assertEquals(4,layers[0]);
        }
        for(var mesh:List.of(PORTAL_RIM,PORTAL_HALO,PORTAL_SPARKS))
            for(var face:mesh) for(var v:List.of(face.a(),face.b(),face.c(),face.d()))
                assertTrue(Math.hypot(v.x(),v.z())*.31 < .335);
    }

    @Test void contactRespectsFlashSettingsAndFades() {
        var full = layers(292,52,8,ImpactSequence.FULL);
        var reduced = layers(292,52,8,ImpactSequence.REDUCED);
        var off = layers(292,52,8,ImpactSequence.OFF);
        for (var mesh : List.of(IMPACT_RAYS,IMPACT_COLUMN)) {
            assertTrue(full.get(mesh) > reduced.get(mesh));
            assertFalse(off.containsKey(mesh));
            assertFalse(layers(320,80,36,ImpactSequence.FULL).containsKey(mesh));
        }
        assertFalse(full.containsKey(PLUNGE));
    }

    @Test void vaporRepeatsAcrossTheTextureBoundaryWithoutASeam() {
        byte[] noise = VaporNoise.create();
        assertArrayEquals(noise, VaporNoise.create());
        int size = VaporNoise.SIZE;
        assertEquals(2*size*size*size, noise.length);
        for(int stride : new int[]{2,2*size,2*size*size}) {
            int variation = 0;
            for(int i=0; i<noise.length; i++) {
                int j = (i/stride)%size==size-1 ? i-(size-1)*stride : i+stride;
                int delta = Math.abs((noise[i]&255)-(noise[j]&255));
                assertTrue(delta<=49);
                variation+=delta;
            }
            assertTrue(variation>noise.length*5);
        }
    }

    @Test void launchKeepsHoverOrientationAndContactStopsRotation() {
        assertEquals(NailEffects.yaw(240,-1,-1,-1), NailEffects.yaw(240,0,-1,-1));
        assertEquals(NailEffects.yaw(284,44,0,-1), NailEffects.yaw(310,70,26,-1));
    }
}
