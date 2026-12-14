package view;

import dao.KehadiranDAO;
import dao.PendaftaranDAO;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.Kehadiran;
import util.LookupItem;
import util.Validation;

public class KehadiranFrame extends JFrame {
    private static final int MAX_PERTEMUAN = 16;
    private static final Color C_HADIR = ViewUtil.SUCCESS;
    private static final Color C_IZIN = ViewUtil.PRIMARY;
    private static final Color C_SAKIT = new Color(210, 120, 20);
    private static final Color C_ALPA = ViewUtil.DANGER;

    private final JComboBox<LookupItem> pendaftaran = new JComboBox<>();
    private final JComboBox<Integer> pertemuan = new JComboBox<>();
    private final JTextField tanggal = new JTextField(ViewUtil.today());
    private final JComboBox<String> status = new JComboBox<>(Kehadiran.STATUS);
    private final JTextField keterangan = new JTextField();

    private final JTextField search = new JTextField(18);
    private final JComboBox<LookupItem> filterKelas = new JComboBox<>();
    private final JComboBox<String> filterPertemuan = new JComboBox<>();

    private final JLabel lblTotal = new JLabel("0");
    private final JLabel lblHadir = new JLabel("0");
    private final JLabel lblIzin = new JLabel("0");
    private final JLabel lblSakit = new JLabel("0");
    private final JLabel lblAlpa = new JLabel("0");

    private final JTable table = new JTable(ViewUtil.tableModel(
            "ID", "Pendaftaran", "NIM", "Peserta", "Kelas", "Pertemuan", "Tanggal", "Status", "Keterangan"));
    private final KehadiranDAO dao = new KehadiranDAO();
    private int selected = -1;
    private boolean loadingFilters = false;

    public KehadiranFrame() {
        super("Kehadiran Peserta - SIKURSUS Desktop");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        ViewUtil.setupFrame(this, 1150, 800);
        build();
        loadLookups();
        loadFilters();
        load();
    }

