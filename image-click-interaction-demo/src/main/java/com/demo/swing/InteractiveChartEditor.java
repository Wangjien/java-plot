package com.demo.swing;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.util.*;
import java.util.List;

/**
 * 交互式图表编辑器 - 演示如何实现图形元素的点击选择和修改
 * 
 * 核心功能：
 * - 绘制条形图等图形元素
 * - 点击选择图形元素
 * - 修改选中元素的属性（颜色、数值等）
 * - 实时视觉反馈
 */
public class InteractiveChartEditor extends JFrame {
    
    private ChartPanel chartPanel;
    private JToolBar toolBar;
    private JLabel statusLabel;
    private Color[] availableColors = {
        Color.RED, Color.BLUE, Color.GREEN, Color.ORANGE, 
        Color.PINK, Color.CYAN, Color.MAGENTA, Color.YELLOW
    };
    
    public InteractiveChartEditor() {
        setTitle("交互式图表编辑器 - 点击选择和修改图形元素");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        initComponents();
        setupLayout();
        pack();
        setLocationRelativeTo(null);
    }
    
    private void initComponents() {
        // 创建图表面板
        chartPanel = new ChartPanel();
        
        // 创建工具栏
        toolBar = new JToolBar();
        
        JButton addBarBtn = new JButton("添加柱子");
        addBarBtn.addActionListener(e -> chartPanel.addRandomBar());
        toolBar.add(addBarBtn);
        
        JButton clearBtn = new JButton("清除所有");
        clearBtn.addActionListener(e -> chartPanel.clearAll());
        toolBar.add(clearBtn);
        
        toolBar.addSeparator();
        
        JLabel helpLabel = new JLabel("操作提示: 点击柱子选择，右键修改属性");
        toolBar.add(helpLabel);
        
        // 状态栏
        statusLabel = new JLabel("就绪 - 点击添加柱子开始测试");
    }
    
