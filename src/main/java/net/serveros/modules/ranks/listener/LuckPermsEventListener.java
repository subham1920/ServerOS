package net.serveros.modules.ranks.listener;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.event.EventSubscription;
import net.luckperms.api.event.group.GroupCreateEvent;
import net.luckperms.api.event.group.GroupDataRecalculateEvent;
import net.luckperms.api.event.group.GroupDeleteEvent;
import net.luckperms.api.event.node.NodeAddEvent;
import net.luckperms.api.event.node.NodeRemoveEvent;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import net.serveros.modules.ranks.service.RankService;

import java.util.ArrayList;
import java.util.List;

/**
 * Listener binding ServerOS cache eviction to LuckPerms EventBus events.
 */
public class LuckPermsEventListener {

    private final LuckPerms luckPerms;
    private final RankService rankService;
    private final List<EventSubscription<?>> subscriptions = new ArrayList<>();

    public LuckPermsEventListener(LuckPerms luckPerms, RankService rankService) {
        this.luckPerms = luckPerms;
        this.rankService = rankService;
    }

    public void register() {
        if (luckPerms == null || luckPerms.getEventBus() == null) return;

        var eventBus = luckPerms.getEventBus();

        subscriptions.add(eventBus.subscribe(UserDataRecalculateEvent.class, event -> {
            rankService.invalidatePlayerCache(event.getUser().getUniqueId());
        }));

        subscriptions.add(eventBus.subscribe(GroupDataRecalculateEvent.class, event -> {
            rankService.invalidateAllCaches();
        }));

        subscriptions.add(eventBus.subscribe(NodeAddEvent.class, event -> {
            rankService.invalidateAllCaches();
        }));

        subscriptions.add(eventBus.subscribe(NodeRemoveEvent.class, event -> {
            rankService.invalidateAllCaches();
        }));

        subscriptions.add(eventBus.subscribe(GroupCreateEvent.class, event -> {
            rankService.invalidateAllCaches();
        }));

        subscriptions.add(eventBus.subscribe(GroupDeleteEvent.class, event -> {
            rankService.invalidateAllCaches();
        }));
    }

    public void unregister() {
        for (EventSubscription<?> sub : subscriptions) {
            sub.close();
        }
        subscriptions.clear();
    }
}
