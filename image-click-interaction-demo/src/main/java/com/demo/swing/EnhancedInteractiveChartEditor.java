package com.demo.swing;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.util.*;
import java.util.List;

/**
 * 增强版交互式图表编辑器 - 专业级交互体验
 * 
 * 新增功能：
 * - 拖拽移动和尺寸调整
 * - 多选和批量操作
 * - 撤销/重做系统
 * - 键盘快捷键
 * - 专业属性面板
 * - 增强的视觉反馈
 * - 实时数值编辑
 */
public class EnhancedInteractiveChartEditor extends JFrame {
    
    private CleanChartPanel chartPanel;
    private PropertyPanel propertyPanel;
    private JToolBar mainToolBar;
    private JLabel statusLabel;
    private JLabel coordinateLabel;
    
    // 命令系统用于撤销/重做
    private CommandManager commandManager;
    
    public EnhancedInteractiveChartEditor() {
        setTitle("增强版交互式图表编辑器 - 专业级交互体验");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        commandManager = new CommandManager();
        
        initComponents();
        setupLayout();
        setupKeyboardShortcuts();
        
        setSize(1200, 800);
        setLocationRelativeTo(null);
    }
    
    private void initComponents() {
        // 创建简洁版图表面板
        chartPanel = new CleanChartPanel();
        
        // 创建属性面板
        propertyPanel = new PropertyPanel();
        
        // 创建主工具栏
        mainToolBar = createMainToolBar();
        
        // 创建状态栏
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusLabel = new JLabel("就绪 - 使用拖拽、多选等高级交互功能");
        coordinateLabel = new JLabel("坐标: (0, 0)");
        statusPanel.add(statusLabel, BorderLayout.CENTER);
        statusPanel.add(coordinateLabel, BorderLayout.EAST);
        statusPanel.setBorder(BorderFactory.createLoweredBevelBorder());
        
        // 将属性面板和图表面板关联
        chartPanel.setPropertyPanel(propertyPanel);
        propertyPanel.setChartPanel(chartPanel);
    }
    
    private JToolBar createMainToolBar() {
        JToolBar toolBar = new JToolBar();
        
        // 文件操作
        JButton newBtn = new JButton("新建");
        newBtn.setToolTipText("创建新图表 (Ctrl+N)");
        newBtn.addActionListener(e -> chartPanel.clearAll());
        toolBar.add(newBtn);
        
        toolBar.addSeparator();
        
        // 撤销/重做
        JButton undoBtn = new JButton("撤销");
        undoBtn.setToolTipText("撤销上一操作 (Ctrl+Z)");
        undoBtn.addActionListener(e -> {
            if (commandManager.canUndo()) {
                commandManager.undo();
                chartPanel.repaint();
                updateStatus("已撤销");
            }
        });
        toolBar.add(undoBtn);
        
        JButton redoBtn = new JButton("重做");
        redoBtn.setToolTipText("重做 (Ctrl+Y)");
        redoBtn.addActionListener(e -> {
            if (commandManager.canRedo()) {
                commandManager.redo();
                chartPanel.repaint();
                updateStatus("已重做");
            }
        });
        toolBar.add(redoBtn);
        
        toolBar.addSeparator();
        
        // 元素操作
        JButton addBarBtn = new JButton("添加柱子");
        addBarBtn.setToolTipText("添加新的条形图柱子");
        addBarBtn.addActionListener(e -> chartPanel.addRandomBar());
        toolBar.add(addBarBtn);
        
        JButton addPieBtn = new JButton("添加饼图");
        addPieBtn.setToolTipText("添加新的饼图切片");
        addPieBtn.addActionListener(e -> chartPanel.addPieSlice());
        toolBar.add(addPieBtn);
        
        toolBar.addSeparator();
        
        // 选择操作
        JButton selectAllBtn = new JButton("全选");
        selectAllBtn.setToolTipText("选择所有元素 (Ctrl+A)");
        selectAllBtn.addActionListener(e -> chartPanel.selectAll());
        toolBar.add(selectAllBtn);
        
        JButton deselectBtn = new JButton("取消选择");
        deselectBtn.setToolTipText("取消所有选择 (Esc)");
        deselectBtn.addActionListener(e -> chartPanel.clearSelection());
        toolBar.add(deselectBtn);
        
        toolBar.addSeparator();
        
        // 对齐工具
        JButton alignLeftBtn = new JButton("左对齐");
        alignLeftBtn.setToolTipText("左对齐选中元素");
        alignLeftBtn.addActionListener(e -> chartPanel.alignSelected("left"));
        toolBar.add(alignLeftBtn);
        
        JButton alignCenterBtn = new JButton("居中对齐");
        alignCenterBtn.setToolTipText("居中对齐选中元素");
        alignCenterBtn.addActionListener(e -> chartPanel.alignSelected("center"));
        toolBar.add(alignCenterBtn);
        
        return toolBar;
    }
    
