package com.nstut.celestialnail.client;

import java.util.ArrayList;
import java.util.List;

/** Loader-independent, baked geometry in blocks. The crystal point is the entity origin. */
public final class CelestialNailMesh {
    public record Point(float x, float y, float z) {
        Point add(Point b) { return p(x + b.x, y + b.y, z + b.z); }
        Point sub(Point b) { return p(x - b.x, y - b.y, z - b.z); }
        Point mul(double s) { return p(x * s, y * s, z * s); }
        Point cross(Point b) { return p(y*b.z-z*b.y, z*b.x-x*b.z, x*b.y-y*b.x); }
        float dot(Point b) { return x*b.x + y*b.y + z*b.z; }
        Point unit() { return mul(1.0 / Math.sqrt(x*x+y*y+z*z)); }
    }
    public record Face(Point a, Point b, Point c, Point d, Point normal, int material, float shade,
                       Mapping mapping) {
        public Face(Point a, Point b, Point c, Point d, Point normal, int material, float shade) {
            this(a,b,c,d,normal,material,shade,null);
        }
        public boolean emissive() { return material >= 3; }
        public Face textured() {
            return new Face(a,b,c,d,normal,material,shade,Mapping.forPlane(this));
        }
        public float u(Point point, float fallback) {
            return mapping == null ? fallback : mapping.u(point);
        }
        public float v(Point point, float fallback) {
            return mapping == null ? fallback : mapping.v(point);
        }
    }

    // Tile centers span 15 intervals. Use orthonormal axes so a sloped surface
    // receives exactly the same texel density as a vertical or horizontal one.
    public static final float PIXEL = 1f / 16;
    public record Mapping(Point across, Point up, float left, float bottom) {
        private static Mapping forPlane(Face f) {
            Point n = f.normal();
            Point axis = Math.abs(n.y()) > .999 ? p(0,0,-1) : p(0,1,0);
            Point across = axis.cross(n).unit();
            Point up = n.cross(across).unit();
            return new Mapping(across, up, origin(f,across), origin(f,up));
        }

        // Snap translations to whole texels so adjoining coplanar faces agree.
        private static float origin(Face f, Point axis) {
            float min = Math.min(Math.min(axis.dot(f.a),axis.dot(f.b)),Math.min(axis.dot(f.c),axis.dot(f.d)));
            return (float)Math.floor(min / PIXEL) * PIXEL;
        }

        float u(Point point) { return (across.dot(point) - left) / (15 * PIXEL); }
        float v(Point point) { return (up.dot(point) - bottom) / (15 * PIXEL); }
    }

    private static List<Face> texturedMesh(List<Face> raw) {
        List<Face> result = new ArrayList<>();
        for (Face f : raw) {
            Point delta = f.d.sub(f.a);
            if (Math.abs(delta.dot(f.normal)) > .000001 || tooLong(f.a,f.b,f.c,f.d)) {
                triangle(result,f.a,f.b,f.c,f);
                if (!f.c.equals(f.d)) triangle(result,f.a,f.c,f.d,f);
            } else {
                result.add(f.textured());
            }
        }
        return List.copyOf(result);
    }

    private static boolean tooLong(Point... points) {
        // Leave one pixel of headroom for origin snapping and roundoff.
        for (int i = 0; i < points.length; i++) {
            for (int j = 0; j < i; j++) {
                Point edge = points[i].sub(points[j]);
                if (edge.dot(edge) > .86 * .86) return true;
            }
        }
        return false;
    }

    // Bisect oversized facets at bake time. Nothing wraps into the next material.
    private static void triangle(List<Face> result, Point a, Point b, Point c, Face source) {
        if (tooLong(a,b,c)) {
            Point ab = a.add(b).mul(.5), bc = b.add(c).mul(.5), ca = c.add(a).mul(.5);
            triangle(result,a,ab,ca,source);
            triangle(result,ab,b,bc,source);
            triangle(result,ca,bc,c,source);
            triangle(result,ab,bc,ca,source);
        } else {
            Point n = b.sub(a).cross(c.sub(a)).unit();
            result.add(new Face(a,b,c,c,n,source.material,source.shade).textured());
        }
    }

