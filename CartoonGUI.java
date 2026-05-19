import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;

public class CartoonGUI extends JFrame {

    BufferedImage original;
    BufferedImage result;

    JLabel imageLabel = new JLabel();

    JSlider edgeSlider = new JSlider(50, 250, 150);
    JSlider colorSlider = new JSlider(8, 64, 32);
    JSlider pixelSlider = new JSlider(1, 8, 2);
    JSlider blurSlider = new JSlider(0, 5, 2);

    public CartoonGUI() {
        setTitle("Cartoon Filter App");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel controlPanel = new JPanel(new GridLayout(6, 1));

        JButton openBtn = new JButton("選擇圖片");
        JButton saveBtn = new JButton("儲存結果");

        controlPanel.add(openBtn);
        controlPanel.add(makePanel("線條強度", edgeSlider));
        controlPanel.add(makePanel("色彩區塊", colorSlider));
        controlPanel.add(makePanel("降像素大小", pixelSlider));
        controlPanel.add(makePanel("模糊程度", blurSlider));
        controlPanel.add(saveBtn);

        add(controlPanel, BorderLayout.WEST);

        imageLabel.setHorizontalAlignment(JLabel.CENTER);
        add(new JScrollPane(imageLabel), BorderLayout.CENTER);

        openBtn.addActionListener(e -> openImage());
        saveBtn.addActionListener(e -> saveImage());

        edgeSlider.addChangeListener(e -> updateImage());
        colorSlider.addChangeListener(e -> updateImage());
        pixelSlider.addChangeListener(e -> updateImage());
        blurSlider.addChangeListener(e -> updateImage());
    }

    JPanel makePanel(String title, JSlider slider) {
        JPanel p = new JPanel(new BorderLayout());
        JLabel label = new JLabel(title + "：" + slider.getValue());

        slider.addChangeListener(e -> label.setText(title + "：" + slider.getValue()));

        p.add(label, BorderLayout.NORTH);
        p.add(slider, BorderLayout.CENTER);
        return p;
    }

    void openImage() {
        JFileChooser chooser = new JFileChooser();

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                original = ImageIO.read(chooser.getSelectedFile());
                updateImage();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "圖片讀取失敗");
            }
        }
    }

    void saveImage() {
        if (result == null) return;

        try {
            ImageIO.write(result, "png", new File("cartoon_result.png"));
            JOptionPane.showMessageDialog(this, "已儲存 cartoon_result.png");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "儲存失敗");
        }
    }

    void updateImage() {
        if (original == null) return;

        BufferedImage img = original;

        for (int i = 0; i < blurSlider.getValue(); i++) {
            img = blur(img);
        }

        BufferedImage pixel = pixelate(img, pixelSlider.getValue());
        BufferedImage color = cartoonColor(pixel, colorSlider.getValue());
        BufferedImage edge = edgeDetect(img, edgeSlider.getValue());

        result = combine(color, edge);

        Image scaled = result.getScaledInstance(700, -1, Image.SCALE_SMOOTH);
        imageLabel.setIcon(new ImageIcon(scaled));
    }

    BufferedImage blur(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);

        int[][] k = {
                {1, 2, 1},
                {2, 4, 2},
                {1, 2, 1}
        };

        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                int r = 0, g = 0, b = 0;

                for (int yy = -1; yy <= 1; yy++) {
                    for (int xx = -1; xx <= 1; xx++) {
                        Color c = new Color(img.getRGB(x + xx, y + yy));
                        int weight = k[yy + 1][xx + 1];

                        r += c.getRed() * weight;
                        g += c.getGreen() * weight;
                        b += c.getBlue() * weight;
                    }
                }

                out.setRGB(x, y, new Color(r / 16, g / 16, b / 16).getRGB());
            }
        }

        return out;
    }

    BufferedImage pixelate(BufferedImage img, int size) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < h; y += size) {
            for (int x = 0; x < w; x += size) {
                Color c = new Color(img.getRGB(x, y));

                for (int yy = y; yy < y + size && yy < h; yy++) {
                    for (int xx = x; xx < x + size && xx < w; xx++) {
                        out.setRGB(xx, yy, c.getRGB());
                    }
                }
            }
        }

        return out;
    }

    BufferedImage cartoonColor(BufferedImage img, int level) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color c = new Color(img.getRGB(x, y));

                int r = (c.getRed() / level) * level;
                int g = (c.getGreen() / level) * level;
                int b = (c.getBlue() / level) * level;

                r = clamp((int)(r * 1.05 + 5));
                g = clamp((int)(g * 1.05 + 5));
                b = clamp((int)(b * 1.05 + 5));

                out.setRGB(x, y, new Color(r, g, b).getRGB());
            }
        }

        return out;
    }

    BufferedImage edgeDetect(BufferedImage img, int threshold) {
        int w = img.getWidth();
        int h = img.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);

        int[][] gray = new int[w][h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color c = new Color(img.getRGB(x, y));
                gray[x][y] = (c.getRed() + c.getGreen() + c.getBlue()) / 3;
            }
        }

        int[][] gx = {
                {-1, 0, 1},
                {-2, 0, 2},
                {-1, 0, 1}
        };

        int[][] gy = {
                {-1, -2, -1},
                {0, 0, 0},
                {1, 2, 1}
        };

        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                int sx = 0, sy = 0;

                for (int yy = -1; yy <= 1; yy++) {
                    for (int xx = -1; xx <= 1; xx++) {
                        int g = gray[x + xx][y + yy];

                        sx += g * gx[yy + 1][xx + 1];
                        sy += g * gy[yy + 1][xx + 1];
                    }
                }

                int edge = (int)Math.sqrt(sx * sx + sy * sy);

                if (edge > threshold) {
                    out.setRGB(x, y, Color.BLACK.getRGB());
                } else {
                    out.setRGB(x, y, Color.WHITE.getRGB());
                }
            }
        }

        return out;
    }

    BufferedImage combine(BufferedImage color, BufferedImage edge) {
        int w = color.getWidth();
        int h = color.getHeight();

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color e = new Color(edge.getRGB(x, y));

                if (e.getRed() < 100) {
                    out.setRGB(x, y, new Color(30, 25, 20).getRGB());
                } else {
                    out.setRGB(x, y, color.getRGB(x, y));
                }
            }
        }

        return out;
    }

    int clamp(int v) {
        if (v < 0) return 0;
        if (v > 255) return 255;
        return v;
    }

    public static void main(String[] args) {
        new CartoonGUI().setVisible(true);
    }
}