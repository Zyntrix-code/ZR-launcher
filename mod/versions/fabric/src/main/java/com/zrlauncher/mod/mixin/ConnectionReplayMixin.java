//#if MC >= 1.13
package com.zrlauncher.mod.mixin;

import com.zrlauncher.client.replay.Recorder;
import com.zrlauncher.mod.replay.ReplayConnection;
import com.zrlauncher.mod.replay.ReplayPlayback;
import com.zrlauncher.mod.replay.ReplayRecording;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replays on the game's connection: each one that logs in records what it
 * receives (in the order it arrives), and a replay's own connection is
 * marked so it's never recorded.
 */
@Mixin(Connection.class)
abstract class ConnectionReplayMixin implements ReplayConnection {
	@Shadow
	@Final
	private PacketFlow receiving;

	/** What incoming packets are read with (see ReplayCodec): a ProtocolInfo, or before 1.20.5 the phase. */
	@Unique
	private volatile Object zr$inbound;
	@Unique
	private volatile Recorder.Take zr$take;
	@Unique
	private boolean zr$replay;
	@Unique
	private boolean zr$retired;

	//#if MC >= 1.20.5
	@Inject(method = "setupInboundProtocol", at = @At("HEAD"))
	private void zr$protocol(net.minecraft.network.ProtocolInfo<?> protocol, PacketListener listener, CallbackInfo ci) {
		if (receiving != PacketFlow.CLIENTBOUND) {
			return;
		}
		zr$inbound = protocol;
		if (!zr$replay && zr$take == null && protocol.id() == net.minecraft.network.ConnectionProtocol.LOGIN) {
			zr$take = ReplayRecording.begin((Connection) (Object) this);
		}
	}
	//#else
	/** Before 1.20.5: a login listener starts a recording; the phase is followed packet by packet. */
	@Inject(method = "setListener", at = @At("HEAD"))
	private void zr$listener(PacketListener listener, CallbackInfo ci) {
		if (receiving != PacketFlow.CLIENTBOUND || zr$replay || zr$take != null) {
			return;
		}
		if (listener instanceof net.minecraft.network.protocol.login.ClientLoginPacketListener) {
			zr$inbound = com.zrlauncher.mod.replay.ReplayCodec.loginProtocol();
			zr$take = ReplayRecording.begin((Connection) (Object) this);
		}
	}
	//#endif

	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
	private void zr$record(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
		Recorder.Take take = zr$take;
		Object protocol = zr$inbound;
		if (take != null && protocol != null) {
			ReplayRecording.record(take, protocol, packet);
			//#if MC < 1.20.5
			zr$inbound = com.zrlauncher.mod.replay.ReplayCodec.next(protocol, packet);
			//#endif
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
			// Replaced by a fresh replay connection: no "disconnected" screen.
			ci.cancel();
		} else if (zr$replay) {
			ReplayPlayback.INSTANCE.closed((Connection) (Object) this);
		}
	}

	@Override
	public Object zr$inbound() {
		return zr$inbound;
	}

	@Override
	public void zr$markReplay() {
		zr$replay = true;
	}

	@Override
	public boolean zr$isReplay() {
		return zr$replay;
	}

	@Override
	public void zr$retire() {
		zr$retired = true;
	}

	@Override
	public boolean zr$isRetired() {
		return zr$retired;
	}
}
//#endif
