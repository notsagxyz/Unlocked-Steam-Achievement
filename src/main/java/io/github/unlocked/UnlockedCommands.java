package io.github.unlocked;

import io.github.unlocked.config.UnlockedConfig;
import io.github.unlocked.popup.Popup;
import io.github.unlocked.popup.PopupManager;
import io.github.unlocked.sound.PopupSound;
import io.github.unlocked.steam.SteamAssets;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Logic behind /unlocked. The per-version CommandRegistrar only wires these up. */
public final class UnlockedCommands {
	private UnlockedCommands() {
	}

	public static int test(boolean rare, Consumer<Component> feedback) {
		PopupManager.push(rare
			? vanilla("adventure.adventuring_time", () -> new ItemStack(Items.DIAMOND_BOOTS), true)
			: vanilla("story.mine_diamond", () -> new ItemStack(Items.DIAMOND), false));
		return 1;
	}

	/** Three popups in a row: handy for recording a showcase. */
	public static int demo(Consumer<Component> feedback) {
		PopupManager.push(vanilla("story.mine_stone", () -> new ItemStack(Items.WOODEN_PICKAXE), false), 0L);
		PopupManager.push(vanilla("story.mine_diamond", () -> new ItemStack(Items.DIAMOND), false), 1100L);
		PopupManager.push(vanilla("adventure.adventuring_time", () -> new ItemStack(Items.DIAMOND_BOOTS), true), 2200L);
		return 1;
	}

	/**
	 * About 20 seconds of toasts for recording a showcase: normal and rare advancements, with the
	 * three background styles (Steam logo, item icon, none).
	 */
	public static int showcase(Consumer<Component> feedback) {
		showcase("story.mine_diamond", () -> new ItemStack(Items.DIAMOND), false, "STEAM_LOGO", 0L);
		showcase("story.smelt_iron", () -> new ItemStack(Items.IRON_INGOT), false, "STEAM_LOGO", 1300L);
		showcase("adventure.adventuring_time", () -> new ItemStack(Items.DIAMOND_BOOTS), true, "STEAM_LOGO", 2600L);

		showcase("story.lava_bucket", () -> new ItemStack(Items.LAVA_BUCKET), false, "ITEM_ICON", 8000L);
		showcase("story.enter_the_nether", () -> new ItemStack(Items.FLINT_AND_STEEL), false, "ITEM_ICON", 9300L);
		showcase("adventure.kill_all_mobs", () -> new ItemStack(Items.DIAMOND_SWORD), true, "ITEM_ICON", 10600L);

		showcase("story.follow_ender_eye", () -> new ItemStack(Items.ENDER_EYE), false, "NONE", 16000L);
		showcase("husbandry.balanced_diet", () -> new ItemStack(Items.APPLE), true, "NONE", 17300L);
		showcase("end.kill_dragon", () -> new ItemStack(Items.DRAGON_HEAD), false, "STEAM_LOGO", 18600L);
		return 1;
	}

	private static void showcase(String key, Supplier<ItemStack> icon, boolean rare, String background, long delay) {
		Popup popup = vanilla(key, icon, rare);
		popup.background = background;
		PopupManager.push(popup, delay);
	}

	public static int reload(Consumer<Component> feedback) {
		UnlockedConfig.load();
		PopupSound.reload();
		SteamAssets.reload();
		PopupManager.clear();
		feedback.accept(prefix().append(Component.translatable("unlocked.command.reloaded")));
		return 1;
	}

	public static int config(Consumer<Component> feedback) {
		io.github.unlocked.popup.HudEditor.requestOpen();
		return 1;
	}

	public static int sound(Consumer<Component> feedback) {
		feedback.accept(prefix().append(Component.translatable("unlocked.command.sound", PopupSound.describeSource() + " | " + SteamAssets.describe())));
		return 1;
	}

	private static Popup vanilla(String key, Supplier<ItemStack> icon, boolean rare) {
		return new Popup(
			Component.translatable("advancements." + key + ".title"),
			Component.translatable("advancements." + key + ".description"),
			icon,
			rare);
	}

	private static net.minecraft.network.chat.MutableComponent prefix() {
		return Component.literal("[Unlocked!] ").withStyle(ChatFormatting.AQUA);
	}
}
