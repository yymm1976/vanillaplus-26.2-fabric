package com.vanillaplus.cauldron;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * The opening payload of the liquid-experience payment chooser (design 4.2).
 *
 * <p>Only <em>what the server already decided is available</em> travels: which
 * operation is being paid for, which work block it belongs to, and the list of
 * sources with their fixed prices. Nothing here is a completion flag or a
 * balance — the operations re-read the world and the inventory when the player
 * confirms, and refuse without spending anything if the situation changed.
 *
 * @param action  {@link #ACTION_WASH} or {@link #ACTION_STRIP}
 * @param work    packed position of the cauldron or grindstone
 * @param options the sources, personal levels first
 */
public record XpPaymentData(int action, long work, List<Option> options) {
	/** 诅咒洗涤：个人 15 级或经验锅 315 点。 */
	public static final int ACTION_WASH = 0;
	/** 精准剥离：个人 10 级或经验锅 160 点。 */
	public static final int ACTION_STRIP = 1;

	/**
	 * One payable source. {@code personal} means the player's own levels;
	 * otherwise {@code pos} is one specific face-adjacent experience cauldron.
	 */
	public record Option(boolean personal, long pos, int cost) {
		public BlockPos blockPos() {
			return BlockPos.of(pos);
		}
	}

	public static final StreamCodec<RegistryFriendlyByteBuf, XpPaymentData> STREAM_CODEC = StreamCodec.of(
			(buf, data) -> {
				buf.writeVarInt(data.action());
				buf.writeLong(data.work());
				buf.writeVarInt(data.options().size());
				for (Option option : data.options()) {
					buf.writeBoolean(option.personal());
					buf.writeLong(option.pos());
					buf.writeVarInt(option.cost());
				}
			},
			buf -> {
				int action = buf.readVarInt();
				long work = buf.readLong();
				int size = buf.readVarInt();
				List<Option> options = new ArrayList<>(Math.max(0, size));
				for (int i = 0; i < size; i++) {
					options.add(new Option(buf.readBoolean(), buf.readLong(), buf.readVarInt()));
				}
				return new XpPaymentData(action, work, List.copyOf(options));
			});
}
