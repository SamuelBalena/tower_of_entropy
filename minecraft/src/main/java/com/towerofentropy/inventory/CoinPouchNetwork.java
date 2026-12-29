package com.towerofentropy.inventory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Client -> server packet to open the first Coin Pouch in the player's inventory (hotkey B). */
public final class CoinPouchNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("towerofentropy", "coin_pouch"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private record OpenPacket() {}

    public static void register() {
        CHANNEL.messageBuilder(OpenPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {})
                .decoder(buf -> new OpenPacket())
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer sp = ctx.get().getSender();
                    if (sp == null) return;
                    int slot = BackpackSlot.functional(sp.getInventory().getItem(BackpackSlot.INDEX))
                            ? BackpackSlot.INDEX
                            : CoinPouchItem.findFirstSlot(sp);
                    if (slot >= 0) CoinPouchItem.open(sp, slot);
                })
                .add();
    }

    public static void openFromKeybind() {
        CHANNEL.sendToServer(new OpenPacket());
    }

    private CoinPouchNetwork() {}
}
