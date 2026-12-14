package com.warehouse.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.warehouse.models.ChartData;
import com.warehouse.models.Operation;
import com.warehouse.models.Product;
import com.warehouse.models.PurchaseOrder;
import com.warehouse.models.PurchaseOrderItem;
import com.warehouse.models.Role;
import com.warehouse.models.User;
import com.warehouse.repositories.OperationRepository;
import com.warehouse.repositories.UserRepository;
import com.warehouse.services.AuthService;
import com.warehouse.services.InventoryService;
import com.warehouse.services.ReportService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Простой встроенный HTTP-сервер (JDK) с REST API и раздачей статики фронтенда
public class WebServer {

    private static final int PORT = 8080;

    private final AuthService authService = new AuthService();
    private final InventoryService inventoryService = new InventoryService();
    private final ReportService reportService = new ReportService();
    private final UserRepository userRepository = new UserRepository();
    private final OperationRepository operationRepository = new OperationRepository();

    public void start() throws IOException {
        HttpServer server;
        try {
            server = HttpServer.create(new InetSocketAddress(PORT), 0);
        } catch (java.net.BindException e) {
            System.out.println("ОШИБКА: порт " + PORT + " уже занят.");
            System.out.println("Скорее всего, приложение уже запущено в другом окне.");
            System.out.println("Закройте старое окно с сервером и запустите снова.");
            return;
        }
        server.createContext("/api/login", this::handleLogin);
        server.createContext("/api/products", this::handleProducts);
        server.createContext("/api/operations", this::handleOperations);
        server.createContext("/api/reports/low-stock", this::handleLowStock);
        server.createContext("/api/reports/chart", this::handleChart);
        server.createContext("/api/orders", this::handleOrders);
        server.createContext("/", this::handleStatic);
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("Сервер запущен: http://localhost:" + PORT);
    }

    // ---------- API ----------

    private void handleLogin(HttpExchange ex) throws IOException {
        if (!"POST".equals(ex.getRequestMethod())) {
            send(ex, 405, json("{\"error\":\"Метод не поддерживается\"}"));
            return;
        }
        String body = readBody(ex);
        String login = JsonUtil.str(body, "login");
        String password = JsonUtil.str(body, "password");
        User user = authService.login(login, password);
        if (user == null) {
            send(ex, 401, json("{\"error\":\"Неверный логин или пароль\"}"));
            return;
        }
        Role role = userRepository.findRoleById(user.getRoleId());
        String roleName = role != null ? role.getName() : "";
        send(ex, 200, json("{\"id\":" + user.getId()
                + ",\"login\":\"" + JsonUtil.escape(user.getLogin()) + "\""
                + ",\"fullName\":\"" + JsonUtil.escape(user.getFullName()) + "\""
                + ",\"roleId\":" + user.getRoleId()
                + ",\"roleName\":\"" + JsonUtil.escape(roleName) + "\"}"));
    }

