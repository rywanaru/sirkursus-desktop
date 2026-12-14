package model;

import java.sql.Date;

public class Kehadiran {
    public static final String[] STATUS = {"HADIR", "IZIN", "SAKIT", "ALPA"};

    private int idKehadiran;
    private int idPendaftaran;
    private int pertemuan;
    private Date tanggal;
    private String status;
    private String keterangan;
    private String nim;
    private String namaPeserta;
    private String namaKelas;

    public int getIdKehadiran() { return idKehadiran; }
    public void setIdKehadiran(int idKehadiran) { this.idKehadiran = idKehadiran; }
    public int getIdPendaftaran() { return idPendaftaran; }
    public void setIdPendaftaran(int idPendaftaran) {
        if (idPendaftaran <= 0) throw new IllegalArgumentException("Peserta/Pendaftaran wajib dipilih");
        this.idPendaftaran = idPendaftaran;
    }
    public int getPertemuan() { return pertemuan; }
    public void setPertemuan(int pertemuan) {
        if (pertemuan <= 0) throw new IllegalArgumentException("Pertemuan harus lebih dari 0");
        this.pertemuan = pertemuan;
    }
    public Date getTanggal() { return tanggal; }
    public void setTanggal(Date tanggal) {
        if (tanggal == null) throw new IllegalArgumentException("Tanggal wajib diisi");
        this.tanggal = tanggal;
    }
    public String getStatus() { return status; }
    public void setStatus(String status) {
        String value = status == null ? "" : status.trim().toUpperCase();
        boolean ok = false;
        for (String s : STATUS) if (s.equals(value)) ok = true;
        if (!ok) throw new IllegalArgumentException("Status kehadiran tidak valid");
        this.status = value;
    }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan == null ? "" : keterangan.trim();
    }
    public String getNim() { return nim; }
    public void setNim(String nim) { this.nim = nim; }
    public String getNamaPeserta() { return namaPeserta; }
    public void setNamaPeserta(String namaPeserta) { this.namaPeserta = namaPeserta; }
    public String getNamaKelas() { return namaKelas; }
    public void setNamaKelas(String namaKelas) { this.namaKelas = namaKelas; }
}
