import java.util.Date;

/**
 * Абстрактный строитель сложного объекта FlyingMachine (паттерн Builder).
 * Все этапы сборки объявлены абстрактно, конкретные строители их реализуют.
 */
public abstract class FlyingMachineBuilder {
    protected String id;
    protected String modelCode;
    protected String modelName;
    protected Date releaseDate;
    protected double price;
    protected double maxWeight;
    protected String manual = "";

    public abstract FlyingMachineBuilder id(String id);

    public abstract FlyingMachineBuilder modelCode(String modelCode);

    public abstract FlyingMachineBuilder modelName(String modelName);

    public abstract FlyingMachineBuilder releaseDate(Date releaseDate);

    public abstract FlyingMachineBuilder price(double price);

    public abstract FlyingMachineBuilder maxWeight(double maxWeight);

    public abstract FlyingMachineBuilder manual(String manual);

    public abstract FlyingMachine build();
}
