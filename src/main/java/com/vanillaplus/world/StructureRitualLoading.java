package com.vanillaplus.world;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Loading tickets held while a confirmed structure reset waits for the chunks
 * its target covers (2026-10-08 structure-reset load fix).
 *
 * <p>The reset used to force-load the whole bounding box on the server thread
 * and then demanded that entities were loaded in the same tick, which only
 * ever held for chunks somebody else already kept loaded. A confirmed reset
 * now asks for the covered chunks with its own ticket type and re-checks
 * across ticks until every one of them is a full chunk with entities loaded;
 * only then does {@link GoatHornHandler} run the vanilla reset.
 *
 * <p>The ticket type carries {@link TicketType#FLAG_LOADING} but not
 * {@link TicketType#FLAG_PERSIST}: {@code TicketStorage} filters with
 * {@code type.persist()} before packing, so the type is never serialised and
 * needs no registry entry. Its timeout only bounds leaks; every normal end of
 * a request releases the tickets explicitly.
 *
 * <p>Holders are reference counted per level and chunk so two players
 * preparing the same structure cannot release each other's loading, and every
 * new holder refreshes the shared ticket's remaining time. The bookkeeping is
 * keyed by level instance and cleared on server stop, so a reopened world never
 * inherits stale counts.
 */
public final class StructureRitualLoading {
	/** How long one confirmed reset may wait before its request is dropped. */
	public static final long REQUEST_TIMEOUT_TICKS = 600L;

	/** How many chunks one request may ticket per tick. */
	private static final int CHUNKS_PER_TICK = 64;

	/**
	 * Dedicated non-persistent loading ticket. Vanilla types built from
	 * {@code (timeout, flags)} are value-compared, so this pair stays unique
	 * (no shared collision with UNKNOWN, PORTAL or the player tickets).
	 */
	private static final TicketType LOAD_TICKET =
			new TicketType(REQUEST_TIMEOUT_TICKS + 100L, TicketType.FLAG_LOADING);

	/** level -> packed chunk position -> number of open requests holding it. */
	private static final Map<ServerLevel, Long2IntMap> HELD = new WeakHashMap<>();

	private StructureRitualLoading() {
	}

	/** Opens a request for the box; nothing is held until {@link Request#advance()}. */
	public static Request start(ServerLevel level, BoundingBox box) {
		return new Request(level, box);
	}

	/**
	 * True when every chunk the box covers is a full chunk whose entities are
	 * loaded. This never loads anything itself: a synchronous force-load would
	 * stall the server thread and could not satisfy the entity half of the
	 * check in the same tick anyway.
	 */
	public static boolean ready(ServerLevel level, BoundingBox box) {
		for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
			for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
				if (level.getChunkSource().getChunkNow(x, z) == null) {
					return false;
				}
				if (!level.areEntitiesLoaded(ChunkPos.pack(x, z))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Drops all bookkeeping. Registered on server stop; a restart builds new levels. */
	public static synchronized void clear() {
		HELD.clear();
	}

	/**
	 * Registers one holder of a chunk's loading ticket. Re-adding the same
	 * type and level refreshes the ticket's remaining time instead of stacking
	 * duplicates, which is exactly what a second waiting player needs.
	 */
	private static synchronized void hold(ServerLevel level, ChunkPos pos) {
		Long2IntMap counts = HELD.computeIfAbsent(level, ignored -> new Long2IntOpenHashMap());
		long key = pos.pack();
		counts.put(key, counts.get(key) + 1);
		// TicketStorage builds a ChunkLevel.byStatus(FULL) - radius ticket, so
		// this one call is what makes the vanilla chunk manager generate and
		// load the chunk at FULL across the following ticks. It also refreshes
		// the remaining time of an already held identical ticket.
		level.getChunkSource().addTicketWithRadius(LOAD_TICKET, pos, 0);
	}

	/** Drops one holder; the ticket itself only goes once the last one does. */
	private static synchronized void release(ServerLevel level, ChunkPos pos) {
		Long2IntMap counts = HELD.get(level);
		if (counts == null) {
			return;
		}
		long key = pos.pack();
		int count = counts.get(key);
		if (count <= 0) {
			return;
		}
		if (count == 1) {
			counts.remove(key);
			level.getChunkSource().removeTicketWithRadius(LOAD_TICKET, pos, 0);
		} else {
			counts.put(key, count - 1);
		}
		if (counts.isEmpty()) {
			HELD.remove(level);
		}
	}

	/**
	 * One confirmed reset waiting for the chunks of its structure. The request
	 * belongs to the menu that started it: it advances on real level ticks,
	 * releases its tickets when the menu closes, times out or executes, and is
	 * not persisted anywhere.
	 */
	public static final class Request {
		private final ServerLevel level;
		private final BoundingBox box;
		private final int columns;
		private final int totalChunks;
		private final long deadline;
		private int taken;
		private boolean released;

		private Request(ServerLevel level, BoundingBox box) {
			this.level = level;
			this.box = box;
			this.columns = (box.maxX() >> 4) - (box.minX() >> 4) + 1;
			this.totalChunks = this.columns * (((box.maxZ() >> 4) - (box.minZ() >> 4)) + 1);
			this.deadline = level.getGameTime() + REQUEST_TIMEOUT_TICKS;
		}

		/**
		 * Takes the next slice of loading tickets. Returns false once the
		 * request timed out.
		 *
		 * <p>Nothing here waits on a chunk future: on the server thread even
		 * {@code getChunkFuture(x, z, FULL, false)} runs
		 * {@code mainThreadProcessor.managedBlock}, so requesting a future
		 * would block exactly like the synchronous force-load this class
		 * replaces. The ticket alone is enough, because the chunk manager
		 * advances every ticked chunk to the status its ticket implies.
		 */
		public boolean advance() {
			if (expired()) {
				return false;
			}
			int budget = CHUNKS_PER_TICK;
			while (budget-- > 0 && taken < totalChunks) {
				hold(level, chunkAt(taken++));
			}
			return true;
		}

		public boolean expired() {
			return level.getGameTime() >= deadline;
		}

		/** Every covered chunk now has a ticket of its own. */
		public boolean requested() {
			return taken >= totalChunks;
		}

		/** All covered chunks are ready for the reset to touch them. */
		public boolean ready() {
			return requested() && StructureRitualLoading.ready(level, box);
		}

		/** Releases every ticket this request still holds. Safe to call twice. */
		public void release() {
			if (released) {
				return;
			}
			released = true;
			for (int i = 0; i < taken; i++) {
				StructureRitualLoading.release(level, chunkAt(i));
			}
			taken = 0;
		}

		private ChunkPos chunkAt(int index) {
			int minChunkX = box.minX() >> 4;
			int minChunkZ = box.minZ() >> 4;
			return new ChunkPos(minChunkX + index % columns, minChunkZ + index / columns);
		}
	}
}
