"""Generates the small per-version source families in src/<family>/java.

Each Minecraft version range compiles the shared code in src/main/java plus one family of
each kind (canvas, texture, hook, data, cmd), listed in versions/<mc>/gradle.properties.
Run from the repository root: python tools/gen_families.py
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PKG = "io/github/unlocked"


def write(family: str, rel: str, text: str) -> None:
    path = ROOT / "src" / family / "java" / PKG / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text.lstrip("\n"), encoding="utf-8", newline="\n")


# ---------------------------------------------------------------- canvas
CANVAS = """
package io.github.unlocked.compat;

import io.github.unlocked.popup.Canvas;
import io.github.unlocked.popup.TexHandle;
import net.minecraft.client.Minecraft;
import {gfx_import};
import net.minecraft.world.item.ItemStack;

/** {doc} */
public final class CanvasImpl implements Canvas {{
	private final {gfx} g;

	public CanvasImpl({gfx} g) {{
		this.g = g;
	}}

	@Override public int width() {{ return g.guiWidth(); }}
	@Override public int height() {{ return g.guiHeight(); }}
	@Override public void beginLayer() {{ {begin} }}
	@Override public void endLayer() {{ {end} }}
	@Override public void raise() {{ {lift} }}
	@Override public void push() {{ {push} }}
	@Override public void pop() {{ {pop} }}
	@Override public void translate(float x, float y) {{ {translate} }}
	@Override public void scale(float s) {{ {scale} }}
	@Override public void rotate(float degrees) {{ {rotate} }}
	@Override public void item(ItemStack stack, int x, int y) {{ g.{item}(stack, x, y); }}
	@Override public void fill(int x0, int y0, int x1, int y1, int argb) {{ g.fill(x0, y0, x1, y1, argb); }}
	@Override public void text(String s, int x, int y, int argb) {{ g.{text}(Minecraft.getInstance().font, s, x, y, argb, true); }}
	@Override public int textWidth(String s) {{ return Minecraft.getInstance().font.width(s); }}
	@Override public void blit(TexHandle tex, int x, int y, int w, int h) {{ TextureBridge.blit(g, tex, x, y, w, h); }}
	@Override public void scissor(int x0, int y0, int x1, int y1) {{ {scissor} }}
	@Override public void endScissor() {{ g.disableScissor(); }}
}}
"""

# 1.21.6+: scissor rectangles are transformed by the current pose, so set them with an identity pose.
ABS_SCISSOR = "g.pose().pushMatrix(); g.pose().identity(); g.enableScissor(x0, y0, x1, y1); g.pose().popMatrix();"

write("canvas_posestack", "compat/CanvasImpl.java", CANVAS.format(
    doc="Minecraft 1.21 - 1.21.5: GuiGraphics with a 3D PoseStack.",
    gfx="GuiGraphics", gfx_import="net.minecraft.client.gui.GuiGraphics",
    begin="g.pose().pushPose(); g.pose().translate(0.0F, 0.0F, 950.0F);",
    end="g.pose().popPose();",
    lift="g.pose().translate(0.0F, 0.0F, 600.0F);",
    push="g.pose().pushPose();", pop="g.pose().popPose();",
    translate="g.pose().translate(x, y, 0.0F);", scale="g.pose().scale(s, s, 1.0F);",
    rotate="g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(degrees));",
    item="renderItem", text="drawString", scissor="g.enableScissor(x0, y0, x1, y1);"))

write("canvas_matrix", "compat/CanvasImpl.java", CANVAS.format(
    doc="Minecraft 1.21.6 - 1.21.11: GuiGraphics with a 2D Matrix3x2f stack and strata.",
    gfx="GuiGraphics", gfx_import="net.minecraft.client.gui.GuiGraphics",
    begin="g.nextStratum();", end="", lift="g.nextStratum();",
    push="g.pose().pushMatrix();", pop="g.pose().popMatrix();",
    translate="g.pose().translate(x, y);", scale="g.pose().scale(s, s);",
    rotate="g.pose().rotate((float) Math.toRadians(degrees));",
    item="renderItem", text="drawString", scissor=ABS_SCISSOR))

write("canvas_extractor", "compat/CanvasImpl.java", CANVAS.format(
    doc="Minecraft 26.x: GuiGraphicsExtractor.",
    gfx="GuiGraphicsExtractor", gfx_import="net.minecraft.client.gui.GuiGraphicsExtractor",
    begin="g.nextStratum();", end="", lift="g.nextStratum();",
    push="g.pose().pushMatrix();", pop="g.pose().popMatrix();",
    translate="g.pose().translate(x, y);", scale="g.pose().scale(s, s);",
    rotate="g.pose().rotate((float) Math.toRadians(degrees));",
    item="item", text="text", scissor=ABS_SCISSOR))

# ---------------------------------------------------------------- textures
TEX = """
package io.github.unlocked.compat;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.unlocked.popup.TexHandle;
import net.minecraft.client.Minecraft;
import {gfx_import};
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.{id};
{extra_import}
/** Dynamic textures for Minecraft {doc}. */
public final class TextureBridge {{
	private TextureBridge() {{
	}}

