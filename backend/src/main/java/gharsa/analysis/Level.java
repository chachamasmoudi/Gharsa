package gharsa.analysis;

/** Niveau d'état d'un capteur ou d'une parcelle. L'ordre compte : INSUFFICIENT_DATA < HEALTHY < WARNING < CRITICAL. */
public enum Level {
    INSUFFICIENT_DATA, HEALTHY, WARNING, CRITICAL
}