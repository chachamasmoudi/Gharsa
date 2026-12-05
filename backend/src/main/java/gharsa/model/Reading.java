package gharsa.model;

public record Reading(long id, String sensorType, double value, String unit, String measuredAt) {}