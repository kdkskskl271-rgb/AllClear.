package com.allclear;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class Net {
    /** Server to client */
    public static final int STATE = 0, EFFECT = 1;
    /** Client to server */
    public static final int HELLO = 2, ENDING = 3;

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AllClear.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Msg(int type, int a, String text) {}

    static void register() {
        CHANNEL.messageBuilder(Msg.class, 0)
                .encoder((Msg m, FriendlyByteBuf b) -> { b.writeVarInt(m.type()); b.writeVarInt(m.a()); b.writeUtf(m.text()); })
                .decoder(b -> new Msg(b.readVarInt(), b.readVarInt(), b.readUtf()))
                .consumerMainThread(Net::handle)
                .add();
    }

    private static void handle(Msg m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender == null) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.allclear.client.ClientFx.receive(m));
        } else if (m.type() == HELLO) {
            Director.setActive(sender, m.a() == 1);
        } else if (m.type() == ENDING) {
            Director.ending(sender, m.a() == 1);
        }
        ctx.get().setPacketHandled(true);
    }

    public static void toClient(ServerPlayer p, int type, int a, String text) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Msg(type, a, text));
    }

    public static void toServer(int type, int a) {
        CHANNEL.sendToServer(new Msg(type, a, ""));
    }
}
