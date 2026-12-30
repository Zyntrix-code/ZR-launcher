package com.zrlauncher.legacy.mixin;

import com.zrlauncher.client.replay.Recorder;
import com.zrlauncher.legacy.replay.LegacyReplayConnection;
import com.zrlauncher.legacy.replay.LegacyReplayPlayback;
import com.zrlauncher.legacy.replay.LegacyReplayRecording;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.Packet;
import net.minecraft.network.listener.ClientLoginPacketListener;
import net.minecraft.network.listener.PacketListener;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replays on the connection: each login records what it receives; a replay's own connection never does. */
@Mixin(ClientConnection.class)
abstract class ClientConnectionReplayMixin implements LegacyReplayConnection {
	@Shadow
	@Final
	private NetworkSide side;

	@Unique
	private volatile Recorder.Take zr$take;
	@Unique
	private boolean zr$replay;
	@Unique
	private boolean zr$retired;

	@Inject(method = "setPacketListener", at = @At("HEAD"))
	private void zr$listener(PacketListener listener, CallbackInfo ci) {
		if (side != NetworkSide.CLIENTBOUND || zr$replay || zr$take != null) {
			return;
		}
		if (listener instanceof ClientLoginPacketListener) {
			zr$take = LegacyReplayRecording.begin((ClientConnection) (Object) this);
		}
	}

	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;)V", at = @At("HEAD"))
	private void zr$record(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
		Recorder.Take take = zr$take;
		if (take != null) {
			LegacyReplayRecording.record(take, packet);
		}
	}

	@Inject(method = "handleDisconnection", at = @At("HEAD"), cancellable = true)
	private void zr$closed(CallbackInfo ci) {
		Recorder.Take take = zr$take;
		if (take != null) {
			zr$take = null;
			take.end();
		}
		if (zr$retired) {
			ci.cancel();
		} else if (zr$replay) {
			LegacyReplayPlayback.INSTANCE.closed((ClientConnection) (Object) this);
		}
	}

	@Override
	public void zr$markReplay() {
		zr$replay = true;
	}

	@Override
	public void zr$attach(Recorder.Take take) {
		if (!zr$replay && zr$take == null) {
			zr$take = take;
		}
	}

	@Override
	public void zr$retire() {
		zr$retired = true;
	}
}
