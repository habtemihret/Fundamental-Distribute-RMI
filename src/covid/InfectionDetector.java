package covid;

import java.util.*;
import network.Participant;

/**
 * Member 2: COVID detection and notification.
 * The data is random and the rule is for this project only, not medical advice.
 */
public class InfectionDetector {

    /** Symptoms, their weight in the score and how often the simulation produces them. */
    public enum Symptom {
        FEVER("fever", 2, 0.30),
        DRY_COUGH("dry cough", 2, 0.30),
        LOSS_OF_TASTE_OR_SMELL("loss of taste or smell", 4, 0.15),
        BREATHING_DIFFICULTY("breathing difficulty", 3, 0.10),
        FATIGUE("fatigue", 1, 0.35),
        SORE_THROAT("sore throat", 1, 0.25),
        HEADACHE("headache", 1, 0.25);

        private final String label;
        private final int weight;
        private final double chance;

        Symptom(String label, int weight, double chance) {
            this.label = label;
            this.weight = weight;
            this.chance = chance;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** One randomly generated health record. */
    public static class HealthData {
        public final int contactMinutes;   // time near an infected person, 0 = no contact
        public final int daysSinceContact; // meaningful only if there was contact
        public final boolean woreMask;
        public final Set<Symptom> symptoms;

        public HealthData(int contactMinutes, int daysSinceContact,
                          boolean woreMask, Set<Symptom> symptoms) {
            this.contactMinutes = contactMinutes;
            this.daysSinceContact = daysSinceContact;
            this.woreMask = woreMask;
            this.symptoms = symptoms;
        }

        @Override
        public String toString() {
            String contact = contactMinutes == 0 ? "no known contact"
                    : contactMinutes + " min contact, " + daysSinceContact + " days ago, "
                      + (woreMask ? "with mask" : "no mask");
            return "Exposure: " + contact + " | Symptoms: "
                    + (symptoms.isEmpty() ? "none" : symptoms);
        }
    }

    private static final int TOTAL_THRESHOLD = 7;
    private static final int MIN_SYMPTOM_SCORE = 2;

    private final Random random = new Random();
    private boolean infected = false; // notify the others only once

    public HealthData generateData() {
        int minutes = random.nextBoolean() ? 0 : 1 + random.nextInt(120);
        int days = random.nextInt(15); // 0 to 14
        boolean mask = random.nextBoolean();
        Set<Symptom> symptoms = EnumSet.noneOf(Symptom.class);
        for (Symptom s : Symptom.values()) {
            if (random.nextDouble() < s.chance) symptoms.add(s);
        }
        return new HealthData(minutes, days, mask, symptoms);
    }

    public int exposureScore(HealthData data) {
        if (data.contactMinutes == 0) return 0;
        int score = 0;
        if (data.contactMinutes >= 60) score += 3;
        else if (data.contactMinutes >= 15) score += 2;
        if (!data.woreMask) score += 1;
        if (data.daysSinceContact >= 2 && data.daysSinceContact <= 10) score += 1;
        return score;
    }

    public int symptomScore(HealthData data) {
        int score = 0;
        for (Symptom s : data.symptoms) score += s.weight;
        return score;
    }

    /** The heuristic: enough total score AND at least some symptoms. */
    public boolean isPotentiallyInfected(HealthData data) {
        int symptoms = symptomScore(data);
        return symptoms >= MIN_SYMPTOM_SCORE
                && exposureScore(data) + symptoms >= TOTAL_THRESHOLD;
    }

    /** What the GUI shows after a check. */
    public static class Result {
        public final boolean potentiallyInfected;
        public final String report;

        Result(boolean potentiallyInfected, String report) {
            this.potentiallyInfected = potentiallyInfected;
            this.report = report;
        }
    }

    /** Generate data, decide, and notify the other participants through RMI. */
    public synchronized Result checkAndNotify(Participant participant) {
        if (infected) {
            return new Result(true, "You were already reported as potentially infected.");
        }
        HealthData data = generateData();
        int exposure = exposureScore(data);
        int symptoms = symptomScore(data);
        String report = data + "\nScore: exposure " + exposure + " + symptoms " + symptoms
                + " = " + (exposure + symptoms) + " (threshold " + TOTAL_THRESHOLD + ")";

        if (!isPotentiallyInfected(data)) {
            return new Result(false, report + "\nResult: not infected. No notification sent.");
        }
        participant.broadcast("COVID ALERT: I am potentially infected. Symptoms: "
                + data.symptoms);
        infected = true;
        return new Result(true, report + "\nResult: potentially infected. Others were notified.");
    }
}
