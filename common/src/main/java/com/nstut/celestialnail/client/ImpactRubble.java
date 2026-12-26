package com.nstut.celestialnail.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.nstut.celestialnail.CelestialNailVisuals.smooth;
import static com.nstut.celestialnail.client.CelestialNailMesh.*;

/** Client-only ejecta, evaluated from synchronized impact time, including on late tracking. */
public final class ImpactRubble {
    public static final int END = 80;
    private static final float GRAVITY = .175F;
    private static final float UNIT = 72 / HEIGHT;
    public static final List<Piece> PIECES = bake();

    private ImpactRubble() {}

    public record Piece(List<Face> faces, Point axis, float spin, float phase, float delay,
                        float angle, float radius, float speed, float lift, float shade) {}

    public record Motion(Point center, Point x, Point y, Point z, float scale, float alpha, float heat) {
        public Point rotate(Point p) {
            return new Point(x.x()*p.x()+y.x()*p.y()+z.x()*p.z(),
                    x.y()*p.x()+y.y()*p.y()+z.y()*p.z(),
                    x.z()*p.x()+y.z()*p.y()+z.z()*p.z());
        }

        public Point apply(Point p) { return center.add(rotate(p).mul(scale)); }
    }

    private static List<Piece> bake() {
        Random rng=new Random(0x5E1571CL);
        List<Piece> pieces=new ArrayList<>();
        // A few heavy slabs and a fan of chips come from each fracture.
        for(int group=0;group<21;group++) {
            float bearing=(float)(group*2.399963);
            float start=4+10*rng.nextFloat();
            float delay=1+start*.21F+rng.nextFloat()*3;
            float lift=2.55F+rng.nextFloat()*1.55F;
            float speed=.68F+rng.nextFloat()*1.12F;
            for(int i=0;i<8;i++) {
                float size=switch(i) {
                    case 0 -> 2.05F+2.1F*rng.nextFloat();
                    case 1,2 -> .98F+1.19F*rng.nextFloat();
                    default -> .26F+.61F*rng.nextFloat();
                };
                float angle=bearing+(rng.nextFloat()-.5F)*.68F;
                Point axis=new Point(rng.nextFloat()-.5F,.17F+rng.nextFloat()*.4F,rng.nextFloat()-.5F).unit();
                pieces.add(new Piece(chunk(rng,size/UNIT),axis,(rng.nextBoolean()?1:-1)*(.09F+.23F*rng.nextFloat())/(.7F+size*.39F),
                        rng.nextFloat()*6.28F,delay+rng.nextFloat()*2,angle,start+rng.nextFloat()*2,
                        speed*(.73F+.62F*rng.nextFloat()),lift*(.60F+.5F*rng.nextFloat()),.69F+.30F*rng.nextFloat()));
            }
        }
        return List.copyOf(pieces);
    }

    private static List<Face> chunk(Random rng,float size) {
        float x=size*.5F, z=size*(.27F+.30F*rng.nextFloat()), h=size*(.17F+.30F*rng.nextFloat());
        float cut=.23F+.62F*rng.nextFloat();
        // Clockwise from above. Cut two opposing corners and inset the upper rim.
        Point[] bottom={new Point(-x,-h,-z),new Point(x*(1-cut),-h,-z),
                new Point(x,-h,-z*(1-cut)),new Point(x,-h,z),
                new Point(-x*.67F,-h,z),new Point(-x,-h,z*.64F)};
        Point[] shoulder=new Point[6],top=new Point[6];
        float taper=.76F+rng.nextFloat()*.31F;
        float dx=x*(rng.nextFloat()-.5F)*.65F;
        List<Face> faces=new ArrayList<>();
        for(int i=0;i<6;i++) {
            Point p=bottom[i];
            shoulder[i]=new Point(p.x()*taper+dx,h*.68F,p.z()*taper);
            top[i]=new Point(p.x()*taper*.82F+dx,h,p.z()*taper*.82F);
        }
        for(int i=0;i<6;i++) {
            int j=(i+1)%6;
            facet(faces,bottom[i],shoulder[i],shoulder[j],bottom[j]);
            facet(faces,shoulder[i],top[i],top[j],shoulder[j],true);
        }
        for(int i=1;i<=3;i+=2) {
            facet(faces,bottom[0],bottom[i],bottom[i+1],bottom[i+2]);
            facet(faces,top[0],top[i+2],top[i+1],top[i]);
        }
        return List.copyOf(faces);
    }

