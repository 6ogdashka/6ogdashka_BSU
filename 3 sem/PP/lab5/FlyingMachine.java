import java.text.SimpleDateFormat;
import java.util.Date;

public abstract class FlyingMachine {
    private static final SimpleDateFormat SDF = new SimpleDateFormat("MM.yyyy");

    static {
        SDF.setLenient(false);
    }

    private final String id;
    private final String modelCode;
    private final String modelName;
    private final Date releaseDate;
    private final double price;
    private final double maxWeight;
    private final String manual;

    public FlyingMachine(String id, String modelCode, String modelName, Date releaseDate,
                         double price, double maxWeight, String manual) {
        this.id = id;
        this.modelCode = modelCode;
        this.modelName = modelName;
        this.releaseDate = releaseDate;
        this.price = price;
        this.maxWeight = maxWeight;
        this.manual = manual == null ? "" : manual;
    }

    public FlyingMachine(String id, String modelCode, String modelName, Date releaseDate,
                         double price, double maxWeight) {
        this(id, modelCode, modelName, releaseDate, price, maxWeight, "");
    }

    public String getId() { return id; }

    public String getModelCode() { return modelCode; }

    public String getModelName() { return modelName; }

    public Date getReleaseDate() { return releaseDate; }

    public double getPrice() { return price; }

    public double getMaxWeight() { return maxWeight; }

    public String getManual() { return manual; }

    public abstract String getSpecificInfo();

    @Override
    public String toString() {
        String date = releaseDate == null ? "" : SDF.format(releaseDate);
        return id + ";" + modelCode + ";" + modelName + ";" + date + ";"
                + price + ";" + maxWeight + ";" + manual;
    }
}
