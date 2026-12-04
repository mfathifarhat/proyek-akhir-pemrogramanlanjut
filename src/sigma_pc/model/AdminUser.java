package sigma_pc.model;

import java.util.Arrays;
import java.util.List;

public class AdminUser extends User {
    public AdminUser(String username, String password, String displayName) {
        super(username, password, displayName);
    }

    @Override public boolean canEditBuyPrice() { return true; }

    @Override public String getRole() { return "Admin Gudang"; }

    @Override
    public List<String> getMenu() {
        return Arrays.asList(TAB_INVENTORY, TAB_REPORT);
    }
}
