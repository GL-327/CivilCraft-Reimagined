package com.civilcraft.world.tunnel.device;

import com.civilcraft.core.player.ProfileKey;

/** What the device remembers about one player, saved on their profile. */
public final class DeviceData {
	static final ProfileKey<DeviceData> KEY = ProfileKey.of("tunnel_device", DeviceData.class, DeviceData::new);

	/** How many band guards they have beaten, in order. */
	int guards;
	/** True from the moment the device takes them into a copy until they are back in the server world. */
	boolean inside;
	/** Where they were in the server world when they left, or null when there is no such spot. */
	String dimension;
	int x;
	int y;
	int z;
	float yaw;
}
