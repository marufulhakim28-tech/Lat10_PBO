/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JDialog.java to edit this template
 */
package view;

import config.KoneksiDB;
import java.sql.*;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

/**
 *
 * @author Lenovo
 */
public class DialogMahasiswaDB extends javax.swing.JDialog {

    private DefaultTableModel tableModel;
    private final boolean bisaEdit;
    private javax.swing.Timer cariTimer; // jeda singkat agar pencarian tidak menembak DB tiap ketikan

    /**
     * Creates new form DialogMahasiswaDB
     *
     * @param bisaEdit true untuk Admin & Dosen (boleh tambah/ubah data),
     *                 false untuk Mahasiswa (hanya lihat)
     */
    public DialogMahasiswaDB(java.awt.Frame parent, boolean modal, boolean bisaEdit) {
        super(parent, modal);
        this.bisaEdit = bisaEdit;
        initComponents();

        String[] kolom = {"NIM", "Nama Mahasiswa", "Program Studi", "Angkatan", "Email"};
        tableModel = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblMahasiswa.setModel(tableModel);

        int[] lebar = {100, 190, 150, 100, 220}; // NIM, Nama, Prodi, Angkatan, Email
        for (int i = 0; i < lebar.length; i++) {
            tblMahasiswa.getColumnModel().getColumn(i).setPreferredWidth(lebar[i]);
        }

        tblMahasiswa.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariTabel();
            }
        });

        // Admin & Dosen: boleh tambah/ubah. Mahasiswa: read-only (hanya lihat & cari).
        // Kotak Cari (txtCari) aktif untuk semua role.
        txtNim.setEnabled(bisaEdit);
        txtNama.setEnabled(bisaEdit);
        cmbProdi.setEnabled(bisaEdit);
        txtAngkatan.setEnabled(bisaEdit);
        txtEmail.setEnabled(bisaEdit);
        aturMode(false);

        // Pencarian langsung (live) berdasarkan NIM atau Nama saat mengetik
        txtCari.setToolTipText("Ketik NIM atau nama mahasiswa, lalu tekan Enter / klik Cari");
        cariTimer = new javax.swing.Timer(300, e -> cariData());
        cariTimer.setRepeats(false);
        txtCari.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { cariTimer.restart(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { cariTimer.restart(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { cariTimer.restart(); }
        });

        setTitle(bisaEdit ? "Data Mahasiswa - Anda dapat menambah & mengubah data"
                          : "Data Mahasiswa - Mode Read-only (hanya lihat & cari)");
        setLocationRelativeTo(parent);
        tampilData();
    }

    /** editMode=true: sedang mengubah data terpilih; false: mode tambah data baru. */
    private void aturMode(boolean editMode) {
        btnSimpan.setEnabled(bisaEdit && !editMode);
        btnUbah.setEnabled(bisaEdit && editMode);
        btnReset.setEnabled(bisaEdit);
        txtNim.setEditable(!editMode); // NIM = kunci data, tidak boleh diubah saat edit
    }

    private void pilihProdi(String prodi) {
        for (int i = 0; i < cmbProdi.getItemCount(); i++) {
            if (cmbProdi.getItemAt(i).equalsIgnoreCase(prodi)) {
                cmbProdi.setSelectedIndex(i);
                return;
            }
        }
    }

    private void isiFormDariTabel() {
        int row = tblMahasiswa.getSelectedRow();
        if (row < 0 || !bisaEdit) {
            return;
        }
        txtNim.setText(String.valueOf(tableModel.getValueAt(row, 0)));
        txtNama.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        pilihProdi(String.valueOf(tableModel.getValueAt(row, 2)));
        txtAngkatan.setText(String.valueOf(tableModel.getValueAt(row, 3)));
        Object email = tableModel.getValueAt(row, 4);
        txtEmail.setText(email == null ? "" : email.toString());
        aturMode(true);
    }

    /** Memuat ulang data dengan mempertahankan kata kunci pencarian yang sedang diketik. */
    private void tampilData() {
        tampilData(txtCari.getText().trim());
    }

    /** Menampilkan data; kata kunci kosong = semua data. Cocok pada NIM atau Nama (sebagian teks). */
    private void tampilData(String kata) {
        tableModel.setRowCount(0);
        String sql = "SELECT nim, nama, prodi, angkatan, email FROM tb_mahasiswa "
                   + "WHERE nim LIKE ? OR nama LIKE ? ORDER BY nim ASC";

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String pola = "%" + kata + "%";
            ps.setString(1, pola);
            ps.setString(2, pola);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Object[] baris = {
                        rs.getString("nim"),
                        rs.getString("nama"),
                        rs.getString("prodi"),
                        rs.getInt("angkatan"),
                        rs.getString("email")
                    };
                    tableModel.addRow(baris);
                }
            }
            String info = "Terhubung ke db_ft_unigal (" + tableModel.getRowCount() + " baris)";
            if (!kata.isEmpty()) {
                info = tableModel.getRowCount() == 0
                    ? "Tidak ditemukan mahasiswa dengan NIM/nama \"" + kata + "\""
                    : info + " - hasil pencarian \"" + kata + "\"";
            }
            lblStatusDB.setText(info);
        } catch (SQLException e) {
            lblStatusDB.setText("Koneksi Gagal!");
            JOptionPane.showMessageDialog(this,
                "Gagal memuat data: " + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Mencari berdasarkan isi kotak Cari (NIM atau Nama). */
    private void cariData() {
        tampilData(txtCari.getText().trim());
    }

    private void resetForm() {
        tblMahasiswa.clearSelection();
        txtNim.setText("");
        txtNama.setText("");
        cmbProdi.setSelectedIndex(0);
        txtAngkatan.setText("2026");
        txtEmail.setText("");
        aturMode(false);
        txtNim.requestFocus();
    }

    /** Validasi bersama untuk Simpan & Ubah. Mengembalikan true jika input valid. */
    private boolean inputValid() {
        String nim = txtNim.getText().trim();
        String nama = txtNama.getText().trim();
        String angkatan = txtAngkatan.getText().trim();
        String email = txtEmail.getText().trim();

        if (nim.isEmpty() || nama.isEmpty() || angkatan.isEmpty() || email.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Semua kolom wajib diisi!",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        // Validasi email: harus mengandung '@' dengan teks sebelum dan sesudahnya
        int at = email.indexOf('@');
        if (at <= 0 || at == email.length() - 1) {
            JOptionPane.showMessageDialog(this,
                "Email tidak valid! Harus mengandung karakter @ (contoh: nama@unigal.ac.id)",
                "Validasi Email", JOptionPane.WARNING_MESSAGE);
            txtEmail.requestFocus();
            return false;
        }
        return true;
    }

    private void simpanData() {
        if (!inputValid()) {
            return;
        }
        String nim = txtNim.getText().trim();
        String sql = "INSERT INTO tb_mahasiswa (nim, nama, prodi, angkatan, email) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, nim);
            ps.setString(2, txtNama.getText().trim());
            ps.setString(3, String.valueOf(cmbProdi.getSelectedItem()));
            ps.setInt(4, Integer.parseInt(txtAngkatan.getText().trim()));
            ps.setString(5, txtEmail.getText().trim());
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "Data berhasil disimpan ke MySQL!");
            tampilData();
            resetForm();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Angkatan harus berupa angka tahun (contoh: 2026)!",
                "Input Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLIntegrityConstraintViolationException e) {
            JOptionPane.showMessageDialog(this, "NIM " + nim + " sudah terdaftar di database!",
                "NIM Duplikat", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan: " + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahData() {
        if (tblMahasiswa.getSelectedRow() < 0) {
            JOptionPane.showMessageDialog(this, "Pilih dulu data di tabel yang ingin diubah!",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!inputValid()) {
            return;
        }
        String sql = "UPDATE tb_mahasiswa SET nama = ?, prodi = ?, angkatan = ?, email = ? WHERE nim = ?";
        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, txtNama.getText().trim());
            ps.setString(2, String.valueOf(cmbProdi.getSelectedItem()));
            ps.setInt(3, Integer.parseInt(txtAngkatan.getText().trim()));
            ps.setString(4, txtEmail.getText().trim());
            ps.setString(5, txtNim.getText().trim());
            int baris = ps.executeUpdate();

            if (baris > 0) {
                JOptionPane.showMessageDialog(this, "Data berhasil diubah!");
            } else {
                JOptionPane.showMessageDialog(this, "Data tidak ditemukan di database.",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
            }
            tampilData();
            resetForm();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Angkatan harus berupa angka tahun (contoh: 2026)!",
                "Input Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal mengubah: " + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        txtNim = new javax.swing.JTextField();
        txtNama = new javax.swing.JTextField();
        txtAngkatan = new javax.swing.JTextField();
        txtEmail = new javax.swing.JTextField();
        cmbProdi = new javax.swing.JComboBox<>();
        btnSimpan = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        txtCari = new javax.swing.JTextField();
        btnCari = new javax.swing.JButton();
        btnRefresh = new javax.swing.JButton();
        btnReset = new javax.swing.JButton();
        btnTutup = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblMahasiswa = new javax.swing.JTable();
        lblStatusDB = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Data Mahasiswa");

        jLabel1.setText("NIM");

        jLabel2.setText("Nama");

        jLabel3.setText("Angkatan");

        jLabel4.setText("Prodi");

        jLabel5.setText("Email");

        txtAngkatan.setText("2026");

        cmbProdi.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Sistem Informasi", "Teknik Industri", "Teknik Sipil", "Teknik Mesin" }));

        btnSimpan.setText("Simpan");
        btnSimpan.addActionListener(this::btnSimpanActionPerformed);

        btnUbah.setText("Ubah");
        btnUbah.addActionListener(this::btnUbahActionPerformed);

        txtCari.addActionListener(this::txtCariActionPerformed);

        btnCari.setText("Cari");
        btnCari.addActionListener(this::btnCariActionPerformed);

        btnRefresh.setText("Refresh");
        btnRefresh.addActionListener(this::btnRefreshActionPerformed);

        btnReset.setText("Reset");
        btnReset.addActionListener(this::btnResetActionPerformed);

        btnTutup.setText("Tutup");
        btnTutup.addActionListener(this::btnTutupActionPerformed);

        tblMahasiswa.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "NIM", "Nama Mahasiswa", "Program Studi", "Angkatan", "Email"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        jScrollPane1.setViewportView(tblMahasiswa);

        lblStatusDB.setText(" ");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 760, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblStatusDB)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                        .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                            .addComponent(btnSimpan)
                            .addGap(15, 15, 15)
                            .addComponent(btnUbah)
                            .addGap(15, 15, 15)
                            .addComponent(btnRefresh)
                            .addGap(15, 15, 15)
                            .addComponent(btnReset)
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(btnTutup))
                        .addGroup(javax.swing.GroupLayout.Alignment.LEADING, layout.createSequentialGroup()
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel4, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGap(10, 10, 10)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                .addComponent(txtNim, javax.swing.GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE)
                                .addComponent(cmbProdi, 0, 200, Short.MAX_VALUE)
                                .addComponent(txtEmail))
                            .addGap(30, 30, 30)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addGroup(layout.createSequentialGroup()
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel3, javax.swing.GroupLayout.PREFERRED_SIZE, 75, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGap(10, 10, 10)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(txtNama, javax.swing.GroupLayout.PREFERRED_SIZE, 225, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(txtAngkatan, javax.swing.GroupLayout.PREFERRED_SIZE, 225, javax.swing.GroupLayout.PREFERRED_SIZE)))
                                .addGroup(layout.createSequentialGroup()
                                    .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(18, 18, 18)
                                    .addComponent(btnCari, javax.swing.GroupLayout.PREFERRED_SIZE, 72, javax.swing.GroupLayout.PREFERRED_SIZE))))))
                .addGap(20, 20, 20))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(txtNim, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel2)
                    .addComponent(txtNama, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel4)
                    .addComponent(cmbProdi, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel3)
                    .addComponent(txtAngkatan, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel5)
                    .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCari))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSimpan)
                    .addComponent(btnUbah)
                    .addComponent(btnRefresh)
                    .addComponent(btnReset)
                    .addComponent(btnTutup))
                .addGap(18, 18, 18)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 230, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(lblStatusDB)
                .addGap(15, 15, 15))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSimpanActionPerformed
        simpanData();
    }//GEN-LAST:event_btnSimpanActionPerformed

    private void btnUbahActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUbahActionPerformed
        ubahData();
    }//GEN-LAST:event_btnUbahActionPerformed

    private void txtCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtCariActionPerformed
        cariTimer.stop();
        cariData();
    }//GEN-LAST:event_txtCariActionPerformed

    private void btnRefreshActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefreshActionPerformed
        txtCari.setText("");
        cariTimer.stop();
        tampilData("");
    }//GEN-LAST:event_btnRefreshActionPerformed

    private void btnResetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetActionPerformed
        resetForm();
    }//GEN-LAST:event_btnResetActionPerformed

    private void btnTutupActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTutupActionPerformed
        dispose();
    }//GEN-LAST:event_btnTutupActionPerformed

    private void btnCariActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCariActionPerformed
        cariTimer.stop();
        cariData();
    }//GEN-LAST:event_btnCariActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Create and display the dialog */
        java.awt.EventQueue.invokeLater(() -> {
            DialogMahasiswaDB dialog = new DialogMahasiswaDB(new javax.swing.JFrame(), true, true);
            dialog.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override
                public void windowClosing(java.awt.event.WindowEvent e) {
                    System.exit(0);
                }
            });
            dialog.setVisible(true);
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCari;
    private javax.swing.JButton btnRefresh;
    private javax.swing.JButton btnReset;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JButton btnTutup;
    private javax.swing.JButton btnUbah;
    private javax.swing.JComboBox<String> cmbProdi;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblStatusDB;
    private javax.swing.JTable tblMahasiswa;
    private javax.swing.JTextField txtAngkatan;
    private javax.swing.JTextField txtCari;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtNama;
    private javax.swing.JTextField txtNim;
    // End of variables declaration//GEN-END:variables
}
