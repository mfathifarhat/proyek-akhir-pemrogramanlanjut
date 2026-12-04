package sigma_pc.service;

import java.util.Arrays;
import sigma_pc.model.*;

/** Data contoh. ID, nama, dan relasi sama dengan facts.pl awal kelompok. */
public final class SeedData {
    private SeedData() {}

    public static void load(InventoryService inv, AuthService auth) {
        User admin = new AdminUser("admin", "admin123", "Admin Gudang");
        auth.register(admin);
        auth.register(new TeknisiUser("teknisi", "teknisi123", "Teknisi Rakit"));

        // CPU: id, nama, harga beli, harga jual, stok, stok min, socket, TDP, RAM didukung
        inv.addComponent(admin, new CpuComponent("C001", "Intel Core i5-12400", 2000000, 2200000, 5, 2, "LGA1700", 65, Arrays.asList("DDR4")));
        inv.addComponent(admin, new CpuComponent("C004", "AMD Ryzen 5 5600", 1650000, 1850000, 0, 2, "AM4", 65, Arrays.asList("DDR4")));
        inv.addComponent(admin, new CpuComponent("C006", "Intel Core i5-13400F", 2500000, 2800000, 3, 2, "LGA1700", 65, Arrays.asList("DDR4", "DDR5")));
        inv.addComponent(admin, new CpuComponent("C007", "Intel Core i3-12100F", 1250000, 1450000, 4, 2, "LGA1700", 58, Arrays.asList("DDR4")));
        // Motherboard (C101 sengaja stok 1 agar cocok dengan skenario Java di LKM)
        inv.addComponent(admin, new MotherboardComponent("C101", "MSI PRO B660M-A", 1550000, 1750000, 1, 2, "LGA1700", "DDR4"));
        inv.addComponent(admin, new MotherboardComponent("C102", "ASRock H610M-HVS", 1000000, 1150000, 5, 2, "LGA1700", "DDR4"));
        inv.addComponent(admin, new MotherboardComponent("C103", "ASUS Prime B550M-K", 1250000, 1400000, 3, 2, "AM4", "DDR4"));
        // RAM
        inv.addComponent(admin, new RamComponent("C201", "Corsair Vengeance 16GB", 550000, 650000, 6, 3, "DDR4", 16, 3200));
        inv.addComponent(admin, new RamComponent("C202", "Kingston Fury 8GB", 300000, 350000, 8, 3, "DDR4", 8, 3200));
        inv.addComponent(admin, new RamComponent("C203", "Team Elite 16GB", 800000, 950000, 4, 3, "DDR5", 16, 4800));
        // PSU (C301 sengaja kecil untuk tes gagal daya)
        inv.addComponent(admin, new PsuComponent("C301", "Generic 200W", 200000, 250000, 10, 3, 200));
        inv.addComponent(admin, new PsuComponent("C302", "Corsair CV550", 650000, 750000, 4, 2, 550));
        inv.addComponent(admin, new PsuComponent("C303", "FSP HV PRO 450W", 470000, 550000, 5, 2, 450));

        // Rantai pengganti + siklus balik (menguji Visited list di Prolog)
        inv.addSubstitute(admin, "C004", "C006");
        inv.addSubstitute(admin, "C006", "C001");
        inv.addSubstitute(admin, "C001", "C004");
    }
}
