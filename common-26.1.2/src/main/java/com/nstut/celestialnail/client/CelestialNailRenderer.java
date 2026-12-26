package com.nstut.celestialnail.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.nstut.celestialnail.entity.CelestialNailEntity;
import com.nstut.celestialnail.CelestialNailVisuals;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import java.util.List;

public final class CelestialNailRenderer extends EntityRenderer<CelestialNailEntity, CelestialNailRenderState> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("celestial_nail", "textures/entity/celestial_nail.png");
    public CelestialNailRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
        CelestialNailEntity.clientVisualTick = CelestialNailAtmosphere::track;
    }
    @Override
    protected AABB getBoundingBoxForCulling(CelestialNailEntity entity) {
        return entity.visualBounds();
    }
    @Override
    public CelestialNailRenderState createRenderState() { return new CelestialNailRenderState(); }
    @Override
    public void extractRenderState(CelestialNailEntity entity, CelestialNailRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.launched = entity.isLaunched();
        state.height=entity.nailHeight();
        state.power=entity.power();
        state.summonAge=entity.summonAge(partialTick);
        state.launchAge=entity.launchAge(partialTick);
        state.portalOffset=(float)(entity.portalY()-net.minecraft.util.Mth.lerp(partialTick,entity.yo,entity.getY()));
        state.impact=entity.isImpacting();
        state.visibility=CelestialNailAtmosphere.visibility(entity.getX(),entity.getZ());
        state.impactAge=entity.impactAge(partialTick);
        state.crumbleAge=entity.crumbleAge(partialTick);
        state.impactOffset=(float)(entity.impactOrigin().y-net.minecraft.util.Mth.lerp(partialTick,entity.yo,entity.getY()));
    }
    @Override
    public void submit(CelestialNailRenderState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
        float age=state.summonAge, launchAge=state.launchAge, height=state.height, portalOffset=state.portalOffset;
        boolean launched=state.launched, impact=state.impact;
        int light=LightCoordsUtil.FULL_BRIGHT; // Self-lit even when the impact anchor is buried.
        float visibility=state.visibility, impactAge=state.impactAge, crumbleAge=state.crumbleAge, impactOffset=state.impactOffset;
        float bodyImpactAge=impactAge<0?-1:Math.max(0,impactAge-Math.max(0,crumbleAge));
        float emergence=CelestialNailVisuals.emergence(age);
        if (age >= CelestialNailVisuals.OPEN_TICKS) {
            float unit=height/CelestialNailMesh.HEIGHT;
            float offset=impactAge>=0?impactOffset-com.nstut.celestialnail.CataclysmTimeline.pierceDepth(state.power,height,bodyImpactAge):CelestialNailVisuals.emergenceOffset(portalOffset,age-Math.max(0,crumbleAge));
            float bob=launched?0:(float)Math.sin(age*.045F)*height*.0025F*emergence;
            float ceiling=(portalOffset-offset-bob)/unit;
            pose.pushPose();
            pose.translate(0,offset+bob,0);
            pose.scale(unit,unit,unit);
            pose.mulPose(Axis.YP.rotationDegrees(NailEffects.yaw(age,launchAge,impactAge,crumbleAge)));
            nodes.submitCustomGeometry(pose, CelestialNailSkyRender.TYPE, (transform, out) -> drawBody(transform,out,light,ceiling,visibility,crumbleAge,age));
            if(crumbleAge<0 && impactAge<0) {
                float phase=launchAge>=0?Math.max(0,1-launchAge/24):1-(age%100)/100;
                nodes.submitCustomGeometry(pose,CelestialNailSkyRender.EFFECT,(transform,out)->drawPulse(transform,out,light,ceiling,visibility,phase));
            }
            pose.mulPose(Axis.YP.rotationDegrees((age-Math.max(0,crumbleAge))*.8F));
            if(crumbleAge<0) nodes.submitCustomGeometry(pose, CelestialNailSkyRender.TYPE, (transform, out) -> draw(transform,out,CelestialNailMesh.SHARDS,light,ceiling,visibility,age));
            else nodes.submitCustomGeometry(pose,CelestialNailSkyRender.TYPE,(transform,out)->drawFragments(transform,out,CelestialNailFracture.SHARDS,light,ceiling,visibility,crumbleAge,age));
            pose.popPose();
        }

        float fade=visibility;
        if(impactAge>=0 && impactAge<ImpactRubble.END && crumbleAge<0 && fade>0) {
            pose.pushPose();
            pose.translate(0,impactOffset,0);
            float power=state.power;
            nodes.submitCustomGeometry(pose,CelestialNailSkyRender.TYPE,(transform,out) ->
                    drawRubble(transform,out,light,impactAge,power,height,fade));
            pose.popPose();
        }
        NailEffects.emit(age,launchAge,impactAge,crumbleAge,height,portalOffset,impactOffset,
                CinematicSettings.impactMode,(mesh,y,width,length,yaw,alpha)->{
                    pose.pushPose();
                    pose.translate(0,y,0);
                    if(NailEffects.sigil(mesh)) {
                        pose.mulPose(camera.orientation);
                        pose.mulPose(Axis.XP.rotationDegrees(90));
                    }
                    pose.scale(width,length,width);
                    pose.mulPose(Axis.YP.rotationDegrees(yaw));
                    nodes.submitCustomGeometry(pose,CelestialNailSkyRender.EFFECT,(transform,out) ->
                                draw(transform,out,mesh,light,Float.POSITIVE_INFINITY,alpha*fade));
                    pose.popPose();
                });
        if (!impact && age >= CelestialNailVisuals.READY_TICKS) super.submit(state, pose, nodes, camera);
    }
    private static CelestialNailMesh.Face effectFace(CelestialNailMesh.Face f,int material) {
        return new CelestialNailMesh.Face(f.a(),f.b(),f.c(),f.d(),f.normal(),material,1);
    }
    private static void drawPulse(PoseStack.Pose pose,VertexConsumer out,int light,float ceiling,float alpha,float phase) {
        // Clip a narrow moving strip before shading; long facets otherwise have no vertices at the pulse.
        float bottom=(phase-.10F)*CelestialNailMesh.HEIGHT;
        float top=Math.min(ceiling,(phase+.08F)*CelestialNailMesh.HEIGHT);
        for(int band=0;band<12;band++) {
            float low=bottom+(top-bottom)*band/12;
            float high=bottom+(top-bottom)*(band+1)/12;
            if(high<=low)continue;
            NailMeshClipper.emit(NailSurface.CRYSTALS,low,high,(f,p,u,v)->{
                if(f.material()!=3 && f.material()!=4 && f.material()!=6)return;
                var offset=new CelestialNailMesh.Point(p.x()+f.normal().x()*.002F,p.y()+f.normal().y()*.002F,p.z()+f.normal().z()*.002F);
                vertex(pose,out,effectFace(f,9),offset,u,v,light,alpha,phase);
            });
        }
    }

    private static void drawBody(PoseStack.Pose pose,VertexConsumer out,int light,float ceiling,float alpha,float crumble,float age) {
        if(crumble<0){draw(pose,out,CelestialNailMesh.BODY,light,ceiling,alpha,age);return;}
        drawFragments(pose,out,CelestialNailFracture.BODY,light,ceiling,alpha,crumble,age);
    }
    private static void drawFragments(PoseStack.Pose pose,VertexConsumer out,List<CelestialNailFracture.Piece> pieces,
                                      int light,float ceiling,float alpha,float crumble,float age) {
        for(var piece:pieces) {
            var motion=CelestialNailFracture.motion(piece,crumble);
            if(motion.alpha()<.002F)continue;
            NailMeshClipper.emit(piece.faces(),ceiling,(f,p,u,v)->
                    vertex(pose,out,new CelestialNailMesh.Face(f.a(),f.b(),f.c(),f.d(),motion.rotateNormal(f.normal()),f.material(),f.shade()),motion.apply(p),u,v,light,alpha*motion.alpha(),age));
        }
    }
    private static void draw(PoseStack.Pose pose, VertexConsumer out, List<CelestialNailMesh.Face> faces, int packedLight, float ceiling, float alpha) {
        draw(pose,out,faces,packedLight,ceiling,alpha,-1);
    }
    private static void draw(PoseStack.Pose pose, VertexConsumer out, List<CelestialNailMesh.Face> faces, int packedLight, float ceiling, float alpha, float age) {
        NailMeshClipper.emit(faces,ceiling,(face,point,u,v) -> vertex(pose,out,face,point,u,v,
                face.emissive()?LightCoordsUtil.FULL_BRIGHT:packedLight,alpha,age));
    }
    private static void vertex(PoseStack.Pose pose, VertexConsumer out, CelestialNailMesh.Face face,
                               CelestialNailMesh.Point point, float s, float t, int light, float alpha) {
        vertex(pose,out,face,point,s,t,light,alpha,-1);
    }
    private static void vertex(PoseStack.Pose pose, VertexConsumer out, CelestialNailMesh.Face face,
                               CelestialNailMesh.Point point, float s, float t, int light, float alpha, float age) {
        var surface=NailSurface.sample(face,point,s,t,alpha,age);
        writeVertex(pose,out,point,face.normal(),surface,light);
    }

    private static void drawRubble(PoseStack.Pose pose,VertexConsumer out,int light,float age,float power,float height,float fade) {
        ImpactRubble.emit(age,power,height,fade,(p,n,s)->writeVertex(pose,out,p,n,s,light));
    }

    private static void writeVertex(PoseStack.Pose pose,VertexConsumer out,CelestialNailMesh.Point point,
                                    CelestialNailMesh.Point normal,NailSurface.Sample surface,int light) {
        // Match ModelPart/vanilla entities: lightmap, overlay and pose-transformed normal are real attributes.
        out.addVertex(pose, point.x(), point.y(), point.z())
                .setColor(surface.red(),surface.green(),surface.blue(),surface.alpha()).setUv(surface.u(),surface.v())
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose,normal.x(),normal.y(),normal.z());
    }
}
