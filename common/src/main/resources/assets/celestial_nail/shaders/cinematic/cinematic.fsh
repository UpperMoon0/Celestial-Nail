#version 150
uniform sampler2D Scene;
uniform sampler2D Depth;
uniform mat4 InverseViewProjection;
uniform vec2 PixelSize;
uniform vec4 Axis; // screen endpoints of the falling shaft
uniform vec3 HeatDepth; // positive eye distances of tip and crown, model height
uniform vec2 Heat; // launch age and accessibility-scaled amplitude
uniform vec3 Center; // Impact origin relative to the camera, avoiding large-coordinate precision loss.
uniform vec4 Event; // age, crater radius, nail height, dust envelope
uniform vec2 Grade; // impact pulse, lingering atmosphere
uniform int Samples;
uniform bool Crumbling;
uniform vec4 Pulse; // presentation age, authored stage, projected impact focus
uniform vec4 DustFront; // front radius, width, curtain height, gravity drop
uniform vec4 DustPlume; // plume radius, rise, horizontal bounds, upper bound
in vec2 uv;
out vec4 fragColor;

float hash(vec3 p) {
    p=fract(p*.1031);
    p+=dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
}
float noise(vec3 p) {
    vec3 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f);
    return mix(mix(mix(hash(i),hash(i+vec3(1,0,0)),f.x),mix(hash(i+vec3(0,1,0)),hash(i+vec3(1,1,0)),f.x),f.y),
               mix(mix(hash(i+vec3(0,0,1)),hash(i+vec3(1,0,1)),f.x),mix(hash(i+vec3(0,1,1)),hash(i+vec3(1,1,1)),f.x),f.y),f.z);
}
float billow(vec3 p) { return noise(p)*.66 + noise(p*2.03+13.7)*.34; }
vec3 unproject(float z) {
    vec4 p=InverseViewProjection*vec4(uv*2.0-1.0,z*2.0-1.0,1.0);
    return p.xyz/p.w;
}
uniform sampler3D Vapor;
uniform vec4 Storm; // center, height
uniform vec3 Weather; // ticks, charge, opacity
#ifdef STUDIO
uniform vec4 Camera; // center, scale, pitch, azimuth
#endif

vec2 vapor(vec3 p) {
    return textureLod(Vapor,p,0.).rg;
}

// Wind shear curls the inner wall faster than the outside of the storm.
// Smaller cellular lobes erode the boundary while the coverage field moves inward.
float stormMass(vec3 p) {
    float r=length(p.xz);
    float gather=smoothstep(0.,52.,Weather.x);
    float eye=.38+.48*(1.-gather)-.055*Weather.y;
    if(r<eye-.16 || r>2.55) return 0.;
    float time=Weather.x*.003;
    float a=time*(1.45-.34*r)+.68*r+.27*p.y;
    p.xz=mat2(cos(a),sin(a),-sin(a),cos(a))*p.xz;
    p.xz*=.79+.21*gather;
    p.y+=.049*r-.103;
    vec2 big=vapor(p*.64+vec3(time*.09,-time*.07,0));
    float phase=10.7*(r-eye)+big.g*2.9;
    float height=p.y+.18*(big.g-.48)+.061*cos(phase);
    float coverage=1.-smoothstep(.02,.28,abs(height));
    coverage*=smoothstep(eye-.15,eye+.20,r+.34*(big.r-.48))*(1.-smoothstep(1.56,2.48,r));
    if(coverage<.025) return 0.;
    vec3 q=p+vec3(0.,time*.054,time*.02);
    vec2 mid=vapor(q*1.72+big.g*.115);
    vec2 fine=vapor(q*4.7+mid.g*.064);
    float detail=vapor(q*12.3).r;
    float shape=coverage+.51*(big.r-.49)+.27*(mid.r-.45)+.13*(fine.r-.45)+.065*(detail-.46);
    shape+=.14*sin(phase)+.22*(big.g-.5);
    return smoothstep(.29,.86,shape)*coverage;
}

