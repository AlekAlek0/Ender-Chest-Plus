package net.alek.enderchestplus.networking;

import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.item.ItemStack;

import java.util.List;

public class ShulkerPayloads {

    // C2S — client asks server for the current shulker box list in the ender chest
    public record RequestShulkerListPayload() implements CustomPayload {
        public static final Id<RequestShulkerListPayload> ID =
                new Id<>(Identifier.of("enderchest-plus", "request_shulker_list"));
        public static final PacketCodec<RegistryByteBuf, RequestShulkerListPayload> CODEC =
                PacketCodec.unit(new RequestShulkerListPayload());

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    // A single entry: which ender chest slot, and the shulker box ItemStack itself
    public record ShulkerEntry(int slotIndex, ItemStack stack) {
        public static final PacketCodec<RegistryByteBuf, ShulkerEntry> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, ShulkerEntry::slotIndex,
                ItemStack.PACKET_CODEC, ShulkerEntry::stack,
                ShulkerEntry::new
        );
    }

    // S2C — server replies with the list of shulker boxes found in the ender chest
    public record ShulkerListPayload(List<ShulkerEntry> entries) implements CustomPayload {
        public static final Id<ShulkerListPayload> ID =
                new Id<>(Identifier.of("enderchest-plus", "shulker_list"));
        public static final PacketCodec<RegistryByteBuf, ShulkerListPayload> CODEC = PacketCodec.tuple(
                ShulkerEntry.CODEC.collect(PacketCodecs.toList()), ShulkerListPayload::entries,
                ShulkerListPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    // C2S — client tells server which shulker box (by ender chest slot index) to open
    public record OpenShulkerPayload(int slotIndex) implements CustomPayload {
        public static final Id<OpenShulkerPayload> ID =
                new Id<>(Identifier.of("enderchest-plus", "open_shulker"));
        public static final PacketCodec<RegistryByteBuf, OpenShulkerPayload> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, OpenShulkerPayload::slotIndex,
                OpenShulkerPayload::new
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}