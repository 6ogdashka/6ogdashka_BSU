import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EquipmentStorage {
    private final List<FlyingMachine> list = new ArrayList<>();
    private final Map<String, FlyingMachine> map = new HashMap<>();

    public void add(FlyingMachine machine) {
        if (machine == null || machine.getId() == null) {
            return;
        }
        FlyingMachine old = map.put(machine.getId(), machine);
        if (old != null) {
            list.remove(old);
        }
        list.add(machine);
    }

    public void remove(String id) {
        FlyingMachine machine = map.remove(id);
        if (machine != null) {
            list.remove(machine);
        }
    }

    public List<FlyingMachine> getList() { return list; }

    public Map<String, FlyingMachine> getMap() { return map; }

    public void clear() {
        list.clear();
        map.clear();
    }

    public void sortByPrice() {
        list.sort(Comparator.comparingDouble(FlyingMachine::getPrice));
    }

    public void sortByModelName() {
        list.sort(Comparator.comparing(FlyingMachine::getModelName));
    }
}
