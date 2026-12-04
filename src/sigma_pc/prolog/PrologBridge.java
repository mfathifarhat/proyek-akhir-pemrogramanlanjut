package sigma_pc.prolog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import sigma_pc.exception.PrologException;
import sigma_pc.model.Component;
import sigma_pc.service.InventoryService;

/**
 * Jembatan Java -> Prolog. Alurnya selalu sama:
 * 1) ekspor stok/harga terbaru ke prolog/facts.pl, 2) jalankan swipl dengan rules.pl, 3) baca hasil dari output.
 * Setiap baris hasil diawali "R:" supaya mudah dipisahkan dari pesan lain milik swipl.
 */
public class PrologBridge {
    private final Path prologDir;
    private final InventoryService inventory;
    private final String swiplCommand;

    public PrologBridge(Path prologDir, InventoryService inventory, String swiplCommand) {
        this.prologDir = prologDir;
        this.inventory = inventory;
        this.swiplCommand = swiplCommand;
    }

    /** P1: valid_build/4 */
    public boolean isValidBuild(String cpu, String mobo, String ram, String psu) {
        String goal = "(valid_build(" + atom(cpu) + "," + atom(mobo) + "," + atom(ram) + "," + atom(psu) + ")"
                + " -> format('R:true~n') ; format('R:false~n'))";
        List<String> out = run(goal);
        return !out.isEmpty() && out.get(0).equals("true");
    }

    /** P2: build_issue/5 (semua alasan penolakan). */
    public List<String> buildIssues(String cpu, String mobo, String ram, String psu) {
        return run("forall(build_issue(" + atom(cpu) + "," + atom(mobo) + "," + atom(ram) + "," + atom(psu)
                + ",A), format('R:~w~n',[A]))");
    }

    /** P3: affordable_build/5, setiap hasil berisi [cpu, mobo, ram, psu] dengan ID huruf besar. */
    public List<List<String>> affordableBuilds(long budget) {
        List<String> out = run("forall(affordable_build(" + budget + ",C,M,R,P), format('R:~w|~w|~w|~w~n',[C,M,R,P]))");
        List<List<String>> result = new ArrayList<>();
        for (String line : out) {
            List<String> ids = new ArrayList<>();
            for (String id : line.split("\\|")) ids.add(id.toUpperCase());
            if (ids.size() == 4) result.add(ids);
        }
        return result;
    }

    /** P4: substitute/2 (pengganti langsung dan bertingkat, tanpa duplikat). */
    public List<String> substitutes(String componentId) {
        List<String> out = run("forall(substitute(" + atom(componentId) + ",X), format('R:~w~n',[X]))");
        Set<String> unique = new LinkedHashSet<>();
        for (String id : out) unique.add(id.toUpperCase());
        return new ArrayList<>(unique);
    }

    // ---------- internal ----------
    /** ID divalidasi dulu (hanya huruf/angka) lalu dijadikan huruf kecil, sehingga aman dari injeksi query. */
    private String atom(String id) {
        return Component.normalizeId(id).toLowerCase();
    }

    private List<String> run(String goal) {
        inventory.exportFacts(prologDir.resolve("facts.pl"));
        List<String> command = Arrays.asList(swiplCommand, "-q", "-g", goal, "-t", "halt", "rules.pl");
        try {
            Process p = new ProcessBuilder(command)
                    .directory(prologDir.toFile())
                    .redirectErrorStream(true)
                    .start();
            List<String> results = new ArrayList<>();
            StringBuilder errors = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (line.startsWith("R:")) results.add(line.substring(2).trim());
                    else if (line.startsWith("ERROR") || line.startsWith("Warning")) errors.append(line).append('\n');
                }
            }
            if (!p.waitFor(15, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                throw new PrologException("Prolog tidak merespons (timeout 15 detik)");
            }
            if (errors.toString().contains("ERROR")) {
                throw new PrologException("Prolog melaporkan kesalahan:\n" + errors);
            }
            return results;
        } catch (IOException e) {
            throw new PrologException("SWI-Prolog tidak ditemukan (perintah '" + swiplCommand + "'). "
                    + "Instal SWI-Prolog dan pastikan 'swipl' ada di PATH, atau jalankan dengan -Dswipl=<path swipl>.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PrologException("Proses Prolog terputus");
        }
    }
}