    private void build() {
        JPanel root = ViewUtil.root("Kehadiran Peserta");
        JPanel body = ViewUtil.body();

        // ---- Form ----
        for (int i = 1; i <= MAX_PERTEMUAN; i++) pertemuan.addItem(i);
        pertemuan.setEditable(true);
        JPanel form = ViewUtil.formPanel();
        ViewUtil.addFormRow(form, 0, "Peserta/Pendaftaran", pendaftaran);
        ViewUtil.addFormRow(form, 1, "Pertemuan", pertemuan);
        ViewUtil.addFormRow(form, 2, "Tanggal (yyyy-MM-dd)", tanggal);
        ViewUtil.addFormRow(form, 3, "Status", status);
        ViewUtil.addFormRow(form, 4, "Keterangan", keterangan);

        JButton simpan = ViewUtil.primaryButton("Simpan");
        JButton ubah = ViewUtil.updateButton("Ubah");
        JButton hapus = ViewUtil.dangerButton("Hapus");
        JButton reset = ViewUtil.neutralButton("Reset");
        JPanel formBox = new JPanel(new BorderLayout());
        formBox.setBackground(ViewUtil.BG);
        formBox.add(form, BorderLayout.CENTER);
        formBox.add(ViewUtil.actionPanel(simpan, ubah, hapus, reset), BorderLayout.SOUTH);

        // ---- Filter ----
        JButton cari = ViewUtil.successButton("Cari");
        ViewUtil.styleInput(search);
        search.setPreferredSize(new Dimension(220, 34));
        ViewUtil.styleInput(filterKelas);
        filterKelas.setPreferredSize(new Dimension(170, 34));
        ViewUtil.styleInput(filterPertemuan);
        filterPertemuan.setPreferredSize(new Dimension(110, 34));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 7));
        filter.setBackground(ViewUtil.BG);
        filter.add(boldLabel("Cari"));
        filter.add(search);
        filter.add(cari);
        filter.add(Box.createHorizontalStrut(12));
        filter.add(boldLabel("Kelas"));
        filter.add(filterKelas);
        filter.add(boldLabel("Pertemuan"));
        filter.add(filterPertemuan);

        JPanel tableBox = new JPanel(new BorderLayout(0, 8));
        tableBox.setBackground(ViewUtil.CARD);
        tableBox.add(filter, BorderLayout.NORTH);
        tableBox.add(ViewUtil.tableScroll(table), BorderLayout.CENTER);
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusRenderer());

        // ---- Susunan: kartu ringkasan | form | tabel ----
        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(ViewUtil.section("Form Kehadiran", formBox), BorderLayout.NORTH);
        center.add(ViewUtil.section("Data Kehadiran", tableBox), BorderLayout.CENTER);

        body.add(summaryCards(), BorderLayout.NORTH);
        body.add(center, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        simpan.addActionListener(e -> save());
        ubah.addActionListener(e -> update());
        hapus.addActionListener(e -> delete());
        reset.addActionListener(e -> clear());
        cari.addActionListener(e -> load());
        search.addActionListener(e -> load());
        filterKelas.addActionListener(e -> { if (!loadingFilters) load(); });
        filterPertemuan.addActionListener(e -> { if (!loadingFilters) load(); });
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) pick(); });
        getRootPane().setDefaultButton(simpan);
    }

    private JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(ViewUtil.TEXT);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return l;
    }

    private JPanel summaryCards() {
        JPanel row = new JPanel(new GridLayout(1, 5, 12, 0));
        row.setOpaque(false);
        row.add(card("Total Catatan", lblTotal, ViewUtil.HEADER));
        row.add(card("Hadir", lblHadir, C_HADIR));
        row.add(card("Izin", lblIzin, C_IZIN));
        row.add(card("Sakit", lblSakit, C_SAKIT));
        row.add(card("Alpa", lblAlpa, C_ALPA));
        return row;
    }

    private JPanel card(String title, JLabel value, Color accent) {
        JPanel c = new JPanel(new BorderLayout(0, 2));
        c.setOpaque(true);
        c.setBackground(ViewUtil.CARD);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 4, 1, 1, accent),
                new EmptyBorder(8, 12, 8, 12)));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        t.setForeground(ViewUtil.MUTED);
        value.setFont(new Font("Segoe UI", Font.BOLD, 24));
        value.setForeground(accent);
        c.add(t, BorderLayout.NORTH);
        c.add(value, BorderLayout.CENTER);
        return c;
    }

    /** Status berwarna: HADIR hijau, IZIN biru, SAKIT oranye, ALPA merah. */
    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, focus, r, c);
            setBorder(new EmptyBorder(0, 7, 0, 7));
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            String s = v == null ? "" : v.toString();
            switch (s) {
                case "HADIR": setForeground(C_HADIR); break;
                case "IZIN": setForeground(C_IZIN); break;
                case "SAKIT": setForeground(C_SAKIT); break;
                case "ALPA": setForeground(C_ALPA); break;
                default: setForeground(ViewUtil.TEXT);
            }
            return this;
        }
    }

    private void loadLookups() {
        try {
            pendaftaran.removeAllItems();
            for (LookupItem x : new PendaftaranDAO().lookup()) pendaftaran.addItem(x);
        } catch (SQLException ex) { ViewUtil.sqlError(this, "Memuat pilihan pendaftaran", ex); }
    }

    private void loadFilters() {
        loadingFilters = true;
        try {
            filterKelas.removeAllItems();
            filterKelas.addItem(new LookupItem(0, "Semua Kelas"));
            for (LookupItem x : dao.kelasLookup()) filterKelas.addItem(x);
            filterPertemuan.removeAllItems();
            filterPertemuan.addItem("Semua");
            for (int i = 1; i <= MAX_PERTEMUAN; i++) filterPertemuan.addItem(String.valueOf(i));
        } catch (SQLException ex) {
            ViewUtil.sqlError(this, "Memuat filter kehadiran", ex);
        } finally {
            loadingFilters = false;
        }
    }

    private int pertemuanForm() {
        Object v = pertemuan.getEditor().getItem();
        return Validation.positiveInt(v == null ? "" : v.toString(), "Pertemuan");
    }

    private Kehadiran data() {
        LookupItem p = (LookupItem) pendaftaran.getSelectedItem();
        if (p == null) throw new IllegalArgumentException("Peserta/Pendaftaran wajib tersedia");
        Kehadiran x = new Kehadiran();
        x.setIdKehadiran(Math.max(selected, 0));
        x.setIdPendaftaran(p.getId());
        x.setPertemuan(pertemuanForm());
        x.setTanggal(Validation.date(tanggal.getText(), "Tanggal"));
        x.setStatus(String.valueOf(status.getSelectedItem()));
        x.setKeterangan(keterangan.getText());
        return x;
    }

    private void save() {
        try {
            Kehadiran x = data();
            if (dao.exists(x.getIdPendaftaran(), x.getPertemuan(), 0))
                throw new IllegalArgumentException("Kehadiran peserta ini pada pertemuan " + x.getPertemuan() + " sudah dicatat.\nGunakan tombol Ubah untuk mengoreksi.");
            dao.insert(x);
            JOptionPane.showMessageDialog(this, "Data kehadiran berhasil disimpan.");
            load();
            clear();
        } catch (Exception ex) { handle(ex, "Menyimpan kehadiran"); }
    }

    private void update() {
        if (selected < 0) { JOptionPane.showMessageDialog(this, "Pilih data kehadiran pada tabel terlebih dahulu."); return; }
        try {
            Kehadiran x = data();
            if (dao.exists(x.getIdPendaftaran(), x.getPertemuan(), selected))
                throw new IllegalArgumentException("Kehadiran peserta ini pada pertemuan " + x.getPertemuan() + " sudah dicatat.");
            dao.update(x);
            JOptionPane.showMessageDialog(this, "Data kehadiran berhasil diubah.");
            load();
            clear();
        } catch (Exception ex) { handle(ex, "Mengubah kehadiran"); }
    }

    private void delete() {
        if (selected < 0) { JOptionPane.showMessageDialog(this, "Pilih data kehadiran pada tabel terlebih dahulu."); return; }
        if (JOptionPane.showConfirmDialog(this, "Hapus data kehadiran?", "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            dao.delete(selected);
            load();
            clear();
        } catch (SQLException ex) { ViewUtil.sqlError(this, "Menghapus kehadiran", ex); }
    }

    /** Memuat tabel sesuai kata kunci, kelas, dan pertemuan; kartu ringkasan mengikuti hasil filter. */
    private void load() {
        try {
            LookupItem k = (LookupItem) filterKelas.getSelectedItem();
            int idKelas = k == null ? 0 : k.getId();
            int pert = filterPertemuan.getSelectedIndex() <= 0 ? 0 : Integer.parseInt(filterPertemuan.getSelectedItem().toString());
            List<Kehadiran> list = dao.search(search.getText(), idKelas, pert);
            DefaultTableModel m = (DefaultTableModel) table.getModel();
            m.setRowCount(0);
            int hadir = 0, izin = 0, sakit = 0, alpa = 0;
            for (Kehadiran x : list) {
                m.addRow(new Object[]{x.getIdKehadiran(), x.getIdPendaftaran(), x.getNim(), x.getNamaPeserta(),
                        x.getNamaKelas(), x.getPertemuan(), x.getTanggal(), x.getStatus(), x.getKeterangan()});
                switch (x.getStatus()) {
                    case "HADIR": hadir++; break;
                    case "IZIN": izin++; break;
                    case "SAKIT": sakit++; break;
                    case "ALPA": alpa++; break;
                    default: break;
                }
            }
            lblTotal.setText(String.valueOf(list.size()));
            lblHadir.setText(String.valueOf(hadir));
            lblIzin.setText(String.valueOf(izin));
            lblSakit.setText(String.valueOf(sakit));
            lblAlpa.setText(String.valueOf(alpa));
        } catch (SQLException ex) { ViewUtil.sqlError(this, "Memuat kehadiran", ex); }
    }

    private void pick() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        selected = Integer.parseInt(table.getValueAt(r, 0).toString());
        ViewUtil.selectLookup(pendaftaran, Integer.parseInt(table.getValueAt(r, 1).toString()));
        pertemuan.setSelectedItem(Integer.valueOf(table.getValueAt(r, 5).toString()));
        tanggal.setText(table.getValueAt(r, 6).toString());
        status.setSelectedItem(table.getValueAt(r, 7));
        Object ket = table.getValueAt(r, 8);
        keterangan.setText(ket == null ? "" : ket.toString());
    }

    private void clear() {
        selected = -1;
        pertemuan.setSelectedIndex(0);
        tanggal.setText(ViewUtil.today());
        status.setSelectedIndex(0);
        keterangan.setText("");
        table.clearSelection();
        loadLookups();
        pendaftaran.requestFocus();
    }

    private void handle(Exception ex, String action) {
        if (ex instanceof SQLException) ViewUtil.sqlError(this, action, (SQLException) ex);
        else JOptionPane.showMessageDialog(this, ex.getMessage());
    }
}