// Front-to-back integration. Stop at opaque terrain or when the vapor blocks the light.
vec3 stormLight(vec3 sky,vec3 origin,vec3 ray,float limit) {
    vec3 o=(origin-Storm.xyz)/Storm.w;
    // Any ray intersecting the camera-facing sigil passes within its radius
    // of the anchor, even at grazing angles. Feather only outside the rim.
    float separation=length(cross(o,ray));
    float bank=smoothstep(.335,.57,separation);
    vec3 extent=vec3(2.56,.73,2.56);
    vec3 inv=1./(sign(ray+vec3(.0000001))*max(abs(ray),vec3(.00001)));
    vec3 a=(-extent-o)*inv,b=(extent-o)*inv;
    vec3 lo=min(a,b),hi=max(a,b);
    float start=max(0.,max(lo.x,max(lo.y,lo.z)));
    float stop=min(limit/Storm.w,min(hi.x,min(hi.y,hi.z)));
    if(stop<=start) return sky;
    float stepSize=(stop-start)/36.;
    float jitter=.09+.82*hash(vec3(floor(gl_FragCoord.xy),.41));
    float trans=1.;
    vec3 sum=vec3(0.);
    for(int i=0;i<36;i++) {
        vec3 p=o+ray*(start+(float(i)+jitter)*stepSize);
        float mass=stormMass(p);
        if(mass<.001) continue;
        vec3 sun=normalize(vec3(.0,.075,.0)-p);
        float shadow=stormMass(p+sun*.098)+stormMass(p+sun*.27)*1.74;
        float light=exp(-2.45*shadow-.96*mass);
        float d=length(p);
        float scatter=(.36+pow(max(0.,dot(ray,sun)),4.))*exp(-1.32*d);
        vec3 tint=vec3(.022,.023,.038)+vec3(.078,.086,.118)*(.65+.45*p.y)*(1.-mass);
        tint+=vec3(1.,.72,.40)*(light*3.3+.14*exp(-shadow))*scatter*(1.+Weather.y);
        float opacity=1.-exp(-mass*stepSize*16.*Weather.z);
        sum+=trans*opacity*tint;
        trans*=1.-opacity;
        if(trans<.012) break;
    }
    vec3 cloud=mix(sky,sky*trans+sum,bank);
    float front=-dot(o,ray);
    float visible=smoothstep(-.1,.1,front)*smoothstep(-.16,.06,limit/Storm.w-front);
    float energy=smoothstep(0.,20.,Weather.x)*Weather.z*visible;
    float aura=.25*exp(-separation*3.7)+.56*exp(-separation*19.);
    return cloud+vec3(1.,.69,.26)*energy*aura;

}

// Soft ellipsoids of scattered light, truncated at the first opaque surface.
float halo(vec3 offset,vec3 ray,float limit,vec3 radii) {
    vec3 v=ray/radii, q=offset/radii;
    float t=-dot(q,v)/dot(v,v);
    vec3 closest=q+t*v;
    float width=inversesqrt(dot(v,v));
    return exp(-dot(closest,closest))*smoothstep(-width,width,limit-t)*smoothstep(-width,width,t);
}

vec3 hoverLight(vec3 scene,vec3 origin,vec3 ray,float limit) {
    float amount=Weather.z*smoothstep(151.,176.,Weather.x)*(1.-Weather.y);
    if(amount<.001) return scene;
    vec3 q=(origin-Storm.xyz)/Storm.w+vec3(0.,.98,0.);
    float farT=limit/Storm.w;
    float air=halo(q,ray,farT,vec3(.64,.69,.64));
    float core=halo(q,ray,farT,vec3(.24,.37,.24));
    float collar=halo(q-vec3(0.,.235,0.),ray,farT,vec3(.123,.145,.123));
    float pulse=.94+.06*sin(Weather.x*.091);
    vec3 light=vec3(.005,.22,.33)*air+vec3(.0,.53,.62)*core+vec3(.035,.19,.21)*collar;
    vec3 lit=scene*(1.-air*vec3(.66,.39,.21))+pulse*light*(1.-scene*.69);
    return mix(scene,lit,amount);
}

