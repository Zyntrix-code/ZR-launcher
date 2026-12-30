package com.zrlauncher.legacy;

import io.netty.channel.Channel;

/** Keep the transport available for cancellation before SOCKS activates Minecraft. */
public interface PendingProxyConnection {
	void zr$pendingProxy(Channel channel);
}
