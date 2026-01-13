package com.demo.swing;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.util.*;
import java.util.List;

/**
 * 增强版图表面板 - 支持拖拽、多选、实时编辑等高级交互
 */
class EnhancedChartPanel extends JPanel {
    
    private List<GraphicElement> elements;
    private Set<GraphicElement> selectedElements;
    private EnhancedInteractiveChartEditor.PropertyPanel propertyPanel;
    
    // 拖拽状态
    private boolean isDragging = false;
    private Point dragStartPoint;
    private Point lastMousePoint;
    private GraphicElement draggedElement;
    
    // 多选框选择
    private boolean isBoxSelecting = false;
    private Rectangle selectionBox;
    
    // 尺寸调整
    private boolean isResizing = false;
    private String resizeDirection;
    
    private Color[] availableColors = {
        Color.RED, Color.BLUE, Color.GREEN, Color.ORANGE, 
        Color.PINK, Color.CYAN, Color.MAGENTA, Color.YELLOW
    };
    private Random random = new Random();
    
    public EnhancedChartPanel() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);
        
        elements = new ArrayList<>();
        selectedElements = new HashSet<>();
        
        initMouseHandlers();
        createSampleChart();
        
        setFocusable(true);
        requestFocusInWindow();
    }
    
    private void initMouseHandlers() {
        MouseHandler mouseHandler = new MouseHandler();
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }
    
    private void createSampleChart() {
        String[] labels = {"产品A", "产品B", "产品C", "产品D"};
        double[] values = {120, 80, 150, 90};
        
        for (int i = 0; i < labels.length; i++) {
            double x = 100 + i * 150;
            double height = values[i];
            double y = 400 - height;
            
            BarElement bar = new BarElement(
                "bar_" + i, x, y, 80, height, 200, 
                availableColors[i % availableColors.length], labels[i]
            );
            elements.add(bar);
        }
        
        // 添加饼图示例
        addPieSlice();
    }
    
    public void setPropertyPanel(EnhancedInteractiveChartEditor.PropertyPanel propertyPanel) {
        this.propertyPanel = propertyPanel;
    }
    
    public List<GraphicElement> getSelectedElements() {
        return new ArrayList<>(selectedElements);
    }
    
    public void addRandomBar() {
        double value = 50 + random.nextDouble() * 150;
        double x = 100 + elements.size() * 120;
        double y = 400 - value;
        
        BarElement newBar = new BarElement(
            "bar_" + elements.size(), x, y, 80, value, 200,
            availableColors[random.nextInt(availableColors.length)],
            "柱子" + (elements.size() + 1)
        );
        
        elements.add(newBar);
        repaint();
    }
    
    public void addPieSlice() {
        double centerX = 600;
        double centerY = 200;
        double radius = 80;
        
        PieElement pie = new PieElement(
            "pie_" + elements.size(), centerX, centerY, radius,
            0, 60, availableColors[random.nextInt(availableColors.length)],
            "饼图" + (elements.size() + 1)
        );
        
        elements.add(pie);
        repaint();
    }
    
    public void selectAll() {
        selectedElements.clear();
        selectedElements.addAll(elements);
        for (GraphicElement element : elements) {
            element.setSelected(true);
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
        
        // 绘制所有图形元素
        for (GraphicElement element : elements) {
            element.draw(g2d);
        }
        
        // 绘制选择框
        if (isBoxSelecting && selectionBox != null) {
            g2d.setColor(new Color(0, 0, 255, 50));
            g2d.fill(selectionBox);
            g2d.setColor(Color.BLUE);
            g2d.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, 
                                        BasicStroke.JOIN_MITER, 1.0f, 
                                        new float[]{5.0f}, 0.0f));
            g2d.draw(selectionBox);
        }
        
        // 绘制说明
        drawInstructions(g2d);
    }
    
    private void drawGrid(Graphics2D g2d) {
        g2d.setColor(new Color(230, 230, 230));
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
        g2d.setColor(Color.DARK_GRAY);
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        
        String[] instructions = {
            "增强版交互功能：",
            "• 拖拽移动元素",
            "• 框选多个元素", 
            "• Ctrl+点击多选",
            "• 右键属性菜单",
            "• Ctrl+Z/Y撤销重做",
            "• Delete删除选中"
        };
        
        int y = 30;
        for (String instruction : instructions) {
            g2d.drawString(instruction, 20, y);
            y += 20;
        }
    }
    
    /**
     * 鼠标事件处理器 - 实现高级交互功能
     */
    private class MouseHandler extends MouseAdapter {
        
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
                    setupBoxSelection(clickPoint);
                }
            } else if (SwingUtilities.isRightMouseButton(e)) {
                showContextMenu(e.getPoint(), e);
            }
            
            updateParentCoordinates(e.getX(), e.getY());
        }
        
        @Override
        public void mouseDragged(MouseEvent e) {
            if (isDragging) {
                handleDragging(e.getPoint());
            } else if (isBoxSelecting) {
                updateBoxSelection(e.getPoint());
            }
            
            updateParentCoordinates(e.getX(), e.getY());
        }
        
        @Override
        public void mouseReleased(MouseEvent e) {
            if (isDragging) {
                finishDragging();
            } else if (isBoxSelecting) {
                finishBoxSelection();
            }
        }
        
        @Override
        public void mouseMoved(MouseEvent e) {
            updateParentCoordinates(e.getX(), e.getY());
            
            // 更新鼠标光标
            GraphicElement element = findElementAt(e.getPoint());
            if (element != null) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            } else {
                setCursor(Cursor.getDefaultCursor());
            }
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
                    clearSelection();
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
            draggedElement = element;
        }
        
        private void handleDragging(Point currentPoint) {
            int dx = currentPoint.x - lastMousePoint.x;
            int dy = currentPoint.y - lastMousePoint.y;
            
            // 移动所有选中的元素
            for (GraphicElement element : selectedElements) {
                Rectangle2D bounds = element.getBounds();
                bounds.setRect(bounds.getX() + dx, bounds.getY() + dy,
                             bounds.getWidth(), bounds.getHeight());
            }
            
            lastMousePoint = currentPoint;
            repaint();
        }
        
        private void finishDragging() {
            isDragging = false;
            draggedElement = null;
        }
        
        private void setupBoxSelection(Point startPoint) {
            isBoxSelecting = true;
            selectionBox = new Rectangle(startPoint.x, startPoint.y, 0, 0);
        }
        
        private void updateBoxSelection(Point currentPoint) {
            if (selectionBox != null) {
                int x = Math.min(dragStartPoint.x, currentPoint.x);
                int y = Math.min(dragStartPoint.y, currentPoint.y);
                int width = Math.abs(currentPoint.x - dragStartPoint.x);
                int height = Math.abs(currentPoint.y - dragStartPoint.y);
                
                selectionBox.setBounds(x, y, width, height);
                repaint();
            }
        }
        
        private void finishBoxSelection() {
            if (selectionBox != null) {
                // 选择框内的所有元素
                for (GraphicElement element : elements) {
                    if (selectionBox.intersects(element.getBounds())) {
                        selectedElements.add(element);
                        element.setSelected(true);
                    }
                }
                updatePropertyPanel();
            }
            
            isBoxSelecting = false;
            selectionBox = null;
            repaint();
        }
        
        private GraphicElement findElementAt(Point point) {
            // 反向遍历，优先选择上层元素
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
                
                if (selectedElements.size() > 1) {
                    JMenu alignMenu = new JMenu("对齐");
                    
                    JMenuItem alignLeft = new JMenuItem("左对齐");
                    alignLeft.addActionListener(ev -> alignSelected("left"));
                    alignMenu.add(alignLeft);
                    
                    JMenuItem alignCenter = new JMenuItem("居中对齐");
                    alignCenter.addActionListener(ev -> alignSelected("center"));
                    alignMenu.add(alignCenter);
                    
                    contextMenu.add(alignMenu);
                }
            }
            
            contextMenu.addSeparator();
            
            JMenuItem addBarItem = new JMenuItem("添加柱子");
            addBarItem.addActionListener(ev -> addRandomBar());
            contextMenu.add(addBarItem);
            
            JMenuItem addPieItem = new JMenuItem("添加饼图");
            addPieItem.addActionListener(ev -> addPieSlice());
            contextMenu.add(addPieItem);
            
            contextMenu.show(EnhancedChartPanel.this, (int)point.getX(), (int)point.getY());
        }
        
        private void updateParentCoordinates(int x, int y) {
            Container parent = getParent();
            while (parent != null && !(parent instanceof EnhancedInteractiveChartEditor)) {
                parent = parent.getParent();
            }
            if (parent instanceof EnhancedInteractiveChartEditor) {
                ((EnhancedInteractiveChartEditor) parent).updateCoordinates(x, y);
            }
        }
    }
}
