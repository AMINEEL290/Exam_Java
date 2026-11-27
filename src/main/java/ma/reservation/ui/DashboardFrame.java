package ma.reservation.ui;

import ma.reservation.client.ClientSession;
import ma.reservation.model.Role;
import ma.reservation.network.Action;
import ma.reservation.network.DashboardStats;
import ma.reservation.network.Request;
import ma.reservation.network.Response;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;

public final class DashboardFrame extends JFrame {
    private final ClientSession session;
    private final JLabel stats = new JLabel("Chargement des statistiques...");
    private final JButton refresh = new JButton("Actualiser");

    public DashboardFrame(ClientSession session) {
        super("Gestion des réservations - " + session.user().nom());
        this.session = session;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(950, 620);
        setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                try {
                    DashboardFrame.this.session.close();
                } catch (IOException ex) {
                    SwingTasks.showError(DashboardFrame.this, "Erreur de fermeture : " + ex.getMessage());
                }
                dispose();
            }
        });

        JTabbedPane tabs = new JTabbedPane();
        JPanel overview = new JPanel(new BorderLayout(8, 8));
        overview.add(new JLabel("Connecté : " + session.user().nom() + " (" + session.user().role() + ")"),
                BorderLayout.NORTH);
        overview.add(stats, BorderLayout.CENTER);
        JPanel overviewActions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        overviewActions.add(refresh);
        overview.add(overviewActions, BorderLayout.SOUTH);
        tabs.addTab("Tableau de bord", overview);
        tabs.addTab("Réservations", new ReservationPanel(session));
        if (session.user().role() == Role.ADMIN) {
            tabs.addTab("Gestion des salles", new SalleManagementPanel(session));
        }
        setContentPane(tabs);
        refresh.addActionListener(event -> refreshStats());
        refreshStats();
    }

    private void refreshStats() {
        SwingTasks.run(this, refresh, () -> send(new Request(Action.DASHBOARD_STATS, null)), response -> {
            if (!response.success()) {
                SwingTasks.showError(this, response.message());
                return;
            }
            DashboardStats result = (DashboardStats) response.data();
            stats.setText("<html><h2>Vue d'ensemble</h2>"
                    + "Salles : " + result.roomCount() + "<br>"
                    + "Réservations visibles : " + result.reservationCount() + "<br>"
                    + "Confirmées : " + result.confirmedCount() + "<br>"
                    + "Annulées : " + result.cancelledCount() + "</html>");
        });
    }

    private Response send(Request request) throws IOException, ClassNotFoundException {
        Response response = session.send(request);
        if (!response.success()) {
            throw new IOException(response.message());
        }
        return response;
    }
}
