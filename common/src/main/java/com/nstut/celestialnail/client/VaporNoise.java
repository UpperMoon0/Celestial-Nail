package com.nstut.celestialnail.client;

import java.util.Random;

/** Periodic 3D cellular and smooth noise. Both the viewer and the client upload this RG8 volume once. */
public final class VaporNoise {
    public static final int SIZE = 48;
    private static final int CELLS = 6;
    private VaporNoise() {}

    private static int index(int x, int y, int z) {
        return (Math.floorMod(z,CELLS)*CELLS+Math.floorMod(y,CELLS))*CELLS+Math.floorMod(x,CELLS);
    }

    private static float smooth(float x) { return x*x*(3-2*x); }

    public static byte[] create() {
        Random rng = new Random(183503);
        float[] features = new float[CELLS*CELLS*CELLS*4];
        for(int i=0;i<features.length;i++) features[i]=rng.nextFloat();
        byte[] data=new byte[SIZE*SIZE*SIZE*2];
        int n=0;
        for(int z=0;z<SIZE;z++) for(int y=0;y<SIZE;y++) for(int x=0;x<SIZE;x++) {
            float u=x*(float)CELLS/SIZE, v=y*(float)CELLS/SIZE, w=z*(float)CELLS/SIZE;
            int a=(int)u,b=(int)v,c=(int)w;
            float dx=u-a,dy=v-b,dz=w-c,dist=1,sum=0;
            float sx=smooth(dx),sy=smooth(dy),sz=smooth(dz);
            for(int k=-1;k<=1;k++) for(int j=-1;j<=1;j++) for(int i=-1;i<=1;i++) {
                int f=4*index(a+i,b+j,c+k);
                float px=i+features[f]-dx,py=j+features[f+1]-dy,pz=k+features[f+2]-dz;
                dist=Math.min(dist,px*px+py*py+pz*pz);
                if(i>=0 && j>=0 && k>=0)
                    sum+=features[f+3]*(i==0?1-sx:sx)*(j==0?1-sy:sy)*(k==0?1-sz:sz);
            }
            data[n++]=(byte)Math.round(255*(1-Math.sqrt(dist)));
            data[n++]=(byte)Math.round(255*sum);
        }
        return data;
    }
}
