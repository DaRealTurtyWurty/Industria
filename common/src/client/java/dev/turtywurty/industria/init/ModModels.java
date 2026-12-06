package dev.turtywurty.industria.init;

import dev.turtywurty.industria.Industria;
import dev.turtywurty.turtymultiloader.client.registration.AdditionalModel;
import dev.turtywurty.turtymultiloader.client.registration.ClientRegistrations;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.resources.Identifier;

public class ModModels {
    public static final Identifier SEISMIC_SCANNER_MODEL_ID = Industria.id("item/seismic_scanner_model");
    public static final AdditionalModel<BlockStateModel> SEISMIC_SCANNER_MODEL_KEY = ClientRegistrations
        .registerAdditionalBlockStateModel(SEISMIC_SCANNER_MODEL_ID);

    public static final AdditionalModel<BlockStateModel> MECHANICAL_SHAFT_MODEL = ClientRegistrations
        .registerAdditionalBlockStateModel(Industria.id("block/mechanical_shaft"));
    public static final AdditionalModel<BlockStateModel> GEARBOX_SOCKET_MODEL = ClientRegistrations
        .registerAdditionalBlockStateModel(Industria.id("block/gearbox_socket"));

    public static void init() {
        ModPipeConnectionModels.init();
    }
}
