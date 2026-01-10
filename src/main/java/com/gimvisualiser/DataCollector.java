package com.gimvisualiser;

import com.gimvisualiser.models.ItemStack;
import com.gimvisualiser.models.SkillData;
import com.gimvisualiser.models.SyncPayload;
import net.runelite.api.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Singleton
public class DataCollector
{
    private static final Logger log = LoggerFactory.getLogger(DataCollector.class);
    private static final int LOOTING_BAG_CONTAINER_ID = 516;

    private final Client client;

    // Cached data that persists between syncs
    private List<ItemStack> cachedBank = new ArrayList<>();
    private List<Integer> cachedCollectionLog = new ArrayList<>();
    private List<ItemStack> cachedLootingBag = new ArrayList<>();

    @Inject
    public DataCollector(Client client)
    {
        this.client = client;
    }

    public SyncPayload collectFullPayload()
    {
        Player localPlayer = client.getLocalPlayer();
        if (localPlayer == null)
        {
            return null;
        }

        String rsn = localPlayer.getName();
        if (rsn == null || rsn.isEmpty())
        {
            return null;
        }

        return SyncPayload.builder()
            .rsn(rsn)
            .timestamp(System.currentTimeMillis())
            .combatLevel(localPlayer.getCombatLevel())
            .bank(cachedBank)
            .inventory(collectInventory())
            .equipment(collectEquipment())
            .skills(collectSkills())
            .collectionLog(cachedCollectionLog)
            .lootingBag(cachedLootingBag)
            .build();
    }

    public void updateBank()
    {
        ItemContainer bankContainer = client.getItemContainer(InventoryID.BANK);
        if (bankContainer == null)
        {
            return;
        }

        cachedBank = collectFromContainer(bankContainer);
        log.debug("Updated bank cache with {} items", cachedBank.size());
    }

    public List<ItemStack> collectInventory()
    {
        ItemContainer container = client.getItemContainer(InventoryID.INVENTORY);
        if (container == null)
        {
            return new ArrayList<>();
        }
        return collectFromContainer(container);
    }

    public Map<String, ItemStack> collectEquipment()
    {
        ItemContainer container = client.getItemContainer(InventoryID.EQUIPMENT);
        Map<String, ItemStack> equipment = new HashMap<>();

        if (container == null)
        {
            return equipment;
        }

        Item[] items = container.getItems();

        // Map equipment slots to their names
        for (EquipmentInventorySlot slot : EquipmentInventorySlot.values())
        {
            int slotIdx = slot.getSlotIdx();
            if (slotIdx < items.length)
            {
                Item item = items[slotIdx];
                if (item != null && item.getId() > 0)
                {
                    equipment.put(slot.name().toLowerCase(), new ItemStack(item.getId(), item.getQuantity(), slotIdx));
                }
            }
        }

        return equipment;
    }

    public Map<String, SkillData> collectSkills()
    {
        Map<String, SkillData> skills = new HashMap<>();

        for (Skill skill : Skill.values())
        {
            if (skill == Skill.OVERALL)
            {
                continue;
            }

            int level = client.getRealSkillLevel(skill);
            int xp = client.getSkillExperience(skill);
            skills.put(skill.getName().toLowerCase(), new SkillData(level, xp));
        }

        return skills;
    }

    public void updateLootingBag(int containerId)
    {
        if (containerId == LOOTING_BAG_CONTAINER_ID)
        {
            ItemContainer container = client.getItemContainer(containerId);
            if (container != null)
            {
                cachedLootingBag = collectFromContainer(container);
                log.debug("Updated looting bag cache with {} items", cachedLootingBag.size());
            }
        }
    }

    public void updateCollectionLog(List<Integer> itemIds)
    {
        if (itemIds != null && !itemIds.isEmpty())
        {
            cachedCollectionLog = new ArrayList<>(itemIds);
            log.debug("Updated collection log cache with {} items", cachedCollectionLog.size());
        }
    }

    public void addCollectionLogItem(int itemId)
    {
        if (!cachedCollectionLog.contains(itemId))
        {
            cachedCollectionLog.add(itemId);
            log.debug("Added item {} to collection log cache", itemId);
        }
    }

    private List<ItemStack> collectFromContainer(ItemContainer container)
    {
        List<ItemStack> items = new ArrayList<>();
        Item[] containerItems = container.getItems();

        for (int slot = 0; slot < containerItems.length; slot++)
        {
            Item item = containerItems[slot];
            if (item != null && item.getId() > 0)
            {
                items.add(new ItemStack(item.getId(), item.getQuantity(), slot));
            }
        }

        return items;
    }

    public boolean hasData()
    {
        return client.getLocalPlayer() != null && client.getLocalPlayer().getName() != null;
    }

    public void clearCache()
    {
        cachedBank.clear();
        cachedCollectionLog.clear();
        cachedLootingBag.clear();
    }
}
