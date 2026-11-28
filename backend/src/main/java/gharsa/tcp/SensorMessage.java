package gharsa.tcp;

public record SensorMessage(Long plotId, String sensorType, Double value, String unit, String timestamp) {}