package ma.reservation.ui;

import ma.reservation.client.ClientSession;
import ma.reservation.model.Reservation;
import ma.reservation.model.Salle;
import ma.reservation.network.Action;
import ma.reservation.network.IdData;
import ma.reservation.network.Request;
import ma.reservation.network.ReservationData;
import ma.reservation.network.Response;
import ma.reservation.util.CsvExporter;
import ma.reservation.util.ReservationBackup;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ReservationPanel extends JPanel {
    private final ClientSession session;
    private final ReservationTableModel model = new ReservationTableModel();
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField(18);
    private final JButton refresh = new JButton("Actualiser");
    private final JButton create = new JButton("Ajouter");
    private final JButton edit = new JButton("Modifier");
    private final JButton cancel = new JButton("Annuler");
    private final JButton export = new JButton("Exporter CSV");
    private final JButton backup = new JButton("Sauvegarder");
    private final JButton readBackup = new JButton("Lire sauvegarde");
    private List<Salle> rooms = new ArrayList<>();

    public ReservationPanel(ClientSession session) {
        super(new BorderLayout(6, 6));
        this.session = session;
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(refresh);
        actions.add(create);
        actions.add(edit);
        actions.add(cancel);
        actions.add(new JLabel("Recherche :"));
        actions.add(search);
        actions.add(export);
        actions.add(backup);
        actions.add(readBackup);
        add(actions, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        table.setAutoCreateRowSorter(true);
        addListeners();
        reload();
    }

    private void addListeners() {
        refresh.addActionListener(event -> reload());
        create.addActionListener(event -> showReservationForm(Optional.empty()));
        edit.addActionListener(event -> {
            selectedReservation().ifPresent(reservation -> showReservationForm(Optional.of(reservation)));
        });
        cancel.addActionListener(event -> cancelSelected());
        export.addActionListener(event -> exportCsv());
        backup.addActionListener(event -> saveBackup());
        readBackup.addActionListener(event -> loadBackup());
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void apply() {
                if (table.getRowSorter() instanceof TableRowSorter<?> sorter) {
                    sorter.setRowFilter(search.getText().isBlank()
                            ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(search.getText())));
                }
            }

            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent event) {
                apply();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent event) {
                apply();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent event) {
                apply();
            }
        });
    }

    private void reload() {
        SwingTasks.run(this, refresh, () -> {
            Response roomResponse = session.send(new Request(Action.LIST_ROOMS, null));
            ensureSuccess(roomResponse);
            Response reservationResponse = session.send(new Request(Action.LIST_RESERVATIONS, null));
            ensureSuccess(reservationResponse);
            return new Object[]{roomResponse.data(), reservationResponse.data()};
        }, data -> {
            rooms = new ArrayList<>((List<Salle>) data[0]);
            model.setReservations((List<Reservation>) data[1]);
        });
    }

    private void showReservationForm(Optional<Reservation> selection) {
        if (rooms.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucune salle disponible.");
            return;
        }
        String roomOptions = rooms.stream().map(room -> room.id() + " - " + room.nom()).collect(
                java.util.stream.Collectors.joining(", "));
        String roomDefault = selection.map(reservation -> Long.toString(reservation.idSalle()))
                .orElseGet(() -> Long.toString(rooms.get(0).id()));
        JTextField room = new JTextField(roomDefault);
        JTextField date = new JTextField(selection.map(reservation -> reservation.date().toString())
                .orElseGet(() -> LocalDate.now().toString()));
        JTextField start = new JTextField(selection.map(reservation -> reservation.heureDebut().toString())
                .orElse("09:00"));
        JTextField end = new JTextField(selection.map(reservation -> reservation.heureFin().toString())
                .orElse("10:00"));
        JTextField motive = new JTextField(selection.map(Reservation::motif).orElse(""));
        Object[] fields = {
                "Salles (ID - nom) : " + roomOptions, "ID salle :", room,
                "Date (AAAA-MM-JJ) :", date, "Heure début (HH:MM) :", start,
                "Heure fin (HH:MM) :", end, "Motif :", motive
        };
        if (JOptionPane.showConfirmDialog(this, fields,
                selection.isEmpty() ? "Nouvelle réservation" : "Modifier la réservation",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            long roomId = Long.parseLong(room.getText().trim());
            ReservationData data = new ReservationData(selection.map(Reservation::id).orElse(0L),
                    roomId, LocalDate.parse(date.getText().trim()), LocalTime.parse(start.getText().trim()),
                    LocalTime.parse(end.getText().trim()), motive.getText().trim());
            Request request = new Request(selection.isEmpty() ? Action.CREATE_RESERVATION : Action.UPDATE_RESERVATION,
                    data);
            JButton actionButton = selection.isEmpty() ? create : edit;
            SwingTasks.run(this, actionButton, () -> session.send(request), response -> {
                if (!response.success()) {
                    SwingTasks.showError(this, response.message());
                } else {
                    JOptionPane.showMessageDialog(this, response.message());
                    reload();
                }
            });
        } catch (RuntimeException ex) {
            SwingTasks.showError(this, "Saisie invalide : vérifiez les identifiants, la date et les heures.");
        }
    }

    private void cancelSelected() {
        Optional<Reservation> selection = selectedReservation();
        if (selection.isEmpty()) {
            return;
        }
        Reservation selected = selection.orElseThrow();
        if (JOptionPane.showConfirmDialog(this,
                "Annuler la réservation n° " + selected.id() + " ?", "Confirmation",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        SwingTasks.run(this, cancel,
                () -> session.send(new Request(Action.CANCEL_RESERVATION, new IdData(selected.id()))),
                response -> {
                    if (!response.success()) {
                        SwingTasks.showError(this, response.message());
                    } else {
                        reload();
                    }
                });
    }

    private void exportCsv() {
        SwingTasks.run(this, export, () -> {
            List<Reservation> reservations = fetchReservations();
            return CsvExporter.export(reservations, Path.of("exports"));
        }, file -> JOptionPane.showMessageDialog(this, "Export créé : " + file.toAbsolutePath()));
    }

    private void saveBackup() {
        SwingTasks.run(this, backup, () -> {
            List<Reservation> reservations = fetchReservations();
            Path file = Path.of("backups", "reservations-" + System.currentTimeMillis() + ".bin");
            ReservationBackup.write(reservations, file);
            return file;
        }, file -> JOptionPane.showMessageDialog(this, "Sauvegarde créée : " + file.toAbsolutePath()));
    }

    private void loadBackup() {
        JFileChooser chooser = new JFileChooser(Path.of("backups").toFile());
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        SwingTasks.run(this, readBackup, () -> ReservationBackup.read(file), reservations ->
                JOptionPane.showMessageDialog(this, reservations.size()
                        + " réservation(s) lue(s). La base n'a pas été modifiée."));
    }

    private List<Reservation> fetchReservations() throws IOException, ClassNotFoundException {
        Response response = session.send(new Request(Action.LIST_RESERVATIONS, null));
        ensureSuccess(response);
        return (List<Reservation>) response.data();
    }

    private Optional<Reservation> selectedReservation() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une réservation.");
            return Optional.empty();
        }
        int modelRow = table.convertRowIndexToModel(selected);
        return Optional.of(model.reservations().get(modelRow));
    }

    private static void ensureSuccess(Response response) throws IOException {
        if (!response.success()) {
            throw new IOException(response.message());
        }
    }

    private static final class ReservationTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Utilisateur", "Salle", "Date",
                "Début", "Fin", "Motif", "Statut"};
        private List<Reservation> reservations = List.of();

        void setReservations(List<Reservation> reservations) {
            this.reservations = List.copyOf(reservations);
            fireTableDataChanged();
        }

        List<Reservation> reservations() {
            return reservations;
        }

        @Override
        public int getRowCount() {
            return reservations.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Reservation reservation = reservations.get(row);
            return switch (column) {
                case 0 -> reservation.id();
                case 1 -> reservation.nomUtilisateur();
                case 2 -> reservation.nomSalle();
                case 3 -> reservation.date();
                case 4 -> reservation.heureDebut();
                case 5 -> reservation.heureFin();
                case 6 -> reservation.motif();
                case 7 -> reservation.statut();
                default -> "";
            };
        }
    }
}
