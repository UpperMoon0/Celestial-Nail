package com.nstut.celestialnail.client;

import com.nstut.celestialnail.CelestialNailVisuals;
import java.util.*;
import static com.nstut.celestialnail.client.CelestialNailMesh.*;

/** Baked solid sections; all faces in a fragment share one rigid transform. */
public final class CelestialNailFracture {
    public record Piece(List<Face> faces, Point pivot, float seed, boolean chip) {}
    public record Motion(Point pivot,Point axis,float cosine,float sine,float dx,float dy,float dz,float alpha) {
        public Point rotateNormal(Point v) {
            // Independent spin axes let the broken ends turn into the light.
            return v.mul(cosine).add(axis.cross(v).mul(sine)).add(axis.mul(axis.dot(v)*(1-cosine)));
        }
        public Point apply(Point p) {
            Point r=rotateNormal(p.sub(pivot));
            return new Point(pivot.x()+r.x()+dx,pivot.y()+r.y()+dy,pivot.z()+r.z()+dz);
        }
    }
    public static final List<Piece> BODY=bake();
    public static final List<Piece> SHARDS=orbitingShards();
    private CelestialNailFracture() {}
    private static List<Piece> bake() {
        Random cuts=new Random(0xC4A57L);
        List<Piece> pieces=new ArrayList<>();
        List<Face> remaining=CelestialNailMesh.BODY;
        // Saw through the entire solid, then break each course on two oblique planes.
        // Retaining the previous caps in the mesh makes the new cuts meet the old ones.
        for(int i=0;i<16;i++) {
            List<Face> course=remaining;
            if(i<15) {
                float height=(i+1)*.466F+(cuts.nextFloat()-.5F)*.115F;
                Point normal=new Point(slope(cuts),1,slope(cuts)).unit();
                Cut slice=cut(remaining,normal,height*normal.y());
                course=slice.low;
                remaining=slice.high;
            }
            double angle=cuts.nextDouble()*Math.PI;
            Cut halves=split(course,angle,cuts);
            for(var half:List.of(halves.low,halves.high)) {
                Cut quarters=split(half,angle+Math.PI/2+2.2*slope(cuts),cuts);
                pieces.add(piece(quarters.low,cuts));
                pieces.add(piece(quarters.high,cuts));
            }
        }
        // A staggered spray of bevelled stone chips and luminous core splinters.
        Random rng=new Random(0xDA57L);
        for(int i=0;i<144;i++) {
            float y=(i+rng.nextFloat())/144*HEIGHT;
            double angle=i*2.399963;
            float radius=.32F*Math.min(1,y);
            Point p=new Point(radius*(float)Math.cos(angle),y,radius*(float)Math.sin(angle));
            float size=.034F+.145F*rng.nextFloat()*(i%4==0?1:.41F);
            int mat=i%7==0?3:i%3==0?0:2;
            List<Face> chip=new ArrayList<>();
            for(var f:ImpactRubble.chunk(rng,size)) {
                chip.add(new Face(f.a().add(p),f.b().add(p),f.c().add(p),f.d().add(p),
                        f.normal(),mat,f.material()==0?1:.76F).textured());
            }
            pieces.add(new Piece(List.copyOf(chip),p,rng.nextFloat(),true));
        }
        return List.copyOf(pieces);
    }

    private static float slope(Random rng) { return (rng.nextFloat()-.5F)*.42F; }

    private static Cut split(List<Face> faces,double angle,Random rng) {
        var mid=centroid(faces);
        Point n=new Point((float)Math.cos(angle),1.8F*slope(rng),(float)Math.sin(angle)).unit();
        return cut(faces,n,mid.y()*n.y()+slope(rng)*.42F);
    }

    private static Point centroid(List<Face> faces) {
        double x=0,y=0,z=0;
        for(var f:faces) {x+=f.a().x();y+=f.a().y();z+=f.a().z();}
        return new Point((float)(x/faces.size()),(float)(y/faces.size()),(float)(z/faces.size()));
    }

    private static Piece piece(List<Face> faces,Random rng) {
        if(faces.isEmpty()) throw new IllegalStateException("Empty fracture");
        return new Piece(List.copyOf(faces),centroid(faces),rng.nextFloat(),false);
    }

    private record Cut(List<Face> low,List<Face> high) {}

    private static Cut cut(List<Face> source,Point normal,double offset) {
        List<Face> low=new ArrayList<>(),high=new ArrayList<>();
        List<Point> rim=new ArrayList<>();
        for(Face f:source) {
            Point[] v={f.a(),f.b(),f.c(),f.d()};
            int inside=0;
            for(Point p:v) if(normal.dot(p)<=offset)inside++;
            if(inside==4){low.add(f);continue;}
            if(inside==0){high.add(f);continue;}
            List<Point> a=new ArrayList<>(5),b=new ArrayList<>(5);
            Point last=f.d();
            double before=normal.dot(last)-offset;
            for(Point p:v) {
                double after=normal.dot(p)-offset;
                if((before<=0)!=(after<=0)) {
                    double t=before/(before-after);
                    Point q=last.add(p.sub(last).mul(t));
                    rim.add(q);a.add(q);b.add(q);
                }
                (after<=0?a:b).add(p);
                last=p;before=after;
            }
            clipped(low,a,f);
            clipped(high,b,f);
        }
        cap(low,high,rim,normal);
        return new Cut(low,high);
    }

