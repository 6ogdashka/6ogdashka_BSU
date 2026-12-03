import java.util.Date;

/** Конкретный строитель мотоплана (паттерн Builder). */
public class MotorGliderBuilder extends FlyingMachineBuilder {
    private double enginePower;
    private double fuelCapacity;

    @Override
    public MotorGliderBuilder id(String id) {
        this.id = id;
        return this;
    }

    @Override
    public MotorGliderBuilder modelCode(String modelCode) {
        this.modelCode = modelCode;
        return this;
    }

    @Override
    public MotorGliderBuilder modelName(String modelName) {
        this.modelName = modelName;
        return this;
    }

    @Override
    public MotorGliderBuilder releaseDate(Date releaseDate) {
        this.releaseDate = releaseDate;
        return this;
    }

    @Override
    public MotorGliderBuilder price(double price) {
        this.price = price;
        return this;
    }

    @Override
    public MotorGliderBuilder maxWeight(double maxWeight) {
        this.maxWeight = maxWeight;
        return this;
    }

    @Override
    public MotorGliderBuilder manual(String manual) {
        this.manual = manual == null ? "" : manual;
        return this;
    }

    public MotorGliderBuilder enginePower(double enginePower) {
        this.enginePower = enginePower;
        return this;
    }

    public MotorGliderBuilder fuelCapacity(double fuelCapacity) {
        this.fuelCapacity = fuelCapacity;
        return this;
    }

    @Override
    public FlyingMachine build() {
        return new MotorGlider(id, modelCode, modelName, releaseDate, price, maxWeight,
                manual, enginePower, fuelCapacity);
    }
}