	public static TexHandle create(String path, int width, int height) {{
		NativeImage image = new NativeImage(width, height, false);
		DynamicTexture texture = new DynamicTexture({ctor_label}image);
		{id} id = {id}.fromNamespaceAndPath("unlocked", path);
		Minecraft.getInstance().getTextureManager().register(id, texture);
		return new TexHandle(id, texture, width, height);
	}}

	/** Copies ARGB pixels (row major) into the texture and sends it to the GPU. */
	public static void upload(TexHandle handle, int[] argb) {{
		DynamicTexture texture = (DynamicTexture) handle.texture;
		NativeImage image = texture.getPixels();
		int w = handle.width;
		for (int y = 0; y < handle.height; y++) {{
			for (int x = 0; x < w; x++) {{
				int c = argb[y * w + x];
				{set_pixel}
			}}
		}}
		texture.upload();
	}}

	public static void release(TexHandle handle) {{
		Minecraft.getInstance().getTextureManager().release(({id}) handle.id);
	}}

	public static void blit({gfx} g, TexHandle t, int x, int y, int w, int h) {{
		g.blit({blit_first}({id}) t.id, x, y, {blit_rest});
	}}
}}
"""

SET_ARGB = "image.setPixel(x, y, c);"
# 1.21.1 NativeImage takes the pixel as ABGR.
SET_ABGR = "image.setPixelRGBA(x, y, (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16));"
REST_NEW = "0.0F, 0.0F, w, h, t.width, t.height, t.width, t.height"


def tex(family, **kw):
    kw.setdefault("extra_import", "")
    kw.setdefault("ctor_label", '() -> "unlocked", ')
    kw.setdefault("set_pixel", SET_ARGB)
    kw.setdefault("blit_rest", REST_NEW)
    kw.setdefault("gfx", "GuiGraphics")
    kw.setdefault("gfx_import", "net.minecraft.client.gui.GuiGraphics")
    write(family, "compat/TextureBridge.java", TEX.format(**kw))


RT = "import net.minecraft.client.renderer.RenderType;\n"
RP = "import net.minecraft.client.renderer.RenderPipelines;\n"

tex("tex_1_21_1", doc="1.21 - 1.21.1", id="ResourceLocation", ctor_label="", set_pixel=SET_ABGR,
    blit_first="", blit_rest="w, h, 0.0F, 0.0F, t.width, t.height, t.width, t.height")
tex("tex_1_21_4", doc="1.21.2 - 1.21.4", id="ResourceLocation", ctor_label="",
    extra_import=RT, blit_first="RenderType::guiTextured, ")
tex("tex_1_21_5", doc="1.21.5", id="ResourceLocation", extra_import=RT, blit_first="RenderType::guiTextured, ")
tex("tex_1_21_6", doc="1.21.6 - 1.21.10", id="ResourceLocation", extra_import=RP,
    blit_first="RenderPipelines.GUI_TEXTURED, ")
tex("tex_1_21_11", doc="1.21.11", id="Identifier", extra_import=RP, blit_first="RenderPipelines.GUI_TEXTURED, ")
tex("tex_26", doc="26.x", id="Identifier", gfx="GuiGraphicsExtractor",
    gfx_import="net.minecraft.client.gui.GuiGraphicsExtractor", extra_import=RP,
    blit_first="RenderPipelines.GUI_TEXTURED, ")

# ---------------------------------------------------------------- hooks
HOOK = """
package io.github.unlocked.mixin;

import io.github.unlocked.UnlockedHooks;
import io.github.unlocked.compat.CanvasImpl;
import io.github.unlocked.popup.PopupRenderer;
import {gfx_import};
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.{host};
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {doc} */
@Mixin({host}.class)
public abstract class ToastHostMixin {{
	@Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
	private void unlocked$replaceAdvancementToast(Toast toast, CallbackInfo ci) {{
		if (UnlockedHooks.onToast(toast)) {{
			ci.cancel();
		}}
	}}

