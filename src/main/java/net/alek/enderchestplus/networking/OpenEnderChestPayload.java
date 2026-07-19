package net.alek.enderchestplus.networking;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record OpenEnderChestPayload() implements CustomPayload {
    public static final Id<OpenEnderChestPayload> ID =
            new Id<>(Identifier.of("enderchest-plus", "open_enderchest"));

    public static final PacketCodec<RegistryByteBuf, OpenEnderChestPayload> CODEC =
            PacketCodec.unit(new OpenEnderChestPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}