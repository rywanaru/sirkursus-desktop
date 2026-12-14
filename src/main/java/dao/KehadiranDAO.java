package dao;

import config.Database;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import model.Kehadiran;
import util.LookupItem;

public class KehadiranDAO {
    private static final String SELECT =
        "SELECT h.id_kehadiran,h.id_pendaftaran,h.pertemuan,h.tanggal,h.status,h.keterangan,"
        + "ps.nim,ps.nama AS nama_peserta,k.nama_kelas "
        + "FROM kehadiran h "
        + "JOIN pendaftaran p ON p.id_pendaftaran=h.id_pendaftaran "
        + "JOIN peserta ps ON ps.id_peserta=p.id_peserta "
        + "JOIN kelas k ON k.id_kelas=p.id_kelas ";

    private Kehadiran map(ResultSet r) throws SQLException {
        Kehadiran x = new Kehadiran();
        x.setIdKehadiran(r.getInt("id_kehadiran"));
        x.setIdPendaftaran(r.getInt("id_pendaftaran"));
        x.setPertemuan(r.getInt("pertemuan"));
        x.setTanggal(r.getDate("tanggal"));
        x.setStatus(r.getString("status"));
        x.setKeterangan(r.getString("keterangan"));
        x.setNim(r.getString("nim"));
        x.setNamaPeserta(r.getString("nama_peserta"));
        x.setNamaKelas(r.getString("nama_kelas"));
        return x;
    }

    private void bind(PreparedStatement p, Kehadiran x) throws SQLException {
        p.setInt(1, x.getIdPendaftaran());
        p.setInt(2, x.getPertemuan());
        p.setDate(3, x.getTanggal());
        p.setString(4, x.getStatus());
        p.setString(5, x.getKeterangan());
    }

    public boolean insert(Kehadiran x) throws SQLException {
        String s = "INSERT INTO kehadiran(id_pendaftaran,pertemuan,tanggal,status,keterangan) VALUES(?,?,?,?,?)";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(s)) {
            bind(p, x);
            return p.executeUpdate() == 1;
        }
    }

    public boolean update(Kehadiran x) throws SQLException {
        String s = "UPDATE kehadiran SET id_pendaftaran=?,pertemuan=?,tanggal=?,status=?,keterangan=? WHERE id_kehadiran=?";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(s)) {
            bind(p, x);
            p.setInt(6, x.getIdKehadiran());
            return p.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement("DELETE FROM kehadiran WHERE id_kehadiran=?")) {
            p.setInt(1, id);
            return p.executeUpdate() > 0;
        }
    }

    public List<Kehadiran> findAll() throws SQLException { return search(""); }

    public List<Kehadiran> search(String q) throws SQLException { return search(q, 0, 0); }

    /** Pencarian dengan filter kelas (idKelas &lt;= 0 = semua kelas) dan pertemuan (&lt;= 0 = semua pertemuan). */
    public List<Kehadiran> search(String q, int idKelas, int pertemuan) throws SQLException {
        List<Kehadiran> out = new ArrayList<>();
        String s = SELECT + "WHERE (ps.nim LIKE ? OR ps.nama LIKE ? OR k.nama_kelas LIKE ? OR h.status LIKE ? OR h.keterangan LIKE ?) "
                 + (idKelas > 0 ? "AND k.id_kelas=? " : "")
                 + (pertemuan > 0 ? "AND h.pertemuan=? " : "")
                 + "ORDER BY h.id_kehadiran DESC";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(s)) {
            String z = "%" + (q == null ? "" : q.trim()) + "%";
            int i = 1;
            for (; i <= 5; i++) p.setString(i, z);
            if (idKelas > 0) p.setInt(i++, idKelas);
            if (pertemuan > 0) p.setInt(i, pertemuan);
            try (ResultSet r = p.executeQuery()) { while (r.next()) out.add(map(r)); }
        }
        return out;
    }

    public List<LookupItem> kelasLookup() throws SQLException {
        List<LookupItem> out = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT id_kelas,nama_kelas FROM kelas ORDER BY nama_kelas");
             ResultSet r = p.executeQuery()) {
            while (r.next()) out.add(new LookupItem(r.getInt(1), r.getString(2)));
        }
        return out;
    }

    /** True jika peserta/pendaftaran tersebut sudah punya catatan pada pertemuan yang sama. */
    public boolean exists(int idPendaftaran, int pertemuan, int excludeId) throws SQLException {
        String s = "SELECT 1 FROM kehadiran WHERE id_pendaftaran=? AND pertemuan=? AND id_kehadiran<>?";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(s)) {
            p.setInt(1, idPendaftaran);
            p.setInt(2, pertemuan);
            p.setInt(3, excludeId);
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        }
    }
}