	@Inject(method = "{render}", at = @At("TAIL"))
	private void unlocked$drawPopups({gfx} graphics, CallbackInfo ci) {{
		PopupRenderer.render(new CanvasImpl(graphics));
	}}
}}
"""

write("hook_toastcomponent", "mixin/ToastHostMixin.java", HOOK.format(
    doc="Minecraft 1.21 - 1.21.1: toasts live in ToastComponent.",
    host="ToastComponent", render="render",
    gfx="GuiGraphics", gfx_import="net.minecraft.client.gui.GuiGraphics"))

write("hook_toastmanager_render", "mixin/ToastHostMixin.java", HOOK.format(
    doc="Minecraft 1.21.2 - 1.21.11: ToastManager.render(GuiGraphics).",
    host="ToastManager", render="render",
    gfx="GuiGraphics", gfx_import="net.minecraft.client.gui.GuiGraphics"))

write("hook_toastmanager_extract", "mixin/ToastHostMixin.java", HOOK.format(
    doc="Minecraft 26.x: ToastManager.extractRenderState(GuiGraphicsExtractor).",
    host="ToastManager", render="extractRenderState",
    gfx="GuiGraphicsExtractor", gfx_import="net.minecraft.client.gui.GuiGraphicsExtractor"))

# ---------------------------------------------------------------- data
DATA = """
package io.github.unlocked.compat;

import io.github.unlocked.popup.Popup;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.Minecraft;

/** {doc} */
public final class McCompat {{
	private McCompat() {{
	}}

	public static Popup fromAdvancement(AdvancementHolder holder) {{
		if (holder == null) return null;
		return holder.value().display()
			.map(d -> new Popup(d.{title}(), d.{description}(), () -> d.{icon}, d.{type}() == AdvancementType.CHALLENGE))
			.orElse(null);
	}}

	public static boolean hudHidden() {{
		return {hidden};
	}}

	public static void openScreen(net.minecraft.client.gui.screens.Screen screen) {{
		{open};
	}}
}}
"""

write("data_1_21", "compat/McCompat.java", DATA.format(
    doc="Minecraft 1.21.x: DisplayInfo getters, ItemStack icon.",
    title="getTitle", description="getDescription", icon="getIcon().copy()", type="getType",
    hidden="Minecraft.getInstance().options.hideGui", open="Minecraft.getInstance().setScreen(screen)"))

write("data_26_1", "compat/McCompat.java", DATA.format(
    doc="Minecraft 26.1: DisplayInfo getters, ItemStackTemplate icon.",
    title="getTitle", description="getDescription", icon="getIcon().create()", type="getType",
    hidden="Minecraft.getInstance().options.hideGui", open="Minecraft.getInstance().setScreen(screen)"))

write("data_26_2", "compat/McCompat.java", DATA.format(
    doc="Minecraft 26.2: DisplayInfo getters, HUD visibility moved to Gui.hud.",
    title="getTitle", description="getDescription", icon="getIcon().create()", type="getType",
    hidden="Minecraft.getInstance().gui.hud.isHidden()", open="Minecraft.getInstance().gui.setScreen(screen)"))

write("data_26_3", "compat/McCompat.java", DATA.format(
    doc="Minecraft 26.3: DisplayInfo became a record.",
    title="title", description="description", icon="icon().create()", type="type",
    hidden="Minecraft.getInstance().gui.hud.isHidden()", open="Minecraft.getInstance().gui.setScreen(screen)"))

# ---------------------------------------------------------------- commands
CMD = """
package io.github.unlocked.compat;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.unlocked.UnlockedCommands;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.command.v2.{cls};

/** {doc} /unlocked and /steam both open the HUD editor; subcommands are the same. */
public final class CommandRegistrar {{
	private CommandRegistrar() {{
	}}

	public static void register() {{
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> {{
			dispatcher.register(tree("unlocked"));
			dispatcher.register(tree("steam"));
		}});
	}}

