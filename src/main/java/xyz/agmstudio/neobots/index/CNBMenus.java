package xyz.agmstudio.neobots.index;

import com.tterrag.registrate.util.entry.MenuEntry;
import xyz.agmstudio.neobots.menus.*;

import static xyz.agmstudio.neobots.NeoBots.REGISTRATE;

public final class CNBMenus {
    public static void register() {}

    public static final MenuEntry<NeoBotMenu> NEOBOT_INVENTORY =
            REGISTRATE.menu("neobot_menu", NeoBotMenu::new, () -> NeoBotScreen::new).register();

    public static final MenuEntry<TransferModuleMenu> TRANSFER_MODULE =
            REGISTRATE.menu("transfer_menu", TransferModuleMenu::new, () -> TransferModuleScreen::new).register();
    public static final MenuEntry<ChargingModuleMenu> CHARGING_MODULE =
            REGISTRATE.menu("charging_menu", ChargingModuleMenu::new, () -> ChargingModuleScreen::new).register();
    public static final MenuEntry<SwitchSlotMenu> SWITCH_SLOT_MODULE =
            REGISTRATE.menu("switch_slot_menu", SwitchSlotMenu::new, () -> SwitchSlotScreen::new).register();
    public static final MenuEntry<BreakModuleMenu> BREAK_MODULE =
            REGISTRATE.menu("break_menu", BreakModuleMenu::new, () -> BreakModuleScreen::new).register();
    public static final MenuEntry<PlaceModuleMenu> PLACE_MODULE =
            REGISTRATE.menu("place_menu", PlaceModuleMenu::new, () -> PlaceModuleScreen::new).register();
    public static final MenuEntry<DropModuleMenu> DROP_MODULE =
            REGISTRATE.menu("drop_menu", DropModuleMenu::new, () -> DropModuleScreen::new).register();
    public static final MenuEntry<MoveToMenu> MOVE_TO_MODULE =
            REGISTRATE.menu("move_to_menu", MoveToMenu::new, () -> MoveToScreen::new).register();
    public static final MenuEntry<FindBlockMenu> FIND_BLOCK_MODULE =
            REGISTRATE.menu("find_block_menu", FindBlockMenu::new, () -> FindBlockScreen::new).register();
}