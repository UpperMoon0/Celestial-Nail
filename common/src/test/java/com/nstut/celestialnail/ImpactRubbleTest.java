package com.nstut.celestialnail;

import com.nstut.celestialnail.client.ImpactRubble;
import com.nstut.celestialnail.client.CelestialNailMesh.Point;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ImpactRubbleTest {
    private static double length(Point p) {
        return Math.sqrt(p.x()*p.x()+p.y()*p.y()+p.z()*p.z());
    }

    @Test void tinyHighPowerNailStillContainsAllAirborneStone() {
        for(float scale:new float[]{.1F,1,4}) {
            float height=CelestialNailVisuals.height(scale);
            for(var piece:ImpactRubble.PIECES) {
                for(int age=0;age<ImpactRubble.END;age++) {
                    var m=ImpactRubble.motion(piece,age,512,height);
                    if(m==null)continue;
                    for(var f:piece.faces()) {
                        assertTrue(m.apply(f.a()).y()<=CelestialNailVisuals.impactAbove(height));
                    }
                }
            }
        }
        assertTrue(CataclysmTimeline.shockRadius(70)*.94/.9<CelestialNailVisuals.IMPACT_RADIUS);
    }

    @Test void closedChippedSolidsHavePlanarFacesAndSquareTexels() {
        for(var piece:ImpactRubble.PIECES) {
            var edges=new java.util.HashMap<List<Point>,Integer>();
            for(var face:piece.faces()) {
                assertEquals(1,length(face.normal()),.00001);
                var corners=List.of(face.a(),face.b(),face.c(),face.d());
                for(int i=0;i<4;i++) {
                    Point a=corners.get(i), b=corners.get((i+1)%4);
                    edges.merge(List.of(a,b),1,Integer::sum);
                    assertTrue(face.u(a,0)>=0 && face.u(a,0)<=1);
                    assertTrue(face.v(a,0)>=0 && face.v(a,0)<=1);
                    double texels=626*Math.hypot(face.u(a,0)-face.u(b,0),face.v(a,0)-face.v(b,0));
                    assertEquals(480*length(new Point(a.x()-b.x(),a.y()-b.y(),a.z()-b.z())),texels,.001);
                }
            }
            edges.forEach((e,n)->assertEquals(1,edges.get(List.of(e.get(1),e.get(0)))));
        }
    }

    @Test void fragmentsRiseFallAndSettleDeterministically() {
        int bounces=0;
        for(var p:ImpactRubble.PIECES) {
            assertNull(ImpactRubble.motion(p,0,32,72));
            assertNull(ImpactRubble.motion(p,ImpactRubble.END-1,32,72));
            float previousY=0;
            boolean descending=false, bounced=false;
            for(float t=p.delay()+.25F;t<ImpactRubble.END;t+=.25F) {
                var m=ImpactRubble.motion(p,t,32,72);
                if(m==null) break;
                assertEquals(m,ImpactRubble.motion(p,t,32,72));
                assertEquals(1,length(m.rotate(p.axis())),.00001);
                assertTrue(m.alpha()>=0 && m.alpha()<=1);
                float y=m.center().y();
                assertTrue(y>=0 && y<65);
                if(!bounced && descending && y>previousY) {
                    assertTrue(Math.hypot(m.center().x(),m.center().z())>32);
                    bounced=true;
                    bounces++;
                }
                if(y<previousY) descending=true;
                previousY=y;
            }
            assertTrue(descending);
        }
        assertTrue(bounces>0 && bounces<ImpactRubble.PIECES.size());
    }
}
