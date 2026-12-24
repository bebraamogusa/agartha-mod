package com.agartha.worldgen;

import com.agartha.Agartha;
import com.agartha.registry.AgarthaItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

/**
 * The economy adds offers to a resident's own persistent stock, never replacing it.
 * Reputation is derived from server-owned advancements: no client-supplied score,
 * no resetting old quests, and no separate volatile per-player counter.
 */
public final class ResidentEconomy {
    public static final int STOCK_VERSION = 2;

    private enum Contract {
        GARDEN("garden_supply", 2),
        FORGE("forge_supply", 3),
        ARCHIVE("archive_supply", 4);

        final String path;
        final int bonus;
        final Identifier id;

        Contract(String path, int bonus) {
            this.path = path;
            this.bonus = bonus;
            this.id = Identifier.fromNamespaceAndPath(Agartha.MODID,"economy/"+path);
        }
    }

    private ResidentEconomy() {}

    /**
     * The caller runs this once on a new stock or when migrating an older schema.
     * Already persisted offers are kept verbatim, including price, uses and demand.
     * Safe to call more than once: equivalent recipes are not appended again.
     */
    public static void mergeOffers(MerchantOffers stock, String role) {
        var coin = AgarthaItems.AGARTHAN_COIN.get();
        switch (role) {
            // Existing roles retain their original stock. Every supply contract is
            // also reachable from an existing resident in a pre-0.9 city.
            case "guide" -> {
                add(stock, Items.COPPER_INGOT, 8, coin, 2, 3);
                add(stock, coin, 1, Items.TORCH, 8, 4);
            }
            case "healer" -> {
                add(stock, Items.SWEET_BERRIES, 8, coin, 1, 4);
                add(stock, coin, 2, Items.BREAD, 3, 5);
            }
            case "seer" -> {
                add(stock, Items.PAPER, 8, coin, 1, 4);
                add(stock, coin, 2, AgarthaItems.AURORITE.get(), 1, 3);
            }
            case "gardener" -> {
                add(stock, Items.SWEET_BERRIES, 8, coin, 1, 4);
                add(stock, coin, 1, Items.GLOW_BERRIES, 4, 4);
                add(stock, coin, 2, Items.FLOWER_POT, 3, 3);
                add(stock, coin, 2, Items.LILY_PAD, 2, 3);
            }
            case "smith" -> {
                add(stock, Items.COPPER_INGOT, 8, coin, 2, 3);
                add(stock, coin, 2, AgarthaItems.POLISHED_MARBLE.get(), 4, 5);
                add(stock, coin, 3, AgarthaItems.ANCIENT_BRONZE.get(), 1, 3);
                add(stock, coin, 3, AgarthaItems.LANTERN.get(), 2, 3);
                add(stock, coin, 3, Items.IRON_PICKAXE, 1, 2);
            }
            case "archivist" -> {
                add(stock, Items.PAPER, 8, coin, 1, 4);
                add(stock, coin, 2, Items.BOOK, 2, 4);
                add(stock, coin, 3, Items.WRITABLE_BOOK, 1, 2);
                add(stock, coin, 2, AgarthaItems.CHISELED_MARBLE.get(), 4, 4);
            }
            case "astronomer" -> {
                add(stock, coin, 3, Items.CLOCK, 1, 2);
                add(stock, coin, 2, Items.SPYGLASS, 1, 3);
                add(stock, coin, 2, AgarthaItems.STAR_MOSAIC.get(), 2, 4);
            }
            case "alchemist" -> {
                add(stock, coin, 2, Items.GLOWSTONE_DUST, 4, 4);
                add(stock, coin, 2, Items.REDSTONE, 4, 4);
                add(stock, coin, 2, Items.MAGMA_CREAM, 1, 3);
                add(stock, coin, 4, PotionContents.createItemStack(Items.POTION, Potions.NIGHT_VISION), 2);
            }
            case "trader" -> {
                add(stock, coin, 2, AgarthaItems.ROOF_TILES.get(), 4, 5);
                add(stock, coin, 2, AgarthaItems.POLAR_GLASS.get(), 4, 5);
                add(stock, coin, 3, AgarthaItems.GILDED_MARBLE.get(), 4, 3);
            }
            // Guards protect the city; they have no merchant catalogue.
            default -> {}
        }
        switch(role){
            case "guide" -> add(stock,coin,5,com.agartha.registry.DecorBlocks.SUN_CAGE_LANTERN.get(),2,3);
            case "seer" -> add(stock,coin,6,com.agartha.registry.DecorBlocks.AURORA_MOSAIC.get(),4,3);
            case "smith" -> add(stock,coin,4,com.agartha.registry.DecorBlocks.BRONZE_GRILLE.get(),6,4);
        }
    }

    private static void add(MerchantOffers stock, ItemLike cost, int price,
                            ItemLike reward, int count, int maxUses) {
        add(stock, cost, price, new ItemStack(reward, count), maxUses);
    }

