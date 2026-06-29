import javax.sound.sampled.*;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.File;

public class AudioPlayer {

    // method to play an audio file without blocking the UI
    public static void play(String filePath) {
        // run on new thread so the swing UI doesn't freeze
        new Thread(() -> {
            File file = new File(filePath);
            // print the absolute path so user can confirm file location
            System.out.println("Looking for audio at: " + file.getAbsolutePath());
            // check file exists before attempting playback
            if (!file.exists()) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(null,
                                "Audio file not found:\n" + file.getAbsolutePath()
                                + "\n\nPlace your .wav files at that location.",
                                "Audio Error", JOptionPane.ERROR_MESSAGE));
                return;
            }
            try {
                AudioInputStream ais = AudioSystem.getAudioInputStream(file);
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                // use a line listener to close the clip after playback finishes
                // clip.drain() is unreliable on Windows and closes too early
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close();
                        try { ais.close(); } catch (Exception ignored) {}
                    }
                });
                // start playback
                clip.start();
            } catch (Exception e) {
                System.out.println("Error playing audio: " + e);
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(null,
                                "Could not play audio file:\n" + e.getMessage(),
                                "Audio Error", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }
}
