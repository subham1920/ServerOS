package net.serveros.modules.chat.service;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ChatAntiSpamService.SpamCheckResult;
import net.serveros.modules.chat.service.MentionService.MentionResult;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.service.StaffChatService;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Optional;

/**
 * Deterministic ServerOS chat processing pipeline handling freeze checks, authoritative mutes,
 * staff-chat routing, anti-spam, sanitization, mention dispatches, single-pass viewer filtering,
 * and viewer-aware ChatRenderer assignment.
 */
public class ChatPipeline {

    private final ServerOSPlugin plugin;
    private final PunishmentService punishmentService;
    private final PlayerFreezeService freezeService;
    private final StaffChatService staffChatService;
    private final RankService rankService;
    private final ChatMessageSanitizer sanitizer;
    private final MentionService mentionService;
    private final ChatAntiSpamService antiSpamService;
    private final ChatChannelService channelService;
    private final PlainTextComponentSerializer plainSerializer = PlainTextComponentSerializer.plainText();
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ChatPipeline(
            ServerOSPlugin plugin,
            PunishmentService punishmentService,
            PlayerFreezeService freezeService,
            StaffChatService staffChatService,
            RankService rankService,
            ChatMessageSanitizer sanitizer,
            MentionService mentionService,
            ChatAntiSpamService antiSpamService,
            ChatChannelService channelService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.punishmentService = punishmentService;
        this.freezeService = freezeService;
        this.staffChatService = staffChatService;
        this.rankService = rankService;
        this.sanitizer = Objects.requireNonNull(sanitizer, "sanitizer cannot be null");
        this.mentionService = Objects.requireNonNull(mentionService, "mentionService cannot be null");
        this.antiSpamService = Objects.requireNonNull(antiSpamService, "antiSpamService cannot be null");
        this.channelService = Objects.requireNonNull(channelService, "channelService cannot be null");
    }

    /**
     * Executes the full chat pipeline on an incoming AsyncChatEvent.
     */
    public void process(AsyncChatEvent event, ChatConfig config) {
        Player player = event.getPlayer();
        String rawMessage = plainSerializer.serialize(event.message());

        // Stage 1: Freeze Check
        if (freezeService != null && freezeService.isFrozen(player)) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "players.freeze.chat-blocked");
            return;
        }

        // Stage 2: Authoritative Mute Check
        if (punishmentService != null && punishmentService.isMuted(player.getUniqueId())) {
            event.setCancelled(true);
            Optional<Punishment> optMute = punishmentService.getActiveMute(player.getUniqueId());
            if (optMute.isPresent()) {
                Punishment mute = optMute.get();
                String expireText = mute.isPermanent() ? "Permanent" :
                        TextUtils.formatDuration(mute.expiresAt() - System.currentTimeMillis());

                plugin.getMessageService().send(player, "players.mute.chat-blocked",
                        PlaceholderRegistry.of("reason", mute.reason()),
                        PlaceholderRegistry.of("duration", expireText)
                );
            }
            return;
        }

        // Stage 3: Staff Chat Routing
        if (staffChatService != null && staffChatService.isToggled(player.getUniqueId()) && player.hasPermission("serveros.staff.chat")) {
            event.setCancelled(true);
            staffChatService.broadcastStaffMessage(player, rawMessage);
            return;
        }

        // Stage 4: Anti-Spam & Caps Policy Decision
        SpamCheckResult spamResult = antiSpamService.checkMessage(player, rawMessage, config);
        if (spamResult == SpamCheckResult.BLOCKED_TOO_LONG) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "chat.anti-spam.too-long",
                    PlaceholderRegistry.of("max", String.valueOf(config.messageMaxLength()))
            );
            return;
        }
        if (spamResult == SpamCheckResult.BLOCKED_COOLDOWN) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "chat.anti-spam.cooldown");
            return;
        }
        if (spamResult == SpamCheckResult.BLOCKED_REPEATED) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "chat.anti-spam.repeated");
            return;
        }
        if (spamResult == SpamCheckResult.BLOCKED_CAPS) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "chat.anti-spam.caps-blocked");
            return;
        }
        if (spamResult == SpamCheckResult.WARNED_CAPS) {
            plugin.getMessageService().send(player, "chat.anti-spam.caps-warned");
        }

        // Stage 5: Input Sanitization & Mention Processing
        String sanitizedText = sanitizer.sanitize(player, rawMessage);
        MentionResult mentionResult = mentionService.processMentions(player, sanitizedText, config);
        mentionService.dispatchNotifications(player, mentionResult.mentionedPlayers(), config);

        // Update the event message with the safely sanitized/highlighted component
        event.message(miniMessage.deserialize(mentionResult.formattedText()));

        // Stage 6: Channel Resolution & Single-Pass Viewer Filtering
        ChatChannel activeChannel = channelService.getActiveChannel(player);
        channelService.filterViewers(player, event.viewers(), activeChannel, config);

        // Stage 7: Assign Viewer-Aware ChatRenderer
        event.renderer(new ServerOSChatRenderer(plugin, rankService, config, activeChannel));
    }
}