float density(vec3 p) {
    float age=Event.x;
    float radial=length(p.xz);
    float front=DustFront.x, width=DustFront.y, curtainHeight=DustFront.z, drop=DustFront.w;
    float shell=exp(-pow(abs(radial-front)/width,2.0));
    float roll=1.-.63*smoothstep(13.,55.,age);
    float curtain=shell*exp(-pow(abs(p.y-curtainHeight*.32*roll)/(curtainHeight*.66*roll),2.0));
    float wake=(1.0-smoothstep(front*.72,front+width,radial));
    wake*=exp(-pow(abs(p.y)/max(5.0,curtainHeight*.45),2.0))*.7;
    float plume=exp(-pow(radial/DustPlume.x,2.0));
    plume*=exp(-pow(abs(p.y-DustPlume.y*.42)/max(5.0,DustPlume.y*.65),2.0))*.8;
    float upper=(curtain+wake+plume)*smoothstep(-3.0,1.0,p.y);
    // Heavy dust spills over ledges instead of stopping at the impact plane.
    // The captured world depth clips the volume against cliffs and lower ground.
    float spill=shell*smoothstep(-drop-width,-drop+width,p.y);
    spill*=1.0-smoothstep(0.0,curtainHeight*.3,p.y);
    spill*=smoothstep(0.0,12.0,drop)*.85;
    float mass=upper+spill;
    if(mass<.002) return 0.0; // Skip all procedural noise in empty ray segments.
    vec2 outward=p.xz/max(radial,.001);
    vec3 material=p-vec3(outward.x,0.0,outward.y)*min(age*1.25,front*.7);
    material.y+=p.y<0.0?drop*.65:-age*.16;
    vec3 q=material*.023;
    vec2 large=vapor(q);
    vec2 medium=vapor(q*2.73+large.g*.14);
    float fine=vapor(q*7.4+medium.g*.1).r;
    float n=large.r*.50+medium.r*.31+fine*.19;
    return mass*(.05+.95*smoothstep(.32,.63,n));
}
// A rising fracture front leaves slow curls of stone powder behind the falling shell.
// Work in Nail heights so both small and colossal instances keep the same optical depth.
float powder(vec3 p) {
    float t=Event.x;
    vec3 q=p/Event.z;
    q.y+=.00026*pow(max(0.,t-14.),2.);
    float life=t-6.-9.*clamp(q.y,0.,1.);
    if(life<0. || q.y<-.26 || q.y>1.25) return 0.;
    float spread=1.-exp(-life*.083);
    vec3 drift=q-vec3(.0014*life,.002*life,0.);
    vec2 eddy=vapor(drift*1.7+t*.002);
    drift.xz+=.145*(eddy-.48)*spread;
    float radius=length(drift.xz);
    float edge=.048+.185*spread;
    float band=1.-smoothstep(.015,edge,abs(radius-.067*spread));
    band*=smoothstep(-.22,.05,q.y)*(1.-smoothstep(1.,1.22,q.y));
    if(band<.002) return 0.;
    vec2 wisps=vapor(drift*4.4-eddy.r*.31);
    float grain=vapor(drift*11.+wisps.g*.15).r;
    return smoothstep(0.,4.,life)*smoothstep(.28,.84,band*.47+.7*eddy.r+.44*wisps.r+.23*grain-.37);
}

