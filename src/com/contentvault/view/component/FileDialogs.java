package com.contentvault.view.component;

import java.awt.Component;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.formdev.flatlaf.util.SystemFileChooser;

/** The system's own windows for choosing files, and opening things in other programs. */
public final class FileDialogs {

    private FileDialogs() {
    }

    public static List<Path> chooseFiles(Component owner, boolean several) {
        SystemFileChooser chooser = new SystemFileChooser();
        chooser.setMultiSelectionEnabled(several);
        List<Path> files = new ArrayList<>();
        if (chooser.showOpenDialog(owner) == SystemFileChooser.APPROVE_OPTION) {
            for (File file : several ? chooser.getSelectedFiles() : new File[] {chooser.getSelectedFile()}) {
                files.add(file.toPath());
            }
        }
        return files;
    }

    /** Asks where to save. Returns null when the window was closed without choosing. */
    public static Path chooseTarget(Component owner, String suggestedName) {
        SystemFileChooser chooser = new SystemFileChooser();
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), suggestedName));
        return chooser.showSaveDialog(owner) == SystemFileChooser.APPROVE_OPTION ? chooser.getSelectedFile().toPath() : null;
    }

    public static void openFile(Path file) throws IOException {
        if (!Desktop.isDesktopSupported()) {
            throw new IOException("This computer cannot open files from other programs");
        }
        Desktop.getDesktop().open(file.toFile());
    }

    public static void openWebsite(String address) throws IOException {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            throw new IOException("This computer cannot open web pages from other programs");
        }
        Desktop.getDesktop().browse(URI.create(address));
    }
}
