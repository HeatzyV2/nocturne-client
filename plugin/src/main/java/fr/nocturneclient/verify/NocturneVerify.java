package fr.nocturneclient.verify;

import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

/**
 * Recognises players on the real Nocturne Client. When the client announces the {@code nocturne:challenge}
 * channel we send it a fresh nonce; the client returns a proof signed by the Nocturne backend, which we check
 * with the backend's Ed25519 public key. Other plugins test {@link #isVerified} or the permission
 * {@code nocturne.verified}.
 */
public final class NocturneVerify extends JavaPlugin implements Listener, PluginMessageListener {
	static final String CHALLENGE = "nocturne:challenge";
	static final String PROOF = "nocturne:proof";
	/** A client that takes longer than this to answer is ignored. */
	private static final long ANSWER_WINDOW_MS = 30_000L;

	public enum Status { NONE, PENDING, VERIFIED, UNVERIFIED }

	private record Pending(String nonce, long sentAt) {
	}

	private static NocturneVerify instance;
	private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();
	private final Map<UUID, Status> status = new ConcurrentHashMap<>();
	private final Map<UUID, String> versions = new ConcurrentHashMap<>();
	private final Map<UUID, PermissionAttachment> attachments = new ConcurrentHashMap<>();
	private volatile ProofVerifier verifier;

	/** Whether this online player proved they run the real Nocturne Client. */
	public static boolean isVerified(Player player) {
		return instance != null && instance.status.get(player.getUniqueId()) == Status.VERIFIED;
	}

	@Override
	public void onEnable() {
		instance = this;
		saveDefaultConfig();
		loadKey();
		getServer().getMessenger().registerOutgoingPluginChannel(this, CHALLENGE);
		getServer().getMessenger().registerIncomingPluginChannel(this, PROOF, this);
		getServer().getPluginManager().registerEvents(this, this);
	}

	@Override
	public void onDisable() {
		instance = null;
	}

	private void loadKey() {
		String key = getConfig().getString("public-key", "").trim();
		if (!key.isEmpty()) {
			setKey(key);
			return;
		}
		String api = getConfig().getString("api-url", "").replaceAll("/+$", "");
		if (!api.startsWith("https://")) {
			getLogger().severe("public-key is empty and api-url is not https: no player can be verified");
			return;
		}
		Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
			try {
				HttpResponse<String> r = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(api + "/api/attest/key"))
						.timeout(Duration.ofSeconds(10)).header("User-Agent", "NocturneVerify").build(), HttpResponse.BodyHandlers.ofString());
				if (r.statusCode() != 200) throw new IllegalStateException("HTTP " + r.statusCode());
				String fetched = JsonParser.parseString(r.body()).getAsJsonObject().get("key").getAsString();
				Bukkit.getScheduler().runTask(this, () -> {
					if (setKey(fetched)) {
						getConfig().set("public-key", fetched);
						saveConfig();
						getLogger().info("Nocturne public key downloaded and saved to config.yml");
					}
				});
			} catch (Exception e) {
				getLogger().severe("Could not download the Nocturne public key (" + e + "); set public-key in config.yml");
			}
		});
	}

	private boolean setKey(String base64) {
		try {
			verifier = new ProofVerifier(base64);
			return true;
		} catch (Exception e) {
			getLogger().severe("Invalid public-key in config.yml: " + e);
			return false;
		}
	}

	@EventHandler
	public void onRegister(PlayerRegisterChannelEvent e) {
		if (CHALLENGE.equals(e.getChannel())) challenge(e.getPlayer());
	}

	/** The client may have announced its channels before join (configuration phase): catch that case too. */
	@EventHandler
	public void onJoin(PlayerJoinEvent e) {
		Player p = e.getPlayer();
		Bukkit.getScheduler().runTaskLater(this, () -> {
			if (p.isOnline() && p.getListeningPluginChannels().contains(CHALLENGE)) challenge(p);
		}, 20L);
	}

	private void challenge(Player p) {
		// One challenge per connection: a second nonce would not match the client's single answer.
		if (status.putIfAbsent(p.getUniqueId(), Status.PENDING) != null) return;
		String nonce = ProofVerifier.newNonce();
		pending.put(p.getUniqueId(), new Pending(nonce, System.currentTimeMillis()));
		p.sendPluginMessage(this, CHALLENGE, ProofVerifier.encodeChallenge(nonce));
	}

	@Override
	public void onPluginMessageReceived(String channel, Player p, byte[] data) {
		if (!PROOF.equals(channel)) return;
		// One answer per challenge: a second message finds nothing pending.
		Pending sent = pending.remove(p.getUniqueId());
		long now = System.currentTimeMillis();
		if (sent == null || now - sent.sentAt() > ANSWER_WINDOW_MS) return;
		ProofVerifier v = verifier;
		boolean ok;
		try {
			ProofVerifier.Proof proof = ProofVerifier.decodeProof(data);
			versions.put(p.getUniqueId(), proof.version());
			ok = v != null && v.verify(p.getUniqueId(), sent.nonce(), proof, now);
		} catch (Exception e) {
			ok = false;
		}
		status.put(p.getUniqueId(), ok ? Status.VERIFIED : Status.UNVERIFIED);
		if (ok) grant(p);
		else p.sendMessage(color(getConfig().getString("messages.unverified", "")));
	}

	private void grant(Player p) {
		PermissionAttachment old = attachments.put(p.getUniqueId(), p.addAttachment(this, "nocturne.verified", true));
		if (old != null) old.remove();
		run(getConfig().getStringList("verified-commands"), p.getName());
		p.sendMessage(color(getConfig().getString("messages.verified", "")));
		String broadcast = getConfig().getString("messages.broadcast", "");
		if (!broadcast.isEmpty()) Bukkit.broadcastMessage(color(broadcast.replace("{player}", p.getName())));
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		UUID id = e.getPlayer().getUniqueId();
		pending.remove(id);
		versions.remove(id);
		attachments.remove(id);
		if (status.remove(id) == Status.VERIFIED) run(getConfig().getStringList("quit-commands"), e.getPlayer().getName());
	}

	private void run(List<String> commands, String player) {
		for (String c : commands) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("{player}", player));
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		Player target;
		if (args.length > 0) {
			if (!sender.hasPermission("nocturne.check.others")) {
				sender.sendMessage(ChatColor.RED + "Permission manquante.");
				return true;
			}
			target = Bukkit.getPlayerExact(args[0]);
		} else {
			target = sender instanceof Player p ? p : null;
		}
		if (target == null) {
			sender.sendMessage(ChatColor.RED + "Joueur introuvable.");
			return true;
		}
		Status s = status.getOrDefault(target.getUniqueId(), Status.NONE);
		String brand = target.getClientBrandName();
		String version = versions.get(target.getUniqueId());
		sender.sendMessage(color("&5✦ &d" + target.getName() + "&7 : " + switch (s) {
			case VERIFIED -> "&aNocturne vérifié" + (version == null ? "" : " &8(" + version + ")");
			case UNVERIFIED -> "&eNocturne non vérifié";
			case PENDING -> "&7vérification en cours";
			case NONE -> "nocturne".equalsIgnoreCase(brand) ? "&cmarque « nocturne » sans preuve (faux client ?)" : "&7pas Nocturne";
		}));
		return true;
	}

	private static String color(String s) {
		return ChatColor.translateAlternateColorCodes('&', s);
	}
}
