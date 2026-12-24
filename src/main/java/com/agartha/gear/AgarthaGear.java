package com.agartha.gear;

import com.agartha.Agartha;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** New equipment in its own registry; base game, city items and save IDs are not replaced. */
public final class AgarthaGear {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Agartha.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Agartha.MODID);
    private static TagKey<Item> repair(String name) { return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Agartha.MODID,name)); }
    public static final TagKey<Item> REPAIR_SOLARITE=repair("repairs_solarite_gear"), REPAIR_AURORITE=repair("repairs_aurorite_gear"), REPAIR_ALLOY=repair("repairs_solar_alloy_gear");
    private static final ToolMaterial SOLARITE_TOOL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL,720,6.5F,2.5F,12,REPAIR_SOLARITE);
    private static final ToolMaterial AURORITE_TOOL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL,540,6.0F,2.0F,16,REPAIR_AURORITE);
    private static ResourceKey<EquipmentAsset> asset(String name) { return ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Agartha.MODID,name)); }

    public enum Tier {
        POLAR(new ArmorMaterial(12,defense(2,4,5,2),15,SoundEvents.ARMOR_EQUIP_LEATHER,0,0,ItemTags.REPAIRS_LEATHER_ARMOR,asset("polar"))),
        SOLARITE(new ArmorMaterial(24,defense(3,5,7,3),13,SoundEvents.ARMOR_EQUIP_IRON,1.0F,0,REPAIR_SOLARITE,asset("solarite"))),
        AURORITE(new ArmorMaterial(20,defense(2,5,6,3),18,SoundEvents.ARMOR_EQUIP_DIAMOND,0.5F,0,REPAIR_AURORITE,asset("aurorite"))),
        GUARDIAN(new ArmorMaterial(32,defense(3,6,8,3),10,SoundEvents.ARMOR_EQUIP_IRON,2F,0.025F,REPAIR_ALLOY,asset("guardian"))),
        ASTRAL(new ArmorMaterial(26,defense(2,5,7,3),16,SoundEvents.ARMOR_EQUIP_DIAMOND,1.0F,0,REPAIR_ALLOY,asset("astral")));
        final ArmorMaterial material;
        Tier(ArmorMaterial material){this.material=material;}
        public String id(){return name().toLowerCase(java.util.Locale.ROOT);}
    }
    private static Map<ArmorType,Integer> defense(int boots,int legs,int chest,int head) {
        return Map.of(ArmorType.BOOTS,boots,ArmorType.LEGGINGS,legs,ArmorType.CHESTPLATE,chest,ArmorType.HELMET,head);
    }
    private static final Tier[] TIERS=Tier.values();
    public static final ArmorType[] HUMANOID={ArmorType.HELMET,ArmorType.CHESTPLATE,ArmorType.LEGGINGS,ArmorType.BOOTS};
    private static final EnumMap<Tier,EnumMap<ArmorType,DeferredItem<Item>>> ARMOR = new EnumMap<>(Tier.class);

    public static final DeferredItem<Item> DAWN_BLADE=ITEMS.registerItem("dawn_blade",Item::new,p->lore(p,"dawn").sword(SOLARITE_TOOL,4.0F,-2.4F));
    public static final DeferredItem<GearMechanics.PolarSpear> POLAR_STAR_SPEAR=ITEMS.registerItem("polar_star_spear",GearMechanics.PolarSpear::new,p->lore(p,"spear")
        .rarity(Rarity.RARE).durability(460).attributes(TridentItem.createAttributes()).component(DataComponents.TOOL,TridentItem.createToolProperties())
        .component(DataComponents.WEAPON,new Weapon(1)).repairable(REPAIR_ALLOY).enchantable(1)
        .delayedComponent(DataComponents.ENCHANTMENTS,ctx->{
            ItemEnchantments.Mutable e=new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            e.set(ctx.getOrThrow(Enchantments.LOYALTY),3);
            return e.toImmutable();
        }));
    public static final DeferredItem<GearMechanics.AuroraBow> AURORA_BOW=ITEMS.registerItem("aurora_bow",GearMechanics.AuroraBow::new,p->lore(p,"bow")
        .durability(500).enchantable(1).repairable(REPAIR_AURORITE));
    public static final DeferredItem<MaceItem> HELION_HAMMER=ITEMS.registerItem("helion_hammer",MaceItem::new,p->lore(p,"hammer")
        .rarity(Rarity.EPIC).durability(650).attributes(MaceItem.createAttributes())
        .component(DataComponents.TOOL,MaceItem.createToolProperties()).component(DataComponents.WEAPON,new Weapon(1))
        .repairable(REPAIR_ALLOY).enchantable(12));
    public static final DeferredItem<GearMechanics.ActiveItem> AURORITE_STAFF=ITEMS.registerItem("aurorite_staff",
        p->new GearMechanics.ActiveItem(p,GearMechanics.Action.PLATFORM),p->lore(p,"platform").durability(300).repairable(REPAIR_AURORITE));
    public static final DeferredItem<GearMechanics.ActiveItem> TWILIGHT_DAGGER=ITEMS.registerItem("twilight_dagger",
        p->new GearMechanics.ActiveItem(p,GearMechanics.Action.DASH),p->lore(p,"dash").sword(AURORITE_TOOL,1.5F,-1.7F));
    public static final DeferredItem<ShieldItem> SOLAR_DISK_SHIELD=ITEMS.registerItem("solar_disk_shield",ShieldItem::new,p->lore(p,"shield")
        .durability(480).repairable(REPAIR_ALLOY).equippableUnswappable(EquipmentSlot.OFFHAND)
        .component(DataComponents.BANNER_PATTERNS,BannerPatternLayers.EMPTY)
        .delayedComponent(DataComponents.BLOCKS_ATTACKS,ctx->new BlocksAttacks(
          0.25F,1.0F,List.of(new BlocksAttacks.DamageReduction(90.0F,Optional.empty(),0.0F,1.0F)),
          new BlocksAttacks.ItemDamageFunction(3.0F,1.0F,1.0F),
          Optional.of(ctx.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
          Optional.of(SoundEvents.SHIELD_BLOCK),Optional.of(SoundEvents.SHIELD_BREAK)))
        .component(DataComponents.BREAK_SOUND,SoundEvents.SHIELD_BREAK));

    public static final DeferredItem<GearMechanics.ActiveItem> POCKET_SUN=artifact("pocket_sun",GearMechanics.Action.POCKET);
    public static final DeferredItem<GearMechanics.ReturnRing> RETURN_RING=ITEMS.registerItem("return_ring",GearMechanics.ReturnRing::new,p->lore(p,"return").stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<GearMechanics.ActiveItem> POLAR_STAR_AMULET=artifact("polar_star_amulet",GearMechanics.Action.AMULET);
    public static final DeferredItem<GearMechanics.ActiveItem> HOURGLASS_OF_ETERNITY=artifact("hourglass_of_eternity",GearMechanics.Action.HOURGLASS);
    public static final DeferredItem<GearMechanics.ActiveItem> SEERS_EYE=artifact("seers_eye",GearMechanics.Action.EYE);
    public static final DeferredItem<Item> AURORA_CLOAK=ITEMS.registerItem("aurora_cloak",Item::new,p->lore(p,"cloak").stacksTo(1).rarity(Rarity.UNCOMMON));
    private static DeferredItem<GearMechanics.ActiveItem> artifact(String name,GearMechanics.Action action) {
        return ITEMS.registerItem(name,p->new GearMechanics.ActiveItem(p,action),p->lore(p,action.key).stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    public static final DeferredBlock<GearMechanics.PlatformBlock> AURORITE_PLATFORM=BLOCKS.registerBlock("aurorite_platform",
        GearMechanics.PlatformBlock::new,()->BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
          .strength(0.7F,1.2F).sound(SoundType.AMETHYST).lightLevel(s->5).noLootTable());
    public static final DeferredBlock<GearMechanics.PocketLightBlock> POCKET_LIGHT=BLOCKS.registerBlock("pocket_light",
        GearMechanics.PocketLightBlock::new,()->BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
          .replaceable().noCollision().noOcclusion().strength(0.0F).lightLevel(s->13).noLootTable());

    static {
        for(Tier tier:Tier.values()){
            EnumMap<ArmorType,DeferredItem<Item>> pieces=new EnumMap<>(ArmorType.class);
            for(ArmorType type:HUMANOID){
                DeferredItem<Item> piece=ITEMS.registerItem(tier.id()+"_"+type.getName(),
                    p->tier==Tier.POLAR&&type==ArmorType.BOOTS?new GearMechanics.PolarBoots(p):new Item(p),
                    p->lore(p,"set."+tier.id()).humanoidArmor(tier.material,type));
                pieces.put(type,piece);
            }
            ARMOR.put(tier,pieces);
        }
    }

    private static Item.Properties lore(Item.Properties p,String key){
        return p.component(DataComponents.LORE,new ItemLore(List.of(Component.translatable("gear.agartha.tip."+key))));
    }
    private AgarthaGear() {}
    public static Item armor(Tier tier,ArmorType type){return ARMOR.get(tier).get(type).get();}
    public static boolean fullSet(net.minecraft.world.entity.LivingEntity e,Tier tier){
        for(ArmorType type:HUMANOID)if(!e.getItemBySlot(type.getSlot()).is(armor(tier,type)))return false;
        return true;
    }

    /** Armor sets have disjoint chest items; identify one candidate then validate every piece. */
    public static @org.jspecify.annotations.Nullable Tier fullTier(net.minecraft.world.entity.LivingEntity e){
        ItemStack chest=e.getItemBySlot(EquipmentSlot.CHEST);
        for(Tier tier:TIERS)if(chest.is(armor(tier,ArmorType.CHESTPLATE)))
            return fullSet(e,tier)?tier:null;
        return null;
    }

    private static boolean cooldownGear(ItemStack stack){
        return stack.is(DAWN_BLADE.get())||stack.is(AURORA_BOW.get())||stack.is(HELION_HAMMER.get())
            ||stack.is(AURORITE_STAFF.get())||stack.is(TWILIGHT_DAGGER.get())||stack.is(SOLAR_DISK_SHIELD.get())
            ||stack.is(POCKET_SUN.get())||stack.is(RETURN_RING.get())||stack.is(POLAR_STAR_AMULET.get())
            ||stack.is(HOURGLASS_OF_ETERNITY.get())||stack.is(SEERS_EYE.get());
    }
    public static boolean isAuroraUpgraded(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getBooleanOr("agartha_aurora_upgraded",false);
    }
    public static boolean isAuroraUpgradeable(ItemStack stack){return !stack.isEmpty()&&cooldownGear(stack)&&!isAuroraUpgraded(stack);}
    public static ItemStack auroraUpgrade(ItemStack original){
        if(!isAuroraUpgradeable(original))return ItemStack.EMPTY;
        ItemStack upgraded=original.copy();
        CustomData.update(DataComponents.CUSTOM_DATA,upgraded,tag->tag.putBoolean("agartha_aurora_upgraded",true));
        ItemLore oldLore=upgraded.get(DataComponents.LORE);
        var lines=new java.util.ArrayList<Component>();if(oldLore!=null)lines.addAll(oldLore.lines());
        lines.add(Component.translatable("gear.agartha.tip.attuned"));
        upgraded.set(DataComponents.LORE,new ItemLore(lines));
        return upgraded;
    }

    public static void register(IEventBus modBus){
        PolarSpearVisuals.register(modBus);
        com.agartha.particle.CombatParticles.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(AgarthaGear::addToCreativeTab);
        NeoForge.EVENT_BUS.addListener(GearMechanics::onDamagePost);
        NeoForge.EVENT_BUS.addListener(GearMechanics::onDamagePre);
        NeoForge.EVENT_BUS.addListener(GearMechanics::onFall);
        NeoForge.EVENT_BUS.addListener(GearMechanics::onShield);
        NeoForge.EVENT_BUS.addListener(GearMechanics::onTick);
    }
    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey()==CreativeModeTabs.COMBAT){
            e.accept(DAWN_BLADE.get());e.accept(POLAR_STAR_SPEAR.get());e.accept(AURORA_BOW.get());e.accept(HELION_HAMMER.get());
            e.accept(AURORITE_STAFF.get());e.accept(TWILIGHT_DAGGER.get());e.accept(SOLAR_DISK_SHIELD.get());
            for(Tier tier:Tier.values())for(ArmorType t:HUMANOID)e.accept(armor(tier,t));
        }
        if(e.getTabKey()==CreativeModeTabs.TOOLS_AND_UTILITIES){
            e.accept(POCKET_SUN.get());e.accept(RETURN_RING.get());e.accept(POLAR_STAR_AMULET.get());
            e.accept(HOURGLASS_OF_ETERNITY.get());e.accept(SEERS_EYE.get());e.accept(AURORA_CLOAK.get());
        }
    }
}
