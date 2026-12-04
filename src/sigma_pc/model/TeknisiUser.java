package sigma_pc.model;

import java.util.Arrays;
import java.util.List;

public class TeknisiUser extends User {
    public TeknisiUser(String username, String password, String displayName) {
        super(username, password, displayName);
    }

    @Override public boolean canEditBuyPrice() { return false; }

    @Override public String getRole() { return "Teknisi Rakit"; }

    @Override
    public List<String> getMenu() {
        return Arrays.asList(TAB_INVENTORY, TAB_ASSEMBLY, TAB_RESERVATION);
    }
}
