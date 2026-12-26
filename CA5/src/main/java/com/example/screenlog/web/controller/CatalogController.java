package com.example.screenlog.web.controller;

import com.example.screenlog.service.CatalogService;
import com.example.screenlog.service.WatchlistService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CatalogController {
    private final CatalogService catalogService;
    private final WatchlistService watchlistService;

    public CatalogController(CatalogService catalogService,
                             WatchlistService watchlistService) {
        this.catalogService = catalogService;
        this.watchlistService = watchlistService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/catalog";
    }

    @GetMapping("/catalog")
    public String catalog(@RequestParam(required = false, defaultValue = "") String q,
                          @RequestParam(required = false, defaultValue = "") String genre,
                          HttpSession session,
                          Model model) {
        String userEmail = (String) session.getAttribute("userEmail");
        model.addAttribute("titles", catalogService.search(q, genre));
        model.addAttribute("catalogSize", catalogService.getCatalogSize());
        model.addAttribute("genres", catalogService.getGenres());
        model.addAttribute("query", q);
        model.addAttribute("selectedGenre", genre);
        model.addAttribute("displayName", session.getAttribute("displayName"));
        model.addAttribute("watchlistIds", userEmail == null ? java.util.Set.of()
                : watchlistService.findTitleIds(userEmail));
        return "catalog";
    }
}
