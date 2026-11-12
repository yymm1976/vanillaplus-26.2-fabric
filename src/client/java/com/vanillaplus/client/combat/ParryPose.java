package com.vanillaplus.client.combat;

import com.vanillaplus.combat.ParryStance;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.ModifierLayer;
import com.zigythebird.playeranimcore.animation.layered.PlayerAnimationFrame;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;

/**
 * The sword-parry pose, rendered through Player Animation Library (round-15:
 * "the parry animation is mandatory"). PAL asks this factory for one layer per
 * avatar; the layer polls the synced stance slot
 * ({@link ParryStance}) each tick, and a fresh stamp starts the guard pose
 * with a fade-in. When the pose budget runs out the animation is dropped and
 * the fade blends back into vanilla's own arm swing.
 *
 * <p>The animation runtime is bundled with the mod.
 */
public final class ParryPose implements PlayerAnimationFactory {
	private ParryPose() {
	}

	/** Layer id inside each avatar's animation stack. */
	public static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath("vanillaplus", "parry_pose");

	public static void register() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER_ID, 100, new ParryPose());
	}

	@Override
	public ModifierLayer<PlayerAnimationFrame> invoke(Avatar avatar) {
		return new StancePoller(avatar);
	}

	/**
	 * The per-avatar layer: watches the synced stance stamp and (re)arms the
	 * pose on change. Extending the layer is what gives the poller its avatar
	 * handle — the factory contract guarantees this instance is the one PAL
	 * ticks for that avatar.
	 */
	static final class StancePoller extends ModifierLayer<PlayerAnimationFrame> {
		private final Avatar avatar;
		private int lastStamp;

		StancePoller(Avatar avatar) {
			this.avatar = avatar;
		}

		@Override
		public void tick(AnimationData data) {
			int stamp = ParryStance.peek(avatar);
			if (stamp != lastStamp) {
				lastStamp = stamp;
				if (stamp != 0) {
					boolean left = avatar.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT;
					if ((stamp & 1) != 0) left = !left;
					setAnimation(new ParryPoseFrame(ParryStance.POSE_TICKS, left));
				}
			}
			if (getAnimation() != null && !getAnimation().isActive()) {
				setAnimation(null);
			}
			super.tick(data);
		}
	}

	/**
	 * The guard pose: sword forearm raised across the face, off arm braced
	 * across the chest, torso turned to present a narrow front. The ramp
	 * eases in over the first third and out over the last third, so the layer
	 * needs no separate fade modifier to blend from and back to vanilla.
	 */
	static final class ParryPoseFrame extends PlayerAnimationFrame {
		private int ticksLeft;
		private final int length;
		private final boolean left;

		ParryPoseFrame(int length, boolean left) {
			this.length = length;
			this.left = left;
			this.ticksLeft = length;
			enableAll();
		}

		@Override
		public boolean isActive() {
			return ticksLeft > 0;
		}

		@Override
		public void tick(AnimationData data) {
			if (ticksLeft > 0) {
				ticksLeft--;
			}
		}

		@Override
		public void setupAnim(AnimationData data) {
			if (!isActive()) {
				return;
			}
			int elapsed = length - ticksLeft;
			float t = Math.max(0.0f, Math.min(1.0f, Math.min(elapsed / (length / 3.0f), ticksLeft / 3.0f)));

			var guardArm = left ? leftArm : rightArm;
			var braceArm = left ? rightArm : leftArm;
			var guardItem = left ? leftItem : rightItem;
			float side = left ? -1 : 1;
			guardArm.rotX = -1.35f * t;
			guardArm.rotY = 0.85f * t * side;
			guardArm.rotZ = -0.35f * t * side;
			braceArm.rotX = -0.85f * t;
			braceArm.rotY = -0.55f * t * side;
			braceArm.rotZ = 0.55f * t * side;
			// Slight shoulder turn into the guard.
			body.rotY = 0.35f * t * side;
			head.rotY = -0.25f * t * side;
			// The held sword stands edge-forward in the guard.
			guardItem.rotX = -0.2f * t;
			guardItem.rotZ = 1.2f * t * side;
		}

		@Override
		public FirstPersonMode getFirstPersonMode() {
			// 运行库 1.2.6 的第一人称渲染只在 THIRD_PERSON_MODEL 下成立：
			// ClientUtil#shouldBeFirstPersonPass、AvatarAnimManager 的过渡进度、
			// ItemInHandRendererMixin / ItemInHandLayerMixin / LivingEntityRendererMixin
			// 全部只比较 THIRD_PERSON_MODEL，FirstPersonMode.VANILLA 在整个运行库里
			// 除枚举自身外没有任何引用点。因此"第一人称能看到举剑入守"必须走这个模式，
			// 返回值同时被下面那份 FirstPersonConfiguration 消费。
			return FirstPersonMode.THIRD_PERSON_MODEL;
		}

		@Override
		public FirstPersonConfiguration getFirstPersonConfiguration() {
			// 4 参数顺序（26.2 运行库字节码）：右手臂、左手臂、右手物品、左手物品。
			// 只有真正举剑那一侧显示持物，支撑侧的手臂保留但收起物品；left 沿用
			// 上面动作里同一份推导（主手/副手 + 左右惯用臂）。动作角度与长度不变。
			return new FirstPersonConfiguration(true, true, !left, left);
		}
	}
}
