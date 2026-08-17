package net.serveros.modules.ranks.unit;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedDataManager;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.cacheddata.CachedPermissionData;
import net.luckperms.api.context.ContextManager;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.group.GroupManager;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.query.QueryOptions;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.provider.LuckPermsRankProvider;
import net.serveros.modules.ranks.service.RankAuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class LuckPermsRankProviderTest {

    private LuckPerms luckPerms;
    private GroupManager groupManager;
    private UserManager userManager;
    private ContextManager contextManager;
    private LuckPermsRankProvider provider;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        RankAuditService auditService = Mockito.mock(RankAuditService.class);
        this.luckPerms = Mockito.mock(LuckPerms.class);
        this.groupManager = Mockito.mock(GroupManager.class);
        this.userManager = Mockito.mock(UserManager.class);
        this.contextManager = Mockito.mock(ContextManager.class);

        when(luckPerms.getGroupManager()).thenReturn(groupManager);
        when(luckPerms.getUserManager()).thenReturn(userManager);
        when(luckPerms.getContextManager()).thenReturn(contextManager);

        this.provider = new LuckPermsRankProvider(plugin, luckPerms, auditService);
    }

    @Test
    @DisplayName("Should resolve effective rank from LuckPerms metadata")
    void testResolveEffectiveRankFromLuckPerms() {
        UUID uuid = UUID.randomUUID();
        User user = Mockito.mock(User.class);
        CachedDataManager cachedData = Mockito.mock(CachedDataManager.class);
        CachedMetaData metaData = Mockito.mock(CachedMetaData.class);
        Group adminGroup = Mockito.mock(Group.class);

        when(userManager.loadUser(uuid)).thenReturn(CompletableFuture.completedFuture(user));
        when(user.getPrimaryGroup()).thenReturn("admin");
        when(user.getCachedData()).thenReturn(cachedData);
        when(user.getNodes(Mockito.any())).thenReturn(Collections.emptyList());

        QueryOptions queryOptions = Mockito.mock(QueryOptions.class);
        when(contextManager.getStaticQueryOptions()).thenReturn(queryOptions);
        when(cachedData.getMetaData(queryOptions)).thenReturn(metaData);

        when(metaData.getPrefix()).thenReturn("<red>[Admin]</red> ");
        when(metaData.getSuffix()).thenReturn("");
        when(metaData.getMeta()).thenReturn(Map.of("weight", List.of("800")));

        when(groupManager.getGroup("admin")).thenReturn(adminGroup);
        when(adminGroup.getWeight()).thenReturn(OptionalInt.of(800));
        when(adminGroup.getDisplayName()).thenReturn("Administrator");

        EffectiveRank eff = provider.getPlayerEffectiveRank(uuid).join();

        assertThat(eff.providerName()).isEqualTo("LuckPerms");
        assertThat(eff.primaryGroupId()).isEqualTo("admin");
        assertThat(eff.displayName()).isEqualTo("Administrator");
        assertThat(eff.weight()).isEqualTo(800);
        assertThat(eff.prefix()).isEqualTo("<red>[Admin]</red> ");
        assertThat(eff.isPermanent()).isTrue();
    }
}
