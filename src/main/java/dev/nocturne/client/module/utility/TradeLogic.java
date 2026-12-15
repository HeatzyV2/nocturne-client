package dev.nocturne.client.module.utility;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Easy Villager's pure logic: trade search matching and how many trades the player can make. */
public final class TradeLogic {
	private static final Pattern MARKS = Pattern.compile("\\p{M}+");
	private static final Pattern SPLIT = Pattern.compile("[^a-z0-9]+");
	private static final Pattern NUMBER = Pattern.compile("[ivx]{1,4}|\\d+");

	private TradeLogic() {
	}

	/**
	 * Whether every word of the query is found in the text, ignoring case and accents. A word matches the start of
	 * a word in the text ("eff" finds "Efficiency") or its plural ("Livres" finds "Livre"). Levels, roman or not,
	 * must match exactly, so "Protection I" does not find "Protection IV".
	 */
	public static boolean matches(String query, String text) {
		String[] words = SPLIT.split(normalize(text));
		for (String token : SPLIT.split(normalize(query))) {
			if (token.isEmpty()) continue;
			boolean found = false;
			for (String word : words) {
				if (NUMBER.matcher(token).matches() ? word.equals(token) : word.startsWith(token) || isPlural(token, word)) {
					found = true;
					break;
				}
			}
			if (!found) return false;
		}
		return true;
	}

	public static boolean isBlank(String query) {
		return SPLIT.matcher(normalize(query)).replaceAll("").isEmpty();
	}

	private static boolean isPlural(String token, String word) {
		return word.length() >= 4 && token.length() == word.length() + 1 && token.startsWith(word)
				&& (token.endsWith("s") || token.endsWith("x"));
	}

	private static String normalize(String text) {
		return MARKS.matcher(Normalizer.normalize(text, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
	}

	/**
	 * Trades possible with what the player holds: limited by the villager's remaining stock and by each cost.
	 *
	 * @param costB 0 when the trade has no second cost
	 */
	public static int maxTrades(int stockLeft, int haveA, int costA, int haveB, int costB) {
		if (stockLeft <= 0 || costA <= 0) return 0;
		int max = Math.min(stockLeft, haveA / costA);
		return costB > 0 ? Math.min(max, haveB / costB) : max;
	}
}
