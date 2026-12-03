import java.util.Date;

/** Конкретный строитель дельтоплана (паттерн Builder). */
public class HangGliderBuilder extends FlyingMachineBuilder {
    private double sailArea;
    private String frameMaterial;

    @Override
    public HangGliderBuilder id(String id) {
        this.id = id;
        return this;
    }

    @Override
    public HangGliderBuilder modelCode(String modelCode) {
        this.modelCode = modelCode;
        return this;
    }

    @Override
    public HangGliderBuilder modelName(String modelName) {
        this.modelName = modelName;
        return this;
    }

    @Override
    public HangGliderBuilder releaseDate(Date releaseDate) {
        this.releaseDate = releaseDate;
        return this;
    }

    @Override
    public HangGliderBuilder price(double price) {
        this.price = price;
        return this;
    }

    @Override
    public HangGliderBuilder maxWeight(double maxWeight) {
        this.maxWeight = maxWeight;
        return this;
    }

    @Override
    public HangGliderBuilder manual(String manual) {
        this.manual = manual == null ? "" : manual;
        return this;
    }

    public HangGliderBuilder sailArea(double sailArea) {
        this.sailArea = sailArea;
        return this;
    }

    public HangGliderBuilder frameMaterial(String frameMaterial) {
        this.frameMaterial = frameMaterial;
        return this;
    }

    @Override
    public FlyingMachine build() {
        return new HangGlider(id, modelCode, modelName, releaseDate, price, maxWeight,
                manual, sailArea, frameMaterial);
    }
}
