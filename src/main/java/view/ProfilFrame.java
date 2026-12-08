package view;

import dao.UserDAO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import model.User;
import util.UserSession;

/** Menu Profil > Profil Saya: ubah data diri, foto profil, dan ganti password. */
public class ProfilFrame extends JFrame {
    private static final long MAX_FOTO = 5L * 1024 * 1024;
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern HP = Pattern.compile("^[0-9+]{8,20}$");

    private final UserDAO dao = new UserDAO();
    private final Runnable onSaved;

    private final JTextField username = new JTextField();
    private final JTextField role = new JTextField();
    private final JTextField status = new JTextField();
    private final JTextField nama = new JTextField();
    private final JTextField email = new JTextField();
    private final JTextField hp = new JTextField();
    private final JLabel foto = new JLabel("Belum ada foto", SwingConstants.CENTER);
    private final JPasswordField lama = new JPasswordField();
    private final JPasswordField baru = new JPasswordField();
    private final JPasswordField konfirmasi = new JPasswordField();
    private User profil;

    public ProfilFrame() { this(null); }

    public ProfilFrame(Runnable onSaved) {
        super("Profil Saya - SIKURSUS Desktop");
        this.onSaved = onSaved;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        ViewUtil.setupFrame(this, 1000, 640);
        build();
        loadProfil();
    }