    private static void add(MerchantOffers stock, ItemLike cost, int price, ItemStack reward, int maxUses) {
        MerchantOffer newOffer = new MerchantOffer(
            new ItemCost(cost, price), reward, maxUses, 0, 0.0F
        );
        if (stock.stream().noneMatch(old -> sameOffer(old, newOffer))) stock.add(newOffer);
    }

    static boolean sameOffer(MerchantOffer a, MerchantOffer b) {
        return ItemStack.matches(a.getBaseCostA(), b.getBaseCostA())
            && ItemStack.matches(a.getCostB(), b.getCostB())
            && ItemStack.matches(a.getResult(), b.getResult());
    }

    public static int reputation(ServerPlayer player) {
        int bits=QuestState.progress(player);
        // Same monotone rule; no later advancement lookup can affect an earlier tier.
        boolean garden=(bits&255)==255&&completed(player,Contract.GARDEN);
        boolean forge=garden&&(bits&QuestState.COMPLETE)==QuestState.COMPLETE&&completed(player,Contract.FORGE);
        boolean archive=forge&&completed(player,Contract.ARCHIVE);
        return tierFor(bits,garden,forge,archive);
    }

    /** Pure progression rule, usable in tests without accessing the client. */
    public static int tierFor(int originalQuestBits, boolean garden, boolean forge, boolean archive) {
        if ((originalQuestBits & 1) != 1) return 0;
        if ((originalQuestBits & 15) != 15) return 1;
        if ((originalQuestBits & 255) != 255 || !garden) return 2;
        if ((originalQuestBits & QuestState.COMPLETE) != QuestState.COMPLETE || !forge) return 3;
        return archive ? 5 : 4;
    }

    /** Restrictions affect only new professions; the three old merchants remain accessible. */
    public static int requiredReputation(String role) {
        return switch (role) {
            case "gardener", "trader" -> 1;
            case "smith" -> 2;
            case "guard", "alchemist" -> 3;
            case "archivist", "astronomer" -> 4;
            default -> 0;
        };
    }

    public static boolean canTrade(ServerPlayer player, String role) {
        if(role.equals("guard"))return false;
        int required=requiredReputation(role);
        return required==0||reputation(player)>=required;
    }

    private static Component rank(int tier) {
        return Component.translatable("economy.agartha.rank." + tier);
    }

    public static void showReputation(ServerPlayer player) {
        int tier = reputation(player);
        player.sendSystemMessage(Component.translatable("economy.agartha.reputation", rank(tier), tier)
            .append(" | ").append(Component.translatable("economy.agartha.next." + tier)), false);
    }

    public static void showLocked(ServerPlayer player, String role) {
        player.sendSystemMessage(Component.translatable("economy.agartha.locked", rank(requiredReputation(role))), true);
    }

    /** Called only by the actual server Merchant transaction after it consumes the costs. */
    public static void onTrade(ServerPlayer player, String role, MerchantOffer offer) {
        Contract contract = contractFor(role, offer);
        if (contract == null) return;
        var advancements = player.getAdvancements();
        var entry = player.level().getServer().getAdvancements()
            .get(contract.id);
        // Vanilla player advancements persist across death/relogin. The boolean
        // award result is the one-time guard; repeated/restocked trades still pay
        // their ordinary coin output but never repeat this contract bonus.
        if (entry == null || !advancements.award(entry, "complete")) return;
        ItemStack bonus = new ItemStack(AgarthaItems.AGARTHAN_COIN.get(), contract.bonus);
        player.getInventory().add(bonus);
        if (!bonus.isEmpty()) player.drop(bonus, false);
        player.sendSystemMessage(Component.translatable("economy.agartha.contract." + contract.path, contract.bonus), false);
        showReputation(player);
    }

    private static Contract contractFor(String role, MerchantOffer offer) {
        ItemStack base = offer.getBaseCostA(), reward = offer.getResult();
        if (!offer.getCostB().isEmpty() || base.getCount() != 8
                || !reward.is(AgarthaItems.AGARTHAN_COIN.get())) return null;
        return switch (role) {
            case "healer", "gardener" ->
                base.is(Items.SWEET_BERRIES) && reward.getCount() == 1 ? Contract.GARDEN : null;
            case "guide", "smith" ->
                base.is(Items.COPPER_INGOT) && reward.getCount() == 2 ? Contract.FORGE : null;
            case "seer", "archivist" ->
                base.is(Items.PAPER) && reward.getCount() == 1 ? Contract.ARCHIVE : null;
            default -> null;
        };
    }

    private static boolean completed(ServerPlayer player, Contract contract) {
        var entry = player.level().getServer().getAdvancements()
            .get(contract.id);
        if (entry == null) return false;
        var criterion = player.getAdvancements().getOrStartProgress(entry).getCriterion("complete");
        return criterion != null && criterion.isDone();
    }
}
