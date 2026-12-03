import org.junit.After;
import org.junit.Test;

import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class DatabaseTest {

    @After
    public void tearDown() {
        Database.getInstance().getStorage().clear();
    }

    @Test
    public void shouldReturnSameInstance() {
        assertSame(Database.getInstance(), Database.getInstance());
    }

    @Test
    public void shouldShareSingleStorage() {
        Database.getInstance().getStorage().add(new HangGlider("HG-1", "D", "Стриж",
                new Date(1_700_000_000_000L), 1, 1, "", 1, "Сталь"));

        assertEquals(1, Database.getInstance().getStorage().getList().size());
    }

    @Test
    public void shouldUseDefaultDataFile() {
        assertEquals("data.txt", Database.getInstance().getDataFile());
    }
}