    private void handleProducts(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        List<Product> products = inventoryService.findAllProducts();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(p.getId())
              .append(",\"sku\":\"").append(JsonUtil.escape(p.getSku())).append("\"")
              .append(",\"name\":\"").append(JsonUtil.escape(p.getName())).append("\"")
              .append(",\"unit\":\"").append(JsonUtil.escape(p.getUnit())).append("\"")
              .append(",\"minQuantity\":").append(p.getMinQuantity())
              .append(",\"quantity\":").append(p.getQuantity())
              .append(",\"price\":").append(p.getPrice()).append("}");
        }
        sb.append("]");
        send(ex, 200, json(sb.toString()));
    }

    private void handleOperations(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        if ("GET".equals(method)) {
            StringBuilder sb = new StringBuilder("[");
            List<Operation> ops = operationRepository.findAll();
            for (int i = 0; i < ops.size(); i++) {
                Operation op = ops.get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"id\":").append(op.getId())
                  .append(",\"type\":\"").append(op.getType()).append("\"")
                  .append(",\"productId\":").append(op.getProductId())
                  .append(",\"quantity\":").append(op.getQuantity())
                  .append(",\"date\":\"").append(op.getDate()).append("\"")
                  .append(",\"userId\":").append(op.getUserId()).append("}");
            }
            sb.append("]");
            send(ex, 200, json(sb.toString()));
            return;
        }
        if (!"POST".equals(method)) {
            send(ex, 405, json("{\"error\":\"Метод не поддерживается\"}"));
            return;
        }

        String body = readBody(ex);
        Integer userId = JsonUtil.num(body, "userId");
        Integer productId = JsonUtil.num(body, "productId");
        Integer quantity = JsonUtil.num(body, "quantity");
        String type = JsonUtil.str(body, "type");
        if (userId == null || productId == null || quantity == null || type == null) {
            send(ex, 400, json("{\"error\":\"Не переданы обязательные параметры\"}"));
            return;
        }

        User user = userRepository.findById(userId);
        if (user == null) {
            send(ex, 401, json("{\"error\":\"Пользователь не найден\"}"));
            return;
        }
        // Права: корректировка - только администратор (роль 1), приход/расход - админ или кладовщик (роль 2)
        boolean admin = user.getRoleId() == 1;
        boolean warehouse = user.getRoleId() == 2;
        if ("ADJUSTMENT".equals(type) && !admin) {
            send(ex, 403, json("{\"error\":\"Корректировка остатков доступна только администратору\"}"));
            return;
        }
        if (!"ADJUSTMENT".equals(type) && !admin && !warehouse) {
            send(ex, 403, json("{\"error\":\"Приход и расход доступны администратору и кладовщику\"}"));
            return;
        }

        try {
            switch (type) {
                case "INCOME" -> inventoryService.registerIncome(productId, quantity, userId);
                case "EXPENSE" -> inventoryService.registerExpense(productId, quantity, userId);
                case "ADJUSTMENT" -> inventoryService.adjustStock(productId, quantity, userId);
                default -> {
                    send(ex, 400, json("{\"error\":\"Неизвестный тип операции\"}"));
                    return;
                }
            }
            send(ex, 200, json("{\"ok\":true}"));
        } catch (IllegalArgumentException e) {
            send(ex, 400, json("{\"error\":\"" + JsonUtil.escape(e.getMessage()) + "\"}"));
        }
    }

    private void handleLowStock(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder("[");
        List<Product> products = reportService.getLowStockProducts();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":").append(p.getId())
              .append(",\"sku\":\"").append(JsonUtil.escape(p.getSku())).append("\"")
              .append(",\"name\":\"").append(JsonUtil.escape(p.getName())).append("\"")
              .append(",\"unit\":\"").append(JsonUtil.escape(p.getUnit())).append("\"")
              .append(",\"minQuantity\":").append(p.getMinQuantity())
              .append(",\"quantity\":").append(p.getQuantity()).append("}");
        }
        sb.append("]");
        send(ex, 200, json(sb.toString()));
    }

    private void handleChart(HttpExchange ex) throws IOException {
        Map<String, String> q = queryParams(ex);
        Integer productId = parseInt(q.get("productId"));
        if (productId == null) {
            send(ex, 400, json("{\"error\":\"Не выбран товар\"}"));
            return;
        }
        LocalDate from = q.get("from") != null ? LocalDate.parse(q.get("from"))
                : LocalDate.now().minusDays(30);
        LocalDate to = q.get("to") != null ? LocalDate.parse(q.get("to"))
                : LocalDate.now();

        StringBuilder sb = new StringBuilder("[");
        List<ChartData> data = reportService.getQuantityChart(productId, from, to);
        for (int i = 0; i < data.size(); i++) {
            ChartData d = data.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"label\":\"").append(JsonUtil.escape(d.getLabel()) + "\"")
              .append(",\"value\":").append(d.getValue()).append("}");
        }
        sb.append("]");
        send(ex, 200, json(sb.toString()));
    }

    private void handleOrders(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        if ("GET".equals(method)) {
            StringBuilder sb = new StringBuilder("[");
            List<PurchaseOrder> orders = reportService.findAllOrders();
            for (int i = 0; i < orders.size(); i++) {
                PurchaseOrder o = orders.get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"id\":").append(o.getId())
                  .append(",\"createdAt\":\"").append(o.getCreatedAt()).append("\"")
                  .append(",\"managerId\":").append(o.getManagerId())
                  .append(",\"items\":[");
                for (int j = 0; j < o.getItems().size(); j++) {
                    PurchaseOrderItem item = o.getItems().get(j);
                    if (j > 0) sb.append(",");
                    sb.append("{\"productId\":").append(item.getProductId())
                      .append(",\"quantity\":").append(item.getQuantity()).append("}");
                }
                sb.append("]}");
            }
            sb.append("]");
            send(ex, 200, json(sb.toString()));
            return;
        }
        if (!"POST".equals(method)) {
            send(ex, 405, json("{\"error\":\"Метод не поддерживается\"}"));
            return;
        }

        String body = readBody(ex);
        Integer managerId = JsonUtil.num(body, "managerId");
        if (managerId == null) {
            send(ex, 400, json("{\"error\":\"Не указан менеджер\"}"));
            return;
        }
        User user = userRepository.findById(managerId);
        if (user == null) {
            send(ex, 401, json("{\"error\":\"Пользователь не найден\"}"));
            return;
        }
        if (user.getRoleId() != 1 && user.getRoleId() != 3) {
            send(ex, 403, json("{\"error\":\"Заказы может оформлять менеджер или администратор\"}"));
            return;
        }

        List<PurchaseOrderItem> items = parseItems(body);
        try {
            reportService.createPurchaseOrder(items, managerId);
            send(ex, 200, json("{\"ok\":true}"));
        } catch (IllegalArgumentException e) {
            send(ex, 400, json("{\"error\":\"" + JsonUtil.escape(e.getMessage()) + "\"}"));
        }
    }

    private List<PurchaseOrderItem> parseItems(String body) {
        List<PurchaseOrderItem> items = new ArrayList<>();
        Matcher array = Pattern.compile("\"items\"\\s*:\\s*\\[(.*)]", Pattern.DOTALL).matcher(body);
        if (!array.find()) return items;
        Matcher obj = Pattern.compile("\\{[^}]*}").matcher(array.group(1));
        while (obj.find()) {
            String chunk = obj.group();
            Integer productId = JsonUtil.num(chunk, "productId");
            Integer quantity = JsonUtil.num(chunk, "quantity");
            if (productId != null && quantity != null) {
                items.add(new PurchaseOrderItem(0, productId, quantity));
            }
        }
        return items;
    }

    // ---------- Статика ----------

    private void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        String resource = "/public" + path;
        try (InputStream in = WebServer.class.getResourceAsStream(resource)) {
            if (in == null) {
                send(ex, 404, "Not found");
                return;
            }
            byte[] data = in.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", contentType(path));
            ex.sendResponseHeaders(200, data.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(data);
            }
        }
    }

    private String contentType(String path) {
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".js")) return "application/javascript; charset=utf-8";
        return "text/html; charset=utf-8";
    }

    // ---------- Вспомогательные ----------

    private String readBody(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private void send(HttpExchange ex, int code, String body) throws IOException {
        byte[] data = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    private String json(String body) {
        return body;
    }

    private Map<String, String> queryParams(HttpExchange ex) {
        Map<String, String> params = new HashMap<>();
        String query = ex.getRequestURI().getRawQuery();
        if (query == null || query.isEmpty()) return params;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            params.put(key, value);
        }
        return params;
    }

    private Integer parseInt(String value) {
        try {
            return value == null ? null : Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}