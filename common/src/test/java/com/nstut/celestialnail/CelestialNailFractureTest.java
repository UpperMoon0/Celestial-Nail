package com.nstut.celestialnail;
import com.nstut.celestialnail.client.CelestialNailFracture;
import com.nstut.celestialnail.client.CelestialNailMesh;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CelestialNailFractureTest {
    private double distance(CelestialNailMesh.Point a,CelestialNailMesh.Point b) {
        return Math.sqrt(Math.pow(a.x()-b.x(),2)+Math.pow(a.y()-b.y(),2)+Math.pow(a.z()-b.z(),2));
    }
    @Test void fragmentsHoldTheirShapeAndHaveBoundedGeometry() {
        int count=0;
        for(var piece:CelestialNailFracture.BODY) {
            count+=piece.faces().size();var face=piece.faces().get(0);
            for(float age:new float[]{0,8,16,24,36,54}) {
                var motion=CelestialNailFracture.motion(piece,age);
                assertEquals(distance(face.a(),face.c()),distance(motion.apply(face.a()),motion.apply(face.c())),.00001);
                assertTrue(motion.alpha()>=0 && motion.alpha()<=1);
            }
            assertEquals(0,distance(face.a(),CelestialNailFracture.motion(piece,0).apply(face.a())),.00001);
            assertEquals(0,CelestialNailFracture.motion(piece,CelestialNailVisuals.CRUMBLE_TICKS).alpha());
        }
        assertTrue(count>CelestialNailMesh.BODY.size(),"Fractures require interior surfaces");
        assertTrue(count<35000,"Temporary geometry must remain bounded");
    }
    @Test void mainPiecesStayThickWhenViewedEdgeOn() {
        int count=0;
        for(var piece:CelestialNailFracture.BODY) {
            if(piece.chip())continue;
            count++;
            // Sample widths on the sphere, including directions oblique to the shaft.
            for(int i=0;i<96;i++) {
                double y=1-(i+.5)/48, r=Math.sqrt(1-y*y);
                double x=r*Math.cos(i*2.399963),z=r*Math.sin(i*2.399963);
                double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
                for(var f:piece.faces()) {
                    var p=f.a();
                    double t=p.x()*x+p.y()*y+p.z()*z;
                    min=Math.min(min,t);max=Math.max(max,t);
                }
                assertTrue(max-min>.12,"Thin section "+count+" width "+(max-min));
            }
        }
        assertEquals(64,count);
        assertEquals(15,CelestialNailFracture.SHARDS.size(),"Orbiting cubes must stay together");
    }

    @Test void secondaryChipsReleaseAcrossTheHeightAndClearTheShell() {
        int airborne=0;
        for(var piece:CelestialNailFracture.BODY) {
            if(!piece.chip())continue;
            assertEquals(0,CelestialNailFracture.motion(piece,0).alpha());
            var motion=CelestialNailFracture.motion(piece,24);
            assertTrue(motion.alpha()>0);
            if(Math.hypot(motion.dx(),motion.dz())>1)airborne++;
        }
        assertTrue(airborne>50);
    }

    @Test void releasedFragmentsAccelerateDownInsteadOfDriftingAtConstantSpeed() {
        for(var piece:CelestialNailFracture.BODY) {
            float y20=CelestialNailFracture.motion(piece,20).dy();
            float y25=CelestialNailFracture.motion(piece,25).dy();
            float y30=CelestialNailFracture.motion(piece,30).dy();
            assertTrue(y30-y25<y25-y20);
        }
    }
}
