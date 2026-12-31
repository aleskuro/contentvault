package com.contentvault;

import java.nio.file.Path;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import com.contentvault.controller.AppContext;
import com.contentvault.data.DataAccessException;
import com.contentvault.view.LoginFrame;
import com.contentvault.view.component.Dialogs;
import com.contentvault.view.theme.Theme;

/** Starts Content Vault. */
public final class Main {

    /** Set this system property to keep the data somewhere else, for example -Dcontentvault.home=D:\vault */
    private static final String FOLDER_PROPERTY = "contentvault.home";

    private Main() {
    }

    public static void main(String[] args) {
        // One window decoration on every system, in the colours of the theme.
        System.setProperty("flatlaf.useWindowDecorations", "true");
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        Path folder = Path.of(System.getProperty(FOLDER_PROPERTY, Path.of(System.getProperty("user.home"), "ContentVault").toString()));
        AppContext app;
        try {
            app = new AppContext(folder);
        } catch (DataAccessException problem) {
            Theme.install(false);
            JOptionPane.showMessageDialog(null, "Content Vault could not open its data in\n" + folder + "\n\n" + problem.getMessage(),
                    "Content Vault", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Theme.install(Theme.DARK.equals(app.getSetting(Theme.SETTING, Theme.LIGHT)));
        Thread.setDefaultUncaughtExceptionHandler((thread, problem) -> SwingUtilities.invokeLater(() -> report(problem)));
        new LoginFrame(app).setVisible(true);
    }

    /** An error nobody expected. The program keeps running, because everything saved so far is safe. */
    private static void report(Throwable problem) {
        problem.printStackTrace();
        Dialogs.message(null, "Something went wrong", "The last action did not work. Everything that was saved before is still there."
                + "\n\nDetails: " + problem);
    }
}
