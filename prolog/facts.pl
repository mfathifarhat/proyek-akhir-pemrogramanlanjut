% Fakta Prolog diekspor otomatis oleh Java (jangan diedit manual)
:- discontiguous cpu/4, cpu_supported_ram/2, motherboard/4, ram/4, psu/3, price/2, stock/2, direct_substitute/2.
cpu('c001', 'Intel Core i5-12400', 'LGA1700', 65).
cpu_supported_ram('c001', 'DDR4').
cpu_supported_ram('c001', 'DDR5').
price('c001', 2500000).
stock('c001', 0).
cpu('c002', 'AMD Ryzen 5 5600', 'AM4', 65).
cpu_supported_ram('c002', 'DDR4').
price('c002', 2100000).
stock('c002', 3).
cpu('c003', 'Intel Core i3-12100', 'LGA1700', 60).
cpu_supported_ram('c003', 'DDR4').
cpu_supported_ram('c003', 'DDR5').
price('c003', 1700000).
stock('c003', 5).
cpu('c004', 'AMD Ryzen 5 5500', 'AM4', 65).
cpu_supported_ram('c004', 'DDR4').
price('c004', 1600000).
stock('c004', 0).
motherboard('m001', 'MSI PRO B660M-A', 'LGA1700', 'DDR4').
price('m001', 1950000).
stock('m001', 3).
motherboard('m002', 'ASUS Prime B550M-K', 'AM4', 'DDR4').
price('m002', 1550000).
stock('m002', 2).
ram('r001', 'Corsair Vengeance 8GB', 'DDR4', 3200).
price('r001', 500000).
stock('r001', 6).
ram('r002', 'Kingston Fury 16GB', 'DDR4', 3200).
price('r002', 820000).
stock('r002', 4).
psu('p001', 'Corsair CV550', 550).
price('p001', 850000).
stock('p001', 4).
psu('p002', 'DeepCool PF450', 450).
price('p002', 620000).
stock('p002', 5).
psu('p003', 'Generic 200W', 200).
price('p003', 220000).
stock('p003', 2).
motherboard('m003', 'Socket AM5', 'AM4', 'DDR4').
price('m003', 800000).
stock('m003', 5).
direct_substitute('c004', 'c002').
direct_substitute('c004', 'c001').
direct_substitute('c002', 'c004').
direct_substitute('c002', 'c003').
direct_substitute('c001', 'c003').
assembly_fee(250000).
