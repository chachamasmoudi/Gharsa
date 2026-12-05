package gharsa.messaging;

public record ReadingEvent(long plotId, String sensorType, double value, String unit, String measuredAt) {}