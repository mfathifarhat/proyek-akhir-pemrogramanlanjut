package sigmapc.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import sigmapc.exception.InvalidInputException;
import sigmapc.model.Component;

/** Menjalankan query SWI-Prolog melalui ProcessBuilder terhadap knowledge_base.pl dan facts.pl. */
public class PrologBridge {
    private static final int TIMEOUT_SECONDS = 10;

    private final Path kbPath;
    private final Path factsPath;

    public PrologBridge(Path kbPath, Path factsPath) {
        this.kbPath = kbPath;
        this.factsPath = factsPath;
    }

    public List<String> checkBuildIssues(String cpuId, String moboId, String ramId, String psuId)
            throws InvalidInputException {
        Component.validateText(cpuId, "ID CPU");
        Component.validateText(moboId, "ID Motherboard");
        Component.validateText(ramId, "ID RAM");
        Component.validateText(psuId, "ID PSU");

        String goal = String.format(
                "(valid_build('%s','%s','%s','%s') -> writeln('OK') ; forall(build_issue('%s','%s','%s','%s',A), writeln(A)))",
                cpuId, moboId, ramId, psuId, cpuId, moboId, ramId, psuId);

        List<String> lines = runSwipl(goal);
        if (lines.size() == 1 && "OK".equals(lines.get(0))) {
            return List.of();
        }
        if (lines.isEmpty()) {
            return List.of("Kombinasi tidak valid atau salah satu ID komponen tidak ditemukan di fakta Prolog.");
        }
        return lines;
    }

    public List<String[]> findAffordableBuilds(long budget) throws InvalidInputException {
        if (budget <= 0) {
            throw new InvalidInputException("Budget harus lebih dari 0.");
        }
        String goal = String.format(
                "forall(affordable_build(%d, C, M, R, P), format('~w|~w|~w|~w~n', [C, M, R, P]))",
                budget);
        List<String> lines = runSwipl(goal);
        List<String[]> results = new ArrayList<>();
        for (String line : lines) {
            String[] parts = line.split("\\|");
            if (parts.length == 4) {
                results.add(parts);
            }
        }
        return results;
    }

    public List<String> findSubstitutes(String componentId) throws InvalidInputException {
        Component.validateText(componentId, "ID komponen");
        String goal = String.format(
                "findall(X, substitute('%s', X), L), list_to_set(L, U), forall(member(S, U), writeln(S))",
                componentId);
        return runSwipl(goal);
    }

    private List<String> runSwipl(String goal) throws InvalidInputException {
        ProcessBuilder pb = new ProcessBuilder(
                "swipl",
                "-q",
                "-s", kbPath.toString(),
                "-s", factsPath.toString(),
                "-g", goal,
                "-t", "halt");

        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            throw new InvalidInputException(
                    "SWI-Prolog (swipl) tidak ditemukan di PATH. Pastikan SWI-Prolog sudah terinstal.");
        }

        List<String> output = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    output.add(trimmed);
                }
            }
            boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new InvalidInputException("Eksekusi Prolog melebihi batas waktu (" + TIMEOUT_SECONDS + " detik).");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InvalidInputException("Eksekusi Prolog terhenti.");
        } catch (IOException e) {
            throw new InvalidInputException("Gagal membaca keluaran SWI-Prolog: " + e.getMessage());
        }
        return output;
    }
}
