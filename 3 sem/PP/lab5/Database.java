/**
 * Singleton: единая точка подключения к «базе данных» — общему хранилищу
 * объектов и файлу данных. Идиома Holder даёт ленивую и потокобезопасную
 * инициализацию единственного экземпляра.
 */
public final class Database {
    private static final String DEFAULT_DATA_FILE = "data.txt";

    private static final class Holder {
        private static final Database INSTANCE = new Database();
    }

    private final EquipmentStorage storage = new EquipmentStorage();
    private String dataFile = DEFAULT_DATA_FILE;

    private Database() {
    }

    public static Database getInstance() {
        return Holder.INSTANCE;
    }

    public EquipmentStorage getStorage() {
        return storage;
    }

    public String getDataFile() {
        return dataFile;
    }

    public void setDataFile(String dataFile) {
        if (dataFile != null && !dataFile.isBlank()) {
            this.dataFile = dataFile;
        }
    }
}