    private void setupLayout() {
        setLayout(new BorderLayout());
        
        // 顶部工具栏
        add(mainToolBar, BorderLayout.NORTH);
        
        // 主要内容区域
        JSplitPane mainSplitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplitPane.setLeftComponent(new JScrollPane(chartPanel));
        mainSplitPane.setRightComponent(propertyPanel);
        mainSplitPane.setDividerLocation(800);
        mainSplitPane.setResizeWeight(0.8);
        
        add(mainSplitPane, BorderLayout.CENTER);
        
        // 底部状态栏
        JPanel statusPanel = new JPanel(new BorderLayout());
        statusPanel.add(statusLabel, BorderLayout.CENTER);
        statusPanel.add(coordinateLabel, BorderLayout.EAST);
        statusPanel.setBorder(BorderFactory.createLoweredBevelBorder());
        add(statusPanel, BorderLayout.SOUTH);
    }
    
    private void setupKeyboardShortcuts() {
        // 创建输入和动作映射
        JRootPane rootPane = getRootPane();
        InputMap inputMap = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = rootPane.getActionMap();
        
        // Ctrl+Z - 撤销
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "undo");
        actionMap.put("undo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (commandManager.canUndo()) {
                    commandManager.undo();
                    chartPanel.repaint();
                }
            }
        });
        
        // Ctrl+Y - 重做
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), "redo");
        actionMap.put("redo", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (commandManager.canRedo()) {
                    commandManager.redo();
                    chartPanel.repaint();
                }
            }
        });
        
        // Ctrl+A - 全选
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), "selectAll");
        actionMap.put("selectAll", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chartPanel.selectAll();
            }
        });
        
        // Delete - 删除选中元素
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "delete");
        actionMap.put("delete", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chartPanel.deleteSelected();
            }
        });
        
        // Escape - 取消选择
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "clearSelection");
        actionMap.put("clearSelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                chartPanel.clearSelection();
            }
        });
    }
    
    public void updateStatus(String message) {
        statusLabel.setText(message);
    }
    
    public void updateCoordinates(int x, int y) {
        coordinateLabel.setText(String.format("坐标: (%d, %d)", x, y));
    }
    
    /**
     * 命令模式实现撤销/重做功能
     */
    interface Command {
        void execute();
        void undo();
        String getDescription();
    }
    
    class CommandManager {
        private Stack<Command> undoStack = new Stack<>();
        private Stack<Command> redoStack = new Stack<>();
        
        public void executeCommand(Command command) {
            command.execute();
            undoStack.push(command);
            redoStack.clear(); // 清除重做栈
        }
        
        public void undo() {
            if (!undoStack.isEmpty()) {
                Command command = undoStack.pop();
                command.undo();
                redoStack.push(command);
            }
        }
        
        public void redo() {
            if (!redoStack.isEmpty()) {
                Command command = redoStack.pop();
                command.execute();
                undoStack.push(command);
            }
        }
        
        public boolean canUndo() { return !undoStack.isEmpty(); }
        public boolean canRedo() { return !redoStack.isEmpty(); }
    }
    
    /**
     * 属性面板 - 显示和编辑选中元素的属性
     */
    class PropertyPanel extends JPanel {
        private CleanChartPanel chartPanel;
        private JPanel contentPanel;
        private JLabel elementInfoLabel;
        private JSlider valueSlider;
        private JColorChooser colorChooser;
        private JTextField labelField;
        
        public PropertyPanel() {
            setPreferredSize(new Dimension(300, 600));
            setLayout(new BorderLayout());
            setBorder(new TitledBorder("属性面板"));
            
            initPropertyComponents();
        }
        
        private void initPropertyComponents() {
            contentPanel = new JPanel();
            contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
            
            // 元素信息
            elementInfoLabel = new JLabel("未选择元素");
            elementInfoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            contentPanel.add(elementInfoLabel);
            contentPanel.add(Box.createVerticalStrut(10));
            
            // 标签编辑
            contentPanel.add(new JLabel("标签:"));
            labelField = new JTextField();
            labelField.addActionListener(e -> updateSelectedElementLabel());
            contentPanel.add(labelField);
            contentPanel.add(Box.createVerticalStrut(10));
            
            // 数值调整
            contentPanel.add(new JLabel("数值:"));
            valueSlider = new JSlider(0, 200, 100);
            valueSlider.setMajorTickSpacing(50);
            valueSlider.setMinorTickSpacing(10);
            valueSlider.setPaintTicks(true);
            valueSlider.setPaintLabels(true);
            valueSlider.addChangeListener(e -> updateSelectedElementValue());
            contentPanel.add(valueSlider);
            contentPanel.add(Box.createVerticalStrut(10));
            
            // 颜色选择
            contentPanel.add(new JLabel("颜色:"));
            colorChooser = new JColorChooser();
            colorChooser.setPreferredSize(new Dimension(280, 300));
            colorChooser.getSelectionModel().addChangeListener(e -> updateSelectedElementColor());
            contentPanel.add(colorChooser);
            
            JScrollPane scrollPane = new JScrollPane(contentPanel);
            add(scrollPane, BorderLayout.CENTER);
            
            // 默认禁用
            setEnabled(false);
        }
        
        public void setChartPanel(CleanChartPanel chartPanel) {
            this.chartPanel = chartPanel;
        }
        
        public void updateForSelectedElements(List<GraphicElement> selectedElements) {
            if (selectedElements.isEmpty()) {
                elementInfoLabel.setText("未选择元素");
                setEnabled(false);
                return;
            }
            
            setEnabled(true);
            
            if (selectedElements.size() == 1) {
                GraphicElement element = selectedElements.get(0);
                elementInfoLabel.setText("选中: " + element.getLabel());
                labelField.setText(element.getLabel());
                colorChooser.setColor(element.getColor());
                
                if (element instanceof BarElement) {
                    BarElement bar = (BarElement) element;
                    valueSlider.setValue((int) bar.getValue());
                    valueSlider.setEnabled(true);
                } else {
                    valueSlider.setEnabled(false);
                }
            } else {
                elementInfoLabel.setText("选中 " + selectedElements.size() + " 个元素");
                labelField.setText("");
                valueSlider.setEnabled(false);
            }
        }
        
        private void updateSelectedElementLabel() {
            if (chartPanel != null && chartPanel.getSelectedElements().size() == 1) {
                GraphicElement element = chartPanel.getSelectedElements().get(0);
                element.setLabel(labelField.getText());
                chartPanel.repaint();
            }
        }
        
        private void updateSelectedElementValue() {
            if (chartPanel != null && chartPanel.getSelectedElements().size() == 1) {
                GraphicElement element = chartPanel.getSelectedElements().get(0);
                if (element instanceof BarElement) {
                    BarElement bar = (BarElement) element;
                    bar.setValue(valueSlider.getValue());
                    chartPanel.repaint();
                }
            }
        }
        
        private void updateSelectedElementColor() {
            if (chartPanel != null) {
                Color newColor = colorChooser.getColor();
                for (GraphicElement element : chartPanel.getSelectedElements()) {
                    element.setColor(newColor);
                }
                chartPanel.repaint();
            }
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            // 直接启动，使用默认外观
            new EnhancedInteractiveChartEditor().setVisible(true);
        });
    }
}
