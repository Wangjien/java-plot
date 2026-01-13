package com.demo.swing;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;
import java.util.Random;

/**
 * 简洁版图表面板 - 专注于解决界面混乱问题
 */
class CleanChartPanel extends JPanel {
    
    private List<GraphicElement> elements;
    private Set<GraphicElement> selectedElements;
    private EnhancedInteractiveChartEditor.PropertyPanel propertyPanel;
    
    // 拖拽状态
    private boolean isDragging = false;
    private Point dragStartPoint;
    private Point lastMousePoint;
    
    private Color[] availableColors = {
        Color.RED, Color.BLUE, Color.GREEN, Color.ORANGE, 
        Color.PINK, Color.CYAN, Color.MAGENTA, Color.YELLOW
    };
    private Random random = new Random();
    
    public CleanChartPanel() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);
        
        elements = new ArrayList<>();
        selectedElements = new HashSet<>();
        
        initMouseHandlers();
        createCleanChart();
        
        setFocusable(true);
        requestFocusInWindow();
    }
    
    private void initMouseHandlers() {
        CleanMouseHandler mouseHandler = new CleanMouseHandler();
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }
    
    private void createCleanChart() {
        // 完全清空，确保干净状态
        elements.clear();
        selectedElements.clear();
        
        // 创建4个柱子，位置明确
        String[] labels = {"产品A", "产品B", "产品C", "产品D"};
        double[] values = {120, 80, 150, 90};
        
        for (int i = 0; i < labels.length; i++) {
            double x = 100 + i * 120;  // 明确的x坐标
            double height = values[i];
            double y = 400 - height;   // 明确的y坐标
            
            BarElement bar = new BarElement(
                "bar_" + i, x, y, 80, height, 200, 
                availableColors[i % availableColors.length], labels[i]
            );
            
            // 强制设置为未选中
            bar.setSelected(false);
            
            elements.add(bar);
        }
        
        // 添加饼图在右上角
        PieElement pie = new PieElement(
            "pie_sample", 650, 150, 50,
            0, 60, Color.BLUE, "饼图示例"
        );
        pie.setSelected(false);
        elements.add(pie);
        
        repaint();
    }
    
    public void setPropertyPanel(EnhancedInteractiveChartEditor.PropertyPanel propertyPanel) {
        this.propertyPanel = propertyPanel;
    }
    
    public List<GraphicElement> getSelectedElements() {
        return new ArrayList<>(selectedElements);
    }
    
    public void addRandomBar() {
        double value = 50 + random.nextDouble() * 100;
        double height = value;
        double x = 100 + elements.size() * 120;
        double y = 400 - height;
        
        BarElement newBar = new BarElement(
            "bar_" + elements.size(), x, y, 80, height, 200,
            availableColors[random.nextInt(availableColors.length)],
            "柱子" + (elements.size() + 1)
        );
        
        newBar.setSelected(false);
        elements.add(newBar);
        repaint();
    }
    
    public void addPieSlice() {
        PieElement pie = new PieElement(
            "pie_" + elements.size(), 650, 150, 50,
            0, 60, availableColors[random.nextInt(availableColors.length)],
            "饼图" + (elements.size() + 1)
        );
        pie.setSelected(false);
        elements.add(pie);
        repaint();
    }
    
    public void selectAll() {
        selectedElements.clear();
        for (GraphicElement element : elements) {
            element.setSelected(true);
            selectedElements.add(element);
        }
        updatePropertyPanel();
        repaint();
    }
    
    public void clearSelection() {
        for (GraphicElement element : selectedElements) {
            element.setSelected(false);
        }
        selectedElements.clear();
        updatePropertyPanel();
        repaint();
    }
    
    public void deleteSelected() {
        elements.removeAll(selectedElements);
        selectedElements.clear();
        updatePropertyPanel();
        repaint();
    }
    
    public void clearAll() {
        elements.clear();
        selectedElements.clear();
        updatePropertyPanel();
        repaint();
    }
    
    public void alignSelected(String direction) {
        if (selectedElements.size() < 2) return;
        
        List<GraphicElement> selected = new ArrayList<>(selectedElements);
        
        switch (direction) {
            case "left":
                double leftmostX = selected.stream()
                    .mapToDouble(e -> e.getBounds().getX())
                    .min().orElse(0);
                for (GraphicElement element : selected) {
                    Rectangle2D bounds = element.getBounds();
                    bounds.setRect(leftmostX, bounds.getY(), bounds.getWidth(), bounds.getHeight());
                }
                break;
                
            case "center":
                double centerX = selected.stream()
                    .mapToDouble(e -> e.getBounds().getCenterX())
                    .average().orElse(0);
                for (GraphicElement element : selected) {
                    Rectangle2D bounds = element.getBounds();
                    bounds.setRect(centerX - bounds.getWidth()/2, bounds.getY(), 
                                 bounds.getWidth(), bounds.getHeight());
                }
                break;
        }
        
        repaint();
    }
    
    private void updatePropertyPanel() {
        if (propertyPanel != null) {
            propertyPanel.updateForSelectedElements(getSelectedElements());
        }
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // 绘制背景网格
        drawGrid(g2d);
        
        // 绘制坐标轴
        drawAxes(g2d);
        
        // 绘制所有元素
        for (GraphicElement element : elements) {
            element.draw(g2d);
        }
        
        // 绘制说明
        drawInstructions(g2d);
    }
    
    private void drawGrid(Graphics2D g2d) {
        g2d.setColor(new Color(240, 240, 240));
        g2d.setStroke(new BasicStroke(0.5f));
        
        for (int x = 0; x < getWidth(); x += 20) {
            g2d.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += 20) {
            g2d.drawLine(0, y, getWidth(), y);
        }
    }
    
    private void drawAxes(Graphics2D g2d) {
        g2d.setColor(Color.GRAY);
        g2d.setStroke(new BasicStroke(2.0f));
        g2d.drawLine(80, 200, 80, 420);
        g2d.drawLine(80, 400, 700, 400);
    }
    
    private void drawInstructions(Graphics2D g2d) {
        g2d.setColor(new Color(60, 60, 60));
        g2d.setFont(new Font("Arial", Font.PLAIN, 11));
        
        String[] instructions = {
            "简洁版交互功能：",
            "• 点击选择元素",
            "• 拖拽移动元素", 
            "• Ctrl+点击多选",
            "• 右键菜单操作"
        };
        
        int y = 30;
        for (String instruction : instructions) {
            g2d.drawString(instruction, 20, y);
            y += 18;
        }
    }
    
    /**
     * 简洁版鼠标事件处理器
     */
    private class CleanMouseHandler extends MouseAdapter {
        
        @Override
        public void mousePressed(MouseEvent e) {
            requestFocusInWindow();
            
            Point clickPoint = e.getPoint();
            GraphicElement clickedElement = findElementAt(clickPoint);
            
            if (SwingUtilities.isLeftMouseButton(e)) {
                if (clickedElement != null) {
                    handleElementSelection(e, clickedElement);
                    setupDragging(clickPoint, clickedElement);
                } else {
                    if (!e.isControlDown()) {
                        clearSelection();
                    }
                }
            } else if (SwingUtilities.isRightMouseButton(e)) {
                showContextMenu(e.getPoint(), e);
            }
        }
        
        @Override
        public void mouseDragged(MouseEvent e) {
            if (isDragging) {
                handleDragging(e.getPoint());
            }
        }
        
        @Override
        public void mouseReleased(MouseEvent e) {
            isDragging = false;
        }
        
        private void handleElementSelection(MouseEvent e, GraphicElement element) {
            if (e.isControlDown()) {
                // Ctrl+点击多选
                if (selectedElements.contains(element)) {
                    selectedElements.remove(element);
                    element.setSelected(false);
                } else {
                    selectedElements.add(element);
                    element.setSelected(true);
                }
            } else {
                // 单选
                if (!selectedElements.contains(element)) {
                    // 清除之前的选择
                    for (GraphicElement oldSelected : selectedElements) {
                        oldSelected.setSelected(false);
                    }
                    selectedElements.clear();
                    selectedElements.add(element);
                    element.setSelected(true);
                }
            }
            
            updatePropertyPanel();
            repaint();
        }
        
        private void setupDragging(Point startPoint, GraphicElement element) {
            isDragging = true;
            dragStartPoint = startPoint;
            lastMousePoint = startPoint;
        }
        
        private void handleDragging(Point currentPoint) {
            int dx = currentPoint.x - lastMousePoint.x;
            int dy = currentPoint.y - lastMousePoint.y;
            
            for (GraphicElement element : selectedElements) {
                Rectangle2D bounds = element.getBounds();
                bounds.setRect(bounds.getX() + dx, bounds.getY() + dy,
                             bounds.getWidth(), bounds.getHeight());
            }
            
            lastMousePoint = currentPoint;
            repaint();
        }
        
        private GraphicElement findElementAt(Point point) {
            for (int i = elements.size() - 1; i >= 0; i--) {
                GraphicElement element = elements.get(i);
                if (element.contains(point)) {
                    return element;
                }
            }
            return null;
        }
        
        private void showContextMenu(Point point, MouseEvent e) {
            JPopupMenu contextMenu = new JPopupMenu();
            
            if (!selectedElements.isEmpty()) {
                JMenuItem deleteItem = new JMenuItem("删除选中 (" + selectedElements.size() + ")");
                deleteItem.addActionListener(ev -> deleteSelected());
                contextMenu.add(deleteItem);
            }
            
            contextMenu.addSeparator();
            
            JMenuItem addBarItem = new JMenuItem("添加柱子");
            addBarItem.addActionListener(ev -> addRandomBar());
            contextMenu.add(addBarItem);
            
            JMenuItem addPieItem = new JMenuItem("添加饼图");
            addPieItem.addActionListener(ev -> addPieSlice());
            contextMenu.add(addPieItem);
            
            contextMenu.show(CleanChartPanel.this, (int)point.getX(), (int)point.getY());
        }
    }
}
