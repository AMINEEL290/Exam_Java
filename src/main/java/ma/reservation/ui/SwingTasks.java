package ma.reservation.ui;

import javax.swing.AbstractButton;
import javax.swing.JOptionPane;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

final class SwingTasks {
    private SwingTasks() {
    }

    static <T> void run(Component owner, AbstractButton button, Callable<T> operation, Consumer<T> success) {
        button.setEnabled(false);
        new javax.swing.SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                button.setEnabled(true);
                try {
                    success.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError(owner, "Opération interrompue.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    showError(owner, cause == null ? "Une erreur est survenue." : cause.getMessage());
                }
            }
        }.execute();
    }

    static void showError(Component owner, String message) {
        JOptionPane.showMessageDialog(owner,
                message == null || message.isBlank() ? "Une erreur est survenue." : message,
                "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