    private static void clipped(List<Face> out,List<Point> polygon,Face original) {
        Point a=polygon.get(0);
        for(int i=1;i+1<polygon.size();i++) {
            Point b=polygon.get(i),c=polygon.get(i+1);
            Point cross=b.sub(a).cross(c.sub(a));
            if(cross.dot(cross)>1e-13)
                out.add(new Face(a,b,c,c,original.normal(),original.material(),original.shade(),original.mapping()));
        }
    }

    // Project the slice onto its own plane. The convex envelope bridges recessed
    // ornaments without generating a separate set of walls for every tiny inlay.
    private static void cap(List<Face> low,List<Face> high,List<Point> rim,Point n) {
        Point u=(Math.abs(n.y())<.9?new Point(0,1,0):new Point(1,0,0)).cross(n).unit();
        Point v=n.cross(u);
        rim.sort(Comparator.comparingDouble(u::dot).thenComparingDouble(v::dot));
        List<Point> hull=new ArrayList<>();
        for(int pass=0;pass<2;pass++) {
            int start=hull.size();
            for(Point q:rim) {
                while(hull.size()>=start+2) {
                    Point a=hull.get(hull.size()-2),b=hull.get(hull.size()-1);
                    if(b.sub(a).cross(q.sub(a)).dot(n)>1e-7)break;
                    hull.remove(hull.size()-1);
                }
                hull.add(q);
            }
            hull.remove(hull.size()-1);
            Collections.reverse(rim);
        }
        Point center=new Point(0,0,0);
        for(Point p:hull) center=center.add(p);
        center=center.mul(1./hull.size());
        // Both halves share a jagged break. The raised interior on one side
        // fits the opposite recess, while the outer vertices stay on the seam.
        boolean crystal=center.y()<.9;
        Point ridge=center.add(n.mul(.043*Math.sin(center.y()*48+n.x()*7)));
        Point[] inner=new Point[hull.size()];
        for(int i=0;i<hull.size();i++) {
            double grain=Math.sin(i*45.17+center.y()*18);
            inner[i]=center.add(hull.get(i).sub(center).mul(.78+.16*grain)).add(n.mul(.018*grain));
        }
        for(int i=0;i<hull.size();i++) {
            int j=(i+1)%hull.size();
            Point a=hull.get(i),b=hull.get(j),c=inner[i],d=inner[j];
            int edge=crystal?4:(i%4==1?0:2);
            facet(low,high,a,b,d,edge,.84F);
            facet(low,high,a,d,c,edge,.74F);
            facet(low,high,c,d,ridge,crystal?3:2,.95F);
        }
    }

    private static void facet(List<Face> low,List<Face> high,Point a,Point b,Point c,int material,float shade) {
        Point cross=b.sub(a).cross(c.sub(a));
        if(cross.dot(cross)<1e-14)return;
        Point n=cross.unit();
        low.add(new Face(a,b,c,c,n,material,shade).textured());
        high.add(new Face(b,a,c,c,n.mul(-1),material,shade).textured());
    }

    private static List<Piece> orbitingShards() {
        Random rng=new Random(124);
        return ORBITERS.stream().map(mesh->piece(mesh,rng)).toList();
    }

    public static Motion motion(Piece piece,float age) {
        Point p=piece.pivot();float seed=piece.seed();
        float release=6+p.y()/CelestialNailMesh.HEIGHT*9+seed*4;
        // Open actual fragment boundaries before release, instead of painting cracks on each face.
        float strain=CelestialNailVisuals.smooth((age-(release-6))/6);
        float separation=strain*(.008F+seed*.009F);
        float fall=Math.max(0,age-release);
        // Impulse decays with air drag. The dense shell drops through the slower dust.
        float spin=piece.chip()?4.5F:1;
        double bearing=seed*51.8;
        Point axis=new Point((float)Math.cos(bearing),seed-.5F,(float)Math.sin(bearing)).unit();
        double turn=strain*.009+fall*(.036+.064*seed)*spin;
        float length=(float)Math.hypot(p.x(),p.z());
        float drift=1-(float)Math.exp(-fall*.068F);
        float burst=separation+drift*(piece.chip()?1.35F+2.8F*seed:.48F+seed*1.26F);
        float lift=piece.chip()?.025F+.095F*seed:.014F*seed;
        float alpha=1-CelestialNailVisuals.smooth((fall-17-5*seed)/13);
        if(piece.chip()) alpha*=CelestialNailVisuals.smooth(fall/1.5F);
        return new Motion(p,axis,(float)Math.cos(turn),(float)Math.sin(turn),
                length<.001F?0:p.x()/length*burst,fall*(lift-.009F*fall),length<.001F?0:p.z()/length*burst,alpha);
    }
}
