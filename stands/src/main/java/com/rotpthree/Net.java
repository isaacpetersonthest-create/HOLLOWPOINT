package com.rotpthree;

import java.util.function.Supplier;

import com.rotpthree.client.Client;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

public class Net {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Main.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static class State {
        public final int entityId;
        public final int stand;
        public final boolean firing;

        State(int entityId, int stand, boolean firing) {
            this.entityId = entityId;
            this.stand = stand;
            this.firing = firing;
        }

        static void write(State s, PacketBuffer buf) {
            buf.writeInt(s.entityId);
            buf.writeByte(s.stand);
            buf.writeBoolean(s.firing);
        }

        static State read(PacketBuffer buf) {
            return new State(buf.readInt(), buf.readByte(), buf.readBoolean());
        }

        static void handle(State s, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Client.receive(s)));
            ctx.get().setPacketHandled(true);
        }
    }

    static void init() {
        CHANNEL.registerMessage(0, State.class, State::write, State::read, State::handle);
    }

    static void send(ServerPlayerEntity player, int stand, boolean firing) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new State(player.getId(), stand, firing));
    }
}
