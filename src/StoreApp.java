import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.net.URL;
import java.util.List;

public class StoreApp {

    private static final Color BG         = new Color(245, 247, 252);
    private static final Color PANEL_BG   = new Color(255, 255, 255);
    private static final Color CARD_BG    = new Color(255, 255, 255);
    private static final Color CARD_HOVER = new Color(240, 244, 255);
    private static final Color ACCENT     = new Color(76, 110, 245);
    private static final Color ACCENT2    = new Color(255, 110, 90);
    private static final Color TEXT       = new Color(25,  30,  50);
    private static final Color TEXT_DIM   = new Color(130, 140, 170);
    private static final Color SUCCESS    = new Color(46, 180, 120);
    private static final Color BORDER_COL = new Color(220, 226, 245);

    private Store      store      = new Store("TechShop UA");
    private Cart       cart       = new Cart();
    private Dispatcher dispatcher = new Dispatcher();

    private JFrame     frame;
    private JPanel     cardContainer;   // CardLayout — "catalog" / "cart"
    private CardLayout cardLayout;

    // Catalog
    private JPanel              gridPanel;
    private JPanel              leftPanel;
    private JComboBox<String>   categoryBox;
    private JTextField          searchField;
    private String              bannerImagePath = "images/banner.png";

    // Cart
    private DefaultTableModel   cartModel;
    private JLabel              totalLabel;

    // Header badge
    private JLabel cartBadge;
    private JLabel statusLabel;

    // ══════════════════════════════════════════════════════════
    void launch() {
        frame = new JFrame(store.getName());
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1200, 760);
        frame.setMinimumSize(new Dimension(900, 600));
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(BG);

        frame.add(buildHeader(), BorderLayout.NORTH);

        cardLayout    = new CardLayout();
        cardContainer = new JPanel(cardLayout);
        cardContainer.setBackground(BG);
        cardContainer.add(buildCatalogPage(), "catalog");
        cardContainer.add(buildCartPage(),    "cart");
        frame.add(cardContainer, BorderLayout.CENTER);

        frame.add(buildStatus(), BorderLayout.SOUTH);

        dispatcher.on("cart-changed",   this::refreshCartTable);
        dispatcher.on("cart-changed",   this::refreshBadge);
        dispatcher.on("filter-changed", this::applyFilter);

        loadGrid(store.getProducts());

