package sigmapc.model;

/** Catatan reservasi stok komponen untuk pelanggan tertentu. */
public record Reservation(String id, String componentId, int qty, String customer) {}
