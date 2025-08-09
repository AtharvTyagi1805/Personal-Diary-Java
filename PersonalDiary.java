import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.HashMap;

public class PersonalDiary extends JFrame {
    private JTextPane leftPage, rightPage;
    private JLabel pageLabel;
    private JButton nextBtn, prevBtn, saveBtn;
    private int currentSpread = 1;
    private HashMap<Integer, String> diaryEntries = new HashMap<>();

    private JPanel pagePanel;
    private JLayeredPane layeredPane;
    
    public PersonalDiary() {
        setTitle("Personal Diary");
        setSize(800, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        loadEntries();

        pagePanel = new JPanel(new GridLayout(1, 2));
        pagePanel.setBounds(0, 0, 800, 400);
        leftPage = new JTextPane();
        rightPage = new JTextPane();
        styleTextPane(leftPage);
        styleTextPane(rightPage);
        pagePanel.add(new JScrollPane(leftPage));
        pagePanel.add(new JScrollPane(rightPage));

        layeredPane = new JLayeredPane();
        layeredPane.setPreferredSize(new Dimension(800, 400));
        layeredPane.add(pagePanel, Integer.valueOf(0));
        pagePanel.setBounds(0, 0, 800, 400);

        JPanel controlPanel = new JPanel(new BorderLayout());
        JPanel navPanel = new JPanel();
        prevBtn = new JButton("<< Previous");
        nextBtn = new JButton("Next >>");
        saveBtn = new JButton("Save Entry");
        navPanel.add(prevBtn);
        navPanel.add(saveBtn);
        navPanel.add(nextBtn);
        pageLabel = new JLabel("", SwingConstants.CENTER);
        controlPanel.add(pageLabel, BorderLayout.NORTH);
        controlPanel.add(navPanel, BorderLayout.SOUTH);

        add(layeredPane, BorderLayout.CENTER);
        add(controlPanel, BorderLayout.SOUTH);

        prevBtn.addActionListener(e -> {
            if (currentSpread > 1) {
                saveCurrentSpread();
                startFlipAnimation(1, -1);
            }
        });

        nextBtn.addActionListener(e -> {
            saveCurrentSpread();
            startFlipAnimation(-1, 1);
        });

        saveBtn.addActionListener(e -> saveEntries());

        loadSpreadContent();
        setVisible(true);
    }

    private void styleTextPane(JTextPane pane) {
        pane.setFont(new Font("Serif", Font.PLAIN, 16));
        pane.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
    }

    private void loadSpreadContent() {
        int leftPageNumber = 2 * currentSpread - 1;
        int rightPageNumber = 2 * currentSpread;
        pageLabel.setText("Page: " + leftPageNumber + " - " + rightPageNumber);

        if (currentSpread == 1) {
            leftPage.setContentType("text/plain");
            leftPage.setText("");
            leftPage.setEditable(false);
            leftPage.setBackground(new Color(222, 184, 135)); 

            rightPage.setContentType("text/html");
            String html = "<html><body style='text-align: center; margin-top: 40%; align-items: center;'>" +
                          "<h1 style='color: blue; font-weight: bold;'>Personal Diary For Atharv</h1>" +
                          "</body></html>";
            rightPage.setText(html);
            rightPage.setEditable(false);
            rightPage.setBackground(Color.WHITE);
        } else {
            leftPage.setContentType("text/plain");
            rightPage.setContentType("text/plain");
            leftPage.setEditable(true);
            rightPage.setEditable(true);
            leftPage.setBackground(Color.WHITE);
            rightPage.setBackground(Color.WHITE);
            leftPage.setText(diaryEntries.getOrDefault(leftPageNumber, ""));
            rightPage.setText(diaryEntries.getOrDefault(rightPageNumber, ""));
        }
    }

    private void saveCurrentSpread() {
        if (currentSpread >= 2) {
            int leftPageNumber = 2 * currentSpread - 1;
            int rightPageNumber = 2 * currentSpread;
            diaryEntries.put(leftPageNumber, leftPage.getText());
            diaryEntries.put(rightPageNumber, rightPage.getText());
        }
    }

    private void saveEntries() {
        saveCurrentSpread();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("diary_entries.txt"))) {
            for (int page : diaryEntries.keySet()) {
                writer.write(page + "===" + diaryEntries.get(page) + "\n");
            }
            JOptionPane.showMessageDialog(this, "Diary Saved!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error Saving Diary!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadEntries() {
        try (BufferedReader reader = new BufferedReader(new FileReader("diary_entries.txt"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("===", 2);
                if (parts.length == 2) {
                    diaryEntries.put(Integer.parseInt(parts[0]), parts[1]);
                }
            }
        } catch (IOException ignored) { }
    }

    private void startFlipAnimation(int animationDir, int pageDelta) {
        FlipAnimationPanel flipPanel = new FlipAnimationPanel(animationDir, pageDelta);
        flipPanel.setBounds(0, 0, layeredPane.getWidth(), layeredPane.getHeight());
        layeredPane.add(flipPanel, Integer.valueOf(1));
        flipPanel.start();
    }

    private class FlipAnimationPanel extends JPanel {
        private BufferedImage capturedImage;
        private Timer timer;
        private int animationDir; 
        private int pageDelta;    
        private double progress = 0; 

        public FlipAnimationPanel(int animationDir, int pageDelta) {
            this.animationDir = animationDir;
            this.pageDelta = pageDelta;
            capturedImage = new BufferedImage(pagePanel.getWidth(), pagePanel.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = capturedImage.createGraphics();
            pagePanel.paint(g2d);
            g2d.dispose();
            setOpaque(false);
        }

        public void start() {
            timer = new Timer(20, new ActionListener() {
                public void actionPerformed(ActionEvent e) {
                    progress += 0.05;
                    if (progress >= 1.0) {
                        progress = 1.0;
                        timer.stop();
                        currentSpread += pageDelta;
                        loadSpreadContent();
                        layeredPane.remove(FlipAnimationPanel.this);
                        layeredPane.repaint();
                    } else {
                        repaint();
                    }
                }
            });
            timer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (capturedImage == null) return;
            Graphics2D g2d = (Graphics2D) g.create();
            int width = capturedImage.getWidth();
            int height = capturedImage.getHeight();

            double scale = 1.0 - progress;
            AffineTransform at = new AffineTransform();

            if (animationDir > 0) {
                at.translate(width * (1 - scale), 0);
            } else {
                at.translate(0, 0);
            }
            at.scale(scale, 1.0);
            
            g2d.drawImage(capturedImage, at, null);
            g2d.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(PersonalDiary::new);
    }
}
