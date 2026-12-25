package com.lumin.commands;

import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import com.lumin.LuminClient;
import com.lumin.config.ConfigManager;
import com.lumin.core.Category;
import com.lumin.core.FriendManager;
import com.lumin.core.Module;
import com.lumin.core.ModuleManager;
import com.lumin.gui.ClickGuiScreen;
import com.lumin.gui.HudEditorScreen;
import com.lumin.macros.MacroManager;

/**
 * Registers the {@code /lumin} client command tree (also available as
 * {@code /l}).
 */
public final class CommandManager {
	private static final CommandManager INSTANCE = new CommandManager();

	private CommandManager() {
	}

	public static CommandManager get() {
		return INSTANCE;
	}

	public void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
			LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("lumin")
					.executes(context -> help(context.getSource()))
					.then(ClientCommands.literal("toggle")
							.then(ClientCommands.argument("module", StringArgumentType.greedyString())
									.executes(context -> toggle(context.getSource(), StringArgumentType.getString(context, "module")))))
					.then(ClientCommands.literal("list").executes(context -> list(context.getSource(), null))
							.then(ClientCommands.argument("category", StringArgumentType.word())
									.executes(context -> list(context.getSource(), StringArgumentType.getString(context, "category")))))
					.then(ClientCommands.literal("gui").executes(context -> {
						Minecraft.getInstance().gui.setScreen(new ClickGuiScreen());
						return 1;
					}))
					.then(ClientCommands.literal("hud").executes(context -> {
						Minecraft.getInstance().gui.setScreen(new HudEditorScreen());
						return 1;
					}))
					.then(ClientCommands.literal("panic").executes(context -> panic(context.getSource())))
					.then(ClientCommands.literal("config")
							.then(ClientCommands.literal("save").executes(context -> {
								boolean ok = ConfigManager.get().save();
								feedback(context.getSource(), ok ? "Configuration saved" : "Could not save configuration");
								return ok ? 1 : 0;
							}))
							.then(ClientCommands.literal("reload").executes(context -> {
								boolean ok = ConfigManager.get().loadProfile(ConfigManager.get().getActiveProfile());
								feedback(context.getSource(), ok ? "Configuration reloaded" : "No profile to reload");
								return ok ? 1 : 0;
							}))
							.then(ClientCommands.literal("reset").executes(context -> {
								ConfigManager.get().resetAll();
								feedback(context.getSource(), "Configuration reset to defaults");
								return 1;
							}))
							.then(ClientCommands.literal("profiles").executes(context -> {
								feedback(context.getSource(), "Profiles: " + String.join(", ", ConfigManager.get().availableProfiles()));
								return 1;
							}))
							.then(ClientCommands.literal("load")
									.then(ClientCommands.argument("profile", StringArgumentType.greedyString())
											.executes(context -> {
												String profile = StringArgumentType.getString(context, "profile");
												boolean ok = ConfigManager.get().loadProfile(profile);
												feedback(context.getSource(), ok ? "Loaded profile '" + profile + "'" : "Unknown profile '" + profile + "'");
												return ok ? 1 : 0;
											}))))
					.then(ClientCommands.literal("friend")
							.then(ClientCommands.literal("add")
									.then(ClientCommands.argument("name", StringArgumentType.greedyString())
											.executes(context -> {
												String name = StringArgumentType.getString(context, "name");
												FriendManager.get().add(null, name);
												ConfigManager.get().save();
												feedback(context.getSource(), "Added friend '" + name + "'");
												return 1;
											})))
							.then(ClientCommands.literal("remove")
									.then(ClientCommands.argument("name", StringArgumentType.greedyString())
											.executes(context -> {
												String name = StringArgumentType.getString(context, "name");
												boolean removed = FriendManager.get().remove(null, name);
												ConfigManager.get().save();
												feedback(context.getSource(), removed ? "Removed friend '" + name + "'" : "No such friend");
												return removed ? 1 : 0;
											})))
							.then(ClientCommands.literal("list").executes(context -> {
								feedback(context.getSource(), "Friends: " + (FriendManager.get().getNames().isEmpty()
										? "none" : String.join(", ", FriendManager.get().getNames())));
								return 1;
							})))
					.then(ClientCommands.literal("macro")
							.then(ClientCommands.literal("list").executes(context -> {
								List<MacroManager.Macro> macros = MacroManager.get().getMacros();
								StringBuilder builder = new StringBuilder("Macros: ");
								for (MacroManager.Macro macro : macros) {
									builder.append(macro.name).append(" (").append(macro.steps.size()).append(" steps)  ");
								}
								feedback(context.getSource(), macros.isEmpty() ? "No macros defined" : builder.toString().trim());
								return 1;
							}))
							.then(ClientCommands.literal("add")
									.then(ClientCommands.argument("name", StringArgumentType.word())
											.executes(context -> {
												String name = StringArgumentType.getString(context, "name");
												if (MacroManager.get().create(name) == null) {
													error(context.getSource(), "Macro '" + name + "' already exists");
													return 0;
												}
												feedback(context.getSource(), "Created macro '" + name + "'");
												return 1;
											})))
							.then(ClientCommands.literal("remove")
									.then(ClientCommands.argument("name", StringArgumentType.word())
											.executes(context -> {
												boolean removed = MacroManager.get().remove(StringArgumentType.getString(context, "name"));
												feedback(context.getSource(), removed ? "Macro removed" : "Unknown macro");
												return removed ? 1 : 0;
											})))
							.then(ClientCommands.literal("run")
									.then(ClientCommands.argument("name", StringArgumentType.word())
											.executes(context -> {
												MacroManager.get().run(StringArgumentType.getString(context, "name"));
												return 1;
											}))))
					.then(ClientCommands.literal("inv").executes(context -> {
						feedback(context.getSource(), com.lumin.modules.combat.InventoryManager.describeInventory());
						return 1;
					}));

