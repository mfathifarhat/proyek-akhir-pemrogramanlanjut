% FILE INI DIBUAT OTOMATIS OLEH JAVA (InventoryService.exportFacts). JANGAN DIEDIT MANUAL.
:- dynamic cpu/4, cpu_supported_ram/2, motherboard/4, ram/4, psu/3, stock/2, price/2, direct_substitute/2, assembly_fee/1.
:- discontiguous cpu/4, cpu_supported_ram/2, motherboard/4, ram/4, psu/3, stock/2, price/2, direct_substitute/2.

assembly_fee(250000).

cpu('c001', 'Intel Core i5-12400', 'LGA1700', 65).
cpu_supported_ram('c001', 'DDR4').
stock('c001', 5).
price('c001', 2200000).
cpu('c004', 'AMD Ryzen 5 5600', 'AM4', 65).
cpu_supported_ram('c004', 'DDR4').
stock('c004', 0).
price('c004', 1850000).
cpu('c006', 'Intel Core i5-13400F', 'LGA1700', 65).
cpu_supported_ram('c006', 'DDR4').
cpu_supported_ram('c006', 'DDR5').
stock('c006', 2).
price('c006', 2800000).
cpu('c007', 'Intel Core i3-12100F', 'LGA1700', 58).
cpu_supported_ram('c007', 'DDR4').
stock('c007', 4).
price('c007', 1450000).
motherboard('c101', 'MSI PRO B660M-A', 'LGA1700', 'DDR4').
stock('c101', 0).
price('c101', 1750000).
motherboard('c102', 'ASRock H610M-HVS', 'LGA1700', 'DDR4').
stock('c102', 5).
price('c102', 1150000).
motherboard('c103', 'ASUS Prime B550M-K', 'AM4', 'DDR4').
stock('c103', 3).
price('c103', 1400000).
ram('c201', 'Corsair Vengeance 16GB', 'DDR4', 3200).
stock('c201', 5).
price('c201', 650000).
ram('c202', 'Kingston Fury 8GB', 'DDR4', 3200).
stock('c202', 8).
price('c202', 350000).
ram('c203', 'Team Elite 16GB', 'DDR5', 4800).
stock('c203', 4).
price('c203', 950000).
psu('c301', 'Generic 200W', 200).
stock('c301', 10).
price('c301', 250000).
psu('c302', 'Corsair CV550', 550).
stock('c302', 3).
price('c302', 750000).
psu('c303', 'FSP HV PRO 450W', 450).
stock('c303', 5).
price('c303', 550000).

direct_substitute('c004', 'c006').
direct_substitute('c006', 'c001').
direct_substitute('c001', 'c004').
