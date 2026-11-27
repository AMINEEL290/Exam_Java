package ma.reservation.ui;

import ma.reservation.config.AppConfig;
import ma.reservation.client.ClientSession;
import ma.reservation.client.ReservationClient;
import ma.reservation.model.Utilisateur;
import ma.reservation.network.Action;
import ma.reservation.network.LoginData;
import ma.reservation.network.Request;
import ma.reservation.network.Response;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;

public final class LoginFrame extends JFrame {
    private final JTextField email = new JTextField(22);
    private final JPasswordField password = new JPasswordField(22);
    private final JButton login = new JButton("Se connecter");
    private final JLabel message = new JLabel(" ");

    public LoginFrame() {
        super("Réservation de salles - Connexion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(18, 18, 12, 18));
        form.add(new JLabel("Adresse e-mail :"));
        form.add(email);
        form.add(new JLabel("Mot de passe :"));
        form.add(password);
        form.add(new JLabel());
        form.add(login);
        JPanel content = new JPanel(new BorderLayout());
        content.add(form, BorderLayout.CENTER);
        content.add(message, BorderLayout.SOUTH);
        message.setBorder(BorderFactory.createEmptyBorder(0, 18, 12, 18));
        setContentPane(content);
        login.addActionListener(event -> authenticate());
        getRootPane().setDefaultButton(login);
        pack();
        setLocationRelativeTo(null);
    }

    private void authenticate() {
        String enteredEmail = email.getText().trim();
        char[] enteredPassword = password.getPassword();
        if (enteredEmail.isBlank() || enteredPassword.length == 0) {
            message.setText("Saisissez votre adresse e-mail et votre mot de passe.");
            return;
        }
        String host = AppConfig.get("server.host", "localhost");
        login.setEnabled(false);
        message.setText("Connexion au serveur...");
        new SwingWorker<ClientSession, Void>() {
            @Override
            protected ClientSession doInBackground() throws Exception {
                ReservationClient client = new ReservationClient(host);
                try {
                    client.connect();
                    Response response = client.send(new Request(Action.LOGIN,
                            new LoginData(enteredEmail, new String(enteredPassword))));
                    if (!response.success()) {
                        throw new IOException(response.message());
                    }
                    if (!(response.data() instanceof Utilisateur user)) {
                        throw new IOException("Réponse de connexion invalide.");
                    }
                    return new ClientSession(client, user);
                } catch (Exception ex) {
                    try {
                        client.close();
                    } catch (IOException closeFailure) {
                        ex.addSuppressed(closeFailure);
                    }
                    throw ex;
                }
            }

            @Override
            protected void done() {
                login.setEnabled(true);
                java.util.Arrays.fill(enteredPassword, '\0');
                try {
                    ClientSession session = get();
                    dispose();
                    new DashboardFrame(session).setVisible(true);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    message.setText("Connexion interrompue.");
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    message.setText(cause == null ? "Connexion impossible." : cause.getMessage());
                }
            }
        }.execute();
    }
}
