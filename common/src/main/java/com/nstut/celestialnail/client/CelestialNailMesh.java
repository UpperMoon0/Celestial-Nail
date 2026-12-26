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
        double dot(Point b) { return (double)x*b.x + (double)y*b.y + (double)z*b.z; }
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

    // Tile centers span TILE - 1 intervals. Use orthonormal axes so a sloped surface
    // receives exactly the same texel density as a vertical or horizontal one.
    public static final int TILE = 627;
    public static final float PIXEL = 1f / 480;
    public record Mapping(Point across, Point up, float left, float bottom) {
        private static Mapping forPlane(Face f) {
            Point n = f.normal();
            Point axis = Math.abs(n.y()) > .999 ? p(0,0,-1) : p(0,1,0);
            Point across = axis.cross(n).unit();
            Point up = n.cross(across).unit();
            return new Mapping(across, up, origin(f,across), origin(f,up));
        }

        // Align the shaft courses on 600-texel boundaries. Snap crossing facets
        // independently when the projected bounds would leave the tile.
        private static float origin(Face f, Point axis) {
            double min = Math.min(Math.min(axis.dot(f.a),axis.dot(f.b)),Math.min(axis.dot(f.c),axis.dot(f.d)));
            double max = Math.max(Math.max(axis.dot(f.a),axis.dot(f.b)),Math.max(axis.dot(f.c),axis.dot(f.d)));
            float period = 600 * PIXEL;
            float repeat = (float)Math.floor(min / period) * period;
            return max - repeat < (TILE-1)*PIXEL ? repeat : (float)Math.floor(min / PIXEL - .001) * PIXEL;
        }

        float u(Point point) { return (float)((across.dot(point) - left) / ((TILE-1) * PIXEL)); }
        float v(Point point) { return (float)((up.dot(point) - bottom) / ((TILE-1) * PIXEL)); }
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
        // Leave headroom for origin snapping and roundoff.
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
    static final List<List<Face>> ORBITERS;
    public static final List<Face> SHARDS;
    public static final List<Face> PORTAL_CORE, PORTAL_RIM, PORTAL_HALO, PORTAL_SPARKS, PORTAL_BEAM;
    public static final List<Face> CONSTELLATIONS, PLUNGE, IMPACT_RAYS, SHOCK_SURFACE, IMPACT_COLUMN;
    public static final int PEARL=10, AMBER=11, BRONZE=12, FIRE=13, AUREOLE=14;
    public static final float HEIGHT;
    private final List<Face> faces = new ArrayList<>();
    private static final double STEP = Math.PI / 4;
    private static final double RADIUS = .428;
    private static final double FLAT = RADIUS * Math.cos(STEP / 2);
    private static final double SHOULDER = 4.96;
    private static final double NECK = 6.55;
    private static final double CROWN = 6.76;
    // Shared corner samples keep the luminous fault continuous across the eight plates.
    private static final double[] BREAK = {1.11, .89, 1.23, .86, .97, 1.17, .89, 1.12};
    private static final double[] FAULT = {2.35, 2.47, 2.23, 2.32, 2.38, 2.49, 2.29, 2.38};
    private static final double[][] KITE = {{0,-1},{1,0},{0,1},{-1,0}};
    static {
        CelestialNailMesh model = new CelestialNailMesh();
        model.build();
        BODY = texturedMesh(model.faces);
        HEIGHT = (float) BODY.stream().flatMap(f -> java.util.stream.Stream.of(f.a(),f.b(),f.c(),f.d()))
                .mapToDouble(Point::y).max().orElseThrow();
        model.faces.clear();
        List<List<Face>> orbiters=new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            double a = i * 2.399963;
            double r = .61 + (i % 3) * .12;
            model.floatingShard(p(Math.cos(a)*r, .28 + (i%5)*.30, Math.sin(a)*r),.044+(i%3)*.013,a);
            orbiters.add(texturedMesh(model.faces));
            model.faces.clear();
        }
        ORBITERS=List.copyOf(orbiters);
        SHARDS=ORBITERS.stream().flatMap(List::stream).toList();
        model.sun();
        PORTAL_CORE=List.copyOf(model.faces);
        model.faces.clear();
        model.sigil();
        PORTAL_RIM=List.copyOf(model.faces);
        model.faces.clear();
        model.sigilCircle(p(0,0,0),1.,0,.018);
        PORTAL_HALO=List.copyOf(model.faces);
        model.faces.clear();
        for(int i=0;i<32;i++) {
            double a=i*2.399963, radius=.91+.068*Math.cos(7*a);
            Point c=radial(a,radius,0);
            Point x=p(.003+(i%3)*.002,0,0), z=p(0,0,.009+(i%5)*.002);
            model.face(c.add(x),c.add(z),c.sub(x),c.sub(z),PEARL);
        }
        PORTAL_SPARKS=List.copyOf(model.faces);
        model.faces.clear();
        for(int i=0;i<4;i++) {
            double a=i*Math.PI/4;
            model.tri(panel(a,-.025,0,0),panel(a,.025,0,0),p(0,1.3,0),PEARL);
            model.tri(panel(a,.028,0,0),panel(a,-.028,0,0),p(0,-1.55,0),PEARL);
            model.tri(panel(a,-.16,0,0),panel(a,.16,0,0),p(0,.45,0),AMBER);
            model.tri(panel(a,.16,0,0),panel(a,-.16,0,0),p(0,-.45,0),AMBER);
        }
        PORTAL_BEAM=List.copyOf(model.faces);
        model.faces.clear();
        model.constellations();
        CONSTELLATIONS=List.copyOf(model.faces);
        model.faces.clear();
        model.plunge();
        PLUNGE=List.copyOf(model.faces);
        model.faces.clear();
        model.rays();
        IMPACT_RAYS=List.copyOf(model.faces);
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
        model.faces.clear();
        for(int i=0;i<75;i++) {
            double a=i*2.399963;
            model.glint(radial(a,.08+.36*(i%17)/17.,.04+.83*((i*37)%71)/71.),.002+i%4*.001);
        }
        IMPACT_COLUMN=List.copyOf(model.faces);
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
    private void build() {
        crystalPoint();
        for (int i = 0; i < 8; i++) {
            shaft(i);
        }
        capital();
        crown();
    }

    private void shaft(int i) {
        double angle = i * STEP;
        int next = (i + 1) % 8;
        double w = RADIUS * Math.sin(STEP / 2);
        double s = i % 2 == 0 ? 1 : -1;
        double[] x = {-w, -.079, -.052, .044, .072, w};
        double[] edge = {BREAK[i], BREAK[i] + .07*s, .97, .91, 1.04, BREAK[next]};
        double[] crack = {FAULT[i], FAULT[i] - .04, FAULT[i] - .075*s,
                FAULT[next] - .10*s, FAULT[next] + .01, FAULT[next]};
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
            face(d.add(gap), c.add(gap), panel(angle, x[j], 2.70, FLAT),
                    panel(angle, x[j-1], 2.70, FLAT), IVORY);
            face(b, a, panel(angle,x[j-1]*.72,a.y(),FLAT*.72), panel(angle,x[j]*.72,b.y(),FLAT*.72), STONE);
        }
        face(panel(angle,-w,1.28,FLAT), panel(angle,w,1.28,FLAT),
                panel(angle,w,1.55,FLAT), panel(angle,-w,1.55,FLAT), IVORY);
        double[] rows = {2.70, 3.25, 3.75, 4.35, SHOULDER};
        for (int row = 0; row < 4; row++) {
            double y = rows[row];
            face(panel(angle,-w,y,FLAT), panel(angle,w,y,FLAT),
                    panel(angle,w,rows[row+1],FLAT), panel(angle,-w,rows[row+1],FLAT), IVORY);
        }
        path(angle, FLAT+.002, .018, BLUE, -.079,crack[1], -.079,1.97, .034*s,1.87, .034*s,1.46, .096*s,1.38, .096*s,1.01);
        if (i % 4 == 0) {
            path(angle, FLAT+.002, .007, STONE, 0,3.20, 0,2.49);
            path(angle, FLAT+.003, .012, BLUE, 0,3.69, 0,4.91);
            inset(angle, 3.42, .128, .218, FLAT, 0, KITE);
            inset(angle, 4.92, .022, .025, FLAT, 0, KITE);
        } else {
            for (int sign : new int[]{-1,1}) {
                path(angle, FLAT+.002, .015, BLUE, sign*.072,sign > 0 ? crack[4] : crack[1], sign*.072,3.03,
                        sign*.111,3.11, sign*.111,4.85, sign*.069,4.96);
            }
        }
    }

    private void crystalPoint() {
        // Twisted tiers with uneven heights keep the chipped tip off the axis
        // until the last course converges at the gameplay anchor.
        for (int i=0; i<16; i++) {
            int j=(i+1)%16;
            Point a=facet(i,0), b=facet(j,0);
            tri(b,a,p(0,0,0),i%4==1 ? CYAN : BLUE);
            for (int layer=1; layer<=3; layer++) {
                Point c=facet(j,layer), d=facet(i,layer);
                tri(a,b,d,(i+layer)%5==1 ? CYAN : BLUE);
                tri(b,c,d,(i+layer)%7==0 ? CYAN : BLUE);
                a=d;
                b=c;
            }
            tri(a,b,p(0,1.32,0),BLUE);
        }
    }

    private static Point facet(int i,int level) {
        double angle=i*STEP/2;
        double jitter=((i*7+level*3)%11)/11.0;
        return switch (level) {
            case 0 -> radial(angle+.12,.155+.11*jitter,.15+.18*jitter);
            case 1 -> radial(angle-.08,.326+.062*jitter,.36+.23*jitter);
            case 2 -> radial(angle+.11,.357+.041*jitter,.65+.19*jitter);
            default -> radial(angle,.369,1.32);
        };
    }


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

    // Coordinates are angular offsets in degrees and heights above the point.
    // The same profile drives both the stone bell and the bands laid over it.
    private static double radius(double y) {
        if (y >= CROWN-.035) return .54 - .056*(y-CROWN);
        double t = Math.max(0, Math.min(1,(y-SHOULDER)/(NECK-SHOULDER)));
        return .425 + .042*t + .108*t*t*t*t;
    }

    private static Point skin(double angle, double degrees, double y, double lift) {
        double theta=angle+Math.toRadians(degrees);
        // Fade the relief into the actual flat panel under each rib. A round
        // termination would leave a visible step above the octagonal shaft.
        double blend=Math.max(0,Math.min(1,(y-SHOULDER)/.40));
        double base=shaftRadius(theta)*(1-blend)+radius(y)*blend;
        return radial(theta,base+lift*blend,y);
    }

    private void capital() {
        double[] levels = {SHOULDER,5.36,5.8,6.06,6.28,6.43,NECK,6.565,6.59,6.61,6.624,6.64,6.682,6.706,6.726,CROWN};
        double[] radii = {RADIUS,0,0,0,0,0,0,.591,.606,.608,.635,.665,.665,.648,.604,.54};
        for (int i=0; i<24; i++) {
            double a=(i-1.5)*STEP/3, b=a+STEP/3;
            Point lo=shaftRim(a), hi=shaftRim(b);
            for (int j=1; j<levels.length; j++) {
                double y=levels[j], r=radii[j]==0 ? radius(y) : radii[j];
                Point left=radial(a,r,y), right=radial(b,r,y);
                face(lo,hi,right,left,j==7 || j==10 ? STONE : IVORY);
                lo=left;
                hi=right;
            }
        }
        for (int i=0; i<4; i++) {
            double a=i*Math.PI/2;
            // The side views have a narrower slit flanked by two kite windows.
            double scale=i%2==0 ? 1 : .51;
            glass(a,scale,.012,6.52,0, 6.44,11, 6.29,18, 6.10,19, 5.96,12, 5.82,0);
            glass(a,scale,.014,5.82,0, 5.61,13, 5.40,0);
            glass(a,scale,.012,5.40,0, 5.29,8, 5.19,9, 5.08,5, 5.01,0);
            for (int s : new int[]{-1,1}) {
                // The alternating signs carry one ribbon through both crossings.
                band(a,s*scale,.058,.037, 6.564,0, 6.47,12, 6.32,20, 6.13,21,
                        5.97,14, 5.82,0, 5.61,-14, 5.40,0, 5.29,9, 5.19,10, 5.08,6, 5.01,0);
                band(a,s,.036,.018, 6.565,9, 6.48,19*scale, 6.33,26*scale,
                        6.07,28*scale, 5.82,29*scale, 5.59,29*scale);
                band(a,s,.037,.014, 6.564,30*scale, 6.45,29*scale, 6.32,29*scale,
                        6.12,30*scale, 5.91,23*scale, 5.61,14*scale,
                        5.40,22*scale, 5.18,29*scale, 5.04,32*scale, 4.96,32*scale);
            }
            double kite=a+Math.toRadians(i%2==0 ? 48 : 42);
            glass(kite,1,.017,6.13,0, 5.84,12, 5.59,19, 5.35,11, 5.12,0);
            glass(kite,1,.044,5.79,0, 5.59,8, 5.42,0);
            for (int s : new int[]{-1,1}) {
                band(kite,s,.045,.029,6.567,20, 6.43,12, 6.29,6, 6.13,0, 5.84,-12, 5.59,-19, 5.35,-11, 5.12,0);
                band(kite,s,.033,.057,5.79,0, 5.59,8, 5.42,0);
            }
        }
    }

    private static double shaftRadius(double angle) {
        return FLAT/Math.cos(angle-STEP*Math.rint(angle/STEP));
    }

    private static Point shaftRim(double angle) {
        return radial(angle,shaftRadius(angle),SHOULDER);
    }

    // A central ridge gives the glass a different reflection on either side.
    private void glass(double a,double scale,double lift,double... yw) {
        for (int sign : new int[]{-1,1}) {
            for (int j=2; j<yw.length; j+=2) {
                double y=yw[j-2], z=yw[j];
                Point top=skin(a,0,y,lift+(yw[j-1]==0 ? 0 : .024));
                Point bottom=skin(a,0,z,lift+(yw[j+1]==0 ? 0 : .024));
                Point left=skin(a,sign*scale*yw[j-1],y,lift);
                Point right=skin(a,sign*scale*yw[j+1],z,lift);
                if (yw[j-1]!=0) tri(top,left,bottom,sign==1 ? BLUE : CYAN);
                if (yw[j+1]!=0) tri(left,right,bottom,j==2 || sign==1 ? BLUE : CYAN);
            }
        }
    }

    // Sweep a continuous bevel across the curved surface. Each station shares
    // its four vertices with the next segment, including at the arch apex.
    private void band(double a,double scale,double width,double lift,double... yw) {
        Point[] previous=null;
        for (int j=0; j<yw.length; j+=2) {
            int l=Math.max(0,j-2), r=Math.min(yw.length-2,j+2);
            double y=yw[j], x=yw[j+1]*scale;
            double dx=Math.toRadians((yw[r+1]-yw[l+1])*scale)*radius(y), dy=yw[r]-yw[l];
            double taper=Math.max(.12, Math.min(1, (y-SHOULDER)/.10));
            double k=width*.5*taper/Math.hypot(dx,dy);
            Point[] row=new Point[4];
            for (int t=0; t<4; t++) {
                double f=t==0 ? -1 : t==1 ? -.65 : t==2 ? .65 : 1;
                double offset=t==0 || t==3 ? -.012 : lift+.008;
                if (y<=SHOULDER+.01) offset=0;
                row[t]=skin(a,x+Math.toDegrees(f*dy*k/radius(y)),y-f*dx*k,offset);
            }
            if (previous!=null) {
                for (int t=0; t<3; t++)
                    face(previous[t],previous[t+1],row[t+1],row[t],t==1 ? GOLD : STONE);
            }
            previous=row;
        }
    }
    private void crown() {
        // Chipped rim with an exposed, sloping core. The projected fracture
        // is higher at the root of the crest and lower on the opposite side.
        double[] heights={7.22,7.21,7.25,7.26,7.36,7.43,7.41,7.32,
                7.28,7.24,7.18,7.20,7.22,7.24,7.26,7.23};
        for (int i=0; i<16; i++) {
            int j=(i+1)%16;
            double a=i*STEP/2,b=a+STEP/2;
            Point left=skin(a,0,heights[i],0), right=skin(b,0,heights[j],0);
            face(skin(a,0,CROWN,0),skin(b,0,CROWN,0),right,left,IVORY);
            face(left,right,lip(j),lip(i),i%3==0 ? STONE : IVORY);
            face(lip(i),lip(j),pool(j),pool(i),STONE);
            tri(pool(i),pool(j),p(.06,7.31,-.02),i%5==0 ? CYAN : BLUE);
        }
        for (int i=0; i<4; i++) {
            double a=i*Math.PI/2;
            glass(a,1,.018,7.225,17, 7.10,16, 6.99,11, 6.91,0);
            for (int s : new int[]{-1,1}) {
                band(a,s,.052,.036,7.22,19, 7.09,17, 6.98,12, 6.90,0);
                band(a,s,.045,.021,7.22,26, 7.05,23, 6.91,14, 6.81,0);
                band(a,s,.032,.018,7.22,28, 7.07,32, 6.89,42, 6.76,46);
            }
        }
        crest();
    }

    private static Point lip(int i) {
        return radial(i*STEP/2,.393+.018*(i%3),7.17+.033*(i%4)+.08*Math.sin(i*STEP/2));
    }

    private static Point pool(int i) {
        return radial(i*STEP/2,.32+.026*(i%4),7.14+.024*(i%3)+.09*Math.sin(i*STEP/2));
    }

    private void crest() {
        double[] x = {.37,.48,.56,.64,.77,.89,1.04};
        double[] top = {7.36,7.46,7.51,7.54,7.56,7.58,7.62};
        double[] base = {6.81,6.79,6.91,7.18,7.35,7.46,7.56};
        double[] width = {.29,.31,.275,.242,.195,.123,.042};
        // The chipped rim dips below the crest. Close the exposed root facing the crystal.
        face(p(x[0],base[0],-width[0]),p(x[0],base[0],width[0]),
                p(x[0],top[0],width[0]),p(x[0],top[0],-width[0]),IVORY);
        for (int i=1; i<x.length; i++) {
            int j=i-1;
            for (int s : new int[]{-1,1}) {
                Point a=p(x[j],base[j],s*width[j]), b=p(x[i],base[i],s*width[i]);
                Point c=p(x[i],top[i],s*width[i]), d=p(x[j],top[j],s*width[j]);
                if (s>0) face(a,b,c,d,IVORY);
                else face(d,c,b,a,IVORY);
                beam(a,b,.021,STONE);
                beam(c.sub(p(0,.032,0)),d.sub(p(0,.032,0)),.019,GOLD);
                if (i==x.length-1 && s>0)
                    face(b,p(x[i],base[i],-width[i]),p(x[i],top[i],-width[i]),c,IVORY);
                // Tapered ribs split the dark reveal under the overhang.
                Point u=p(x[j],base[j]-.012,s*width[j]*.61);
                Point v=p(x[i],base[i]-.012,s*width[i]*.61);
                beam(u,v,.032,IVORY);
                if (i==3 || i==4) {
                    Point peak=p(x[i]+.045,top[i]-.091,s*(width[i]+.006));
                    tri(a,b,peak,STONE);
                    beam(b,peak,.026,GOLD);
                }
            }
            face(p(x[j],top[j],width[j]),p(x[i],top[i],width[i]),
                    p(x[i],top[i],-width[i]),p(x[j],top[j],-width[j]),IVORY);
            face(p(x[j],base[j],-width[j]),p(x[i],base[i],-width[i]),
                    p(x[i],base[i],width[i]),p(x[j],base[j],width[j]),STONE);
        }
    }

    private void sun() {
        for (int i=0;i<64;i++) {
            double a=i*Math.PI/32, b=(i+1)*Math.PI/32;
            tri(p(0,-.12,0),radial(b,.33,0),radial(a,.33,0),7);
            face(radial(a,.33,0),radial(b,.33,0),radial(b,.51,.018),radial(a,.51,.018),PEARL);
        }
    }

    // The three circles touch the enclosing rim at 120-degree intervals.
    // Each arc brightens at its tangent and thins towards the center.
    private void sigil() {
        for(int i=0;i<3;i++) {
            double a=i*Math.PI*2/3;
            sigilCircle(radial(a,.292,0),.708,a,.013);
        }
    }

    private void sigilCircle(Point center,double radius,double angle,double width) {
        sigilStroke(center,radius,angle,width*3.8,AUREOLE);
        sigilStroke(center,radius,angle,width*2.,AUREOLE);
        sigilStroke(center,radius,angle,width,PEARL);
    }

    private void sigilStroke(Point center,double radius,double angle,double width,int material) {
        for(int i=0;i<128;i++) {
            double a=i*Math.PI/64, b=(i+1)*Math.PI/64;
            double u=width*(.67+.33*Math.cos(a)),v=width*(.67+.33*Math.cos(b));
            face(center.add(radial(a+angle,radius-u,0)),center.add(radial(b+angle,radius-v,0)),
                    center.add(radial(b+angle,radius+v,0)),center.add(radial(a+angle,radius+u,0)),material);
        }
    }

    private void glint(Point c,double r) {
        for(int i=0;i<2;i++) {
            Point x=radial(i*Math.PI/2,r,0), y=p(0,r*1.75,0);
            face(c.add(x),c.add(y.mul(.10)),c.sub(x),c.sub(y.mul(.10)),7);
            face(c.add(y),c.add(x.mul(.12)),c.sub(y),c.sub(x.mul(.12)),PEARL);
        }
    }

    // Connected groups of three motes, with occasional empty cube frames.
    private void constellations() {
        Point last=null;
        for(int i=0;i<24;i++) {
            double a=(i/3)*2.399963+(i%3)*.37;
            Point c=radial(a,.115+.043*Math.sin(i*1.7),.07+(i/3)*.108+(i%3)*.036);
            if(i%3!=0) beam(last,c,.00155,6,false,false);
            if(i%3==1) {
                double w=.009+(i%4)*.002;
                Point[] corners=new Point[8];
                for(int j=0;j<8;j++) {
                    Point v=panel(a,(j&1)==0?-w:w,(j&2)==0?-w:w,(j&4)==0?-w:w);
                    corners[j]=c.add(p(.8*v.x-.6*v.y,.6*v.x+.8*v.y,v.z));
                    for(int bit=1;bit<=4;bit*=2)
                        if((j&bit)!=0) beam(corners[j^bit],corners[j],.0027,6,false,false);
                }
            } else {
                glint(c,.005);
            }
            last=c;
        }
    }

    private void plunge() {
        // A bow of compressed light wraps the tip, curling back into an irregular wake.
        for(int i=0;i<48;i++) for(int j=0;j<10;j++) {
            double a=i*Math.PI/24, b=(i+1)*Math.PI/24;
            face(wake(a,j),wake(b,j),wake(b,j+1),wake(a,j+1),FIRE);
        }
    }

    private static Point wake(double a,int step) {
        double t=step*.1;
        double r=.002+.10*(1-Math.exp(-10*t))+.018*t*Math.sin(a*7+5*t);
        return radial(a+t*.43,r,t*(.95+.18*Math.cos(a*5)+.11*Math.sin(a*11)));
    }

    private void rays() {
        for(int i=0;i<208;i++) {
            double a=i*2.399963, r=.12+.78*((i*13)%103)/103.0;
            double y=.03+.66*((i*37)%89)/89.;
            glint(radial(a,r,y),.002+.001*(i%7));
        }
    }

    private CelestialNailMesh() {}
}
