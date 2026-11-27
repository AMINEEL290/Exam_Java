package ma.reservation.ui;

import ma.reservation.client.ClientSession;
import ma.reservation.model.Salle;
import ma.reservation.network.Action;
import ma.reservation.network.IdData;
import ma.reservation.network.Request;
import ma.reservation.network.Response;
import ma.reservation.network.RoomData;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

public final class SalleManagementPanel extends JPanel {
    private final ClientSession session;
    private final RoomTableModel model = new RoomTableModel();
    private final JTable table = new JTable(model);
    private final JButton refresh = new JButton("Actualiser");
    private final JButton add = new JButton("Ajouter");
    private final JButton edit = new JButton("Modifier");
    private final JButton delete = new JButton("Supprimer");

    public SalleManagementPanel(ClientSession session) {
        super(new BorderLayout(6, 6));
        this.session = session;
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(refresh);
        actions.add(add);
        actions.add(edit);
        actions.add(delete);
        add(actions, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh.addActionListener(event -> reload());
        add.addActionListener(event -> editRoom(Optional.empty()));
        edit.addActionListener(event -> {
            selectedRoom().ifPresent(room -> editRoom(Optional.of(room)));
        });
        delete.addActionListener(event -> deleteRoom());
        reload();
    }

    private void reload() {
        SwingTasks.run(this, refresh, () -> session.send(new Request(Action.LIST_ROOMS, null)), response -> {
            if (!response.success()) {
                SwingTasks.showError(this, response.message());
            } else {
                model.setRooms((List<Salle>) response.data());
            }
        });
    }

    private void editRoom(Optional<Salle> selection) {
        JTextField name = new JTextField(selection.map(Salle::nom).orElse(""));
        JTextField type = new JTextField(selection.map(Salle::type).orElse(""));
        JTextField capacity = new JTextField(selection.map(room -> Integer.toString(room.capacite())).orElse(""));
        JCheckBox available = new JCheckBox("Salle disponible",
                selection.map(Salle::disponible).orElse(true));
        Object[] fields = {"Nom :", name, "Type :", type, "Capacité :", capacity, available};
        if (JOptionPane.showConfirmDialog(this, fields,
                selection.isEmpty() ? "Ajouter une salle" : "Modifier une salle",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int parsedCapacity = Integer.parseInt(capacity.getText().trim());
            RoomData data = new RoomData(selection.map(Salle::id).orElse(0L), name.getText().trim(),
                    type.getText().trim(), parsedCapacity, available.isSelected());
            Action action = selection.isEmpty() ? Action.ADD_ROOM : Action.UPDATE_ROOM;
            SwingTasks.run(this, selection.isEmpty() ? add : edit,
                    () -> session.send(new Request(action, data)), response -> {
                        if (!response.success()) {
                            SwingTasks.showError(this, response.message());
                        } else {
                            reload();
                        }
                    });
        } catch (NumberFormatException ex) {
            SwingTasks.showError(this, "La capacité doit être un nombre entier positif.");
        }
    }

    private void deleteRoom() {
        Optional<Salle> selection = selectedRoom();
        if (selection.isEmpty()) {
            return;
        }
        Salle room = selection.orElseThrow();
        if (JOptionPane.showConfirmDialog(this,
                "Supprimer la salle « " + room.nom() + " » ?", "Confirmation",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        SwingTasks.run(this, delete,
                () -> session.send(new Request(Action.DELETE_ROOM, new IdData(room.id()))), response -> {
                    if (!response.success()) {
                        SwingTasks.showError(this, response.message());
                    } else {
                        reload();
                    }
                });
    }

    private Optional<Salle> selectedRoom() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une salle.");
            return Optional.empty();
        }
        return Optional.of(model.rooms().get(table.convertRowIndexToModel(row)));
    }

    private static final class RoomTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Nom", "Type", "Capacité", "Disponible"};
        private List<Salle> rooms = List.of();

        void setRooms(List<Salle> rooms) {
            this.rooms = List.copyOf(rooms);
            fireTableDataChanged();
        }

        List<Salle> rooms() {
            return rooms;
        }

        @Override
        public int getRowCount() {
            return rooms.size();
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
            Salle room = rooms.get(row);
            return switch (column) {
                case 0 -> room.id();
                case 1 -> room.nom();
                case 2 -> room.type();
                case 3 -> room.capacite();
                case 4 -> room.disponible() ? "Oui" : "Non";
                default -> "";
            };
        }
    }
}
