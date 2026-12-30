package com.latmod.yabba.client;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.Optional;

/**
 * Only loaded if JEI is installed. Crafting recipes don't need any code to show up.
 *
 * @author LatvianModder
 */
@JeiPlugin
public class YabbaJeiPlugin implements IModPlugin
{
	/** Items with a page that explains how to use them. */
	public static final List<DeferredItem<?>> EXPLAINED_ITEMS = List.of(
			YabbaRegistry.ITEM_BARREL_ITEM,
			YabbaRegistry.DECORATIVE_BLOCK_ITEM,
			YabbaRegistry.ANTIBARREL_ITEM,
			YabbaRegistry.ITEM_BARREL_CONNECTOR_ITEM,
			YabbaRegistry.HAMMER,
			YabbaRegistry.PAINTER,
			YabbaRegistry.WRENCH,
			YabbaRegistry.UPGRADE_IRON_TIER,
			YabbaRegistry.UPGRADE_GOLD_TIER,
			YabbaRegistry.UPGRADE_DIAMOND_TIER,
			YabbaRegistry.UPGRADE_STAR_TIER,
			YabbaRegistry.UPGRADE_CREATIVE,
			YabbaRegistry.UPGRADE_OBSIDIAN_SHELL,
			YabbaRegistry.UPGRADE_VOID,
			YabbaRegistry.UPGRADE_HOPPER,
			YabbaRegistry.UPGRADE_REDSTONE_OUT,
			YabbaRegistry.UPGRADE_PICKUP,
			YabbaRegistry.UPGRADE_SMELTING
	);

	@Override
	public ResourceLocation getPluginUid()
	{
		return ResourceLocation.fromNamespaceAndPath(Yabba.MOD_ID, "jei");
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration)
	{
		for (DeferredItem<?> item : EXPLAINED_ITEMS)
		{
			registration.addIngredientInfo(item, Component.translatable("yabba.info." + item.getId().getPath()));
		}
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration)
	{
		// The items in an Antibarrel aren't in slots, so JEI can't find them on its own
		registration.addGuiContainerHandler(AntibarrelScreen.class, new IGuiContainerHandler<AntibarrelScreen>()
		{
			@Override
			public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory, AntibarrelScreen screen, double mouseX, double mouseY)
			{
				return screen.getItemAt(mouseX, mouseY).flatMap(item -> factory.createBuilder(item).buildWithArea(screen.getCellAt(mouseX, mouseY)));
			}
		});
	}
}
