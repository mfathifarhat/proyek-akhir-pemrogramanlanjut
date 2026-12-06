% Knowledge Base SIGMA-PC (SWI-Prolog)
% Hanya dimuat bersama prolog/facts.pl hasil ekspor Java.

% R1: Mengecek kompatibilitas CPU, Motherboard, RAM, dan PSU
valid_build(Cpu, Mobo, Ram, Psu) :-
    cpu(Cpu, _, Socket, Tdp),
    motherboard(Mobo, _, Socket, RamType),
    cpu_supported_ram(Cpu, RamType),
    ram(Ram, _, RamType, _),
    psu(Psu, _, Watt),
    Watt >= Tdp + 150.

% R2: Menjelaskan alasan penolakan apabila kombinasi komponen tidak kompatibel
build_issue(Cpu, Mobo, _Ram, _Psu, 'Socket CPU dan motherboard tidak cocok') :-
    cpu(Cpu, _, CpuSocket, _),
    motherboard(Mobo, _, MoboSocket, _),
    CpuSocket \= MoboSocket.
build_issue(Cpu, Mobo, _Ram, _Psu, 'Tipe RAM motherboard tidak didukung oleh CPU') :-
    cpu(Cpu, _, _, _),
    motherboard(Mobo, _, _, MoboRamType),
    \+ cpu_supported_ram(Cpu, MoboRamType).
build_issue(_Cpu, Mobo, Ram, _Psu, 'Tipe RAM tidak cocok dengan motherboard') :-
    motherboard(Mobo, _, _, MoboRamType),
    ram(Ram, _, RamType, _),
    MoboRamType \= RamType.
build_issue(Cpu, _Mobo, _Ram, Psu, 'Daya PSU kurang dari kebutuhan (TDP CPU + 150W cadangan)') :-
    cpu(Cpu, _, _, Tdp),
    psu(Psu, _, Watt),
    MinWatt is Tdp + 150,
    Watt < MinWatt.

% R3: Mencari rakitan valid yang stoknya tersedia dan total harga + biaya rakit <= Budget
affordable_build(Budget, Cpu, Mobo, Ram, Psu) :-
    valid_build(Cpu, Mobo, Ram, Psu),
    stock(Cpu, QC), QC > 0,
    stock(Mobo, QM), QM > 0,
    stock(Ram, QR), QR > 0,
    stock(Psu, QP), QP > 0,
    price(Cpu, PC),
    price(Mobo, PM),
    price(Ram, PR),
    price(Psu, PP),
    assembly_fee(Fee),
    Total is PC + PM + PR + PP + Fee,
    Total =< Budget.

% Rekursi: Penelusuran komponen pengganti yang masih memiliki stok dengan pencegahan siklus
substitute(Awal, Pengganti) :-
    substitute(Awal, Pengganti, [Awal]).

substitute(Awal, Pengganti, _) :-
    direct_substitute(Awal, Pengganti),
    stock(Pengganti, Q),
    Q > 0.

substitute(Awal, Pengganti, Visited) :-
    direct_substitute(Awal, Sementara),
    \+ member(Sementara, Visited),
    substitute(Sementara, Pengganti, [Sementara|Visited]).
