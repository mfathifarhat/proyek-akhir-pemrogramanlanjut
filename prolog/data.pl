% Penyimpanan lengkap SIGMA-PC (dikelola oleh Java DataStore)
cpu('c001', 'Intel Core i5-12400', 'LGA1700', 65).
cpu_supported_ram('c001', 'DDR4').
cpu_supported_ram('c001', 'DDR5').
buy_price('c001', 2100000).
sell_price('c001', 2500000).
qty('c001', 0, 3, 2).
min_stock('c001', 2).
cpu('c002', 'AMD Ryzen 5 5600', 'AM4', 65).
cpu_supported_ram('c002', 'DDR4').
buy_price('c002', 1750000).
sell_price('c002', 2100000).
qty('c002', 3, 0, 2).
min_stock('c002', 2).
cpu('c003', 'Intel Core i3-12100', 'LGA1700', 60).
cpu_supported_ram('c003', 'DDR4').
cpu_supported_ram('c003', 'DDR5').
buy_price('c003', 1400000).
sell_price('c003', 1700000).
qty('c003', 5, 0, 0).
min_stock('c003', 2).
cpu('c004', 'AMD Ryzen 5 5500', 'AM4', 65).
cpu_supported_ram('c004', 'DDR4').
buy_price('c004', 1300000).
sell_price('c004', 1600000).
qty('c004', 0, 0, 3).
min_stock('c004', 2).
motherboard('m001', 'MSI PRO B660M-A', 'LGA1700', 'DDR4').
buy_price('m001', 1600000).
sell_price('m001', 1950000).
qty('m001', 3, 0, 1).
min_stock('m001', 2).
motherboard('m002', 'ASUS Prime B550M-K', 'AM4', 'DDR4').
buy_price('m002', 1250000).
sell_price('m002', 1550000).
qty('m002', 2, 0, 1).
min_stock('m002', 2).
ram('r001', 'Corsair Vengeance 8GB', 'DDR4', 3200).
buy_price('r001', 380000).
sell_price('r001', 500000).
qty('r001', 6, 0, 2).
min_stock('r001', 3).
ram('r002', 'Kingston Fury 16GB', 'DDR4', 3200).
buy_price('r002', 650000).
sell_price('r002', 820000).
qty('r002', 4, 0, 1).
min_stock('r002', 2).
psu('p001', 'Corsair CV550', 550).
buy_price('p001', 680000).
sell_price('p001', 850000).
qty('p001', 4, 0, 1).
min_stock('p001', 2).
psu('p002', 'DeepCool PF450', 450).
buy_price('p002', 480000).
sell_price('p002', 620000).
qty('p002', 5, 0, 0).
min_stock('p002', 2).
psu('p003', 'Generic 200W', 200).
buy_price('p003', 150000).
sell_price('p003', 220000).
qty('p003', 2, 0, 0).
min_stock('p003', 1).
motherboard('m003', 'Socket AM5', 'AM4', 'DDR4').
buy_price('m003', 600000).
sell_price('m003', 800000).
qty('m003', 5, 0, 0).
min_stock('m003', 3).
reservation('res001', 'c001', 3, 'Farhat').
direct_substitute('c004', 'c002').
direct_substitute('c004', 'c001').
direct_substitute('c002', 'c004').
direct_substitute('c002', 'c003').
direct_substitute('c001', 'c003').
assembly_fee(250000).
user('admin', 'password', 'admin').
user('sales', 'password', 'sales').
