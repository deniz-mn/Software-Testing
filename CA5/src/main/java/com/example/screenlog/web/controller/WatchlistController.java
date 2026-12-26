package com.example.screenlog.web.controller;

import com.example.screenlog.domain.model.WatchStatus;
import com.example.screenlog.service.WatchlistService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;

@Controller
public class WatchlistController {
    private final WatchlistService watchlistService;

    public WatchlistController(WatchlistService watchlistService) {
        this.watchlistService = watchlistService;
    }

    @GetMapping("/watchlist")
    public String watchlist(HttpSession session, Model model) {
        String userEmail = (String) session.getAttribute("userEmail");
        if (userEmail == null) {
            return "redirect:/login";
        }
        model.addAttribute("items", watchlistService.findItems(userEmail));
        model.addAttribute("statuses", Arrays.asList(WatchStatus.values()));
        model.addAttribute("displayName", session.getAttribute("displayName"));
        return "watchlist";
    }

    @PostMapping("/watchlist/{titleId}")
    public String add(@PathVariable String titleId,
                      HttpSession session,
                      RedirectAttributes redirectAttributes) {
        String userEmail = (String) session.getAttribute("userEmail");
        if (userEmail == null) {
            return "redirect:/login";
        }
        try {
            boolean added = watchlistService.add(userEmail, titleId);
            redirectAttributes.addFlashAttribute("success", added
                    ? "Added to your watchlist." : "This title is already in your watchlist.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/catalog";
    }

    @PostMapping("/watchlist/{titleId}/status")
    public String updateStatus(@PathVariable String titleId,
                               @RequestParam WatchStatus status,
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        String userEmail = (String) session.getAttribute("userEmail");
        if (userEmail == null) {
            return "redirect:/login";
        }
        try {
            watchlistService.updateStatus(userEmail, titleId, status);
            redirectAttributes.addFlashAttribute("success", "Watch status updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/watchlist";
    }
}
