package dev.nocturne.client.online;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Friends and private messages, shared with the Nocturne launcher (same account, same conversations).
 *
 * <p>Network work runs on a background thread; the interface reads immutable snapshots each frame. New messages
 * arrive through the backend's live stream ({@code /api/social/stream}); after every (re)connection the lists are
 * fetched again, so nothing is missed while offline.</p>
 */
public final class ChatService {
	public enum State {
		/** Online service unavailable or the Nocturne Online module is off. */
		OFF,
		/** The Chat setting of the module is off. */
		CHAT_OFF,
		/** Offline (cracked) account: it cannot prove its identity, so it cannot sign in. */
		NO_ACCOUNT,
		CONNECTING,
		READY,
		/** Signed in before, but the service does not answer right now. */
		UNREACHABLE
	}

	public enum Delivery { SENT, SENDING, FAILED }

	public record Friend(String id, String name, String uuid, boolean member, boolean online, String server) {
	}

	public record Message(String id, String conversationId, boolean mine, String text, String image, long time, Delivery delivery) {
	}

	public record Conversation(String id, Friend friend, long updated, Message last) {
	}

	/** A message from a friend that the player is not currently reading (pop-ups). */
	public record Incoming(Friend friend, Message message) {
	}

	private static final ChatService INSTANCE = new ChatService();
	public static final int MAX_LENGTH = 2000;
	private static final long PRESENCE_REFRESH_MS = 45_000L;

