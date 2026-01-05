package com.gimvisualiser.models;

import java.util.List;
import java.util.Map;

public class SyncPayload
{
    private String rsn;
    private long timestamp;
    private int combatLevel;
    private List<ItemStack> bank;
    private List<ItemStack> inventory;
    private Map<String, ItemStack> equipment;
    private Map<String, SkillData> skills;
    private List<Integer> collectionLog;
    private List<ItemStack> lootingBag;

    public SyncPayload() {}

    public String getRsn() { return rsn; }
    public void setRsn(String rsn) { this.rsn = rsn; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getCombatLevel() { return combatLevel; }
    public void setCombatLevel(int combatLevel) { this.combatLevel = combatLevel; }

    public List<ItemStack> getBank() { return bank; }
    public void setBank(List<ItemStack> bank) { this.bank = bank; }

    public List<ItemStack> getInventory() { return inventory; }
    public void setInventory(List<ItemStack> inventory) { this.inventory = inventory; }

    public Map<String, ItemStack> getEquipment() { return equipment; }
    public void setEquipment(Map<String, ItemStack> equipment) { this.equipment = equipment; }

    public Map<String, SkillData> getSkills() { return skills; }
    public void setSkills(Map<String, SkillData> skills) { this.skills = skills; }

    public List<Integer> getCollectionLog() { return collectionLog; }
    public void setCollectionLog(List<Integer> collectionLog) { this.collectionLog = collectionLog; }

    public List<ItemStack> getLootingBag() { return lootingBag; }
    public void setLootingBag(List<ItemStack> lootingBag) { this.lootingBag = lootingBag; }

    public static Builder builder() { return new Builder(); }

    public static class Builder
    {
        private final SyncPayload payload = new SyncPayload();

        public Builder rsn(String rsn) { payload.rsn = rsn; return this; }
        public Builder timestamp(long timestamp) { payload.timestamp = timestamp; return this; }
        public Builder combatLevel(int combatLevel) { payload.combatLevel = combatLevel; return this; }
        public Builder bank(List<ItemStack> bank) { payload.bank = bank; return this; }
        public Builder inventory(List<ItemStack> inventory) { payload.inventory = inventory; return this; }
        public Builder equipment(Map<String, ItemStack> equipment) { payload.equipment = equipment; return this; }
        public Builder skills(Map<String, SkillData> skills) { payload.skills = skills; return this; }
        public Builder collectionLog(List<Integer> collectionLog) { payload.collectionLog = collectionLog; return this; }
        public Builder lootingBag(List<ItemStack> lootingBag) { payload.lootingBag = lootingBag; return this; }
        public SyncPayload build() { return payload; }
    }
}
