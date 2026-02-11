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
import net.runelite.client.util.Text;

import javax.inject.Inject;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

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
	private final List<String> spawnPhrases = Arrays.asList("It's grumblin time!","No pet?","Prepare to be grumbled!","You are no match for The Grumbler!","Grumbler SMASH!","Who dares awaken The Grumbler!","I’m not fat. I’m cultivating mass");
	private final List<String> killPhrases = Arrays.asList("Ive been grumbled!","Im gunna grumble!","F","Ive been out grumbled","My grumble sense is tingling","The Grumbler has been bested!","Back to the grumble cave i go...","Not my grumble goop!");

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getMessageNode().getType() == ChatMessageType.GAMEMESSAGE)
		{
			if (event.getMessage().contains("Phantom Muspah")) {
				event.getMessageNode().setValue(event.getMessage().replace("Phantom Muspah", "Grumbler"));
			}

			if (event.getMessage().contains("Muphin") && config.renamePet()) {
				event.getMessageNode().setValue(event.getMessage().replace("Muphin", "Lil' Grumble"));
			}

			String text = Text.removeTags(event.getMessage());

			if (text.startsWith("Nex: "))
			{
				if (text.contains("ZAROS")) {
					text = text.replace("ZAROS", "DIVINE ZAROS");
					event.getMessageNode().setValue(text);
				}

				if (text.contains("AT LAST!")) {
					text = text.replace("AT LAST!", "AT LAST A TOP 5 GAMER!");
					event.getMessageNode().setValue(text);
				}

				if (text.contains("Fear the shadow!")) {
					text = text.replace("Fear the shadow!", "Fear the hog!");
					event.getMessageNode().setValue(text);
				}

				if (text.contains("Taste my wrath!")) {
					text = text.replace("Taste my wrath!", "Toad batta!");
					event.getMessageNode().setValue(text);
				}


			}
		}



	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (event.getMenuTarget().contains("The Grumbler") && event.getMenuEntry().getType() == MenuAction.EXAMINE_NPC)
		{
			event.consume();
			String grumblerLore = "Let me tell you something. I haven’t even begun to grumble. And when I do grumble, you’ll know. Because I’m gonna grumble so hard that my grumble goo is gunna go everywhere!";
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
	public void onClientTick(ClientTick event)
	{
		List<NPC> nexs = client.getNpcs().stream().filter(npc -> npc.getName().equals("Nex")).collect(Collectors.toList());
		if (!nexs.isEmpty())
		{
			NPC nex = nexs.get(0);
			String text = Text.removeTags(nex.getOverheadText());

			if (text.contains("ZAROS"))
			{
				text = text.replace("ZAROS", "DIVINE ZAROS");
				nex.setOverheadText(text);
			}

			if (text.contains("Contain this!"))
			{
				text = text.replace("Contain this!", "Contain deez nutz!");
				nex.setOverheadText(text);
			}

			if (text.contains("AT LAST!"))
			{
				text = text.replace("AT LAST!", "AT LAST A TOP 5 GAMER!");
				nex.setOverheadText(text);
			}

			if (text.contains("Fear the shadow!"))
			{
				text = text.replace("Fear the shadow!", "Fear the hog!");
				nex.setOverheadText(text);
			}

			if (text.contains("Taste my wrath!"))
			{
				text = text.replace("Taste my wrath!", "Toad batta!");
				nex.setOverheadText(text);
			}


		}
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
		log.info("BossNameReplacer Started");
	}

	@Override
	protected void shutDown() throws Exception
	{
		log.info("BossNameReplacer Stopped");
	}


}
