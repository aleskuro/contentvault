package com.contentvault.view.library;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JComponent;
import javax.swing.TransferHandler;

import com.contentvault.model.Attachment;
import com.contentvault.model.Resource;
import com.contentvault.view.MainFrame;
import com.contentvault.view.component.Dialogs;

/** Copies files into the vault without freezing the window. */
public final class Uploads {

    private Uploads() {
    }

    /** What was copied, and a message for every file that was not. */
    private record Copied(List<Attachment> files, List<String> problems) {
    }

    /** Copies the files and hands them over. A file that fails does not stop the others. */
    public static void copy(MainFrame window, List<Path> paths, Consumer<List<Attachment>> whenDone) {
        if (paths.isEmpty()) {
            return;
        }
        window.inBackground(paths.size() == 1 ? "Adding " + paths.get(0).getFileName() + "…" : "Adding " + paths.size() + " files…", () -> {
            Copied copied = new Copied(new ArrayList<>(), new ArrayList<>());
            for (Path path : paths) {
                try {
                    copied.files().add(window.getApp().library().copyIn(path));
                } catch (IOException | RuntimeException problem) {
                    copied.problems().add(path.getFileName() + ": " + problem.getMessage());
                }
            }
            return copied;
        }, copied -> {
            if (!copied.files().isEmpty()) {
                whenDone.accept(copied.files());
            }
            if (!copied.problems().isEmpty()) {
                Dialogs.message(window, copied.files().isEmpty() ? "Not added" : "Some files were not added", String.join("\n", copied.problems()));
            }
        });
    }

    /** Adds files to the content library. */
    public static void toLibrary(MainFrame window, List<Path> paths, Consumer<List<Resource>> whenDone) {
        copy(window, paths, files -> window.runWithFiles(() -> {
            List<Resource> added = new ArrayList<>();
            for (Attachment file : files) {
                added.add(window.getApp().library().addFile(file, null));
            }
            window.toast(added.size() == 1 ? "File added to the library" : added.size() + " files added to the library");
            whenDone.accept(added);
        }));
    }

    /** Lets files be dropped on a component from the desktop. */
    public static void acceptDrops(JComponent component, Consumer<List<Path>> whenDropped) {
        component.setTransferHandler(new TransferHandler() {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean canImport(TransferSupport support) {
                return support.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
            }

            @Override
            public boolean importData(TransferSupport support) {
                try {
                    List<?> files = (List<?>) support.getTransferable().getTransferData(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
                    List<Path> paths = files.stream().map(file -> ((java.io.File) file).toPath()).toList();
                    javax.swing.SwingUtilities.invokeLater(() -> whenDropped.accept(paths));
                    return true;
                } catch (java.awt.datatransfer.UnsupportedFlavorException | IOException problem) {
                    return false;
                }
            }
        });
    }
}