        // Адаптив: перебудовуємо сітку при зміні розміру вікна
        frame.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyFilter();
            }
        });

        frame.setVisible(true);
    }

    // ── HEADER ─────────────────────────────────────────────────
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(PANEL_BG);
        header.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 1, 0, BORDER_COL),
            new EmptyBorder(12, 24, 12, 24)
        ));

        // Logo
        JLabel logo = new JLabel("[Магазин] " + store.getName());
        logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        logo.setForeground(ACCENT);

        // Search + category
        searchField = new JTextField();
        searchField.setPreferredSize(new Dimension(300, 36));
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        searchField.setBackground(BG);
        searchField.setForeground(TEXT);
        searchField.setCaretColor(ACCENT);
        searchField.setBorder(new CompoundBorder(
            new LineBorder(BORDER_COL, 1, true),
            new EmptyBorder(4, 12, 4, 12)
        ));
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e)  { dispatcher.dispatch("filter-changed"); }
            public void removeUpdate(javax.swing.event.DocumentEvent e)  { dispatcher.dispatch("filter-changed"); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { dispatcher.dispatch("filter-changed"); }
        });

        categoryBox = new JComboBox<>(store.getCategories().toArray(new String[0]));
        categoryBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        categoryBox.setBackground(PANEL_BG);
        categoryBox.setForeground(TEXT);
        categoryBox.setPreferredSize(new Dimension(160, 36));
        categoryBox.addActionListener(e -> dispatcher.dispatch("filter-changed"));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchPanel.setBackground(PANEL_BG);
        JLabel searchIcon = new JLabel("[ Пошук ]");
        searchIcon.setForeground(TEXT_DIM);
        searchPanel.add(searchIcon);
        searchPanel.add(searchField);
        searchPanel.add(categoryBox);

        // Nav buttons
        JButton catalogBtn = navButton("Каталог");
        catalogBtn.addActionListener(e -> cardLayout.show(cardContainer, "catalog"));

        cartBadge = new JLabel("0");
        cartBadge.setFont(new Font("Segoe UI", Font.BOLD, 10));
        cartBadge.setForeground(Color.WHITE);
        cartBadge.setOpaque(true);
        cartBadge.setBackground(ACCENT2);
        cartBadge.setBorder(new EmptyBorder(1, 5, 1, 5));
        cartBadge.setVisible(false);

        JButton cartBtn = navButton("Кошик");
        cartBtn.addActionListener(e -> cardLayout.show(cardContainer, "cart"));

        JPanel navPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        navPanel.setBackground(PANEL_BG);
        navPanel.add(catalogBtn);
        navPanel.add(cartBtn);
        navPanel.add(cartBadge);

        header.add(logo,        BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.CENTER);
        header.add(navPanel,    BorderLayout.EAST);
        return header;
    }

    // ── CATALOG PAGE ───────────────────────────────────────────
    private JPanel buildCatalogPage() {
        JPanel page = new JPanel(new BorderLayout(0, 0));
        page.setBackground(BG);

        // ── БАНЕР ──
        page.add(buildBanner(), BorderLayout.NORTH);

        // ── ЛІВА ПАНЕЛЬ + СІТКА ──
        JPanel body = new JPanel(new BorderLayout(0, 0));
        body.setBackground(BG);
        body.add(buildLeftPanel(), BorderLayout.WEST);

        gridPanel = new JPanel();
        gridPanel.setBackground(BG);
        gridPanel.setBorder(new EmptyBorder(20, 16, 20, 20));

        JScrollPane scroll = new JScrollPane(gridPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(BG);

        body.add(scroll, BorderLayout.CENTER);
        page.add(body, BorderLayout.CENTER);
        return page;
    }

    private JPanel buildBanner() {
        JPanel banner = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // Спробуй завантажити банер
                try {
                    URL url = getClass().getResource("/" + bannerImagePath);
                    if (url != null) {
                        Image img = new ImageIcon(url).getImage();
                        g.drawImage(img, 0, 0, getWidth(), getHeight(), this);
                    }
                } catch (Exception ignored) {}
                // Темний градієнт поверх для читабельності тексту
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint gp = new GradientPaint(
                    0, 0, new Color(20, 30, 80, 160),
                    getWidth(), 0, new Color(80, 40, 120, 140)
                );
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        banner.setPreferredSize(new Dimension(0, 160));
        banner.setBackground(new Color(30, 40, 100));
        banner.setBorder(new EmptyBorder(0, 40, 0, 40));

        JLabel headline = new JLabel("Найкращі товари за найкращими цінами");
        headline.setFont(new Font("Segoe UI", Font.BOLD, 26));
        headline.setForeground(Color.WHITE);

        JLabel sub = new JLabel("Безкоштовна доставка від 1000 грн • Гарантія якості • Повернення 30 днів");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        sub.setForeground(new Color(200, 210, 255));

        JButton shopBtn = new JButton("Переглянути всі товари →");
        shopBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        shopBtn.setBackground(ACCENT2);
        shopBtn.setForeground(Color.WHITE);
        shopBtn.setFocusPainted(false);
        shopBtn.setBorderPainted(false);
        shopBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        shopBtn.setBorder(new EmptyBorder(8, 20, 8, 20));

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.setBorder(new EmptyBorder(30, 0, 30, 0));
        text.add(headline);
        text.add(Box.createVerticalStrut(8));
        text.add(sub);
        text.add(Box.createVerticalStrut(14));
        text.add(shopBtn);

        banner.add(text, BorderLayout.CENTER);
        return banner;
    }

    private JPanel buildLeftPanel() {
        leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setBackground(PANEL_BG);
        leftPanel.setPreferredSize(new Dimension(190, 0));
        leftPanel.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 0, 1, BORDER_COL),
            new EmptyBorder(20, 16, 20, 16)
        ));

        JLabel catTitle = new JLabel("КАТЕГОРІЇ");
        catTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        catTitle.setForeground(TEXT_DIM);
        catTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        leftPanel.add(catTitle);
        leftPanel.add(Box.createVerticalStrut(10));

        for (String cat : store.getCategories()) {
            JButton btn = categoryButton(cat);
            btn.addActionListener(e -> {
                categoryBox.setSelectedItem(cat);
                dispatcher.dispatch("filter-changed");
                // підсвітити активну кнопку
                for (Component c : leftPanel.getComponents()) {
                    if (c instanceof JButton b) {
                        b.setBackground(PANEL_BG);
                        b.setForeground(TEXT);
                    }
                }
                btn.setBackground(new Color(235, 240, 255));
                btn.setForeground(ACCENT);
            });
            leftPanel.add(btn);
            leftPanel.add(Box.createVerticalStrut(4));
        }

        leftPanel.add(Box.createVerticalStrut(20));

        // Блок "Акції"
        JPanel promo = new JPanel();
        promo.setLayout(new BoxLayout(promo, BoxLayout.Y_AXIS));
        promo.setBackground(new Color(255, 245, 235));
        promo.setBorder(new CompoundBorder(
            new LineBorder(new Color(255, 200, 150), 1, true),
            new EmptyBorder(12, 12, 12, 12)
        ));
        promo.setMaximumSize(new Dimension(180, 100));
        promo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel promoTitle = new JLabel("* Акція тижня");
        promoTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        promoTitle.setForeground(new Color(200, 80, 0));

        JLabel promoText = new JLabel("<html>Знижка 15% на<br>всю електроніку!</html>");
        promoText.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        promoText.setForeground(TEXT);

        promo.add(promoTitle);
        promo.add(Box.createVerticalStrut(4));
        promo.add(promoText);

        leftPanel.add(promo);
        leftPanel.add(Box.createVerticalGlue());
        return leftPanel;
    }

    private JButton categoryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btn.setBackground(PANEL_BG);
        btn.setForeground(TEXT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 10, 6, 10));
        btn.setMaximumSize(new Dimension(180, 34));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { if (!btn.getForeground().equals(ACCENT)) btn.setBackground(new Color(240, 243, 255)); }
            public void mouseExited(MouseEvent e)  { if (!btn.getForeground().equals(ACCENT)) btn.setBackground(PANEL_BG); }
        });
        return btn;
    }

    private void loadGrid(List<Product> products) {
        gridPanel.removeAll();

        int cols = Math.max(1, (frame.getWidth() - 230) / 240);
        gridPanel.setLayout(new GridLayout(0, cols, 16, 16));

        for (Product p : products) {
            gridPanel.add(buildProductCard(p));
        }

        gridPanel.revalidate();
        gridPanel.repaint();
    }

    private JPanel buildProductCard(Product p) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(CARD_BG);
        card.setBorder(new CompoundBorder(
            new LineBorder(BORDER_COL, 1, true),
            new EmptyBorder(0, 0, 12, 0)
        ));
        card.setPreferredSize(new Dimension(220, 300));

        // Image
        JLabel imgLabel = new JLabel();
        imgLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imgLabel.setPreferredSize(new Dimension(220, 160));
        imgLabel.setBackground(new Color(245, 247, 255));
        imgLabel.setOpaque(true);

        try {
            URL url = getClass().getResource("/" + p.getImagePath());
            if (url != null) {
                ImageIcon icon = new ImageIcon(url);
                Image scaled = icon.getImage().getScaledInstance(160, 150, Image.SCALE_SMOOTH);
                imgLabel.setIcon(new ImageIcon(scaled));
            } else {
                imgLabel.setText("[ фото ]");
                imgLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
            }
        } catch (Exception ex) {
            imgLabel.setText("[ фото ]");
            imgLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
        }

        // Info panel
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(CARD_BG);
        info.setBorder(new EmptyBorder(10, 14, 0, 14));

        JLabel nameLabel = new JLabel("<html><b>" + p.getName() + "</b></html>");
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        nameLabel.setForeground(TEXT);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel catLabel = new JLabel(p.getCategory() + "  •  " + p.getQuantity() + " шт.");
        catLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        catLabel.setForeground(TEXT_DIM);
        catLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel priceLabel = new JLabel(String.format("%.2f грн", p.getPrice()));
        priceLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        priceLabel.setForeground(ACCENT);
        priceLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        priceLabel.setBorder(new EmptyBorder(6, 0, 8, 0));

        // Qty spinner
        SpinnerNumberModel spinModel = new SpinnerNumberModel(1, 1, 99, 1);
        JSpinner spinner = new JSpinner(spinModel);
        spinner.setMaximumSize(new Dimension(65, 28));
        spinner.setPreferredSize(new Dimension(65, 28));
        styleSpinner(spinner);

        JButton addBtn = new JButton("До кошика");
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        addBtn.setBackground(ACCENT);
        addBtn.setForeground(Color.WHITE);
        addBtn.setFocusPainted(false);
        addBtn.setBorderPainted(false);
        addBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addBtn.setBorder(new EmptyBorder(6, 12, 6, 12));
        addBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { addBtn.setBackground(ACCENT.darker()); }
            public void mouseExited(MouseEvent e)  { addBtn.setBackground(ACCENT); }
        });
        addBtn.addActionListener(e -> {
            cart.addProduct(p, (int) spinner.getValue());
            dispatcher.dispatch("cart-changed");
            showToast(p.getName() + " додано до кошика");
        });

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btnRow.setBackground(CARD_BG);
        btnRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRow.add(spinner);
        btnRow.add(addBtn);

        info.add(nameLabel);
        info.add(Box.createVerticalStrut(3));
        info.add(catLabel);
        info.add(priceLabel);
        info.add(btnRow);

        card.add(imgLabel, BorderLayout.NORTH);
        card.add(info,     BorderLayout.CENTER);

        // Hover effect
        card.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                card.setBackground(CARD_HOVER);
                info.setBackground(CARD_HOVER);
                btnRow.setBackground(CARD_HOVER);
                card.setBorder(new CompoundBorder(
                    new LineBorder(ACCENT, 1, true),
                    new EmptyBorder(0, 0, 12, 0)
                ));
            }
            public void mouseExited(MouseEvent e) {
                card.setBackground(CARD_BG);
                info.setBackground(CARD_BG);
                btnRow.setBackground(CARD_BG);
                card.setBorder(new CompoundBorder(
                    new LineBorder(BORDER_COL, 1, true),
                    new EmptyBorder(0, 0, 12, 0)
                ));
            }
        });

        return card;
    }

    // ── CART PAGE ──────────────────────────────────────────────
    private JPanel buildCartPage() {
        JPanel page = new JPanel(new BorderLayout(0, 0));
        page.setBackground(BG);
        page.setBorder(new EmptyBorder(24, 32, 24, 32));

        JLabel title = new JLabel("Ваш кошик");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(TEXT);
        title.setBorder(new EmptyBorder(0, 0, 16, 0));

        // Table
        String[] cols = {"Фото", "Товар", "Категорія", "Ціна", "К-сть", "Сума"};
        cartModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
            public Class<?> getColumnClass(int c) { return c == 0 ? ImageIcon.class : Object.class; }
        };

        JTable cartTable = new JTable(cartModel);
        styleTable(cartTable);
        cartTable.setRowHeight(70);
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(80);
        cartTable.getColumnModel().getColumn(0).setMaxWidth(80);
        cartTable.getColumnModel().getColumn(1).setPreferredWidth(200);
        cartTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        cartTable.getColumnModel().getColumn(3).setPreferredWidth(110);
        cartTable.getColumnModel().getColumn(4).setPreferredWidth(70);
        cartTable.getColumnModel().getColumn(5).setPreferredWidth(120);

        // Renderer for image column
        cartTable.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int r, int c) {
                JLabel lbl = new JLabel();
                lbl.setHorizontalAlignment(SwingConstants.CENTER);
                lbl.setOpaque(true);
                lbl.setBackground(sel ? new Color(220, 228, 255) : CARD_BG);
                if (v instanceof ImageIcon) lbl.setIcon((ImageIcon) v);
                return lbl;
            }
        });

        JScrollPane scroll = new JScrollPane(cartTable);
        scroll.setBorder(new LineBorder(BORDER_COL, 1, true));
        scroll.getViewport().setBackground(CARD_BG);

        // Bottom bar
        totalLabel = new JLabel("Разом: 0.00 грн");
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        totalLabel.setForeground(SUCCESS);

        JButton removeBtn   = styledButton("Видалити", ACCENT2, true);
        JButton clearBtn    = styledButton("Очистити", new Color(180, 50, 50), true);
        JButton backBtn     = styledButton("< Назад до каталогу", new Color(100, 110, 140), true);
        JButton checkoutBtn = styledButton("Оформити замовлення", SUCCESS, true);

        removeBtn.addActionListener(e -> {
            int row = cartTable.getSelectedRow();
            if (row < 0) { showMsg("Оберіть рядок!", "Увага", JOptionPane.WARNING_MESSAGE); return; }
            cart.removeItem(row);
            dispatcher.dispatch("cart-changed");
        });

        clearBtn.addActionListener(e -> {
            if (cart.getItemCount() == 0) return;
            if (JOptionPane.showConfirmDialog(frame, "Очистити кошик?", "Підтвердження",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                cart.clear();
                dispatcher.dispatch("cart-changed");
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(cardContainer, "catalog"));
        checkoutBtn.addActionListener(e -> checkout());

        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftBtns.setBackground(BG);
        leftBtns.add(backBtn);
        leftBtns.add(removeBtn);
        leftBtns.add(clearBtn);

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtns.setBackground(BG);
        rightBtns.add(totalLabel);
        rightBtns.add(Box.createHorizontalStrut(16));
        rightBtns.add(checkoutBtn);

        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBackground(BG);
        bottomBar.setBorder(new EmptyBorder(16, 0, 0, 0));
        bottomBar.add(leftBtns,  BorderLayout.WEST);
        bottomBar.add(rightBtns, BorderLayout.EAST);

        page.add(title,     BorderLayout.NORTH);
        page.add(scroll,    BorderLayout.CENTER);
        page.add(bottomBar, BorderLayout.SOUTH);
        return page;
    }

    // ── STATUS BAR ─────────────────────────────────────────────
    private JPanel buildStatus() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(248, 249, 255));
        bar.setBorder(new CompoundBorder(
            new MatteBorder(1, 0, 0, 0, BORDER_COL),
            new EmptyBorder(5, 20, 5, 20)
        ));
        statusLabel = new JLabel("Ласкаво просимо до " + store.getName() + "!");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_DIM);
        bar.add(statusLabel, BorderLayout.WEST);
        JLabel ver = new JLabel("v2.0");
        ver.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        ver.setForeground(TEXT_DIM);
        bar.add(ver, BorderLayout.EAST);
        return bar;
    }

    // ── REFRESH ────────────────────────────────────────────────
    private void refreshCartTable() {
        cartModel.setRowCount(0);
        for (CartItem item : cart.getItems()) {
            Product p = item.getProduct();
            ImageIcon thumb = null;
            try {
                URL url = getClass().getResource("/" + p.getImagePath());
                if (url != null) {
                    Image img = new ImageIcon(url).getImage().getScaledInstance(55, 55, Image.SCALE_SMOOTH);
                    thumb = new ImageIcon(img);
                }
            } catch (Exception ignored) {}

            cartModel.addRow(new Object[]{
                thumb,
                p.getName(),
                p.getCategory(),
                String.format("%.2f грн", p.getPrice()),
                item.getQuantity(),
                String.format("%.2f грн", item.getSubtotal())
            });
        }
        totalLabel.setText(String.format("Разом: %.2f грн", cart.getTotal()));
    }

    private void refreshBadge() {
        int count = cart.getItemCount();
        cartBadge.setText(String.valueOf(count));
        cartBadge.setVisible(count > 0);
    }

    private void applyFilter() {
        String cat    = (String) categoryBox.getSelectedItem();
        String search = searchField.getText().toLowerCase().trim();
        List<Product> base = store.getByCategory(cat);
        base.removeIf(p -> !search.isEmpty() && !p.getName().toLowerCase().contains(search));
        loadGrid(base);
    }

    // ── CHECKOUT ───────────────────────────────────────────────
    private void checkout() {
        if (cart.getItemCount() == 0) {
            showMsg("Ваш кошик порожній!", "Помилка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════\n");
        sb.append("           ЗАМОВЛЕННЯ\n");
        sb.append("═══════════════════════════════════\n");
        for (CartItem item : cart.getItems()) {
            sb.append(String.format("%-26s %8.2f грн%n",
                item.getProduct().getName() + " x" + item.getQuantity(), item.getSubtotal()));
        }
        sb.append("───────────────────────────────────\n");
        sb.append(String.format("РАЗОМ:%30.2f грн%n", cart.getTotal()));
        sb.append("═══════════════════════════════════\n");
        sb.append("Дякуємо за покупку! 🎉");

        JTextArea area = new JTextArea(sb.toString());
        area.setFont(new Font("Monospaced", Font.PLAIN, 13));
        area.setEditable(false);
        area.setBackground(CARD_BG);
        area.setForeground(TEXT);
        area.setBorder(new EmptyBorder(12, 12, 12, 12));

        int res = JOptionPane.showConfirmDialog(frame, new JScrollPane(area),
            "Підтвердження замовлення", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (res == JOptionPane.OK_OPTION) {
            cart.clear();
            dispatcher.dispatch("cart-changed");
            cardLayout.show(cardContainer, "catalog");
            showToast("Замовлення успішно оформлено!");
        }
    }

    // ── UTILS ──────────────────────────────────────────────────
    private void showToast(String msg) {
        statusLabel.setForeground(SUCCESS);
        statusLabel.setText(msg);
        Timer t = new Timer(3000, e -> {
            statusLabel.setForeground(TEXT_DIM);
            statusLabel.setText("Ласкаво просимо до " + store.getName() + "!");
        });
        t.setRepeats(false);
        t.start();
    }

    private void showMsg(String msg, String title, int type) {
        JOptionPane.showMessageDialog(frame, msg, title, type);
    }

    private JButton navButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(PANEL_BG);
        btn.setForeground(TEXT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setForeground(ACCENT); }
            public void mouseExited(MouseEvent e)  { btn.setForeground(TEXT); }
        });
        return btn;
    }

    private JButton styledButton(String text, Color bg, boolean white) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(bg);
        btn.setForeground(white ? Color.WHITE : TEXT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 18, 8, 18));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(bg.darker()); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(bg); }
        });
        return btn;
    }

    private void styleTable(JTable t) {
        t.setBackground(CARD_BG);
        t.setForeground(TEXT);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setRowHeight(36);
        t.setGridColor(BORDER_COL);
        t.setSelectionBackground(new Color(220, 228, 255));
        t.setSelectionForeground(TEXT);
        t.setShowVerticalLines(false);
        t.getTableHeader().setBackground(BG);
        t.getTableHeader().setForeground(TEXT_DIM);
        t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        t.getTableHeader().setBorder(new MatteBorder(0, 0, 1, 0, BORDER_COL));
        t.setIntercellSpacing(new Dimension(0, 1));
    }

    private void styleSpinner(JSpinner s) {
        s.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        ((JSpinner.DefaultEditor) s.getEditor()).getTextField().setBackground(BG);
        ((JSpinner.DefaultEditor) s.getEditor()).getTextField().setForeground(TEXT);
        ((JSpinner.DefaultEditor) s.getEditor()).getTextField().setBorder(new EmptyBorder(2, 4, 2, 4));
    }
}