    private static final int IVORY = 0, GOLD = 1, STONE = 2, BLUE = 3, CYAN = 4;
    public static final List<Face> BODY;
    public static final List<Face> SHARDS;
    public static final List<Face> PORTAL_CORE, PORTAL_RIM, PORTAL_HALO, PORTAL_SPARKS, PORTAL_BEAM;
    public static final List<Face> DEBRIS, SHOCK_SURFACE, IMPACT_COLUMN;
    public static final float HEIGHT;
    private final List<Face> faces = new ArrayList<>();
    private static final double STEP = Math.PI / 4;
    private static final double RADIUS = .455;
    private static final double FLAT = RADIUS * Math.cos(STEP / 2);
    private static final double SHOULDER = 4.84;
    private static final double NECK = 6.48;
    private static final double FLARE = (.625 - RADIUS) * Math.cos(STEP / 2) / (NECK - SHOULDER);
    // Shared corner samples keep the luminous fault continuous across the eight plates.
    private static final double[] BREAK = {.94, 1.12, .82, 1.24, .90, 1.05, 1.19, .89};
    private static final double[] FAULT = {2.12, 1.96, 1.71, 1.86, 2.02, 2.13, 1.84, 2.06};
    private static final double[][] KITE = {{0,-1},{1,0},{0,1},{-1,0}};
    private static final double[][] DROP = {{0,-1},{.72,-.24},{1,.28},{.76,.71},
            {0,1},{-.76,.71},{-1,.28},{-.72,-.24}};
    static {
        CelestialNailMesh model = new CelestialNailMesh();
        model.build();
        BODY = texturedMesh(model.faces);
        HEIGHT = (float) BODY.stream().flatMap(f -> java.util.stream.Stream.of(f.a(),f.b(),f.c(),f.d()))
                .mapToDouble(Point::y).max().orElseThrow();
        model.faces.clear();
        for (int i = 0; i < 15; i++) {
            double a = i * 2.399963;
            double r = .61 + (i % 3) * .12;
            model.floatingShard(p(Math.cos(a)*r, .28 + (i%5)*.30, Math.sin(a)*r),.044+(i%3)*.013,a);
        }
        SHARDS = texturedMesh(model.faces);
        model.faces.clear(); model.portalDisc(); PORTAL_CORE=List.copyOf(model.faces);
        model.faces.clear();
        model.portalBand(.965,1.005,.008,7); model.portalBand(1.006,1.035,.009,6);
        PORTAL_RIM=List.copyOf(model.faces);
        model.faces.clear();
        model.portalBand(1.035,1.08,.006,6); model.portalBand(1.08,1.17,.004,3);
        PORTAL_HALO=List.copyOf(model.faces);
        model.faces.clear();
        for(int i=0;i<48;i++) {
            double angle=i*2.399963, r=1.04+(i%7)*.065;
            model.crystal(radial(angle,r,(i%5)*.045),.009+(i%3)*.004,.03+(i%4)*.009,4,angle);
        }
        PORTAL_SPARKS=List.copyOf(model.faces);
        model.faces.clear();
        // Crossed tapered light planes: visible from every azimuth, with no camera billboard.
        for(int i=0;i<4;i++) {
            double a=i*Math.PI/4;
            model.tri(panel(a,-.012,0,0),panel(a,.012,0,0),p(0,3.8,0),7);
            model.tri(panel(a,.009,0,0),panel(a,-.009,0,0),p(0,-1.55,0),6);
            model.tri(panel(a,-.095,0,0),panel(a,.095,0,0),p(0,.65,0),6);
            model.tri(panel(a,.07,0,0),panel(a,-.07,0,0),p(0,-.55,0),6);
        }
        PORTAL_BEAM=List.copyOf(model.faces);
        model.faces.clear();
        for(int i=0;i<24;i++) {
            double a=i*2.399963,r=.23+(i%4)*.035,y=.05+(i%8)*.04;
            model.beam(radial(a,r,y),radial(a+.025,r,y+.017),.012+(i%3)*.004,2);
        }
        DEBRIS=List.copyOf(model.faces);
        model.faces.clear();
        // Ordinary geometry survives replacement of Minecraft's shaders by Iris/Oculus.
        for(int i=0;i<192;i++) {
            double a=i*Math.PI*2/192,b=(i+1)*Math.PI*2/192;
            for(int band=0;band<4;band++) {
                double inner=.86+band*.02,outer=inner+.02;
                model.face(radial(a,inner,0),radial(b,inner,0),radial(b,outer,0),radial(a,outer,0),8);
            }
        }
        SHOCK_SURFACE=List.copyOf(model.faces);
        model.faces.clear(); model.ring(0,1,.035,.006,7); IMPACT_COLUMN=List.copyOf(model.faces);
    }
    private static Point p(double x, double y, double z) { return new Point((float)x,(float)y,(float)z); }
    private void face(Point a, Point b, Point c, Point d, int mat) {
        Point n = b.sub(a).cross(c.sub(a)).unit();
        float shade = (float)(.84 + .08*n.y + .10*n.x - .04*n.z);
        if (mat >= BLUE) shade = (float)(.83 + .17*Math.abs(n.x));
        if (mat >= 5) shade = 1;
        faces.add(new Face(a,b,c,d,n,mat,shade));
    }
    private void tri(Point a, Point b, Point c, int mat) { face(a,b,c,c,mat); }
    private static Point radial(double angle, double r, double y) {
        return p(Math.sin(angle)*r,y,Math.cos(angle)*r);
    }
    /** Local coordinates on one of the eight shaft faces. */
    private static Point panel(double angle, double x, double y, double depth) {
        return p(Math.cos(angle)*x+Math.sin(angle)*depth,y,-Math.sin(angle)*x+Math.cos(angle)*depth);
    }
    private void ring(double bottom, double top, double r0, double r1, int mat) {
        for (int i=0;i<8;i++) {
            double a=(i-.5)*Math.PI/4, b=(i+.5)*Math.PI/4;
            Point x=radial(a,r0,bottom), y=radial(b,r0,bottom);
            Point z=radial(b,r1,top), w=radial(a,r1,top);
            face(x,y,z,w,mat);
            tri(p(0,top,0),w,z,mat);
            tri(p(0,bottom,0),y,x,mat);
        }
    }
    /** Square-section raised molding; no smooth tubes or round surfaces. */
    private void beam(Point a, Point b, double width, int mat) {beam(a,b,width,mat,true,true);}
    private void beam(Point a, Point b, double width, int mat,boolean capStart,boolean capEnd) {
        Point direction=b.sub(a).unit();
        Point u=direction.cross(Math.abs(direction.y)<.9?p(0,1,0):p(1,0,0)).unit().mul(width/2);
        Point v=direction.cross(u).unit().mul(width/2);
        Point[] lo={a.add(u).add(v),a.sub(u).add(v),a.sub(u).sub(v),a.add(u).sub(v)};
        Point[] hi={b.add(u).add(v),b.sub(u).add(v),b.sub(u).sub(v),b.add(u).sub(v)};
        for(int i=0;i<4;i++) { int j=(i+1)%4; face(lo[i],lo[j],hi[j],hi[i],mat); }
        if(capStart)face(lo[3],lo[2],lo[1],lo[0],mat);
        if(capEnd)face(hi[0],hi[1],hi[2],hi[3],mat);
    }
    private void path(double angle, double depth, double width, int mat, double... xy) {
        for(int i=0;i<xy.length-2;i+=2)
            beam(panel(angle,xy[i],xy[i+1],depth),panel(angle,xy[i+2],xy[i+3],depth),width,mat,i==0,i==xy.length-4);
    }
    private void floatingShard(Point center,double size,double angle) {
        Point[] v=new Point[8];
        double ca=Math.cos(angle),sa=Math.sin(angle),cp=Math.cos(.48),sp=Math.sin(.48);
        for(int i=0;i<8;i++) {
            double x=((i&1)==0?-.5:.5)*size,y=((i&2)==0?-.5:.5)*size,z=((i&4)==0?-.5:.5)*size;
            double yy=y*cp-z*sp,zz=y*sp+z*cp;
            v[i]=center.add(p(x*ca-zz*sa,yy,x*sa+zz*ca));
        }
        int[][] panels={{0,1,3,2},{4,6,7,5},{0,4,5,1},{2,3,7,6},{0,2,6,4},{1,5,7,3}};
        for(int i=0;i<panels.length;i++){int[] q=panels[i];face(v[q[0]],v[q[1]],v[q[2]],v[q[3]],i==3?CYAN:BLUE);}
        for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit*=2)if((i&bit)==0)beam(v[i],v[i|bit],.0035,6,false,false);
    }
    private void crystal(Point center,double radius,double height,int sides,double angle) {
        Point top=center.add(p(0,height*.42,0)), bottom=center.sub(p(0,height*.58,0));
        for(int i=0;i<sides;i++) {
            Point a=center.add(radial(angle+i*Math.PI*2/sides,radius,0));
            Point b=center.add(radial(angle+(i+1)*Math.PI*2/sides,radius,0));
            tri(a,b,top,i%5==0?CYAN:BLUE); tri(b,a,bottom,i%5==2?CYAN:BLUE);
            beam(a,b,.007,CYAN); beam(a,bottom,.006,CYAN);
        }
    }

    private void build() {
        crystalPoint();
        for (int i = 0; i < 8; i++) {
            shaft(i);
            tracery(i * STEP, i % 2 == 0);
        }
        ring(SHOULDER, NECK, RADIUS, .625, IVORY);
        ring(NECK, 6.54, .625, .703, GOLD);
        ring(6.54, 6.61, .703, .748, IVORY);
        ring(6.61, 6.68, .748, .748, IVORY);
        ring(6.68, 6.705, .748, .731, GOLD);
        ring(6.705, 6.76, .731, .653, IVORY);
        crown();
    }

    private void shaft(int i) {
        double angle = i * STEP;
        int next = (i + 1) % 8;
        double w = RADIUS * Math.sin(STEP / 2);
        double s = i % 2 == 0 ? 1 : -1;
        double[] x = {-w, -.079, -.052, .044, .072, w};
        double[] edge = {BREAK[i], BREAK[i] + .07*s, .97, .91, 1.04, BREAK[next]};
        double[] crack = {FAULT[i], FAULT[i] - .06, FAULT[i] - .15*s,
                FAULT[next] + .08*s, FAULT[next] + .03, FAULT[next]};
        for (int j = 1; j < x.length; j++) {
            Point a = panel(angle, x[j-1], edge[j-1], FLAT);
            Point b = panel(angle, x[j], edge[j], FLAT);
            Point c = panel(angle, x[j], crack[j], FLAT);
            Point d = panel(angle, x[j-1], crack[j-1], FLAT);
            Point gap = p(0, .026, 0);
            // Keep the long central part of each plate on one tile, even at a jagged break.
            face(a, b, panel(angle,x[j],1.28,FLAT), panel(angle,x[j-1],1.28,FLAT), IVORY);
            face(panel(angle,x[j-1],1.55,FLAT), panel(angle,x[j],1.55,FLAT), c, d, IVORY);
            face(d, c, c.add(gap), d.add(gap), BLUE);
            face(d.add(gap), c.add(gap), panel(angle, x[j], 2.45, FLAT),
                    panel(angle, x[j-1], 2.45, FLAT), IVORY);
            face(b, a, panel(angle,x[j-1]*.72,a.y(),FLAT*.72), panel(angle,x[j]*.72,b.y(),FLAT*.72), STONE);
        }
        face(panel(angle,-w,1.28,FLAT), panel(angle,w,1.28,FLAT),
                panel(angle,w,1.55,FLAT), panel(angle,-w,1.55,FLAT), IVORY);
        double rowHeight = (SHOULDER - 2.45) / 4;
        for (int row = 0; row < 4; row++) {
            double y = 2.45 + row * rowHeight;
            face(panel(angle,-w,y,FLAT), panel(angle,w,y,FLAT),
                    panel(angle,w,y+rowHeight,FLAT), panel(angle,-w,y+rowHeight,FLAT), IVORY);
        }
        path(angle, FLAT+.002, .018, BLUE, -.079,crack[1], -.079,1.54, .034*s,1.46, .034*s,.99);
        if (i % 2 == 0) {
            path(angle, FLAT+.003, .012, BLUE, 0,3.66, 0,4.71);
            inset(angle, 3.42, .136, .24, FLAT, 0, KITE);
            inset(angle, 4.77, .032, .042, FLAT, 0, KITE);
        } else {
            for (int sign : new int[]{-1,1}) {
                path(angle, FLAT+.002, .015, BLUE, sign*.072,sign > 0 ? crack[4] : crack[1], sign*.072,3.03,
                        sign*.111,3.11, sign*.111,4.61, sign*.039,4.83);
            }
        }
    }

    private void crystalPoint() {
        for (int i = 0; i < 8; i++) {
            Point a = heel(i), b = heel((i+1)%8);
            Point c = radial((i+.5)*STEP,.425,1.32);
            Point d = radial((i-.5)*STEP,.425,1.32);
            tri(b, a, p(0,0,0), i == 1 || i == 5 ? CYAN : BLUE);
            tri(a,b,d,i == 3 || i == 7 ? CYAN : BLUE);
            tri(d,b,c,i % 3 == 0 ? CYAN : BLUE);
            tri(d,c,p(0,1.32,0),BLUE);
        }
    }

    private static Point heel(int i) {
        return radial((i-.5)*STEP+.15, .32+.034*(i%3), .26+.075*((i*3)%5));
    }

    // Follow the backing slope so upper edges stay seated on the flared capital.

    private void inset(double angle, double y, double w, double h, double depth, double slope,
                       double[][] shape) {
        Point center = panel(angle, 0, y, depth + .052);
        double[] size = {1,.92,.79,.73};
        double[] lift = {0,.021,.029,.022};
        int[] material = {STONE,GOLD,STONE};
        Point[][] loops = new Point[size.length][shape.length];
        for (int k = 0; k < size.length; k++) {
            for (int j = 0; j < shape.length; j++) {
                double dy = shape[j][1]*h*size[k];
                loops[k][j] = panel(angle, shape[j][0]*w*size[k], y+dy, depth+slope*dy+lift[k]);
            }
        }
        for (int j = 0; j < shape.length; j++) {
            int next = (j+1)%shape.length;
            for (int k = 0; k < material.length; k++) {
                face(loops[k][j], loops[k][next], loops[k+1][next], loops[k+1][j], material[k]);
            }
            tri(loops[3][j], loops[3][next], center, j == 0 || j == shape.length-1 ? CYAN : BLUE);
        }
    }

    private static double depthAt(double y) {
        return FLAT + (y-SHOULDER)*FLARE;
    }

    private void tracery(double angle, boolean window) {
        if (window) {
            inset(angle, 6.035, .207, .427, depthAt(6.035), FLARE, DROP);
            inset(angle, 5.43, .132, .182, depthAt(5.43), FLARE, KITE);
            inset(angle, 5.05, .094, .202, depthAt(5.05), FLARE, DROP);
        } else {
            inset(angle, 5.47, .193, .48, depthAt(5.47), FLARE, KITE);
            inset(angle, 5.47, .073, .177, depthAt(5.47)+.033, FLARE, KITE);
        }
        for (int sign : new int[]{-1,1}) {
            double[] ys = window ? new double[]{4.87,5.24,5.61,6.14,6.37,6.49}
                                 : new double[]{4.97,5.47,5.95,6.28,6.49};
            double[] xs = window ? new double[]{.150,.056,.151,.213,.157,.046}
                                 : new double[]{.012,.198,.081,.121,.222};
            for (int j = 1; j < ys.length; j++) {
                Point a = panel(angle,sign*xs[j-1],ys[j-1],depthAt(ys[j-1])+.006);
                Point b = panel(angle,sign*xs[j],ys[j],depthAt(ys[j])+.006);
                beam(a,b,.032,STONE);
                Point offset = radial(angle,.021,0);
                beam(a.add(offset),b.add(offset),.017,GOLD);
            }
        }
    }

    private void crown() {
        double[] heights = {7.24,7.31,7.51,7.43,7.28,7.22,7.32,7.27};
        for (int i = 0; i < 8; i++) {
            int j = (i+1)%8;
            double a = (i-.5)*STEP, b = a+STEP;
            Point left = radial(a,.59,heights[i]), right = radial(b,.59,heights[j]);
            Point innerLeft = radial(a,.396,heights[i]-.064);
            Point innerRight = radial(b,.396,heights[j]-.064);
            face(radial(a,.59,6.76),radial(b,.59,6.76),right,left,IVORY);
            face(left,right,innerRight,innerLeft,STONE);
            tri(innerLeft,innerRight,p(0,7.28,0),i%3==0 ? CYAN : BLUE);
            double depth = .59*Math.cos(STEP/2);
            inset(i*STEP, 7.012, .208, .224, depth, 0, i%2==0 ? DROP : KITE);
            for (int sign : new int[]{-1,1}) {
                path(i*STEP,depth+.007,.026,GOLD, 0,6.776,sign*.158,6.91,sign*.225,7.20);
            }
        }
        // A single chipped overhang, with a stepped underside and a narrow gilt edge.
        double[] x = {.49,.63,.76,.91,1.13};
        double[] top = {7.39,7.53,7.54,7.59,7.62};
        double[] base = {6.77,6.83,7.19,7.37,7.56};
        double[] width = {.32,.30,.25,.19,.084};
        for (int i = 1; i < x.length; i++) {
            int j = i-1;
            for (int s : new int[]{-1,1}) {
                Point a = p(x[j],base[j],s*width[j]), b = p(x[i],base[i],s*width[i]);
                Point c = p(x[i],top[i],s*width[i]), d = p(x[j],top[j],s*width[j]);
                if (s > 0) face(a,b,c,d,IVORY);
                else face(d,c,b,a,IVORY);
                beam(a,b,.022,GOLD);
                if (i == x.length-1 && s > 0)
                    face(b,p(x[i],base[i],-width[i]),p(x[i],top[i],-width[i]),c,IVORY);
            }
            face(p(x[j],top[j],width[j]),p(x[i],top[i],width[i]),
                    p(x[i],top[i],-width[i]),p(x[j],top[j],-width[j]),IVORY);
            beam(p(x[j],base[j]-.006,0),p(x[i],base[i]-.006,0),.039,IVORY);
            face(p(x[j],base[j],-width[j]),p(x[i],base[i],-width[i]),
                    p(x[i],base[i],width[i]),p(x[j],base[j],width[j]),STONE);
        }
    }

    private static double starRadius(double angle) {
        // Astroid aperture: four sharp cusps with concave shoulders, like a slit in the sky.
        double sum=Math.pow(Math.abs(Math.cos(angle)),2.0/3)+Math.pow(Math.abs(Math.sin(angle)),2.0/3);
        return 1/Math.pow(sum,1.5);
    }
    private void portalDisc() {
        for(int i=0;i<96;i++) {
            double a=i*Math.PI/48,b=(i+1)*Math.PI/48;
            tri(p(0,0,0),radial(b,starRadius(b)*.966,0),radial(a,starRadius(a)*.966,0),5);
            // Deep blue inner refraction band along the black aperture.
        }
        portalBand(.88,.966,.002,3);
    }
    private void portalBand(double inner,double outer,double y,int mat) {
        for(int i=0;i<96;i++) {
            double a=i*Math.PI/48,b=(i+1)*Math.PI/48;
            face(radial(a,starRadius(a)*inner,y),radial(b,starRadius(b)*inner,y),
                    radial(b,starRadius(b)*outer,y),radial(a,starRadius(a)*outer,y),mat);
        }
    }
    private CelestialNailMesh() {}
}
