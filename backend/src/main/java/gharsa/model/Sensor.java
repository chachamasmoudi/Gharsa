package gharsa.model;

public record Sensor(long id, long plotId, String sensorType, String unit, boolean active) {}