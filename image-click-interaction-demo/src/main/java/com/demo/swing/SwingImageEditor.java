package com.demo.swing;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.Stack;

/**
 * 基于Java Swing的图片点击交互编辑器
 * 功能：点击绘制、拖拽绘制、颜色选择、笔刷大小调节、区域填充
 */
public class SwingImageEditor extends JFrame {
    
    private InteractiveImagePanel imagePanel;
    private JToolBar toolBar;
    private Color currentColor = Color.RED;
    private int brushSize = 5;
    private String currentTool = "BRUSH"; // BRUSH, FILL, PICKER
    
    public SwingImageEditor() {
        setTitle("Swing 图片点击交互编辑器");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        initComponents();
        setupLayout();
        setupMenuBar();
        pack();
        setLocationRelativeTo(null);
    }
    
    private void initComponents() {
        // 创建交互式图片面板
        imagePanel = new InteractiveImagePanel();
        
        // 创建工具栏
        toolBar = new JToolBar();
        
        // 打开文件按钮
        JButton openBtn = new JButton("打开图片");
        openBtn.addActionListener(e -> openImage());
        toolBar.add(openBtn);
        
        toolBar.addSeparator();
        
        // 画笔工具
        JButton brushBtn = new JButton("画笔");
        brushBtn.addActionListener(e -> currentTool = "BRUSH");
        toolBar.add(brushBtn);
        
        // 填充工具
        JButton fillBtn = new JButton("填充");
        fillBtn.addActionListener(e -> currentTool = "FILL");
        toolBar.add(fillBtn);
        
        // 取色工具
        JButton pickerBtn = new JButton("取色");
        pickerBtn.addActionListener(e -> currentTool = "PICKER");
        toolBar.add(pickerBtn);
        
        toolBar.addSeparator();
        
        // 颜色选择按钮
        JButton colorBtn = new JButton("选择颜色");
        colorBtn.setBackground(currentColor);
        colorBtn.addActionListener(e -> {
            Color newColor = JColorChooser.showDialog(this, "选择颜色", currentColor);
            if (newColor != null) {
                currentColor = newColor;
                colorBtn.setBackground(currentColor);
            }
        });
        toolBar.add(colorBtn);
        
        // 笔刷大小滑块
        toolBar.add(new JLabel("笔刷大小:"));
        JSlider sizeSlider = new JSlider(1, 50, brushSize);
        sizeSlider.addChangeListener(e -> brushSize = sizeSlider.getValue());
        toolBar.add(sizeSlider);
        
        // 保存按钮
        JButton saveBtn = new JButton("保存");
        saveBtn.addActionListener(e -> saveImage());
        toolBar.add(saveBtn);
    }
    
    private void setupLayout() {
        setLayout(new BorderLayout());
        add(toolBar, BorderLayout.NORTH);
        add(new JScrollPane(imagePanel), BorderLayout.CENTER);
        
        // 状态栏
        JLabel statusLabel = new JLabel("就绪 - 点击打开图片开始编辑");
        add(statusLabel, BorderLayout.SOUTH);
    }
    
    private void setupMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        
        JMenu fileMenu = new JMenu("文件");
        