			dispatcher.register(root);
			dispatcher.register(ClientCommands.literal("l").redirect(dispatcher.getRoot().getChild("lumin")));
		});
	}

	private static int help(FabricClientCommandSource source) {
		feedback(source, "Lumin " + LuminClient.VERSION + " for Minecraft " + LuminClient.MINECRAFT_TARGET);
		feedback(source, "/lumin toggle <module>, list [category], gui, hud, panic");
		feedback(source, "/lumin config save|reload|reset|profiles|load <profile>");
		feedback(source, "/lumin friend add|remove|list, macro list|add|remove|run, inv");
		return 1;
	}

	private static int toggle(FabricClientCommandSource source, String name) {
		Module module = ModuleManager.get().byName(name.trim()).orElse(null);
		if (module == null) {
			error(source, "Unknown module: " + name);
			return 0;
		}
		module.toggle();
		feedback(source, module.getName() + " " + (module.isEnabled() ? "enabled" : "disabled"));
		return 1;
	}

	private static int list(FabricClientCommandSource source, String categoryName) {
		if (categoryName != null) {
			Category category;
			try {
				category = Category.valueOf(categoryName.toUpperCase());
			} catch (IllegalArgumentException exception) {
				error(source, "Unknown category: " + categoryName);
				return 0;
			}
			for (Module module : ModuleManager.get().byCategory(category)) {
				feedback(source, (module.isEnabled() ? "\u25CF " : "\u25CB ") + module.getName());
			}
			return 1;
		}
		for (Category category : Category.values()) {
			List<Module> modules = ModuleManager.get().byCategory(category);
			long enabled = modules.stream().filter(Module::isEnabled).count();
			feedback(source, category.getDisplayName() + ": " + enabled + "/" + modules.size());
		}
		return 1;
	}

	private static int panic(FabricClientCommandSource source) {
		int disabled = 0;
		for (Module module : ModuleManager.get().getModules()) {
			if (module.isEnabled()) {
				module.setEnabled(false, true);
				disabled++;
			}
		}
		feedback(source, "Disabled " + disabled + " modules");
		return 1;
	}

	private static void feedback(FabricClientCommandSource source, String message) {
		source.sendFeedback(Component.literal("[Lumin] ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.copy().append(Component.literal(message).withStyle(ChatFormatting.GRAY)));
	}

	private static void error(FabricClientCommandSource source, String message) {
		source.sendError(Component.literal(message));
	}
}
