package dev.turtywurty.industria.model;

import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.state.IndustriaBlockEntityRenderState;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class ChemicalReactorModel extends Model<IndustriaBlockEntityRenderState> {
    public static final ModelLayerLocation FORMED = new ModelLayerLocation(Industria.id("chemical_reactor"), "formed");
    public static final ModelLayerLocation CONTROLLER = new ModelLayerLocation(Industria.id("chemical_reactor"),
        "controller");
    public static final Identifier TEXTURE = Industria.id("textures/block/chemical_reactor.png");

    public ChemicalReactorModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
    }

    public static LayerDefinition createFormedLayer() {
        var mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("skid", CubeListBuilder.create()
            .texOffs(0, 100).addBox(-23, 37, -7, 46, 3, 14)
            .texOffs(84, 0).addBox(-11, 32, -4, 4, 5, 8)
            .texOffs(84, 0).addBox(7, 32, -4, 4, 5, 8), PartPose.ZERO);
        root.addOrReplaceChild("vessel", CubeListBuilder.create()
            .texOffs(0, 132).addBox(-11, 30, -5, 22, 3, 10)
            .texOffs(0, 0).addBox(-14, 5, -7, 28, 25, 14)
            .texOffs(54, 39).addBox(-11, 9, -8, 22, 18, 1)
            .texOffs(0, 64).addBox(-15, 27, -8, 30, 2, 16)
            .texOffs(0, 64).addBox(-15, 7, -8, 30, 2, 16)
            .texOffs(0, 117).addBox(-12, 2, -6, 24, 3, 12)
            .texOffs(72, 117).addBox(-8, 0, -4, 16, 2, 8), PartPose.ZERO);
        root.addOrReplaceChild("drive", CubeListBuilder.create()
            .texOffs(84, 13).addBox(-4, -6, -3, 8, 6, 6)
            .texOffs(84, 25).addBox(-5, -8, -4, 10, 3, 8), PartPose.ZERO);
        root.addOrReplaceChild("instruments", CubeListBuilder.create()
            .texOffs(54, 58).addBox(-2, 9.5F, -8.5F, 10, 5, 1)
            .texOffs(110, 66).addBox(-1, 10.5F, -9, 8, 3, 1)
            .texOffs(92, 66).addBox(-4, 15, -8.75F, 8, 7, 1)
            .texOffs(112, 19).addBox(-3, 16, -9.5F, 6, 5, 1)
            .texOffs(118, 36).addBox(-2, 17, -10, 4, 3, 1), PartPose.ZERO);
        addManifold(root, "inlet", 12, 14, 19, 36);
        addManifold(root, "outlet", -24, -17, -22, 47);
        return LayerDefinition.create(mesh, 128, 256);
    }

    private static void addManifold(
        PartDefinition root,
        String name,
        int pipeX,
        int riserX,
        int couplingX,
        int couplingV
    ) {
        int upperPipeX = pipeX < 0 ? pipeX : riserX;
        root.addOrReplaceChild(name, CubeListBuilder.create()
            .texOffs(92, 74).addBox(pipeX, 31, -2, 12, 3, 4)
            .texOffs(72, 127).addBox(pipeX, 14, -2, 12, 3, 4)
            .texOffs(64, 134).addBox(upperPipeX, -3, -2, 10, 3, 4)
            .texOffs(108, 0).addBox(riserX, 0, -2, 3, 8, 4)
            .texOffs(112, 12).addBox(riserX, 28, -2, 3, 3, 4)
            .texOffs(100, couplingV).addBox(couplingX, 30, -3, 3, 5, 6)
            .texOffs(100, couplingV).addBox(couplingX, 13, -3, 3, 5, 6)
            .texOffs(100, couplingV).addBox(couplingX, -4, -3, 3, 5, 6), PartPose.ZERO);
    }

    public static LayerDefinition createControllerLayer() {
        var mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("housing", CubeListBuilder.create()
            .texOffs(0, 82).addBox(-8, 22, -8, 16, 2, 16)
            .texOffs(0, 39).addBox(-7, 10, -6, 14, 12, 13)
            .texOffs(64, 82).addBox(-8, 9, -7, 16, 2, 15), PartPose.ZERO);
        root.addOrReplaceChild("controls", CubeListBuilder.create()
            .texOffs(92, 58).addBox(-6, 12, -7, 12, 7, 1)
            .texOffs(118, 40).addBox(1, 13, -7.5F, 4, 3, 1)
            .texOffs(120, 25).addBox(-4, 14, -7.5F, 3, 1, 1)
            .texOffs(76, 58).addBox(-2, 17, -8, 4, 4, 2)
            .texOffs(122, 0).addBox(-1, 18, -8.5F, 2, 2, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 256);
    }
}
