package com.playerstatssync;

import com.playerstatssync.models.SkillData;
import com.playerstatssync.models.SyncPayload;
import net.runelite.api.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.runelite.api.Player;
import net.runelite.api.Skill;

import java.util.HashMap;
import java.util.Map;

public class DataCollector
{
    private static final Logger log = LoggerFactory.getLogger(DataCollector.class);

    private final Client client;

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
            .skills(collectSkills())
            .build();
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

    public boolean hasData()
    {
        Player localPlayer = client.getLocalPlayer();
        return localPlayer != null && localPlayer.getName() != null;
    }
}
