package com.osrsduels;

import com.osrsduels.models.ItemStack;
import com.osrsduels.models.SkillData;
import com.osrsduels.models.SyncPayload;
import net.runelite.api.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataCollector
{
    private static final Logger log = LoggerFactory.getLogger(DataCollector.class);
    static final int LOOTING_BAG_CONTAINER_ID = 516;

    private final Client client;

    private volatile List<ItemStack> cachedBank = new ArrayList<>();
    private volatile List<ItemStack> cachedLootingBag = new ArrayList<>();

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

        // Defensive copies of cached data to avoid ConcurrentModificationException
        return SyncPayload.builder()
            .rsn(rsn)
            .timestamp(System.currentTimeMillis())
            .combatLevel(localPlayer.getCombatLevel())
            .bank(new ArrayList<>(cachedBank))
            .inventory(collectInventory())
            .equipment(collectEquipment())
            .skills(collectSkills())
            .lootingBag(new ArrayList<>(cachedLootingBag))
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

        for (EquipmentInventorySlot slot : EquipmentInventorySlot.values())
        {
            int slotIdx = slot.getSlotIdx();
            if (slotIdx < items.length)
            {
                Item item = items[slotIdx];
                if (item != null && item.getId() >= 0)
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

    public void updateLootingBag()
    {
        ItemContainer container = client.getItemContainer(LOOTING_BAG_CONTAINER_ID);
        if (container != null)
        {
            cachedLootingBag = collectFromContainer(container);
            log.debug("Updated looting bag cache with {} items", cachedLootingBag.size());
        }
    }

    private List<ItemStack> collectFromContainer(ItemContainer container)
    {
        List<ItemStack> items = new ArrayList<>();
        Item[] containerItems = container.getItems();

        for (int slot = 0; slot < containerItems.length; slot++)
        {
            Item item = containerItems[slot];
            if (item != null && item.getId() >= 0)
            {
                items.add(new ItemStack(item.getId(), item.getQuantity(), slot));
            }
        }

        return items;
    }

    public boolean hasData()
    {
        Player localPlayer = client.getLocalPlayer();
        return localPlayer != null && localPlayer.getName() != null;
    }

    public void clearCache()
    {
        cachedBank = new ArrayList<>();
        cachedLootingBag = new ArrayList<>();
    }
}
