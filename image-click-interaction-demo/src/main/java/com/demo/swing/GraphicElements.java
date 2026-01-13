package com.demo.swing;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;

/**
 * 图形元素类集合 - 包含所有可交互的图形元素定义
 */

/**
 * 图形元素基类 - 所有可交互的图形元素都继承此类
 */
abstract class GraphicElement {
    protected String id;
    protected Rectangle2D bounds;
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
    
    // 点击命中检测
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
            int handleSize = 8;
            int halfHandle = handleSize / 2;
            
            // 四角句柄
            g2d.setColor(Color.WHITE);
            g2d.fillRect((int)bounds.getMinX() - halfHandle, (int)bounds.getMinY() - halfHandle, handleSize, handleSize);
            g2d.fillRect((int)bounds.getMaxX() - halfHandle, (int)bounds.getMinY() - halfHandle, handleSize, handleSize);
            g2d.fillRect((int)bounds.getMinX() - halfHandle, (int)bounds.getMaxY() - halfHandle, handleSize, handleSize);
            g2d.fillRect((int)bounds.getMaxX() - halfHandle, (int)bounds.getMaxY() - halfHandle, handleSize, handleSize);
            
            g2d.setColor(Color.BLACK);
            g2d.setStroke(new BasicStroke(1.0f));
            g2d.drawRect((int)bounds.getMinX() - halfHandle, (int)bounds.getMinY() - halfHandle, handleSize, handleSize);
            g2d.drawRect((int)bounds.getMaxX() - halfHandle, (int)bounds.getMinY() - halfHandle, handleSize, handleSize);
            g2d.drawRect((int)bounds.getMinX() - halfHandle, (int)bounds.getMaxY() - halfHandle, handleSize, handleSize);
            g2d.drawRect((int)bounds.getMaxX() - halfHandle, (int)bounds.getMaxY() - halfHandle, handleSize, handleSize);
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
 * 条形图柱子元素 - 增强版
 */
class BarElement extends GraphicElement {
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
        // 绘制柱子主体
        g2d.setColor(color);
        g2d.fill(bounds);
        
        // 绘制渐变效果
        GradientPaint gradient = new GradientPaint(
            (float)bounds.getX(), (float)bounds.getY(), color.brighter(),
            (float)bounds.getX(), (float)bounds.getMaxY(), color.darker()
        );
        g2d.setPaint(gradient);
        g2d.fill(bounds);
        
        // 绘制边框
        g2d.setColor(Color.DARK_GRAY);
        g2d.setStroke(new BasicStroke(1.0f));
        g2d.draw(bounds);
        
        // 绘制标签
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g2d.getFontMetrics();
        int labelWidth = fm.stringWidth(label);
        g2d.drawString(label, 
                     (int)(bounds.getCenterX() - labelWidth/2), 
                     (int)(bounds.getMaxY() + 20));
        
        // 绘制数值
        String valueStr = String.format("%.0f", value);
        int valueWidth = fm.stringWidth(valueStr);
        g2d.setColor(Color.WHITE);
        g2d.drawString(valueStr,
                     (int)(bounds.getCenterX() - valueWidth/2),
                     (int)(bounds.getCenterY() + 5));
        
        // 绘制选择高亮
        drawSelectionHighlight(g2d);
    }
    
    public double getValue() { return value; }
    
    public void setValue(double value) {
        this.value = value;
        // 更新边界矩形，保持原有的x位置，只更新高度
        bounds.setRect(bounds.getX(), 400 - value, bounds.getWidth(), value);
    }
}

/**
 * 饼图切片元素 - 新增
 */
class PieElement extends GraphicElement {
    private double centerX, centerY;
    private double radius;
    private double startAngle;
    private double arcAngle;
    
    public PieElement(String id, double centerX, double centerY, double radius,
                     double startAngle, double arcAngle, Color color, String label) {
        super(id, new Rectangle2D.Double(centerX - radius, centerY - radius, 
                                       2 * radius, 2 * radius), color, label);
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
        this.startAngle = startAngle;
        this.arcAngle = arcAngle;
    }
    
