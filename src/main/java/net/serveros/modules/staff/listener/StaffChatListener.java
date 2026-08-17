package net.serveros.modules.staff.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.modules.staff.service.StaffChatService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Listener intercepting chat when staff members have active staff chat mode toggled.
 */
public class StaffChatListener implements Listener {

    private final StaffChatService staffChatService;
    private final PlainTextComponentSerializer plainSerializer = PlainTextComponentSerializer.plainText();

    public StaffChatListener(StaffChatService staffChatService) {
        this.staffChatService = staffChatService;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (staffChatService.isToggled(player.getUniqueId()) && player.hasPermission("serveros.staff.chat")) {
            event.setCancelled(true);
            String message = plainSerializer.serialize(event.message());
            staffChatService.broadcastStaffMessage(player, message);
        }
    }
}
