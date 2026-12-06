package sigmapc;

import java.io.IOException;
import java.nio.file.Path;
import sigmapc.cli.ConsoleUI;
import sigmapc.service.DataStore;
import sigmapc.service.InventoryService;
import sigmapc.service.PrologBridge;
import sigmapc.service.ReportService;

/** Titik masuk utama aplikasi terminal SIGMA-PC. */
public class Main {
    public static void main(String[] args) {
        Path dataPath = Path.of("prolog", "data.pl");
        Path factsPath = Path.of("prolog", "facts.pl");
        Path kbPath = Path.of("prolog", "knowledge_base.pl");

        DataStore dataStore = new DataStore(dataPath);
        try {
            DataStore.LoadedData loaded = dataStore.load();
            InventoryService inventory = new InventoryService(dataStore, loaded);
            ReportService reportService = new ReportService(inventory);
            PrologBridge prologBridge = new PrologBridge(kbPath, factsPath);
            new ConsoleUI(inventory, reportService, prologBridge, factsPath).start();
        } catch (IOException e) {
            System.err.println("Gagal memulai aplikasi: " + e.getMessage());
        }
    }
}