	private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Nocturne-Chat");
		t.setDaemon(true);
		return t;
	});
	private final AtomicLong localIds = new AtomicLong();
	private volatile List<Friend> friends = List.of();
	private volatile List<Conversation> conversations = List.of();
	private final Map<String, List<Message>> messages = new ConcurrentHashMap<>();
	private final Map<String, Boolean> loading = new ConcurrentHashMap<>();
	private final Map<String, Integer> unread = new ConcurrentHashMap<>();
	/** Connection progress only (CONNECTING, READY, UNREACHABLE): whether chat is wanted at all comes from {@link #blocked()}. */
	private volatile State state = State.CONNECTING;
	private volatile boolean listsLoaded;
	private volatile String reading;
	private volatile Thread streamThread;
	private volatile long lastListFetch;
	private volatile Consumer<Incoming> incomingListener;

	private ChatService() {
	}

	public static ChatService get() {
		return INSTANCE;
	}

	// ------------------------------------------------------------------ lifecycle

	private static boolean moduleOn() {
		return Hooks.online != null && Hooks.online.isEnabled();
	}

	private static boolean chatOn() {
		return moduleOn() && Hooks.online.chat();
	}

	private volatile boolean demo;

	/**
	 * Development self-test only: fills the chat with sample friends and messages so its screenshots show a real
	 * conversation, whatever the test account is. Never called in normal play.
	 */
	public void installDemo(List<Friend> demoFriends, List<Conversation> demoConversations, Map<String, List<Message>> demoMessages) {
		demo = true;
		friends = List.copyOf(demoFriends);
		conversations = List.copyOf(demoConversations);
		demoMessages.forEach((k, v) -> {
			messages.put(k, new CopyOnWriteArrayList<>(v));
			history.put(k, true);
		});
		unread.put(demoConversations.get(1).id, 2);
		listsLoaded = true;
	}

	/** Current state for the interface (cheap, no network). */
	/** Chat is switched off or cannot sign in: nothing should connect. */
	private static boolean blocked() {
		return !Backend.enabled() || !chatOn() || offlineAccount();
	}

	public State state() {
		if (demo) return State.READY;
		if (!Backend.enabled() || !moduleOn()) return State.OFF;
		if (!chatOn()) return State.CHAT_OFF;
		if (offlineAccount()) return State.NO_ACCOUNT;
		return state;
	}

	private static boolean offlineAccount() {
		User user = Minecraft.getInstance().getUser();
		String access = user == null ? null : user.getAccessToken();
		return access == null || access.length() < 20;
	}

	/** Starts the live connection if chat is on. Safe to call every frame. */
	public void ensureRunning() {
		if (demo || streamThread != null || blocked()) return;
		synchronized (this) {
			if (streamThread != null) return;
			state = State.CONNECTING;
			Thread t = new Thread(this::streamLoop, "Nocturne-Chat-Stream");
			t.setDaemon(true);
			streamThread = t;
			t.start();
		}
	}

	/** Forgets everything (account change, module off). */
	public synchronized void reset() {
		Thread t = streamThread;
		streamThread = null;
		if (t != null) t.interrupt();
		friends = List.of();
		conversations = List.of();
		messages.clear();
		history.clear();
		loading.clear();
		unread.clear();
		listsLoaded = false;
		reading = null;
		state = State.CONNECTING;
	}

	public boolean running() {
		return streamThread != null;
	}

	private volatile long lastPageFrame;
	private volatile java.util.UUID account;
	/** Conversations whose history was fetched (live messages alone are not the whole story). */
	private final Map<String, Boolean> history = new ConcurrentHashMap<>();

	/** Called every second by the online loop: follows the settings, the account and refreshes presence. */
	public void tick() {
		if (demo) return;
		java.util.UUID now = Minecraft.getInstance().getUser() == null ? null : Minecraft.getInstance().getUser().getProfileId();
		if (account != null && !account.equals(now)) reset();
		account = now;
		if (blocked()) {
			if (running()) reset();
			return;
		}
		ensureRunning();
		if (pageVisible() && System.currentTimeMillis() - lastListFetch > PRESENCE_REFRESH_MS) refreshSoon();
	}

	public void onIncoming(Consumer<Incoming> listener) {
		this.incomingListener = listener;
	}

	// ------------------------------------------------------------------ snapshots

	public List<Friend> friends() {
		return friends;
	}

	public List<Conversation> conversations() {
		return conversations;
	}

	public boolean listsLoaded() {
		return listsLoaded;
	}

	public List<Message> messages(String conversationId) {
		List<Message> list = messages.get(conversationId);
		return list == null ? List.of() : list;
	}

	public boolean loadingMessages(String conversationId) {
		return loading.containsKey(conversationId);
	}

	public int unread(String conversationId) {
		return unread.getOrDefault(conversationId, 0);
	}

	public int totalUnread() {
		int n = 0;
		for (int v : unread.values()) n += v;
		return n;
	}

	public Conversation conversationWith(String friendId) {
		for (Conversation c : conversations) if (c.friend.id.equals(friendId)) return c;
		return null;
	}

	/**
	 * Called by the chat page every frame with the conversation on screen (or null): its messages count as read
	 * and its history is loaded. When the page stops calling, nothing counts as read any more.
	 */
	public void pageFrame(String conversationId) {
		lastPageFrame = System.currentTimeMillis();
		reading = conversationId;
		if (conversationId == null) return;
		unread.remove(conversationId);
		if (!history.containsKey(conversationId)) loadMessages(conversationId);
	}

	private boolean pageVisible() {
		return System.currentTimeMillis() - lastPageFrame < 1500;
	}

	private boolean isReading(String conversationId) {
		return pageVisible() && conversationId.equals(reading);
	}

	// ------------------------------------------------------------------ actions

	/** Refreshes friends (presence) and conversations if they are older than a few seconds. */
	public void refreshSoon() {
		if (state() != State.READY && state() != State.CONNECTING) return;
		if (System.currentTimeMillis() - lastListFetch < 5_000L) return;
		lastListFetch = System.currentTimeMillis();
		io.execute(this::fetchLists);
	}

	/** Adds a friend by Minecraft or Nocturne name; the callback gets null on success or an error text. */
	public void addFriend(String name, Consumer<String> done) {
		io.execute(() -> {
			JsonObject body = new JsonObject();
			body.addProperty("username", name.trim());
			Backend.Response r = Backend.post("/api/social/friends/request", body, true);
			String error = r.ok() ? null : errorKey(r);
			if (r.ok()) fetchLists();
			Minecraft.getInstance().execute(() -> done.accept(error));
		});
	}

	public void removeFriend(String friendId) {
		io.execute(() -> {
			Backend.post("/api/social/friends/" + friendId + "/remove", new JsonObject(), true);
			fetchLists();
		});
	}

	/** Opens (creating if needed) the conversation with a friend; the callback gets its id, or null. */
	public void openConversation(Friend friend, Consumer<String> done) {
		Conversation existing = conversationWith(friend.id);
		if (existing != null) {
			done.accept(existing.id);
			return;
		}
		io.execute(() -> {
			JsonObject body = new JsonObject();
			body.addProperty("friend_id", friend.id);
			Backend.Response r = Backend.post("/api/social/conversations", body, true);
			String id = null;
			if (r.ok() && r.json() instanceof JsonObject o) {
				Conversation c = readConversation(o);
				if (c != null) {
					upsertConversation(c);
					id = c.id;
				}
			}
			String result = id;
			Minecraft.getInstance().execute(() -> done.accept(result));
		});
	}

	/** Sends a message: shown at once as "sending", confirmed (or marked failed) when the server answers. */
	public void send(String conversationId, String text) {
		String clean = text.strip();
		if (clean.isEmpty()) return;
		if (clean.length() > MAX_LENGTH) clean = clean.substring(0, MAX_LENGTH);
		Message pending = new Message("local-" + localIds.incrementAndGet(), conversationId, true, clean, null,
				System.currentTimeMillis(), Delivery.SENDING);
		list(conversationId).add(pending);
		touch(conversationId, pending);
		io.execute(() -> deliver(pending));
	}

	public void retry(Message failed) {
		if (failed.delivery != Delivery.FAILED) return;
		List<Message> list = list(failed.conversationId);
		Message again = new Message(failed.id, failed.conversationId, true, failed.text, null, System.currentTimeMillis(), Delivery.SENDING);
		replace(list, failed.id, again);
		io.execute(() -> deliver(again));
	}

	private void deliver(Message pending) {
		JsonObject body = new JsonObject();
		body.addProperty("text", pending.text);
		String path = "/api/social/conversations/" + pending.conversationId + "/messages";
		Backend.Response r = Backend.post(path, body, true);
		if (r.status() == 429) {
			sleep(350);
			r = Backend.post(path, body, true);
		}
		List<Message> list = list(pending.conversationId);
		Message sent = r.ok() && r.json() instanceof JsonObject o ? readMessage(o, pending.conversationId) : null;
		if (sent == null) {
			replace(list, pending.id, new Message(pending.id, pending.conversationId, true, pending.text, null, pending.time, Delivery.FAILED));
			return;
		}
		// The live stream may already have brought this message back: keep a single copy.
		if (indexOf(list, sent.id) >= 0) list.removeIf(m -> m.id.equals(pending.id));
		else replace(list, pending.id, sent);
		touch(pending.conversationId, sent);
	}

	// ------------------------------------------------------------------ network

	private void streamLoop() {
		long backoff = 3_000L;
		Thread self = Thread.currentThread();
		while (streamThread == self) {
			try {
				if (blocked()) {
					Thread.sleep(5_000L);
					continue;
				}
				HttpRequest.Builder b = Backend.authorized("/api/social/stream");
				if (b == null) {
					state = listsLoaded ? State.UNREACHABLE : State.CONNECTING;
					Thread.sleep(Math.min(backoff *= 2, 60_000L));
					continue;
				}
				HttpResponse<InputStream> resp = Backend.HTTP.send(b.timeout(Duration.ofMinutes(10)).header("Accept", "text/event-stream").GET().build(),
						BodyHandlers.ofInputStream());
				if (resp.statusCode() != 200) {
					resp.body().close();
					if (resp.statusCode() == 401) Backend.dropSession();
					state = listsLoaded ? State.UNREACHABLE : State.CONNECTING;
					Thread.sleep(Math.min(backoff *= 2, 60_000L));
					continue;
				}
				backoff = 3_000L;
				try (BufferedReader reader = new BufferedReader(new InputStreamReader(resp.body(), StandardCharsets.UTF_8))) {
					String line;
					while (streamThread == self && (line = reader.readLine()) != null) {
						if (line.startsWith("event: ready")) {
							fetchLists();
							state = State.READY;
							for (String id : history.keySet()) loadMessages(id);
						} else if (line.startsWith("data: {")) {
							handleEvent(line.substring(6));
						}
					}
				}
				if (streamThread == self) state = State.UNREACHABLE;
			} catch (InterruptedException e) {
				return;
			} catch (Exception e) {
				state = listsLoaded ? State.UNREACHABLE : State.CONNECTING;
				Nocturne.LOG.debug("Chat stream: {}", e.toString());
				try {
					Thread.sleep(Math.min(backoff *= 2, 60_000L));
				} catch (InterruptedException ie) {
					return;
				}
			}
		}
	}

	private void handleEvent(String json) {
		JsonObject event;
		try {
			event = JsonParser.parseString(json).getAsJsonObject();
		} catch (RuntimeException e) {
			return;
		}
		String type = str(event, "type");
		if ("friends".equals(type)) {
			io.execute(this::fetchLists);
			return;
		}
		if (!"message".equals(type) || !(event.get("message") instanceof JsonObject m)) return;
		String conversationId = str(event, "conversation_id");
		Message message = readMessage(m, conversationId);
		if (message == null) return;
		List<Message> list = list(conversationId);
		if (indexOf(list, message.id) >= 0) return;
		if (message.mine) {
			// Our own message, sent from here (already shown) or from the launcher.
			for (Message p : list) {
				if (p.delivery == Delivery.SENDING && p.text.equals(message.text)) {
					replace(list, p.id, message);
					touch(conversationId, message);
					return;
				}
			}
		}
		list.add(message);
		touch(conversationId, message);
		Conversation conv = byId(conversationId);
		if (conv == null) io.execute(this::fetchLists);
		if (!message.mine && !isReading(conversationId)) {
			unread.merge(conversationId, 1, Integer::sum);
			Consumer<Incoming> l = incomingListener;
			Friend friend = conv != null ? conv.friend : new Friend("", "?", null, true, true, null);
			if (l != null) Minecraft.getInstance().execute(() -> l.accept(new Incoming(friend, message)));
		}
	}

	private void fetchLists() {
		lastListFetch = System.currentTimeMillis();
		Backend.Response fr = Backend.get("/api/social/friends", true);
		Backend.Response cr = Backend.get("/api/social/conversations", true);
		if (fr.ok() && fr.json() instanceof JsonArray a) {
			List<Friend> list = new ArrayList<>();
			for (JsonElement e : a) if (e instanceof JsonObject o) list.add(readFriend(o));
			list.sort(Comparator.comparing((Friend f) -> !f.online).thenComparing(f -> f.name.toLowerCase()));
			friends = List.copyOf(list);
		}
		if (cr.ok() && cr.json() instanceof JsonArray a) {
			List<Conversation> list = new ArrayList<>();
			for (JsonElement e : a) {
				Conversation c = e instanceof JsonObject o ? readConversation(o) : null;
				if (c != null) list.add(withPendingLast(c));
			}
			list.sort(Comparator.comparingLong((Conversation c) -> c.updated).reversed());
			conversations = List.copyOf(list);
			listsLoaded = true;
			if (state != State.READY && streamThread != null) state = State.READY;
		}
	}

	private void loadMessages(String conversationId) {
		if (loading.putIfAbsent(conversationId, true) != null) return;
		io.execute(() -> {
			try {
				Backend.Response r = Backend.get("/api/social/conversations/" + conversationId + "/messages?limit=100", true);
				if (!r.ok() || !(r.json() instanceof JsonArray a)) return;
				List<Message> fresh = new ArrayList<>();
				for (JsonElement e : a) {
					Message m = e instanceof JsonObject o ? readMessage(o, conversationId) : null;
					if (m != null) fresh.add(m);
				}
				// Keep messages still on their way out.
				for (Message m : list(conversationId)) if (m.delivery != Delivery.SENT && indexOf(fresh, m.id) < 0) fresh.add(m);
				messages.put(conversationId, new CopyOnWriteArrayList<>(fresh));
				history.put(conversationId, true);
			} finally {
				loading.remove(conversationId);
			}
		});
	}

	// ------------------------------------------------------------------ state helpers

	private List<Message> list(String conversationId) {
		return messages.computeIfAbsent(conversationId, k -> new CopyOnWriteArrayList<>());
	}

	private Conversation byId(String id) {
		for (Conversation c : conversations) if (c.id.equals(id)) return c;
		return null;
	}

	private synchronized void upsertConversation(Conversation c) {
		List<Conversation> list = new ArrayList<>(conversations);
		list.removeIf(x -> x.id.equals(c.id));
		list.add(c);
		list.sort(Comparator.comparingLong((Conversation x) -> x.updated).reversed());
		conversations = List.copyOf(list);
	}

	/** Moves a conversation to the top with its newest message. */
	private void touch(String conversationId, Message last) {
		Conversation c = byId(conversationId);
		if (c != null) upsertConversation(new Conversation(c.id, c.friend, Math.max(c.updated, last.time), last));
	}

	private Conversation withPendingLast(Conversation c) {
		List<Message> list = messages.get(c.id);
		if (list == null || list.isEmpty()) return c;
		Message newest = list.getLast();
		return c.last == null || newest.time > c.last.time ? new Conversation(c.id, c.friend, Math.max(c.updated, newest.time), newest) : c;
	}

	private static void replace(List<Message> list, String id, Message with) {
		int i = indexOf(list, id);
		if (i >= 0) list.set(i, with);
		else list.add(with);
	}

	private static int indexOf(List<Message> list, String id) {
		for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(id)) return i;
		return -1;
	}

	// ------------------------------------------------------------------ parsing

	private static Friend readFriend(JsonObject o) {
		return new Friend(str(o, "id"), str(o, "username"), str(o, "uuid"),
				!o.has("member") || o.get("member").getAsBoolean(),
				o.has("online") && o.get("online").getAsBoolean(), str(o, "server"));
	}

	private static Conversation readConversation(JsonObject o) {
		String id = str(o, "id");
		if (id == null || !(o.get("friend") instanceof JsonObject f)) return null;
		Message last = o.get("last_message") instanceof JsonObject m ? readMessage(m, id) : null;
		return new Conversation(id, readFriend(f), time(str(o, "updated_at")), last);
	}

	private static Message readMessage(JsonObject o, String conversationId) {
		String id = str(o, "id");
		if (id == null) return null;
		String text = str(o, "text");
		String image = str(o, "image");
		return new Message(id, conversationId, "me".equals(str(o, "from")), text == null ? "" : text, image,
				time(str(o, "created_at")), Delivery.SENT);
	}

	private static String str(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e == null || e.isJsonNull() ? null : e.getAsString();
	}

	private static long time(String iso) {
		try {
			return iso == null ? 0 : Instant.parse(iso).toEpochMilli();
		} catch (RuntimeException e) {
			return 0;
		}
	}

	/** Translation key describing why adding a friend failed. */
	private static String errorKey(Backend.Response r) {
		if (r.status() == 409) return "nocturne.chat.error.already";
		if (r.status() == 400) {
			String text = r.body() == null ? "" : r.body();
			return text.contains("yourself") ? "nocturne.chat.error.self" : "nocturne.chat.error.name";
		}
		return "nocturne.chat.error.unreachable";
	}

	private static void sleep(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
