package com.nstut.celestialnail;

import com.nstut.celestialnail.client.CelestialNailMesh;
import com.nstut.celestialnail.client.CelestialNailFracture;
import com.nstut.celestialnail.client.NailMeshClipper;
import org.junit.jupiter.api.Test;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.*;

class CelestialNailMeshTest {
    @Test
    void crestRootIsClosedAgainstTheCrystal() {
        // Walk the perimeter of the root. Each edge belongs to the cap and one outer wall.
        var corners=java.util.List.of(new CelestialNailMesh.Point(.37F,6.81F,-.29F),
                new CelestialNailMesh.Point(.37F,6.81F,.29F),new CelestialNailMesh.Point(.37F,7.36F,.29F),
                new CelestialNailMesh.Point(.37F,7.36F,-.29F));
        for(int i=0;i<4;i++) {
            var a=corners.get(i);
            var b=corners.get((i+1)%4);
            long adjacent=CelestialNailMesh.BODY.stream().filter(f->{
                var vertices=java.util.List.of(f.a(),f.b(),f.c(),f.d());
                return vertices.contains(a) && vertices.contains(b);
            }).count();
            assertEquals(2,adjacent,"Exposed crest edge "+a+" to "+b);
        }
    }

    @Test
    void meshHasFiniteNormalsAndFitsItsRenderBounds() {
        assertTrue(CelestialNailMesh.BODY.size() + CelestialNailMesh.SHARDS.size() < 10000,
                "Keep the baked geometry within its per-entity vertex budget");
        Stream.concat(CelestialNailMesh.BODY.stream(), CelestialNailMesh.SHARDS.stream()).forEach(face -> {
            var n = face.normal();
            assertEquals(1, n.x()*n.x()+n.y()*n.y()+n.z()*n.z(), .001, "Degenerate face normal");
            assertTrue(face.material() >= 0 && face.material() < 8, "Atlas tile exists");
            for (var p : new CelestialNailMesh.Point[]{face.a(),face.b(),face.c(),face.d()}) {
                assertTrue(Float.isFinite(p.x()) && Float.isFinite(p.y()) && Float.isFinite(p.z()));
                assertTrue(Math.abs(p.x()) < 2 && Math.abs(p.z()) < 2 && p.y() >= -.01 && p.y() < 8,
                        "Mesh must fit expanded render bounds with its tip at the entity origin");
            }
        });
    }

    @Test
    void chasmSilhouetteKeepsItsTipAndSingleOverhang() {
        var points = CelestialNailMesh.BODY.stream()
                .flatMap(f -> Stream.of(f.a(), f.b(), f.c(), f.d())).toList();
        assertEquals(7.62, CelestialNailMesh.HEIGHT, .001);
        assertTrue(points.contains(new CelestialNailMesh.Point(0, 0, 0)));
        assertTrue(points.stream().anyMatch(p -> p.x() > 1 && p.y() > 7));
        for (var p : points) {
            double radius = Math.hypot(p.x(), p.z());
            if (p.y() < 4.8) assertTrue(radius < .52, "Shaft and crystal should stay slender");
            if (radius > .8) assertTrue(p.x() > 0 && p.y() > 7, "Only the crest projects past the collar");
        }
        assertTrue(CelestialNailMesh.BODY.stream().filter(f -> !f.emissive())
                .allMatch(f -> Stream.of(f.a(), f.b(), f.c(), f.d()).allMatch(p -> p.y() > .7)),
                "The exposed point is crystal throughout");
    }

    @Test
    void crystalShardsAreEmissiveAndStoneRemainsWorldLit() {
        assertFalse(CelestialNailMesh.SHARDS.isEmpty());
        assertTrue(CelestialNailMesh.SHARDS.stream().allMatch(CelestialNailMesh.Face::emissive));
        assertTrue(CelestialNailMesh.BODY.stream().anyMatch(CelestialNailMesh.Face::emissive));
        assertTrue(CelestialNailMesh.BODY.stream().anyMatch(f -> !f.emissive()));
    }

    @Test
    void pixelScaleSurvivesSlopesPortalCutsAndFracture() {
        for (var mesh : java.util.List.of(CelestialNailMesh.BODY, CelestialNailMesh.SHARDS)) {
            checkPixels(mesh, Float.POSITIVE_INFINITY);
            for (float cut : new float[]{.35f, 2.1f, 5.52f, 7.18f}) checkPixels(mesh, cut);
        }
        for (var pieces : java.util.List.of(CelestialNailFracture.BODY, CelestialNailFracture.SHARDS)) {
            for (var piece : pieces) checkPixels(piece.faces(), Float.POSITIVE_INFINITY);
        }
    }

    private static void checkPixels(java.util.List<CelestialNailMesh.Face> mesh, float ceiling) {
        var points = new CelestialNailMesh.Point[4];
        float[] u = new float[4], v = new float[4];
        int[] cursor = {0};
        NailMeshClipper.emit(mesh, ceiling, (face, p, s, t) -> {
            assertTrue(s >= 0 && t >= 0 && s <= 1 && t <= 1, "UV crosses a material boundary");
            int i = cursor[0]++ % 4;
            points[i] = p;
            u[i] = s;
            v[i] = t;
            for (int j = 0; j < i; j++) {
                var q = points[j];
                double length = Math.hypot(Math.hypot(p.x()-q.x(),p.z()-q.z()),p.y()-q.y());
                assertEquals(length / CelestialNailMesh.PIXEL, (CelestialNailMesh.TILE-1) * Math.hypot(s-u[j],t-v[j]), .0005);
            }
        });
    }
}
