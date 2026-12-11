package dev.phantom.core.combat;

import java.util.ArrayDeque;

/**
 * Local combat statistics: clicks per second, hits, accuracy, reach, combo, damage dealt and taken.
 * Fed by the client from the player's own actions; nothing here reads other players' data beyond what the
 * game already shows (health bars of mobs you hit).
 */
public final class CombatStats {
	private static final long WINDOW = 1_000;
	private static final long DPS_WINDOW = 5_000;

	private final ArrayDeque<Long> clicks = new ArrayDeque<>();
	private final ArrayDeque<long[]> damage = new ArrayDeque<>();
	private long attacks;
	private long hits;
	private int combo;
	private int bestCombo;
	private double lastReach = Double.NaN;
	private double reachSum;
	private double maxReach;
	private double damageDealt;
	private double damageTaken;

	public synchronized void click(long now) {
		clicks.addLast(now);
		attacks++;
		trim(now);
	}

	public synchronized void hit(long now, double reach) {
		hits++;
		combo++;
		bestCombo = Math.max(bestCombo, combo);
		lastReach = reach;
		reachSum += reach;
		maxReach = Math.max(maxReach, reach);
	}

	public synchronized void dealt(long now, double amount) {
		if (amount > 0) {
			damageDealt += amount;
			damage.addLast(new long[] {now, Math.round(amount * 1000)});
		}
	}

	public synchronized void taken(long now, double amount) {
		if (amount > 0) {
			damageTaken += amount;
			combo = 0;
		}
	}

	private void trim(long now) {
		while (!clicks.isEmpty() && now - clicks.peekFirst() > WINDOW) {
			clicks.pollFirst();
		}

		while (!damage.isEmpty() && now - damage.peekFirst()[0] > DPS_WINDOW) {
			damage.pollFirst();
		}
	}

	public synchronized int cps(long now) {
		trim(now);
		return clicks.size();
	}

	public synchronized double dps(long now) {
		trim(now);
		long sum = 0;

		for (long[] d : damage) {
			sum += d[1];
		}

		return sum / 1000.0 / (DPS_WINDOW / 1000.0);
	}

	public synchronized double accuracy() {
		return attacks == 0 ? Double.NaN : Math.min(1, (double) hits / attacks);
	}

	public synchronized double averageReach() {
		return hits == 0 ? Double.NaN : reachSum / hits;
	}

	public synchronized double lastReach() {
		return lastReach;
	}

	public synchronized double maxReach() {
		return maxReach;
	}

	public synchronized int combo() {
		return combo;
	}

	public synchronized int bestCombo() {
		return bestCombo;
	}

	public synchronized long hits() {
		return hits;
	}

	public synchronized double damageDealt() {
		return damageDealt;
	}

	public synchronized double damageTaken() {
		return damageTaken;
	}

	public synchronized void reset() {
		clicks.clear();
		damage.clear();
		attacks = hits = 0;
		combo = bestCombo = 0;
		lastReach = Double.NaN;
		reachSum = maxReach = damageDealt = damageTaken = 0;
	}
}
