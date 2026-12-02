import java.util.Date;

public class HangGlider extends FlyingMachine {
    private final double sailArea;
    private final String frameMaterial;

    public HangGlider(String id, String modelCode, String modelName, Date releaseDate,
                      double price, double maxWeight, String manual, double sailArea, String frameMaterial) {
        super(id, modelCode, modelName, releaseDate, price, maxWeight, manual);
        this.sailArea = sailArea;
        this.frameMaterial = frameMaterial;
    }

    public HangGlider(String id, String modelCode, String modelName, Date releaseDate,
                      double price, double maxWeight, double sailArea, String frameMaterial) {
        this(id, modelCode, modelName, releaseDate, price, maxWeight, "", sailArea, frameMaterial);
    }

    public double getSailArea() { return sailArea; }

    public String getFrameMaterial() { return frameMaterial; }

    @Override
    public String getSpecificInfo() {
        return "Дельтоплан [Площадь крыла: " + sailArea + ", Материал: " + frameMaterial + "]";
    }

    @Override
    public String toString() {
        return "HangGlider;" + super.toString() + ";" + sailArea + ";" + frameMaterial;
    }
}
