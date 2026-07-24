package net.alek.enderchestplus.networking;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SortEnderChestPayload() implements CustomPayload {
    public static final Id<SortEnderChestPayload> ID =
            new Id<>(Identifier.of("enderchest-plus", "sort_enderchest"));

    public static final PacketCodec<RegistryByteBuf, SortEnderChestPayload> CODEC =
            PacketCodec.unit(new SortEnderChestPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}