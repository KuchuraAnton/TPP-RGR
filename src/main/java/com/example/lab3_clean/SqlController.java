package com.example.lab3_clean;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Controller
public class SqlController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/")
    public String home(Model model, Authentication authentication) {
        addUserInfo(model, authentication);
        return "main";
    }

    @PostMapping("/execute")
    public String executeCommand(@RequestParam("command") String command, Model model, Authentication authentication) {
        addUserInfo(model, authentication);

        String cmd = command.trim();
        String lowerCmd = cmd.toLowerCase().replaceAll("\\s+", " ");

        // Перевіряємо, чи це АДМІН
        boolean isAdmin = authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));

        try {
            // 1. SELECT (Можуть всі)
            if (lowerCmd.startsWith("select")) {
                List<Map<String, Object>> result = jdbcTemplate.queryForList(cmd);
                model.addAttribute("result", result);
                model.addAttribute("successMessage", "Знайдено записів: " + result.size());
            }
            // 2. INSERT (Тільки ADMIN)
            else if (lowerCmd.startsWith("insert demography")) {
                if (!isAdmin) {
                    model.addAttribute("error", "ACCESS DENIED: Тільки ADMIN може додавати дані!");
                } else {
                    handleInsert(cmd, model);
                }
            }
            // 3. DELETE (Тільки ADMIN)
            else if (lowerCmd.startsWith("delete demography")) {
                if (!isAdmin) {
                    model.addAttribute("error", "ACCESS DENIED: Тільки ADMIN може видаляти дані!");
                } else {
                    handleDelete(cmd, model);
                }
            }
            else {
                model.addAttribute("error", "Невідома команда!");
            }
        } catch (Exception e) {
            model.addAttribute("error", "Помилка виконання: " + e.getMessage());
        }

        model.addAttribute("lastCommand", command);
        return "main";
    }

    private void addUserInfo(Model model, Authentication auth) {
        if (auth != null) {
            model.addAttribute("username", auth.getName());
            boolean isAdmin = auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
            model.addAttribute("role", isAdmin ? "ADMIN" : "USER");
            model.addAttribute("isAdmin", isAdmin);
        }
    }

    private void handleInsert(String command, Model model) {
        String region = extractValue(command, "region");
        String oblast = extractValue(command, "oblast");
        String settlement = extractValue(command, "settlement");

        if (region != null && oblast != null && settlement != null) {
            jdbcTemplate.update("INSERT INTO demography (region, oblast, settlement) VALUES (?, ?, ?)",
                    region, oblast, settlement);
            model.addAttribute("successMessage", "Успішно додано: " + settlement);
        } else {
            model.addAttribute("error", "Помилка формату! Перевірте правильність команди.");
        }
    }

    private void handleDelete(String command, Model model) {
        String idStr = extractValue(command, "id");
        if (idStr != null) {
            try {
                int rows = jdbcTemplate.update("DELETE FROM demography WHERE id = ?", Integer.parseInt(idStr));
                model.addAttribute("successMessage", "Видалено записів: " + rows);
            } catch (NumberFormatException e) {
                model.addAttribute("error", "ID має бути числом!");
            }
        } else {
            model.addAttribute("error", "ID не знайдено.");
        }
    }

    private String extractValue(String text, String key) {
        Pattern pattern = Pattern.compile(key + "\\s*=\\s*'([^']*)'", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }
}