    private void build() {
        JPanel root = ViewUtil.root("Profil Saya");
        JPanel body = ViewUtil.body();
        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);
        grid.add(ViewUtil.section("Data Profil", buildDataPanel()));
        grid.add(ViewUtil.section("Ganti Password", buildPasswordPanel()));
        body.add(grid, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildDataPanel() {
        for (JTextField f : new JTextField[]{username, role, status}) {
            ViewUtil.styleInput(f);
            f.setEditable(false);
            f.setForeground(ViewUtil.MUTED);
            f.setBackground(ViewUtil.BG);
        }

        foto.setOpaque(true);
        foto.setBackground(ViewUtil.BG);
        foto.setForeground(ViewUtil.MUTED);
        foto.setBorder(BorderFactory.createLineBorder(ViewUtil.BORDER));
        foto.setPreferredSize(new Dimension(150, 150));
        JButton pilih = ViewUtil.primaryButton("Pilih Foto");
        JButton hapus = ViewUtil.dangerButton("Hapus Foto");
        pilih.setPreferredSize(new Dimension(150, 36));
        hapus.setPreferredSize(new Dimension(150, 36));
        JPanel fotoBox = new JPanel();
        fotoBox.setOpaque(false);
        fotoBox.setLayout(new BoxLayout(fotoBox, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[]{foto, pilih, hapus}) {
            c.setAlignmentX(Component.CENTER_ALIGNMENT);
        }
        fotoBox.add(foto);
        fotoBox.add(Box.createVerticalStrut(10));
        fotoBox.add(pilih);
        fotoBox.add(Box.createVerticalStrut(8));
        fotoBox.add(hapus);
        fotoBox.add(Box.createVerticalStrut(8));
        JLabel note = ViewUtil.note("JPG / PNG / GIF, maks. 5 MB");
        note.setAlignmentX(Component.CENTER_ALIGNMENT);
        fotoBox.add(note);

        JPanel form = ViewUtil.formPanel();
        ViewUtil.addFormRow(form, 0, "Username", username);
        ViewUtil.addFormRow(form, 1, "Role", role);
        ViewUtil.addFormRow(form, 2, "Status Akun", status);
        ViewUtil.addFormRow(form, 3, "Nama Lengkap", nama);
        ViewUtil.addFormRow(form, 4, "Email", email);
        ViewUtil.addFormRow(form, 5, "Nomor HP", hp);

        JButton simpan = ViewUtil.successButton("Simpan Perubahan");
        JButton reset = ViewUtil.neutralButton("Reset");
        JPanel formBox = new JPanel(new BorderLayout());
        formBox.setOpaque(true);
        formBox.setBackground(ViewUtil.BG);
        formBox.add(form, BorderLayout.CENTER);
        formBox.add(ViewUtil.actionPanel(simpan, reset), BorderLayout.SOUTH);

        JPanel left = new JPanel(new BorderLayout(14, 0));
        left.setOpaque(false);
        JPanel fotoWrap = new JPanel(new BorderLayout());
        fotoWrap.setOpaque(false);
        fotoWrap.add(fotoBox, BorderLayout.NORTH);
        left.add(fotoWrap, BorderLayout.WEST);
        left.add(formBox, BorderLayout.CENTER);

        pilih.addActionListener(e -> choosePhoto());
        hapus.addActionListener(e -> removePhoto());
        simpan.addActionListener(e -> saveProfil());
        reset.addActionListener(e -> loadProfil());
        return left;
    }

    private JPanel buildPasswordPanel() {
        JPanel form = ViewUtil.formPanel();
        ViewUtil.addFormRow(form, 0, "Password Lama", withEye(lama));
        ViewUtil.addFormRow(form, 1, "Password Baru", withEye(baru));
        ViewUtil.addFormRow(form, 2, "Konfirmasi Password Baru", withEye(konfirmasi));

        JButton ganti = ViewUtil.primaryButton("Ganti Password");
        JButton bersih = ViewUtil.neutralButton("Bersihkan");
        JPanel box = new JPanel(new BorderLayout());
        box.setOpaque(true);
        box.setBackground(ViewUtil.BG);
        box.add(form, BorderLayout.CENTER);
        box.add(ViewUtil.actionPanel(ganti, bersih), BorderLayout.SOUTH);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(box, BorderLayout.NORTH);

        ganti.addActionListener(e -> changePassword());
        bersih.addActionListener(e -> clearPassword());
        return wrap;
    }

    /** Field password dengan tombol mata untuk menampilkan/menyembunyikan isi. */
    private JPanel withEye(JPasswordField field) {
        ViewUtil.styleInput(field);
        field.setPreferredSize(new Dimension(150, 34));
        final char echo = field.getEchoChar();
        JToggleButton eye = new JToggleButton(new EyeIcon());
        eye.setFocusPainted(false);
        eye.setBackground(Color.WHITE);
        eye.setBorder(BorderFactory.createLineBorder(ViewUtil.BORDER));
        eye.setPreferredSize(new Dimension(38, 34));
        eye.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        eye.setToolTipText("Tampilkan / sembunyikan password");
        eye.addActionListener(e -> field.setEchoChar(eye.isSelected() ? (char) 0 : echo));
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(field, BorderLayout.CENTER);
        p.add(eye, BorderLayout.EAST);
        return p;
    }

    // ===== Data profil =====
    private void loadProfil() {
        User session = UserSession.getCurrentUser();
        if (session == null) { dispose(); return; }
        try {
            profil = dao.findProfile(session.getIdUser());
        } catch (SQLException ex) {
            ViewUtil.sqlError(this, "Memuat profil", ex);
            return;
        }
        if (profil == null) { JOptionPane.showMessageDialog(this, "Data pengguna tidak ditemukan."); return; }
        username.setText(profil.getUsername());
        role.setText(profil.getRole());
        status.setText(profil.isAktif() ? "Aktif" : "Nonaktif");
        nama.setText(nvl(profil.getNamaLengkap()));
        email.setText(nvl(profil.getEmail()));
        hp.setText(nvl(profil.getNoHp()));
        showPhoto(profil.getFotoProfil());
    }

    private void saveProfil() {
        String n = nama.getText().trim();
        String em = email.getText().trim();
        String h = hp.getText().trim();
        if (n.isEmpty()) { warn("Validasi Profil", "Nama lengkap wajib diisi"); return; }
        if (n.length() > 100) { warn("Validasi Profil", "Nama lengkap maksimal 100 karakter"); return; }
        if (!em.isEmpty() && !EMAIL.matcher(em).matches()) { warn("Validasi Profil", "Format email tidak valid"); return; }
        if (!h.isEmpty() && !HP.matcher(h).matches()) { warn("Validasi Profil", "Nomor HP hanya angka (8-20 digit)"); return; }
        try {
            dao.updateProfile(profil.getIdUser(), n, em.isEmpty() ? null : em, h.isEmpty() ? null : h);
            refreshSession();
            JOptionPane.showMessageDialog(this, "Profil berhasil diperbarui.");
        } catch (SQLException ex) { ViewUtil.sqlError(this, "Menyimpan profil", ex); }
    }

    // ===== Foto =====
    private void choosePhoto() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Gambar (JPG, PNG, GIF)", "jpg", "jpeg", "png", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = chooser.getSelectedFile();
        try {
            if (f.length() > MAX_FOTO) { warn("Validasi Foto", "Ukuran foto maksimal 5 MB"); return; }
            byte[] data = Files.readAllBytes(f.toPath());
            if (ImageIO.read(new java.io.ByteArrayInputStream(data)) == null) {
                warn("Validasi Foto", "File bukan gambar yang valid (JPG / PNG / GIF)"); return;
            }
            dao.updateFoto(profil.getIdUser(), data);
            showPhoto(data);
            refreshSession();
            JOptionPane.showMessageDialog(this, "Foto profil berhasil disimpan.");
        } catch (IOException ex) {
            warn("Validasi Foto", "Gagal membaca file: " + ex.getMessage());
        } catch (SQLException ex) { ViewUtil.sqlError(this, "Menyimpan foto", ex); }
    }

    private void removePhoto() {
        if (profil.getFotoProfil() == null) { JOptionPane.showMessageDialog(this, "Belum ada foto untuk dihapus."); return; }
        if (JOptionPane.showConfirmDialog(this, "Hapus foto profil?", "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            dao.updateFoto(profil.getIdUser(), null);
            showPhoto(null);
            refreshSession();
        } catch (SQLException ex) { ViewUtil.sqlError(this, "Menghapus foto", ex); }
    }

    private void showPhoto(byte[] data) {
        profil.setFotoProfil(data);
        foto.setIcon(null);
        foto.setText("Belum ada foto");
        if (data == null) return;
        try {
            BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(data));
            if (img == null) return;
            double scale = Math.min(148.0 / img.getWidth(), 148.0 / img.getHeight());
            int w = Math.max(1, (int) (img.getWidth() * scale));
            int h = Math.max(1, (int) (img.getHeight() * scale));
            foto.setIcon(new ImageIcon(img.getScaledInstance(w, h, Image.SCALE_SMOOTH)));
            foto.setText(null);
        } catch (IOException ignored) { }
    }

    // ===== Password =====
    private void changePassword() {
        char[] o = lama.getPassword();
        char[] n = baru.getPassword();
        char[] k = konfirmasi.getPassword();
        try {
            if (o.length == 0) { warn("Validasi Password", "Password lama wajib diisi"); return; }
            if (n.length == 0) { warn("Validasi Password", "Password baru wajib diisi"); return; }
            if (n.length < 6) { warn("Validasi Password", "Password baru minimal 6 karakter"); return; }
            if (!java.util.Arrays.equals(n, k)) { warn("Validasi Password", "Konfirmasi password tidak sama dengan password baru"); return; }
            if (java.util.Arrays.equals(o, n)) { warn("Validasi Password", "Password baru tidak boleh sama dengan password lama"); return; }
            if (!dao.changePassword(profil.getIdUser(), o, n)) { warn("Validasi Password", "Password lama salah"); return; }
            clearPassword();
            JOptionPane.showMessageDialog(this, "Password berhasil diganti.");
        } catch (SQLException ex) {
            ViewUtil.sqlError(this, "Mengganti password", ex);
        } finally {
            java.util.Arrays.fill(o, ' '); java.util.Arrays.fill(n, ' '); java.util.Arrays.fill(k, ' ');
        }
    }

    private void clearPassword() {
        lama.setText(""); baru.setText(""); konfirmasi.setText("");
        lama.requestFocus();
    }

    // ===== util =====
    private void refreshSession() {
        User u = new User(profil.getIdUser(), profil.getUsername(), profil.getRole(), profil.isAktif(),
                nama.getText().trim(), email.getText().trim(), hp.getText().trim(), null);
        UserSession.setCurrentUser(u);
        profil.setNamaLengkap(u.getNamaLengkap());
        if (onSaved != null) onSaved.run();
    }

    private void warn(String title, String msg) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.WARNING_MESSAGE);
    }

    private static String nvl(String s) { return s == null ? "" : s; }

    /** Ikon mata sederhana (digambar langsung, tanpa file gambar). */
    private static final class EyeIcon implements Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 12; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ViewUtil.MUTED);
            g2.drawOval(x, y + 1, 17, 10);
            g2.fillOval(x + 6, y + 3, 6, 6);
            g2.dispose();
        }
    }
}
