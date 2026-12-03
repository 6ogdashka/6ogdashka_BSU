import java.util.Date;

public class MotorGlider extends FlyingMachine {
    private final double enginePower;
    private final double fuelCapacity;

    public MotorGlider(String id, String modelCode, String modelName, Date releaseDate,
                       double price, double maxWeight, String manual, double enginePower, double fuelCapacity) {
        super(id, modelCode, modelName, releaseDate, price, maxWeight, manual);
        this.enginePower = enginePower;
        this.fuelCapacity = fuelCapacity;
    }

    public MotorGlider(String id, String modelCode, String modelName, Date releaseDate,
                       double price, double maxWeight, double enginePower, double fuelCapacity) {
        this(id, modelCode, modelName, releaseDate, price, maxWeight, "", enginePower, fuelCapacity);
    }

    public double getEnginePower() { return enginePower; }

    public double getFuelCapacity() { return fuelCapacity; }

    @Override
    public String getSpecificInfo() {
        return "Мотоплан [Мощность двигателя: " + enginePower + ", Бак: " + fuelCapacity + "]";
    }

    @Override
    public String toString() {
        return "MotorGlider;" + super.toString() + ";" + enginePower + ";" + fuelCapacity;
    }
}
