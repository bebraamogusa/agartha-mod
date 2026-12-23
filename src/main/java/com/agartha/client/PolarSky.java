package com.agartha.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.CustomSkyboxRenderer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class PolarSky implements CustomSkyboxRenderer {
    static final com.mojang.blaze3d.pipeline.RenderPipeline LIGHTS =
        com.mojang.blaze3d.pipeline.RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("agartha","pipeline/aurora"))
            .withVertexShader("core/position_tex_color")
            .withFragmentShader(Identifier.fromNamespaceAndPath("agartha","core/aurora"))
            .withSampler("Sampler0")
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS).build();
    private static final Identifier MAP=Identifier.fromNamespaceAndPath("agartha","textures/environment/aurora.png");
    private static final int COLS=96, ROWS=48;
    private GpuBuffer dome;
    // DynamicUniforms.writeTransform makes defensive copies (26.1.2); reuse caller scratch.
    private final Matrix4f viewScratch=new Matrix4f(),textureScratch=new Matrix4f();
    private final Vector4f colorScratch=new Vector4f();
    private final Vector3f offsetScratch=new Vector3f();

    private static void point(BufferBuilder mesh,int col,int row) {
        double lng=2*Math.PI*col/COLS,lat=Math.PI*(.5-(double)row/ROWS);
        double radius=100*Math.cos(lat);
        mesh.addVertex((float)(radius*Math.sin(lng)),(float)(100*Math.sin(lat)),(float)(-radius*Math.cos(lng)))
            .setUv((float)col/COLS,(float)row/ROWS).setColor(-1);
    }

    private static GpuBuffer createDome() {
        var format=DefaultVertexFormat.POSITION_TEX_COLOR;
        try(var bytes=ByteBufferBuilder.exactlySized(COLS*ROWS*4*format.getVertexSize())) {
            var mesh=new BufferBuilder(bytes,VertexFormat.Mode.QUADS,format);
            for(int i=0;i<COLS;i++) for(int j=0;j<ROWS;j++) {
                point(mesh,i,j); point(mesh,i,j+1); point(mesh,i+1,j+1); point(mesh,i+1,j);
            }
            try(var data=mesh.buildOrThrow()) {
                return RenderSystem.getDevice().createBuffer(()->"Agartha polar dome",GpuBuffer.USAGE_VERTEX,data.vertexBuffer());
            }
        }
    }

    @Override public boolean renderSky(LevelRenderState level,SkyRenderState sky,Matrix4fc view,Runnable setupFog) {
        setupFog.run();
        if(dome==null) dome=createDome();
        var client=Minecraft.getInstance();
        var texture=client.getTextureManager().getTexture(MAP);
        var target=client.getMainRenderTarget();
        var indices=RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        int count=COLS*ROWS*6;
        var indexBuffer=indices.getBuffer(count);
        float phase=(float)(Math.floorMod(System.nanoTime(),180_000_000_000L)*(2*Math.PI/180_000_000_000L));
        var matrix=RenderSystem.getDynamicUniforms().writeTransform(viewScratch.set(view).setTranslation(0,0,0),
            colorScratch.set(phase,SunEventVisual.state(),SunEventVisual.blend(),1),offsetScratch,textureScratch);
        try(var pass=RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->"Agartha aurora",
                target.getColorTextureView(),OptionalInt.empty(),target.getDepthTextureView(),OptionalDouble.empty())) {
            pass.setPipeline(LIGHTS);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms",matrix);
            pass.bindTexture("Sampler0",texture.getTextureView(),texture.getSampler());
            pass.setVertexBuffer(0,dome);
            pass.setIndexBuffer(indexBuffer,indices.type());
            pass.drawIndexed(0,0,count,1);
        }
        return true;
    }
}