    private void setupLayout() {
        setLayout(new BorderLayout());
        add(toolBar, BorderLayout.NORTH);
        add(new JScrollPane(chartPanel), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }
    
    /**
     * 图形元素基类 - 所有可交互的图形元素都继承此类
     */
    static abstract class GraphicElement {
        protected String id;
        protected Rectangle2D bounds;  // 元素边界矩形
        protected Color color;
        protected boolean selected;
        protected String label;
        
        public GraphicElement(String id, Rectangle2D bounds, Color color, String label) {
            this.id = id;
            this.bounds = bounds;
            this.color = color;
            this.label = label;
            this.selected = false;
        }
        
        // 点击命中检测 - 核心方法
        public boolean contains(Point point) {
            return bounds.contains(point);
        }
        
        // 抽象绘制方法
        public abstract void draw(Graphics2D g2d);
        
        // 绘制选择高亮效果
        protected void drawSelectionHighlight(Graphics2D g2d) {
            if (selected) {
                g2d.setStroke(new BasicStroke(3.0f));
                g2d.setColor(Color.BLACK);
                g2d.draw(bounds);
                
                // 绘制选择句柄
                int handleSize = 6;
                g2d.setColor(Color.WHITE);
                g2d.fillRect((int)bounds.getMaxX() - handleSize/2, 
                           (int)bounds.getMinY() - handleSize/2, 
                           handleSize, handleSize);
                g2d.setColor(Color.BLACK);
                g2d.drawRect((int)bounds.getMaxX() - handleSize/2, 
                           (int)bounds.getMinY() - handleSize/2, 
                           handleSize, handleSize);
            }
        }
        
        // Getters and Setters
        public String getId() { return id; }
        public Color getColor() { return color; }
        public void setColor(Color color) { this.color = color; }
        public boolean isSelected() { return selected; }
        public void setSelected(boolean selected) { this.selected = selected; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public Rectangle2D getBounds() { return bounds; }
    }
    
    /**
     * 条形图柱子元素
     */
    static class BarElement extends GraphicElement {
        private double value;
        private double maxValue;
        
        public BarElement(String id, double x, double y, double width, 
                         double value, double maxValue, Color color, String label) {
            super(id, new Rectangle2D.Double(x, y, width, value), color, label);
            this.value = value;
            this.maxValue = maxValue;
        }
        
        @Override
        public void draw(Graphics2D g2d) {
            // 绘制柱子
            g2d.setColor(color);
            g2d.fill(bounds);
            
            // 绘制边框
            g2d.setColor(Color.DARK_GRAY);
            g2d.setStroke(new BasicStroke(1.0f));
            g2d.draw(bounds);
            
            // 绘制标签
            g2d.setColor(Color.BLACK);
            FontMetrics fm = g2d.getFontMetrics();
            int labelWidth = fm.stringWidth(label);
            g2d.drawString(label, 
                         (int)(bounds.getCenterX() - labelWidth/2), 
                         (int)(bounds.getMaxY() + 15));
            
            // 绘制数值
            String valueStr = String.format("%.1f", value);
            int valueWidth = fm.stringWidth(valueStr);
            g2d.drawString(valueStr,
                         (int)(bounds.getCenterX() - valueWidth/2),
                         (int)(bounds.getCenterY()));
            
            // 绘制选择高亮
            drawSelectionHighlight(g2d);
        }
        
        public double getValue() { return value; }
        
        public void setValue(double value) {
            this.value = value;
            // 更新边界矩形
            bounds.setRect(bounds.getX(), bounds.getY(), bounds.getWidth(), value);
        }
    }
    
    /**
     * 图表面板 - 管理所有图形元素的容器
     */
    class ChartPanel extends JPanel {
        private List<GraphicElement> elements;
        private GraphicElement selectedElement;
        private Random random;
        
        public ChartPanel() {
            setPreferredSize(new Dimension(800, 600));
            setBackground(Color.WHITE);
            
            elements = new ArrayList<>();
            random = new Random();
            
            // 添加鼠标监听器
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    handleMouseClick(e);
                }
                
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isRightMouseButton(e)) {
                        showContextMenu(e.getPoint(), e);
                    }
                }
            });
            
            // 创建初始演示数据
            createSampleChart();
        }
        
        private void createSampleChart() {
            // 创建示例条形图
            String[] labels = {"产品A", "产品B", "产品C", "产品D", "产品E"};
            double[] values = {120, 80, 150, 90, 110};
            double maxValue = 200;
            
            double barWidth = 80;
            double barSpacing = 120;
            double startX = 100;
            double baseY = 400;
            
            for (int i = 0; i < labels.length; i++) {
                double x = startX + i * barSpacing;
                double height = (values[i] / maxValue) * 200; // 最大高度200像素
                double y = baseY - height;
                
                Color color = availableColors[i % availableColors.length];
                BarElement bar = new BarElement(
                    "bar_" + i, x, y, barWidth, height, maxValue, color, labels[i]
                );
                elements.add(bar);
            }
        }
        
        /**
         * 核心方法：处理鼠标点击选择
         */
        private void handleMouseClick(MouseEvent e) {
            Point clickPoint = e.getPoint();
            GraphicElement clickedElement = null;
            
            // 反向遍历，优先选择上层元素
            for (int i = elements.size() - 1; i >= 0; i--) {
                GraphicElement element = elements.get(i);
                if (element.contains(clickPoint)) {
                    clickedElement = element;
                    break;
                }
            }
            
            // 更新选择状态
            if (clickedElement != null) {
                // 取消之前的选择
                if (selectedElement != null) {
                    selectedElement.setSelected(false);
                }
                
                // 选择新元素
                selectedElement = clickedElement;
                selectedElement.setSelected(true);
                
                statusLabel.setText("已选择: " + selectedElement.getLabel() + 
                                  " (ID: " + selectedElement.getId() + ") - 右键修改属性");
            } else {
                // 点击空白区域，取消选择
                if (selectedElement != null) {
                    selectedElement.setSelected(false);
                    selectedElement = null;
                }
                statusLabel.setText("未选中任何元素");
            }
            
            repaint();
        }
        
        /**
         * 显示右键菜单进行元素属性修改
         */
        private void showContextMenu(Point point, MouseEvent e) {
            if (selectedElement == null) return;
            
            JPopupMenu contextMenu = new JPopupMenu();
            
            // 修改颜色
            JMenu colorMenu = new JMenu("修改颜色");
            for (int i = 0; i < availableColors.length; i++) {
                Color color = availableColors[i];
                JMenuItem colorItem = new JMenuItem("颜色 " + (i + 1));
                colorItem.setBackground(color);
                colorItem.addActionListener(ev -> {
                    selectedElement.setColor(color);
                    repaint();
                    statusLabel.setText("已修改 " + selectedElement.getLabel() + " 的颜色");
                });
                colorMenu.add(colorItem);
            }
            contextMenu.add(colorMenu);
            
            // 修改数值（仅针对柱状图）
            if (selectedElement instanceof BarElement) {
                BarElement bar = (BarElement) selectedElement;
                JMenuItem valueItem = new JMenuItem("修改数值");
                valueItem.addActionListener(ev -> {
                    String input = JOptionPane.showInputDialog(
                        this, 
                        "输入新的数值:", 
                        String.format("%.1f", bar.getValue())
                    );
                    
                    if (input != null && !input.trim().isEmpty()) {
                        try {
                            double newValue = Double.parseDouble(input);
                            if (newValue > 0) {
                                double newHeight = (newValue / bar.maxValue) * 200;
                                bar.setValue(newHeight);
                                repaint();
                                statusLabel.setText("已修改 " + bar.getLabel() + " 的数值为: " + newValue);
                            }
                        } catch (NumberFormatException ex) {
                            JOptionPane.showMessageDialog(this, "请输入有效的数字");
                        }
                    }
                });
                contextMenu.add(valueItem);
            }
            
            // 修改标签
            JMenuItem labelItem = new JMenuItem("修改标签");
            labelItem.addActionListener(ev -> {
                String input = JOptionPane.showInputDialog(
                    this, 
                    "输入新的标签:", 
                    selectedElement.getLabel()
                );
                
                if (input != null && !input.trim().isEmpty()) {
                    selectedElement.setLabel(input.trim());
                    repaint();
                    statusLabel.setText("已修改标签为: " + input.trim());
                }
            });
            contextMenu.add(labelItem);
            
            contextMenu.addSeparator();
            
            // 删除元素
            JMenuItem deleteItem = new JMenuItem("删除元素");
            deleteItem.addActionListener(ev -> {
                elements.remove(selectedElement);
                selectedElement = null;
                repaint();
                statusLabel.setText("已删除元素");
            });
            contextMenu.add(deleteItem);
            
            contextMenu.show(this, (int)point.getX(), (int)point.getY());
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // 绘制坐标轴
            drawAxes(g2d);
            
            // 绘制所有图形元素
            for (GraphicElement element : elements) {
                element.draw(g2d);
            }
            
            // 绘制说明
            drawInstructions(g2d);
        }
        
        private void drawAxes(Graphics2D g2d) {
            g2d.setColor(Color.GRAY);
            g2d.setStroke(new BasicStroke(2.0f));
            
            // Y轴
            g2d.drawLine(80, 200, 80, 420);
            // X轴
            g2d.drawLine(80, 400, 700, 400);
            
            // 坐标轴标签
            g2d.setColor(Color.BLACK);
            g2d.drawString("数值", 30, 300);
            g2d.drawString("产品类别", 350, 440);
        }
        
        private void drawInstructions(Graphics2D g2d) {
            g2d.setColor(Color.DARK_GRAY);
            g2d.setFont(new Font("Arial", Font.PLAIN, 12));
            
            String[] instructions = {
                "交互式图表编辑器演示",
                "• 左键点击选择图形元素",
                "• 右键打开属性修改菜单", 
                "• 可以修改颜色、数值、标签等属性",
                "• 支持删除元素"
            };
            
            int y = 30;
            for (String instruction : instructions) {
                g2d.drawString(instruction, 20, y);
                y += 20;
            }
        }
        
        public void addRandomBar() {
            double value = 50 + random.nextDouble() * 150;
            double height = (value / 200.0) * 200;
            double x = 100 + elements.size() * 120;
            double y = 400 - height;
            
            Color color = availableColors[random.nextInt(availableColors.length)];
            String label = "新柱子" + (elements.size() + 1);
            
            BarElement newBar = new BarElement(
                "bar_" + elements.size(), x, y, 80, height, 200, color, label
            );
            
            elements.add(newBar);
            repaint();
            
            statusLabel.setText("已添加新柱子: " + label);
        }
        
        public void clearAll() {
            elements.clear();
            selectedElement = null;
            repaint();
            statusLabel.setText("已清除所有元素");
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new InteractiveChartEditor().setVisible(true);
        });
    }
}