    @Override
    public boolean contains(Point point) {
        // 检查点是否在圆形范围内
        double dx = point.x - centerX;
        double dy = point.y - centerY;
        double distance = Math.sqrt(dx * dx + dy * dy);
        
        if (distance > radius) return false;
        
        // 检查点是否在扇形角度范围内
        double angle = Math.toDegrees(Math.atan2(dy, dx));
        if (angle < 0) angle += 360;
        
        double endAngle = startAngle + arcAngle;
        if (endAngle <= 360) {
            return angle >= startAngle && angle <= endAngle;
        } else {
            return angle >= startAngle || angle <= (endAngle - 360);
        }
    }
    
    @Override
    public void draw(Graphics2D g2d) {
        // 创建扇形
        Arc2D.Double arc = new Arc2D.Double(
            centerX - radius, centerY - radius, 
            2 * radius, 2 * radius,
            startAngle, arcAngle, Arc2D.PIE
        );
        
        // 绘制填充
        g2d.setColor(color);
        g2d.fill(arc);
        
        // 绘制边框
        g2d.setColor(Color.DARK_GRAY);
        g2d.setStroke(new BasicStroke(2.0f));
        g2d.draw(arc);
        
        // 绘制标签
        double labelAngle = Math.toRadians(startAngle + arcAngle / 2);
        double labelX = centerX + (radius + 20) * Math.cos(labelAngle);
        double labelY = centerY + (radius + 20) * Math.sin(labelAngle);
        
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g2d.getFontMetrics();
        int labelWidth = fm.stringWidth(label);
        g2d.drawString(label, 
                     (int)(labelX - labelWidth/2), 
                     (int)(labelY + fm.getHeight()/2));
        
        // 绘制选择高亮
        drawSelectionHighlight(g2d);
    }
    
    // 移动饼图需要更新中心点
    @Override
    public Rectangle2D getBounds() {
        // 更新中心点基于bounds的变化
        centerX = bounds.getCenterX();
        centerY = bounds.getCenterY();
        return bounds;
    }
    
    public double getStartAngle() { return startAngle; }
    public void setStartAngle(double startAngle) { this.startAngle = startAngle; }
    public double getArcAngle() { return arcAngle; }
    public void setArcAngle(double arcAngle) { this.arcAngle = arcAngle; }
}

/**
 * 圆形元素 - 额外的图形类型
 */
class CircleElement extends GraphicElement {
    private double centerX, centerY, radius;
    
    public CircleElement(String id, double centerX, double centerY, double radius, Color color, String label) {
        super(id, new Rectangle2D.Double(centerX - radius, centerY - radius, 2 * radius, 2 * radius), 
              color, label);
        this.centerX = centerX;
        this.centerY = centerY;
        this.radius = radius;
    }
    
    @Override
    public boolean contains(Point point) {
        double dx = point.x - centerX;
        double dy = point.y - centerY;
        return Math.sqrt(dx * dx + dy * dy) <= radius;
    }
    
    @Override
    public void draw(Graphics2D g2d) {
        // 绘制圆形
        g2d.setColor(color);
        g2d.fillOval((int)(centerX - radius), (int)(centerY - radius), 
                    (int)(2 * radius), (int)(2 * radius));
        
        // 绘制边框
        g2d.setColor(Color.DARK_GRAY);
        g2d.setStroke(new BasicStroke(2.0f));
        g2d.drawOval((int)(centerX - radius), (int)(centerY - radius), 
                    (int)(2 * radius), (int)(2 * radius));
        
        // 绘制标签
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        FontMetrics fm = g2d.getFontMetrics();
        int labelWidth = fm.stringWidth(label);
        g2d.drawString(label, 
                     (int)(centerX - labelWidth/2), 
                     (int)(centerY + fm.getHeight()/4));
        
        drawSelectionHighlight(g2d);
    }
    
    @Override
    public Rectangle2D getBounds() {
        // 更新中心点基于bounds的变化
        centerX = bounds.getCenterX();
        centerY = bounds.getCenterY();
        return bounds;
    }
}