	private static LiteralArgumentBuilder<FabricClientCommandSource> tree(String name) {{
		return {cls}.literal(name)
			.executes(c -> UnlockedCommands.config(c.getSource()::sendFeedback))
			.then({cls}.literal("config")
				.executes(c -> UnlockedCommands.config(c.getSource()::sendFeedback)))
			.then({cls}.literal("test")
				.executes(c -> UnlockedCommands.test(false, c.getSource()::sendFeedback))
				.then({cls}.literal("rare")
					.executes(c -> UnlockedCommands.test(true, c.getSource()::sendFeedback))))
			.then({cls}.literal("demo")
				.executes(c -> UnlockedCommands.demo(c.getSource()::sendFeedback)))
			.then({cls}.literal("showcase")
				.executes(c -> UnlockedCommands.showcase(c.getSource()::sendFeedback)))
			.then({cls}.literal("reload")
				.executes(c -> UnlockedCommands.reload(c.getSource()::sendFeedback)))
			.then({cls}.literal("sound")
				.executes(c -> UnlockedCommands.sound(c.getSource()::sendFeedback)));
	}}
}}
"""

write("cmd_v2", "compat/CommandRegistrar.java", CMD.format(
    doc="Fabric API for 1.21.x: ClientCommandManager.", cls="ClientCommandManager"))
write("cmd_v3", "compat/CommandRegistrar.java", CMD.format(
    doc="Fabric API for 26.x: ClientCommands.", cls="ClientCommands"))


# ---------------------------------------------------------------- HUD editor screen
SCREEN = """
package io.github.unlocked.compat;

import io.github.unlocked.popup.HudEditor;
import net.minecraft.client.Minecraft;
import {gfx_import};
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
{extra_import}
/** HUD editor screen for {doc}. All the logic lives in {{@link HudEditor}}. */
public final class HudEditorScreen extends Screen {{
	private final Screen parent;
	private final HudEditor editor = new HudEditor();

	public HudEditorScreen(Screen parent) {{
		super(Component.translatable("unlocked.editor.title"));
		this.parent = parent;
	}}

	@Override
	protected void init() {{
		editor.init(this.width, this.height, this::addRenderableWidget, this::onClose);
	}}

	@Override
	public void {render}({gfx} g, int mouseX, int mouseY, float delta) {{
		super.{render}(g, mouseX, mouseY, delta);
		editor.render(new CanvasImpl(g), mouseX, mouseY, this.width, this.height);
	}}

	@Override
	public void {background}({gfx} g, int mouseX, int mouseY, float delta) {{
		if (Minecraft.getInstance().level == null) {{
			super.{background}(g, mouseX, mouseY, delta);
		}} else {{
			// Keep the world visible (no blur) so the toasts can be placed over the real HUD.
			g.fill(0, 0, this.width, this.height, 0x99000000);
		}}
	}}
{mouse}
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {{
		return editor.mouseScrolled(vertical);
	}}

	@Override
	public boolean isPauseScreen() {{
		return false;
	}}

	@Override
	public void onClose() {{
		McCompat.openScreen(parent);
	}}

	/** Called whenever this screen is replaced, however it was closed: save and clean up. */
	@Override
	public void removed() {{
		editor.close();
		super.removed();
	}}
}}
"""

MOUSE_OLD = """
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		HudEditor.debug("click " + mouseX + "," + mouseY + " button " + button);
		if (super.mouseClicked(mouseX, mouseY, button)) return true;
		return editor.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		HudEditor.debug("drag " + mouseX + "," + mouseY);
		if (editor.mouseDragged(mouseX, mouseY)) return true;
		return super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		editor.mouseReleased();
		return super.mouseReleased(mouseX, mouseY, button);
	}
"""

MOUSE_EVENT = """
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		HudEditor.debug("click " + event.x() + "," + event.y() + " button " + event.button());
		if (super.mouseClicked(event, doubleClick)) {
			HudEditor.debug("  consumed by vanilla screen");
			return true;
		}
		return editor.mouseClicked(event.x(), event.y(), event.button());
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		HudEditor.debug("drag " + event.x() + "," + event.y());
		if (editor.mouseDragged(event.x(), event.y())) return true;
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		editor.mouseReleased();
		return super.mouseReleased(event);
	}
"""
EVENT_IMPORT = "import net.minecraft.client.input.MouseButtonEvent;\n"

write("screen_old", "compat/HudEditorScreen.java", SCREEN.format(
    doc="1.21 - 1.21.8", gfx="GuiGraphics", gfx_import="net.minecraft.client.gui.GuiGraphics",
    render="render", background="renderBackground", mouse=MOUSE_OLD, extra_import=""))
write("screen_event", "compat/HudEditorScreen.java", SCREEN.format(
    doc="1.21.9 - 1.21.11", gfx="GuiGraphics", gfx_import="net.minecraft.client.gui.GuiGraphics",
    render="render", background="renderBackground", mouse=MOUSE_EVENT, extra_import=EVENT_IMPORT))
write("screen_26", "compat/HudEditorScreen.java", SCREEN.format(
    doc="26.x", gfx="GuiGraphicsExtractor", gfx_import="net.minecraft.client.gui.GuiGraphicsExtractor",
    render="extractRenderState", background="extractBackground", mouse=MOUSE_EVENT, extra_import=EVENT_IMPORT))

print("families generated")
