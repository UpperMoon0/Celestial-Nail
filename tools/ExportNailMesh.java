import com.nstut.celestialnail.client.CelestialNailMesh;
import java.util.stream.Stream;

/** Export the exact game mesh for offline visual inspection, without a Minecraft client. */
public final class ExportNailMesh {
    public static void main(String[] args) {
        System.out.println("# bodyFaces=" + CelestialNailMesh.BODY.size() + " height=" + CelestialNailMesh.HEIGHT);
        Stream.concat(CelestialNailMesh.BODY.stream(), CelestialNailMesh.SHARDS.stream()).forEach(f -> {
            System.out.print(f.material() + " " + f.shade());
            for (var p : new CelestialNailMesh.Point[]{f.a(), f.b(), f.c(), f.d()})
                System.out.print(" " + p.x() + " " + p.y() + " " + p.z());
            System.out.print(" 1");
            for (var p : new CelestialNailMesh.Point[]{f.a(), f.b(), f.c(), f.d()})
                System.out.print(" " + f.u(p,0) + " " + f.v(p,0));
            System.out.println();
        });
    }
}