void main() {
    vec4 original=texture(Scene,uv);
    vec3 rgb=original.rgb;
    vec2 aspect=vec2(PixelSize.y/PixelSize.x,1.);
    vec3 gold=vec3(1.,.66,.23);
    if(Heat.y>.001) {
        vec2 v=(Axis.zw-Axis.xy)*aspect;
        float size=clamp(length(v),.04,2.);
        vec2 q=(uv-Axis.xy)*aspect/size;
        float projected=length(v);
        vec2 up=projected>.0001?v/projected:vec2(0.,1.);
        vec2 local=vec2(dot(q,vec2(up.y,-up.x)),dot(q,up));
        float span=min(1.,projected/size);
        float d=length(vec2(local.x,local.y-clamp(local.y,0.,.92*span)));
#ifndef STUDIO
        // Perspective-correct eye distance at the nearest point along the projected axis.
        float along=clamp(local.y/max(span,.0001),0.,1.);
        float axisDepth=projected<.0001?min(HeatDepth.x,HeatDepth.y)
                :1./mix(1./HeatDepth.x,1./HeatDepth.y,along);
        float sceneDepth=texture(Depth,uv).r;
        if(sceneDepth<.99999) {
            vec4 hit=InverseViewProjection*vec4(uv*2.-1.,sceneDepth*2.-1.,1.);
            if(1./hit.w+HeatDepth.z*.1<axisDepth)d=1.;
        }
#endif
        if(d<.55) {
            float mask=Heat.y*exp(-d*8.)*(1.-smoothstep(1.,1.32,local.y));
            vec3 flow=vec3(local*vec2(19.,6.),Heat.x*.09);
            flow.y-=Heat.x*.18;
            vec2 drift=vec2(billow(flow),billow(flow+17.))-.5;
            vec2 refractUV=uv+mask*size*drift*.057/aspect;
            rgb=texture(Scene,clamp(refractUV,vec2(.001),vec2(.999))).rgb;
            float bow=abs(d-.103*smoothstep(-.08,.18,local.y));
            rgb+=mask*gold*(.48+.55*exp(-bow*65.));
            float flare=exp(-abs(local.y)*145.-abs(local.x)*7.);
            rgb+=Heat.y*(gold*.92*exp(-length(local)*18.)+vec3(1.,.93,.78)*flare);
        }
    }
    if (Grade.y>.001) {
        float l=dot(rgb,vec3(.2126,.7152,.0722));
        float edge=smoothstep(.25,.8,length((uv-.5)*vec2(1.0,.8)));
        rgb=mix(rgb,vec3(l)*vec3(.79,.92,1.06),Grade.y);
        rgb*=1.0-edge*Grade.y*.38;
    }
    if (Weather.z>.001 || (Event.w>.001 && Samples>0)) {
        float depth=texture(Depth,uv).r;
#ifdef STUDIO
        float co=cos(Camera.z),si=sin(Camera.z);
        vec2 xy=(uv*2.-1.)*aspect*Camera.y;
        mat2 rot=mat2(cos(Camera.w),-sin(Camera.w),sin(Camera.w),cos(Camera.w));
        vec3 ray=vec3(0.,-si,-co);
        ray.xz=rot*ray.xz;
        vec3 origin=vec3(xy.x,Camera.x+co*xy.y,-si*xy.y);
        origin.xz=rot*origin.xz;
        origin-=1400.*ray;
        float maxDistance=depth*2800.;
        if(ray.y<-.0001 && origin.y>0.) maxDistance=min(maxDistance,-origin.y/ray.y);
#else
        // Bob translates the eye in the world projection. Recover its optical
        // center independently of scene depth so foreground edges cannot steer sky rays.
        vec4 eye=InverseViewProjection*vec4(0.,0.,1.,0.);
        vec3 origin=eye.xyz/eye.w;
        vec3 ray=normalize(unproject(.5)-origin);
        float maxDistance=depth<.99999?length(unproject(depth)-origin):4096.0;
#endif
        if(Weather.z>.001) {
            rgb=stormLight(rgb,origin,ray,maxDistance);
            rgb=hoverLight(rgb,origin,ray,maxDistance);
        }
        if(Event.w>.001 && Samples>0) {
        vec3 low=Center-origin+vec3(-DustPlume.z,-DustFront.w-DustFront.y,-DustPlume.z);
        vec3 high=Center-origin+vec3(DustPlume.z,DustPlume.w,DustPlume.z);
        if(Crumbling) {
            low=Center-origin+vec3(-.47,-.78,-.47)*Event.z;
            high=Center-origin+vec3(.47,1.26,.47)*Event.z;
        }
        vec3 safeRay=vec3(abs(ray.x)<.00001?.00001:ray.x,abs(ray.y)<.00001?.00001:ray.y,abs(ray.z)<.00001?.00001:ray.z);
        vec3 ta=(low/safeRay), tb=(high/safeRay);
        vec3 near=min(ta,tb), far=max(ta,tb);
        float start=max(0.0,max(near.x,max(near.y,near.z)));
        float stop=min(maxDistance,min(far.x,min(far.y,far.z)));
        if (stop>start) {
            float stepSize=max(0.0,stop-start)/float(Samples);
            float opacity=0.0;
            vec3 radiance=vec3(0.);
            float heat=1.-smoothstep(6.,43.,Event.x);
            // World-stable jitter; no fresh per-frame random noise or temporal history.
            float jitter=.5+(Crumbling?.18:.56)*(hash(vec3(floor(gl_FragCoord.xy),.39))-.5);
            for(int i=0;i<24;i++) {
                if(i>=Samples || opacity>.96 || stepSize<=0.0) break;
                vec3 p=origin+ray*(start+(float(i)+jitter)*stepSize)-Center;
                if(Crumbling) {
                    float dust=powder(p);
                    if(dust<.001) continue;
                    float a=(1.-opacity)*(1.-exp(-dust*Event.w*stepSize*8./Event.z));
                    float shade=exp(-2.2*powder(p+vec3(.04,.064,-.03)*Event.z));
                    vec3 lit=mix(vec3(.068,.08,.115),vec3(.69,.65,.58),shade*.86);
                    float front=abs(Event.x-9.-9.*p.y/Event.z);
                    lit+=vec3(.075,.49,.88)*exp(-front*.22-6.*length(p.xz)/Event.z);
                    radiance+=a*lit;
                    opacity+=a;
                    continue;
                }
                float mass=density(p);
                if(mass<.001) continue;
                float extinction=mass*Event.w*mix(.19,.017,smoothstep(12.,59.,Event.x));
                float alpha=(1.-opacity)*(1.-exp(-extinction*stepSize));
                float r=length(p.xz);
                vec3 smoke=mix(vec3(.075,.067,.079),vec3(.44,.45,.49),
                        clamp(.23+p.y*.021-mass*.18,0.,1.));
                float light=heat*exp(-r*.047-max(p.y,0.)*.058);
                float lit=exp(-density(p*.76)*2.4);
                smoke+=vec3(1.,.58,.21)*light*(1.+2.8*lit);
                radiance+=alpha*smoke;
                opacity+=alpha;
            }
            rgb=rgb*(1.-opacity)+radiance;
        }
        }
    }
    if(Pulse.x>1. && Pulse.x<15. && Pulse.y<6. && Grade.x>.001) {
        vec2 q=(uv-Pulse.zw)*aspect;
        float u=Pulse.x;
        float rise=smoothstep(1.,9.,u);
        float band=exp(-abs(q.y)*9.)*smoothstep(-.05,.02,q.y);
        vec2 cloud=vapor(vec3(q*vec2(1.7,.26),u*.009));
        float beam=pow(cloud.g,7.)+pow(cloud.r,9.);
        float fade=(1.-smoothstep(.22,.62,abs(q.x)))*rise*(1.-smoothstep(8.,15.,u));
        rgb+=vec3(1.,.69,.29)*fade*band*(.21+beam*7.)*clamp(Grade.x,0.,1.);
    }
    if (Grade.x>.001) {
        float amount=clamp(Grade.x,0.0,1.0);
        float l=dot(original.rgb,vec3(.2126,.7152,.0722));
        int stage=int(Pulse.y+.5);
        vec3 ink=vec3(.003,.006,.015), snow=vec3(.96,.99,1.0);
        vec3 impact;
        if(stage==5 || stage==6) {
            // Recovery and Reduced are a continuous grade, with no threshold flashes.
            impact=mix(rgb,vec3(dot(rgb,vec3(.2126,.7152,.0722)))*vec3(.95,.89,.84),.65);
            float vignette=smoothstep(.22,.8,length((uv-.5)*vec2(1.0,.8)));
            impact*=1.0-vignette*.32;
        } else {
            float nx=dot(texture(Scene,uv+vec2(PixelSize.x,0)).rgb,vec3(.2126,.7152,.0722));
            float ny=dot(texture(Scene,uv+vec2(0,PixelSize.y)).rgb,vec3(.2126,.7152,.0722));
            float edge=clamp((abs(l-nx)+abs(l-ny))*7.0,0.0,1.0);
            float tone=smoothstep(.22,.39,l);
            vec2 delta=uv-Pulse.zw;
            delta.x*=PixelSize.y/PixelSize.x;
            float r=length(delta), angle=atan(delta.y,delta.x);
            float seam=abs(sin(angle*12.0+sin(r*31.0)*.12));
            float fractures=(1.0-smoothstep(.006,.02,seam))*smoothstep(.025,.08,r)
                    *(1.0-smoothstep(.3,1.0,r));
            if(stage==0) {
                // A pair of sweeping pressure fronts frames the dark, edge-lit Nail.
                float t=smoothstep(0.,1.2,Pulse.x);
                float x=abs(delta.x)/(1.+.32*t), y=delta.y;
                float rightSide=step(0.,delta.x);
                float reach=mix(.36,.275,rightSide);
                float u=x/reach;
                float grain=billow(vec3(delta*83.,.7))-.5;
                float rise=mix(.147*u*u,.28*u*u*u,rightSide);
                float top=.06+rise+.021*u+.01*grain+.019*exp(-x*24.);
                float low=-.009+.028*u+(rise+.043)*u*u+.018*grain;
                float wing=smoothstep(low-.002,low+.002,y)*(1.-smoothstep(top,top+.002,y));
                float ground=abs(y+.006-.022*x*x);
                float rim=1.-smoothstep(.001,.003,ground+.006*x+.003*grain);
                float slope=mix(.64,.52,rightSide);
                float sliver=abs(y-slope*x+.016);
                float streak=(1.-smoothstep(.001,.004,sliver+.009*x+.007*grain))*step(.07,x);
                float spray=abs(y-mix(.22,.31,rightSide)*x+.009);
                streak=max(streak,(1.-smoothstep(.001,.006,spray+.013*x+.012*grain))*step(.14,x));
                float detail=edge*smoothstep(.35,.78,l)*(1.-smoothstep(.028,.08,x))*smoothstep(.02,.11,y);
                float contour=detail*(.19+.81*smoothstep(.38,.72,billow(vec3(delta*31.,.3))));
                impact=mix(ink,snow,max(max(wing,rim),max(streak,contour)));
            }
            else if(stage==1) impact=mix(rgb,vec3(1.0,.97,.86),max(tone,1.0-smoothstep(.16,.92,r)));
            else impact=rgb+gold*(.10+.72*tone+.25*edge)*exp(-r*2.);
            if(stage>=2) impact+=gold*fractures*.18;
            // A brief pressure ripple reinforces the flash without a persistent blur pass.
            float ring=exp(-pow(abs(r-(.08+Pulse.x*.045))/.035,2.0));
            if(stage>0) impact=mix(impact,snow,ring*.12);
        }
        rgb=mix(rgb,impact,amount);
    }
    if(Grade.x>.001 && Pulse.y>0. && Pulse.y<6.) {
        vec2 q=(uv-Pulse.zw)*aspect;
        float r=length(q);
        float front=.03+.048*Pulse.x;
        float shell=exp(-pow(abs(r-front)/.046,2.));
        vec2 bias=q/max(r,.001)/aspect;
        float grit=billow(vec3(q*18.,Pulse.x*.16));
        vec3 bent=texture(Scene,clamp(uv-bias*shell*(.009+.023*grit),vec2(.001),vec2(.999))).rgb;
        float strength=clamp(Grade.x,0.,1.);
        rgb=mix(rgb,bent,shell*strength*.48);
        float haze=billow(vec3(q*vec2(12.,20.),Pulse.x*.17));
        float dust=exp(-abs(q.y)*16.-abs(q.x)*3.)*smoothstep(.12,.65,haze);
        rgb+=gold*(strength*shell*.13+strength*(exp(-r*5.)*(.65+grit)+dust*1.5));
    }
    fragColor=vec4(rgb,original.a);
}
