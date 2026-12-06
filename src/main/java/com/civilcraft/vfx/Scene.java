package com.civilcraft.vfx;

import com.civilcraft.CivilCraft;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.ChunkAttachment;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.attachment.HolderAttachment;
import eu.pb4.polymer.virtualentity.api.elements.DisplayElement;
import eu.pb4.polymer.virtualentity.api.elements.VirtualElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * A small timeline of packet-only display elements, anchored to a position or following an entity.
 * Nothing here is ever written to the world, so a crash or chunk unload cannot leave a ghost behind.
 * Steps run on the server tick after the one the scene was started on; tweens scheduled for tick 0 would
 * be merged with the spawn packet and not animate, so effects schedule their first tween at tick 1 or later.
 */
public final class Scene {
	private static final int NEVER = Integer.MAX_VALUE;

	private static final class Step {
		int due;
		final int period;
		final Runnable action;

		Step(int due, int period, Runnable action) {
			this.due = due;
			this.period = period;
			this.action = action;
		}
	}

	private final ServerLevel level;
	private final Entity entity;
	private final Vec3 origin;
	private final ElementHolder holder = new ElementHolder();
	private final List<Step> steps = new ArrayList<>(4);
	private final List<Runnable> endHooks = new ArrayList<>(1);
	private HolderAttachment attachment;
	private int age;
	private int lifetime = -1;
	private int nextDue = NEVER;
	private int elementCount;
	private boolean started;
	private boolean ended;
	private boolean skipped;
	private boolean dirty;
	long bornTick;

	private Scene(ServerLevel level, Entity entity, Vec3 origin) {
		this.level = level;
		this.entity = entity;
		this.origin = origin;
	}

	public static Scene at(ServerLevel level, Vec3 pos) {
		return new Scene(level, null, pos);
	}

	public static Scene on(Entity entity) {
		return new Scene((ServerLevel) entity.level(), entity, entity.position());
	}

	/**
	 * Declares how many elements this scene will need. If the global budget is exhausted for this kind of
	 * scene it is marked skipped: no elements are created or sent, but steps and hooks still run, so
	 * gameplay callbacks never depend on a visual getting through.
	 */
	public Scene budget(SceneVfx.Kind kind, int elements) {
		if (!SceneVfx.admits(kind, elements)) {
			skipped = true;
		}
		return this;
	}

	public <T extends VirtualElement> T add(T element) {
		if (ended || skipped) {
			return element;
		}
		holder.addElement(element);
		elementCount++;
		SceneVfx.elementsChanged(1);
		if (started && attachment == null) {
			attach();
		}
		dirty = true;
		return element;
	}

	public <T extends VirtualElement> T add(T element, Vec3 offset) {
		element.setOffset(offset);
		return add(element);
	}

	public <T extends VirtualElement> T add(T element, double x, double y, double z) {
		return add(element, new Vec3(x, y, z));
	}

	public void remove(VirtualElement element) {
		if (!ended && holder.getElements().contains(element)) {
			holder.removeElement(element);
			elementCount--;
			SceneVfx.elementsChanged(-1);
			dirty = true;
		}
	}

	/** Runs at the given tick of the scene's life; a tick already passed runs on the next tick. */
	public Scene at(int tick, Runnable action) {
		steps.add(new Step(tick, 0, action));
		nextDue = Math.min(nextDue, tick);
		return this;
	}

	/** Runs every {@code period} ticks starting one period after the scene starts. */
	public Scene every(int period, Runnable action) {
		steps.add(new Step(period, period, action));
		nextDue = Math.min(nextDue, period);
		return this;
	}

	public Scene lifetime(int ticks) {
		lifetime = ticks;
		return this;
	}

	public Scene onEnd(Runnable hook) {
		endHooks.add(hook);
		return this;
	}

	/** New transformation and interpolation duration in one call; the client glides there over {@code ticks}. */
	public void tween(DisplayElement element, Xf xf, int ticks) {
		Displays.tween(element, xf, ticks);
		dirty = true;
	}

	/** Marks the scene as having pending element changes made outside a step. */
	public void touch() {
		dirty = true;
	}

	public Scene start() {
		if (started || ended) {
			return this;
		}
		started = true;
		if (!SceneVfx.register(this)) {
			end();
			return this;
		}
		if (!skipped && elementCount > 0) {
			attach();
		}
		runDue();
		return this;
	}

	public void stop() {
		end();
	}

	public int age() {
		return age;
	}

	public boolean isEnded() {
		return ended;
	}

	public boolean isSkipped() {
		return skipped;
	}

	public ServerLevel level() {
		return level;
	}

	public Vec3 pos() {
		return entity != null ? entity.position() : origin;
	}

	public Entity entity() {
		return entity;
	}

	public ElementHolder holder() {
		return holder;
	}

	public int elementCount() {
		return elementCount;
	}

	private void attach() {
		if (entity != null) {
			attachment = EntityAttachment.of(holder, entity);
			// A player is never tracked by their own client, so their own view is added by hand.
			if (entity instanceof ServerPlayer player) {
				holder.startWatching(player);
			}
			return;
		}
		ChunkPos cp = ChunkPos.containing(net.minecraft.core.BlockPos.containing(origin));
		// getChunkNow never loads a chunk; polymer's own lookup would.
		LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x(), cp.z());
		if (chunk == null) {
			skipped = true;
			SceneVfx.elementsChanged(-elementCount);
			elementCount = 0;
			return;
		}
		attachment = new ChunkAttachment(holder, chunk, origin, false);
	}

	void tick() {
		if (ended) {
			return;
		}
		if (entity != null && (entity.isRemoved() || entity.level() != level)) {
			end();
			return;
		}
		if (attachment != null && attachment.isRemoved()) {
			end();
			return;
		}
		age++;
		if (age >= nextDue) {
			runDue();
			if (ended) {
				return;
			}
		}
		if (lifetime >= 0 && age >= lifetime) {
			end();
			return;
		}
		// Idle position-anchored scenes send nothing; entity-anchored ones must follow their entity.
		if (attachment != null && (dirty || entity != null)) {
			dirty = false;
			holder.tick();
		}
	}

	private void runDue() {
		for (int i = 0; i < steps.size() && !ended; i++) {
			Step s = steps.get(i);
			if (s.due > age) {
				continue;
			}
			if (s.period > 0) {
				s.due = age + s.period;
			} else {
				steps.remove(i--);
			}
			dirty = true;
			run(s.action);
		}
		int next = NEVER;
		for (int i = 0; i < steps.size(); i++) {
			next = Math.min(next, steps.get(i).due);
		}
		nextDue = next;
	}

	private static void run(Runnable r) {
		try {
			r.run();
		} catch (RuntimeException e) {
			CivilCraft.LOGGER.error("Scene step failed", e);
		}
	}

	void end() {
		if (ended) {
			return;
		}
		ended = true;
		SceneVfx.elementsChanged(-elementCount);
		elementCount = 0;
		holder.destroy();
		for (Runnable hook : endHooks) {
			run(hook);
		}
		endHooks.clear();
		steps.clear();
	}
}
