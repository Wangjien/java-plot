package com.demo.swing;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 高度优化的图表面板 - 解决流畅性问题
 * 
 * 优化要点：
 * 1. 局部重绘机制 - 只重绘变化区域
 * 2. 视觉状态缓存 - 减少重复计算
 * 3. 平滑动画过渡 - 消除生硬感
 * 4. 智能属性面板更新 - 防止频繁刷新
 * 5. 鼠标悬停预览 - 增强交互反馈
 */
class OptimizedChartPanel extends JPanel {
    
    private List<GraphicElement> elements;
    private Set<GraphicElement> selectedElements;
    private Set<GraphicElement> previousSelectedElements;
    private GraphicElement hoveredElement;
    private EnhancedInteractiveChartEditor.PropertyPanel propertyPanel;
    
    // 性能优化相关
    private Map<GraphicElement, Rectangle2D> dirtyRegions = new ConcurrentHashMap<>();
    private javax.swing.Timer animationTimer;
    private long lastSelectionChange = 0;
    private boolean needsPropertyUpdate = false;
    
    // 拖拽状态
    private boolean isDragging = false;
    private Point dragStartPoint;
    private Point lastMousePoint;
    private GraphicElement draggedElement;
    private BufferedImage draggedElementImage; // 拖拽时的缓存图像
    
    // 多选框选择
    private boolean isBoxSelecting = false;
    private Rectangle selectionBox;
    
    // 视觉效果
    private float selectionAlpha = 1.0f;
    private Map<GraphicElement, Float> elementAlphas = new ConcurrentHashMap<>();
    
    private Color[] availableColors = {
        Color.RED, Color.BLUE, Color.GREEN, Color.ORANGE, 
        Color.PINK, Color.CYAN, Color.MAGENTA, Color.YELLOW
    };
    private Random random = new Random();
    
    // 缓存优化
    private BufferedImage backgroundCache;
    private boolean backgroundDirty = true;
    private Dimension lastSize;
    
    public OptimizedChartPanel() {
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);
        setDoubleBuffered(true); // 启用双缓冲
        
        elements = new ArrayList<>();
        selectedElements = new HashSet<>();
        previousSelectedElements = new HashSet<>();
        
        initMouseHandlers();
        createSampleChart();
        setupAnimationTimer();
        
