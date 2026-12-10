package dev.nocturne.client.core;

import dev.nocturne.client.online.ChatService;
import dev.nocturne.client.online.ChatService.Conversation;
import dev.nocturne.client.online.ChatService.Delivery;
import dev.nocturne.client.online.ChatService.Friend;
import dev.nocturne.client.online.ChatService.Message;
import dev.nocturne.client.ui.ChatToasts;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Sample friends and messages for the UI self-test screenshots (development only). */
final class ChatDemo {
	private ChatDemo() {
	}

	private static final Friend LUNA = new Friend("f-luna", "Luna_Noctis", "069a79f444e94726a5befca90e38aaf5", true, true, "play.example.net");
	private static final Friend KAI = new Friend("f-kai", "Kaizen", "853c80ef3c3749fdaa49938b674adae6", true, true, null);
	private static final Friend ORION = new Friend("f-orion", "Orion", null, true, false, null);
	private static final Friend SAM = new Friend("f-sam", "SamPvP", null, false, false, null);

	static void install() {
		long now = System.currentTimeMillis();
		long min = 60_000L, day = 24 * 60 * min;
		List<Message> luna = new ArrayList<>();
		luna.add(msg("c-luna", false, "yo t'es dispo pour un 1v1 ce soir ?", now - day - 40 * min));
		luna.add(msg("c-luna", true, "grave, vers 21h ?", now - day - 38 * min));
		luna.add(msg("c-luna", false, "parfait 👍", now - day - 37 * min));
		luna.add(msg("c-luna", false, "tu joues avec quel pack en ce moment ?", now - 26 * min));
		luna.add(msg("c-luna", true, "le même que d'hab, avec la palette Midnight Gold de Nocturne", now - 24 * min));
		luna.add(msg("c-luna", true, "et le réticule en croix, ça change tout", now - 24 * min + 20_000));
		luna.add(new Message("m-img", "c-luna", false, "regarde ma nouvelle cape", "https://api.nocturneclient.fr/api/social/media/demo", now - 9 * min, Delivery.SENT));
		luna.add(msg("c-luna", false, "elle est animée en jeu, trop stylé", now - 9 * min + 15_000));
		luna.add(msg("c-luna", true, "ouah elle est trop belle, tu l'as eue où ?", now - 2 * min));
		luna.add(new Message("m-pend", "c-luna", true, "je te rejoins sur le serveur", null, now - 5_000, Delivery.SENDING));

		List<Message> kai = new ArrayList<>();
		kai.add(msg("c-kai", true, "gg pour hier", now - 3 * day));
		kai.add(msg("c-kai", false, "merci ! la revanche quand tu veux", now - 50 * min));
		kai.add(msg("c-kai", false, "t'es là ?", now - 4 * min));
		kai.add(new Message("m-fail", "c-kai", true, "oui j'arrive", null, now - min, Delivery.FAILED));

		List<Message> orion = List.of(msg("c-orion", true, "on se refait une partie demain ?", now - 2 * day));

		Conversation cLuna = new Conversation("c-luna", LUNA, now - 5_000, luna.getLast());
		Conversation cKai = new Conversation("c-kai", KAI, now - min, kai.getLast());
		Conversation cOrion = new Conversation("c-orion", ORION, now - 2 * day, orion.getLast());
		ChatService.get().installDemo(List.of(LUNA, KAI, ORION, SAM), List.of(cLuna, cKai, cOrion),
				Map.of("c-luna", luna, "c-kai", kai, "c-orion", orion));
	}

	static void popup() {
		ChatToasts.push(new ChatService.Incoming(LUNA, msg("c-luna", false, "on lance la partie ? je suis sur le serveur", System.currentTimeMillis())));
	}

	private static int ids;

	private static Message msg(String conversation, boolean mine, String text, long time) {
		return new Message("m" + ids++, conversation, mine, text, null, time, Delivery.SENT);
	}
}