        JMenuItem openItem = new JMenuItem("打开");
        openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK));
        openItem.addActionListener(e -> openImage());
        fileMenu.add(openItem);
        
        JMenuItem saveItem = new JMenuItem("保存");
        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        saveItem.addActionListener(e -> saveImage());
        fileMenu.add(saveItem);
        
        fileMenu.addSeparator();
        
        JMenuItem exitItem = new JMenuItem("退出");
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);
        
        menuBar.add(fileMenu);
        setJMenuBar(menuBar);
    }
    
    private void openImage() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter(
            "图片文件", "jpg", "jpeg", "png", "gif", "bmp"));
        
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File file = fileChooser.getSelectedFile();
                BufferedImage image = ImageIO.read(file);
                imagePanel.setImage(image);
                pack();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "无法打开图片: " + e.getMessage());
            }
        }
    }
    
    private void saveImage() {
        if (imagePanel.getImage() == null) {
            JOptionPane.showMessageDialog(this, "没有图片可以保存");
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("PNG图片", "png"));
        
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File file = fileChooser.getSelectedFile();
                if (!file.getName().toLowerCase().endsWith(".png")) {
                    file = new File(file.getAbsolutePath() + ".png");
                }
                ImageIO.write(imagePanel.getImage(), "PNG", file);
                JOptionPane.showMessageDialog(this, "图片已保存");
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "保存失败: " + e.getMessage());
            }
        }
    }
    
    /**
     * 交互式图片面板 - 核心的图片编辑组件
     */
    private class InteractiveImagePanel extends JPanel {
        private BufferedImage image;
        private BufferedImage originalImage;
        private boolean isDragging = false;
        
        public InteractiveImagePanel() {
            setPreferredSize(new Dimension(800, 600));
            setBackground(Color.WHITE);
            
            // 创建默认图片用于演示
            createDefaultImage();
            
            // 添加鼠标监听器
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (image == null) return;
                    isDragging = true;
                    handleMouseEvent(e);
                }
                
                @Override
                public void mouseReleased(MouseEvent e) {
                    isDragging = false;
                }
                
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (image == null) return;
                    handleMouseEvent(e);
                }
            });
            
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (image == null || !isDragging) return;
                    if ("BRUSH".equals(currentTool)) {
                        handleMouseEvent(e);
                    }
                }
            });
        }
        
        private void createDefaultImage() {
            // 创建一个带有渐变背景的默认图片用于演示
            image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = image.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            
            // 渐变背景
            GradientPaint gradient = new GradientPaint(0, 0, Color.LIGHT_GRAY, 400, 300, Color.WHITE);
            g2d.setPaint(gradient);
            g2d.fillRect(0, 0, 400, 300);
            
            // 添加一些文字说明
            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("宋体", Font.BOLD, 24));
            g2d.drawString("点击这里开始绘制!", 80, 150);
            g2d.setFont(new Font("宋体", Font.PLAIN, 16));
            g2d.drawString("• 左键绘制  • Shift+左键填充  • 右键取色", 50, 200);
            
            g2d.dispose();
            originalImage = deepCopy(image);
        }
        
        private void handleMouseEvent(MouseEvent e) {
            int x = e.getX();
            int y = e.getY();
            
            // 检查坐标是否在图片范围内
            if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) {
                return;
            }
            
            switch (currentTool) {
                case "BRUSH":
                    drawAtPoint(x, y);
                    break;
                case "FILL":
                    floodFill(x, y, currentColor);
                    break;
                case "PICKER":
                    pickColor(x, y);
                    break;
            }
            
            // 处理快捷键操作
            if (e.isShiftDown() && SwingUtilities.isLeftMouseButton(e)) {
                floodFill(x, y, currentColor);
            } else if (SwingUtilities.isRightMouseButton(e)) {
                pickColor(x, y);
            }
            
            repaint();
        }
        
        private void drawAtPoint(int x, int y) {
            Graphics2D g2d = image.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(currentColor);
            g2d.fillOval(x - brushSize/2, y - brushSize/2, brushSize, brushSize);
            g2d.dispose();
        }
        
        private void floodFill(int x, int y, Color newColor) {
            int targetColor = image.getRGB(x, y);
            int newColorRgb = newColor.getRGB();
            
            if (targetColor == newColorRgb) return;
            
            Stack<Point> stack = new Stack<>();
            stack.push(new Point(x, y));
            
            while (!stack.isEmpty()) {
                Point point = stack.pop();
                int px = point.x, py = point.y;
                
                if (px < 0 || px >= image.getWidth() || py < 0 || py >= image.getHeight()) {
                    continue;
                }
                
                if (image.getRGB(px, py) == targetColor) {
                    image.setRGB(px, py, newColorRgb);
                    
                    stack.push(new Point(px + 1, py));
                    stack.push(new Point(px - 1, py));
                    stack.push(new Point(px, py + 1));
                    stack.push(new Point(px, py - 1));
                }
            }
        }
        
        private void pickColor(int x, int y) {
            int rgb = image.getRGB(x, y);
            currentColor = new Color(rgb);
            
            // 更新工具栏中的颜色按钮
            SwingUtilities.invokeLater(() -> {
                Component[] components = toolBar.getComponents();
                for (Component comp : components) {
                    if (comp instanceof JButton && "选择颜色".equals(((JButton) comp).getText())) {
                        comp.setBackground(currentColor);
                        break;
                    }
                }
            });
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (image != null) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, 
                                   RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2d.drawImage(image, 0, 0, this);
            }
        }
        
        public void setImage(BufferedImage newImage) {
            this.image = deepCopy(newImage);
            this.originalImage = deepCopy(newImage);
            setPreferredSize(new Dimension(image.getWidth(), image.getHeight()));
            revalidate();
            repaint();
        }
        
        public BufferedImage getImage() {
            return image;
        }
        
        private BufferedImage deepCopy(BufferedImage original) {
            BufferedImage copy = new BufferedImage(original.getWidth(), 
                                                 original.getHeight(), 
                                                 original.getType());
            Graphics2D g2d = copy.createGraphics();
            g2d.drawImage(original, 0, 0, null);
            g2d.dispose();
            return copy;
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // 直接启动程序，使用默认外观
            new SwingImageEditor().setVisible(true);
        });
    }
}