        setFocusable(true);
        requestFocusInWindow();
    }
    
    private void setupAnimationTimer() {
        // 60 FPS 动画定时器
        animationTimer = new javax.swing.Timer(16, e -> {
            updateAnimations();
        });
        animationTimer.start();
    }
    
    private void updateAnimations() {
        boolean needsRepaint = false;
        
        // 更新选择动画
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastSelectionChange < 300) {
            float progress = (currentTime - lastSelectionChange) / 300.0f;
            selectionAlpha = 0.3f + 0.7f * progress;
            needsRepaint = true;
        } else {
            selectionAlpha = 1.0f;
        }
        
        // 更新元素透明度动画
        for (GraphicElement element : elements) {
            float targetAlpha = (hoveredElement == element) ? 0.8f : 1.0f;
            float currentAlpha = elementAlphas.getOrDefault(element, 1.0f);
            
            if (Math.abs(currentAlpha - targetAlpha) > 0.02f) {
                float newAlpha = currentAlpha + (targetAlpha - currentAlpha) * 0.1f;
                elementAlphas.put(element, newAlpha);
                needsRepaint = true;
                
                // 标记需要重绘的区域
                markDirtyRegion(element);
            }
        }
        
        // 延迟更新属性面板，避免频繁更新
        if (needsPropertyUpdate && currentTime - lastSelectionChange > 100) {
            updatePropertyPanel();
            needsPropertyUpdate = false;
        }
        
        if (needsRepaint) {
            repaintDirtyRegions();
        }
    }
    
    private void markDirtyRegion(GraphicElement element) {
        Rectangle2D bounds = element.getBounds();
        // 扩展一些像素来包含选择高亮
        Rectangle2D dirtyBounds = new Rectangle2D.Double(
            bounds.getX() - 10, bounds.getY() - 10,
            bounds.getWidth() + 20, bounds.getHeight() + 20
        );
        dirtyRegions.put(element, dirtyBounds);
    }
    
    private void repaintDirtyRegions() {
        if (dirtyRegions.isEmpty()) return;
        
        for (Rectangle2D region : dirtyRegions.values()) {
            repaint((int)region.getX(), (int)region.getY(), 
                   (int)region.getWidth(), (int)region.getHeight());
        }
        dirtyRegions.clear();
    }
    
    private void initMouseHandlers() {
        OptimizedMouseHandler mouseHandler = new OptimizedMouseHandler();
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }
    
    private void createSampleChart() {
        // 清空所有列表，确保干净的初始状态
        elements.clear();
        selectedElements.clear();
        elementAlphas.clear();
        
        String[] labels = {"产品A", "产品B", "产品C", "产品D"};
        double[] values = {120, 80, 150, 90};
        
        // 创建4个柱子，合理分布
        for (int i = 0; i < labels.length; i++) {
            double x = 100 + i * 120;  // 水平间距120像素
            double height = values[i];
            double y = 400 - height;   // 从底部向上
            
            BarElement bar = new BarElement(
                "bar_" + i, x, y, 80, height, 200, 
                availableColors[i % availableColors.length], labels[i]
            );
            
            // 确保元素初始状态为未选中
            bar.setSelected(false);
            
            elements.add(bar);
            elementAlphas.put(bar, 1.0f);
        }
        
        // 添加饼图在右上角
        double centerX = 650;
        double centerY = 150;
        double radius = 50;
        
        PieElement pie = new PieElement(
            "pie_sample", centerX, centerY, radius,
            0, 60, Color.BLUE, "饼图示例"
        );
        pie.setSelected(false);  // 确保未选中
        
        elements.add(pie);
        elementAlphas.put(pie, 1.0f);
        
        // 标记需要重新缓存背景
        backgroundDirty = true;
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
        
        // 确保新元素未选中
        newBar.setSelected(false);
        
        elements.add(newBar);
        elementAlphas.put(newBar, 1.0f); // 直接显示，避免动画混乱
        backgroundDirty = true;
        repaint();
    }
    
    public void addPieSlice() {
        double centerX = 650;
        double centerY = 150;
        double radius = 50;
        
        PieElement pie = new PieElement(
            "pie_" + elements.size(), centerX, centerY, radius,
            0, 60, availableColors[random.nextInt(availableColors.length)],
            "饼图" + (elements.size() + 1)
        );
        
        // 确保新元素未选中
        pie.setSelected(false);
        
        elements.add(pie);
        elementAlphas.put(pie, 1.0f); // 直接显示，不用淡入动画避免混乱
        backgroundDirty = true;
        repaint();
    }
    
    public void selectAll() {
        previousSelectedElements = new HashSet<>(selectedElements);
        selectedElements.clear();
        selectedElements.addAll(elements);
        
        for (GraphicElement element : elements) {
            element.setSelected(true);
            markDirtyRegion(element);
        }
        
        triggerSelectionAnimation();
        schedulePropertyUpdate();
    }
    
    public void clearSelection() {
        previousSelectedElements = new HashSet<>(selectedElements);
        
        for (GraphicElement element : selectedElements) {
            element.setSelected(false);
            markDirtyRegion(element);
        }
        selectedElements.clear();
        
        triggerSelectionAnimation();
        schedulePropertyUpdate();
    }
    
    public void deleteSelected() {
        for (GraphicElement element : selectedElements) {
            markDirtyRegion(element);
            elementAlphas.remove(element);
        }
        
        elements.removeAll(selectedElements);
        selectedElements.clear();
        backgroundDirty = true;
        schedulePropertyUpdate();
    }
    
    public void clearAll() {
        elements.clear();
        selectedElements.clear();
        elementAlphas.clear();
        backgroundDirty = true;
        schedulePropertyUpdate();
        repaint();
    }
    
    public void alignSelected(String direction) {
        if (selectedElements.size() < 2) return;
        
        List<GraphicElement> selected = new ArrayList<>(selectedElements);
        
        // 标记所有选中元素为需要重绘
        for (GraphicElement element : selected) {
            markDirtyRegion(element);
        }
        
        switch (direction) {
            case "left":
                double leftmostX = selected.stream()
                    .mapToDouble(e -> e.getBounds().getX())
                    .min().orElse(0);
                for (GraphicElement element : selected) {
                    Rectangle2D bounds = element.getBounds();
                    bounds.setRect(leftmostX, bounds.getY(), bounds.getWidth(), bounds.getHeight());
                    markDirtyRegion(element);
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
                    markDirtyRegion(element);
                }
                break;
        }
        
        repaintDirtyRegions();
    }
    
    private void triggerSelectionAnimation() {
        lastSelectionChange = System.currentTimeMillis();
        selectionAlpha = 0.3f;
    }
    
    private void schedulePropertyUpdate() {
        needsPropertyUpdate = true;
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
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        
        // 检查是否需要重新缓存背景
        Dimension currentSize = getSize();
        if (backgroundDirty || !currentSize.equals(lastSize)) {
            updateBackgroundCache(g2d);
            backgroundDirty = false;
            lastSize = new Dimension(currentSize);
        }
        
        // 绘制缓存的背景
        if (backgroundCache != null) {
            g2d.drawImage(backgroundCache, 0, 0, null);
        }
        
        // 绘制所有图形元素（带透明度动画）
        Composite originalComposite = g2d.getComposite();
        for (GraphicElement element : elements) {
            float alpha = elementAlphas.getOrDefault(element, 1.0f);
            
            if (alpha > 0.01f) {
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                
                // 如果是选中状态，应用选择动画透明度
                if (element.isSelected()) {
                    float combinedAlpha = alpha * selectionAlpha;
                    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, combinedAlpha));
                }
                
                element.draw(g2d);
                g2d.setComposite(originalComposite);
            }
        }
        
        // 绘制悬停效果
        if (hoveredElement != null && !selectedElements.contains(hoveredElement)) {
            drawHoverEffect(g2d, hoveredElement);
        }
        
        // 绘制选择框
        if (isBoxSelecting && selectionBox != null) {
            drawSelectionBox(g2d);
        }
        
        // 绘制拖拽预览
        if (isDragging && draggedElementImage != null) {
            drawDragPreview(g2d);
        }
        
        // 绘制说明（只在背景缓存更新时绘制一次）
        if (backgroundDirty) {
            drawInstructions(g2d);
        }
    }
    
    private void updateBackgroundCache(Graphics2D g2d) {
        Dimension size = getSize();
        if (size.width <= 0 || size.height <= 0) return;
        
        backgroundCache = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
        Graphics2D bg = backgroundCache.createGraphics();
        
        // 设置高质量渲染
        bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // 绘制背景
        bg.setColor(Color.WHITE);
        bg.fillRect(0, 0, size.width, size.height);
        
        // 绘制网格
        drawGrid(bg);
        
        // 绘制坐标轴
        drawAxes(bg);
        
        bg.dispose();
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
    
    private void drawHoverEffect(Graphics2D g2d, GraphicElement element) {
        Rectangle2D bounds = element.getBounds();
        
        g2d.setColor(new Color(100, 150, 255, 100));
        g2d.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.draw(bounds);
        
        // 绘制悬停提示
        String tooltip = element.getLabel() + " - 点击选择";
        FontMetrics fm = g2d.getFontMetrics();
        int tooltipWidth = fm.stringWidth(tooltip);
        int tooltipHeight = fm.getHeight();
        
        int x = (int)bounds.getMaxX() + 5;
        int y = (int)bounds.getMinY();
        
        g2d.setColor(new Color(0, 0, 0, 200));
        g2d.fillRoundRect(x, y - tooltipHeight, tooltipWidth + 6, tooltipHeight + 4, 5, 5);
        
        g2d.setColor(Color.WHITE);
        g2d.drawString(tooltip, x + 3, y - 2);
    }
    
    private void drawSelectionBox(Graphics2D g2d) {
        g2d.setColor(new Color(0, 100, 255, 30));
        g2d.fill(selectionBox);
        g2d.setColor(new Color(0, 100, 255, 150));
        g2d.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, 
                                    BasicStroke.JOIN_MITER, 1.0f, 
                                    new float[]{3.0f}, 0.0f));
        g2d.draw(selectionBox);
    }
    
    private void drawDragPreview(Graphics2D g2d) {
        if (lastMousePoint != null) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
            g2d.drawImage(draggedElementImage, 
                         lastMousePoint.x - draggedElementImage.getWidth(null)/2, 
                         lastMousePoint.y - draggedElementImage.getHeight(null)/2, null);
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        }
    }
    
    private void drawInstructions(Graphics2D g2d) {
        g2d.setColor(new Color(60, 60, 60));
        g2d.setFont(new Font("Arial", Font.PLAIN, 11));
        
        String[] instructions = {
            "优化版交互功能：",
            "• 流畅的拖拽移动",
            "• 平滑的选择动画", 
            "• 智能悬停预览",
            "• 局部重绘优化",
            "• 60FPS 流畅体验"
        };
        
        int y = 30;
        for (String instruction : instructions) {
            g2d.drawString(instruction, 20, y);
            y += 18;
        }
    }
    
    /**
     * 优化版鼠标事件处理器 - 专注于流畅性
     */
    private class OptimizedMouseHandler extends MouseAdapter {
        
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
                handleOptimizedDragging(e.getPoint());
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
            
            // 优化悬停检测
            GraphicElement newHoveredElement = findElementAt(e.getPoint());
            if (newHoveredElement != hoveredElement) {
                if (hoveredElement != null) {
                    markDirtyRegion(hoveredElement);
                }
                hoveredElement = newHoveredElement;
                if (hoveredElement != null) {
                    markDirtyRegion(hoveredElement);
                }
                
                // 更新鼠标光标
                if (hoveredElement != null) {
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                } else {
                    setCursor(Cursor.getDefaultCursor());
                }
            }
        }
        
        private void handleElementSelection(MouseEvent e, GraphicElement element) {
            previousSelectedElements = new HashSet<>(selectedElements);
            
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
                    // 先标记之前选中的元素需要重绘
                    for (GraphicElement oldSelected : selectedElements) {
                        oldSelected.setSelected(false);
                        markDirtyRegion(oldSelected);
                    }
                    selectedElements.clear();
                    selectedElements.add(element);
                    element.setSelected(true);
                }
            }
            
            markDirtyRegion(element);
            triggerSelectionAnimation();
            schedulePropertyUpdate();
        }
        
        private void setupDragging(Point startPoint, GraphicElement element) {
            isDragging = true;
            dragStartPoint = startPoint;
            lastMousePoint = startPoint;
            draggedElement = element;
            
            // 创建拖拽预览图像缓存
            createDragPreviewImage(element);
        }
        
        private void createDragPreviewImage(GraphicElement element) {
            Rectangle2D bounds = element.getBounds();
            int width = (int)bounds.getWidth() + 20;
            int height = (int)bounds.getHeight() + 20;
            
            if (width > 0 && height > 0) {
                draggedElementImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2d = draggedElementImage.createGraphics();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // 平移坐标系以适应图像大小
                g2d.translate(-bounds.getX() + 10, -bounds.getY() + 10);
                element.draw(g2d);
                g2d.dispose();
            }
        }
        
        private void handleOptimizedDragging(Point currentPoint) {
            int dx = currentPoint.x - lastMousePoint.x;
            int dy = currentPoint.y - lastMousePoint.y;
            
            // 只移动选中的元素，并只重绘涉及区域
            for (GraphicElement element : selectedElements) {
                markDirtyRegion(element); // 标记原位置
                
                Rectangle2D bounds = element.getBounds();
                bounds.setRect(bounds.getX() + dx, bounds.getY() + dy,
                             bounds.getWidth(), bounds.getHeight());
                             
                markDirtyRegion(element); // 标记新位置
            }
            
            lastMousePoint = currentPoint;
            repaintDirtyRegions();
        }
        
        private void finishDragging() {
            isDragging = false;
            draggedElement = null;
            draggedElementImage = null;
        }
        
        // ... 其他方法保持不变，但添加了标记脏区域的优化
        
        private GraphicElement findElementAt(Point point) {
            for (int i = elements.size() - 1; i >= 0; i--) {
                GraphicElement element = elements.get(i);
                if (element.contains(point)) {
                    return element;
                }
            }
            return null;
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
        
        // 简化的其他方法实现...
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
                repaint(selectionBox); // 只重绘选择框区域
            }
        }
        
        private void finishBoxSelection() {
            if (selectionBox != null) {
                for (GraphicElement element : elements) {
                    if (selectionBox.intersects(element.getBounds())) {
                        selectedElements.add(element);
                        element.setSelected(true);
                        markDirtyRegion(element);
                    }
                }
                schedulePropertyUpdate();
                triggerSelectionAnimation();
            }
            
            isBoxSelecting = false;
            selectionBox = null;
            repaint();
        }
        
        private void showContextMenu(Point point, MouseEvent e) {
            // 简化的右键菜单实现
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
            
            contextMenu.show(OptimizedChartPanel.this, (int)point.getX(), (int)point.getY());
        }
    }
}