    private static void facet(List<Face> faces,Point a,Point b,Point c,Point d) {
        facet(faces,a,b,c,d,false);
    }

    private static void facet(List<Face> faces,Point a,Point b,Point c,Point d,boolean edge) {
        faces.add(new Face(a,b,c,d,b.sub(a).cross(c.sub(a)).unit(),edge?0:2,1).textured());
    }

    public static Motion motion(Piece piece,float age,float power,float height) {
        float t=age-piece.delay;
        if(t<=0 || age>=END) return null;
        float flight=2*piece.lift/GRAVITY;

        float size=height/72;
        float blast=Math.max(.25F,Math.min(2.5F,(float)Math.sqrt(Math.max(1,power)/32)*.75F+size*.25F));
        // Only ejecta that clear the crater can skip off the surrounding ground.
        // The landing plane is local to the strike. No terrain or entity queries.
        float rim=(piece.radius+piece.speed*flight)*blast;
        float rebound=rim>power ? flight*(.13F+.12F*piece.shade) : 0;
        if(t>=flight+rebound) return null;
        float after=Math.max(0,t-flight);
        float r=(piece.radius+piece.speed*(Math.min(t,flight)+after*.46F))*blast;
        float y=.5F*GRAVITY*blast*(after>0 ? after*(rebound-after) : t*(flight-t));
        Point center=new Point((float)Math.cos(piece.angle)*r,y,(float)Math.sin(piece.angle)*r);
        Point a=piece.axis;
        float angle=piece.phase+piece.spin*(t-.53F*after);
        float c=(float)Math.cos(angle),s=(float)Math.sin(angle),u=1-c;
        float i=a.x(),j=a.y(),k=a.z();
        return new Motion(center,
                new Point(c+i*i*u,j*i*u+k*s,k*i*u-j*s),
                new Point(i*j*u-k*s,c+j*j*u,k*j*u+i*s),
                new Point(i*k*u+j*s,j*k*u-i*s,c+k*k*u),
                UNIT*size,smooth(t/1.4F)*smooth((flight+rebound-t)/3),1-smooth((age-9)/24));
    }

    @FunctionalInterface
    public interface Sink {
        void vertex(Point position,Point normal,NailSurface.Sample color);
    }

    public static void emit(float age,float power,float height,float visibility,Sink out) {
        for(Piece piece:PIECES) {
            Motion motion=motion(piece,age,power,height);
            if(motion==null) continue;
            Point inward=motion.center.unit().mul(-1);
            for(Face f:piece.faces) {
                Point n=motion.rotate(f.normal());
                float sun=piece.shade*(.53F+.32F*n.y()-.13F*n.x());
                if(f.material()==0) sun*=.61F;
                float hot=motion.heat*(float)Math.max(0,n.dot(inward));
                float red=Math.min(1,sun+1.35F*hot);
                float green=Math.min(1,sun+.56F*hot);
                float blue=Math.min(1,sun+.09F*hot);
                vertex(motion,f,f.a(),n,red,green,blue,visibility,out);
                vertex(motion,f,f.b(),n,red,green,blue,visibility,out);
                vertex(motion,f,f.c(),n,red,green,blue,visibility,out);
                vertex(motion,f,f.d(),n,red,green,blue,visibility,out);
            }
        }
    }

    private static void vertex(Motion m,Face f,Point p,Point n,float r,float g,float b,float alpha,Sink out) {
        var tex=NailSurface.sample(f,p,f.u(p,0),f.v(p,0),alpha*m.alpha,-1);
        out.vertex(m.apply(p),n,new NailSurface.Sample(tex.u(),tex.v(),r,g,b,tex.alpha()));
    }
}
