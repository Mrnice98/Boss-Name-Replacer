package com.example;

import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

import javax.inject.Inject;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

@Slf4j
@PluginDescriptor(
	name = "Boss Name Replacer",
	description = "Replaces Boss names with funny things",
	tags = {"Boss name","Name","Its Will"},
	enabledByDefault = true
)
public class BossNamePlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private BossNameConfig config;

	@Inject
	private ChatMessageManager chatMessageManager;

	private final Random r = new Random();
	private static final List<String> spawnPhrases = Arrays.asList("It's grumblin time!","No pet?","Prepare to be grumbled!","You are no match for The Grumbler!","Grumbler SMASH!","Who dares awaken The Grumbler!","I’m not fat. I’m cultivating mass");
	private static final List<String> killPhrases = Arrays.asList("Ive been grumbled!","Im gunna grumble!","F","Ive been out grumbled","My grumble sense is tingling","The Grumbler has been bested!","Back to the grumble cave i go...","Not my grumble goop!");
	private static final String grumblerLore = "Let me tell you something. I haven’t even begun to grumble. And when I do grumble, you’ll know. Because I’m gonna grumble so hard that my grumble goo is gunna go everywhere!";
	private static final String NEX_PREFIX = "Nex|"; // all Nex's chat messages start with this line

	private String replaceNexMessage(String originalText)
	{
		switch (originalText)
		{
			case "Contain this!":
				return "Contain deez nutz!";
			case "AT LAST!":
				return "AT LAST A TOP 5 GAMER!";
			case "Fear the shadow!":
				return "Fear the hog!";
			case "Taste my wrath!":
				return "Toad batta!";
			default:
				if (originalText.contains("ZAROS"))
				{
					return originalText.replace("ZAROS", "DIVINE ZAROS");
				}
				return originalText;
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.NPC_SAY)
		{
			return;
		}

		// Muspah renames
		if (event.getMessage().contains("Phantom Muspah"))
		{
			event.getMessageNode().setValue(event.getMessage().replace("Phantom Muspah", "Grumbler"));
		}

		if (config.renamePet() && event.getMessage().contains("Muphin"))
		{
			event.getMessageNode().setValue(event.getMessage().replace("Muphin", "Lil' Grumble"));
		}

		// Nex renames
		if (config.renameNex() && event.getMessage().startsWith(NEX_PREFIX))
		{
			String text = event.getMessage().replace(NEX_PREFIX, "");
			event.getMessageNode().setValue(NEX_PREFIX + replaceNexMessage(text));
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (event.getMenuTarget().contains("The Grumbler") && event.getMenuEntry().getType() == MenuAction.EXAMINE_NPC)
		{
			event.consume();
			chatMessageManager.queue(QueuedMessage.builder().type(ChatMessageType.NPC_EXAMINE).runeLiteFormattedMessage(grumblerLore).build());
		}
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (event.getMenuEntry().getTarget().contains("Phantom Muspah"))
		{
			event.getMenuEntry().setTarget(event.getTarget().replace("Phantom Muspah","The Grumbler"));
		}

		if (config.renamePet() && event.getMenuEntry().getTarget().contains("Muphin"))
		{
			event.getMenuEntry().setTarget(event.getMenuEntry().getTarget().replace("Muphin","Lil' Grumble"));
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		// Fires whenever native boss hp overlay gets an update - this still is called more often than needed
		// but this is better than running on every single client tick
		if (event.getScriptId() == ScriptID.HP_HUD_UPDATE)
		{
			// Set name displayed on the native boss health overlay
			Widget bossName = client.getWidget(InterfaceID.HpbarHud.CREATURE_NAME);
			if (bossName != null && bossName.getText().equals("Phantom Muspah"))
			{
				bossName.setText("The Grumbler");
			}
		}

		// Fires whenever collection log interface is opened/reszied or page in collection log is changed
		if (event.getScriptId() == 7797)
		{
			// Set name displayed on the list of bosses in the collection log
			Widget clogBossList = client.getWidget(InterfaceID.Collection.BOSS_TEXT);
			if (clogBossList != null && clogBossList.getChildren() != null)
			{
				// Find entry on the boss list by name (this is future-proof in case a new boss gets added to the list)
				Arrays.stream(clogBossList.getChildren()).filter(x -> x.getText().equals("Phantom Muspah")).findFirst().ifPresent(x -> {
					x.setText("The Grumbler");
				});
			}

			// Names displayed on the opened Muspah's collection log page, right above collection log entries
			Widget clogBossPage = client.getWidget(InterfaceID.Collection.HEADER_TEXT);
			if (clogBossPage != null)
			{
				// Check the boss name first to make sure opened collection log page is grumbler's
				Widget headerName = clogBossPage.getChild(0);
				if (headerName != null && headerName.getText().equals("Phantom Muspah"))
				{
					// Set Header name
					headerName.setText("The Grumbler");
					// Set Line with personal best that also includes the boss' name
					Widget pbText = clogBossPage.getChild(3);
					if (pbText != null)
					{
						pbText.setText(pbText.getText().replace("Phantom Muspah", "The Grumbler"));
					}
				}
			}
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.MUSPAH_SCOREBOARD)
		{
			clientThread.invokeLater(() -> { // Delay execution by 1 client tick to not have the change overwritten
				// Set name displayed on the scoreboard
				Widget scoreBoardName = client.getWidget(InterfaceID.MuspahScoreboard.TITLE_TEXT);
				if (scoreBoardName != null)
				{
					scoreBoardName.setText(scoreBoardName.getText().replace("Phantom Muspah", "The Grumbler"));
				}
			});
		}
	}

	@Subscribe
	public void onOverheadTextChanged(OverheadTextChanged event)
	{
		if (!config.renameNex())
		{
			return;
		}
		Actor actor = event.getActor();
		if (!(actor instanceof NPC) || !"Nex".equals(actor.getName()))
		{
			return;
		}

		NPC npc = (NPC) actor;
		String text = event.getOverheadText();
		npc.setOverheadText(replaceNexMessage(text));
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (!config.catchPhrases() || !(event.getActor() instanceof NPC))
		{
			return;
		}

		NPC npc = (NPC) event.getActor();
		if (npc.getId() == NpcID.MUSPAH_FINAL && npc.getOverheadCycle() == 0)
		{
			int rand = r.nextInt(killPhrases.size());
			npc.setOverheadText(killPhrases.get(rand));
			npc.setOverheadCycle(80);
		}
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		if (!config.catchPhrases())
		{
			return;
		}

		NPC npc = event.getNpc();
		if (npc.getId() == NpcID.MUSPAH || npc.getId() == NpcID.MUSPAH_MELEE)
		{
			int rand = r.nextInt(spawnPhrases.size());
			npc.setOverheadText(spawnPhrases.get(rand));
			npc.setOverheadCycle(100);
		}
	}

	@Provides
	BossNameConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BossNameConfig.class);
	}

	@Override
	protected void startUp() throws Exception
	{
		log.debug("BossNameReplacer Started");
	}

	@Override
	protected void shutDown() throws Exception
	{
		log.debug("BossNameReplacer Stopped");
	}
}
