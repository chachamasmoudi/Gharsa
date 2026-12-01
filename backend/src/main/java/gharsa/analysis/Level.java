package gharsa.analysis;

/** Niveau d'état d'un capteur ou d'une parcelle. L'ordre compte : HEALTHY < WARNING < CRITICAL. */
public enum Level {
    HEALTHY, WARNING, CRITICAL
}