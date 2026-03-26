package com.playerstatssync.models;

import java.util.Map;

public class SyncPayload
{
    private String rsn;
    private long timestamp;
    private int combatLevel;
    private Map<String, SkillData> skills;

    public SyncPayload() {}

    public String getRsn() { return rsn; }
    public void setRsn(String rsn) { this.rsn = rsn; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public int getCombatLevel() { return combatLevel; }
    public void setCombatLevel(int combatLevel) { this.combatLevel = combatLevel; }

    public Map<String, SkillData> getSkills() { return skills; }
    public void setSkills(Map<String, SkillData> skills) { this.skills = skills; }

    public static Builder builder() { return new Builder(); }

    public static class Builder
    {
        private final SyncPayload payload = new SyncPayload();

        public Builder rsn(String rsn) { payload.rsn = rsn; return this; }
        public Builder timestamp(long timestamp) { payload.timestamp = timestamp; return this; }
        public Builder combatLevel(int combatLevel) { payload.combatLevel = combatLevel; return this; }
        public Builder skills(Map<String, SkillData> skills) { payload.skills = skills; return this; }
        public SyncPayload build() { return payload; }
    }
}
