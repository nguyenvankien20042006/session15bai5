package com.example.bai5.controller;

import com.example.bai5.service.VoucherService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
public class VoucherController {
    private final VoucherService voucherService;

    public VoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public String viewCart(Model model) {

        model.addAttribute("userId", 1L);
        model.addAttribute("cartItems", java.util.List.of());
        model.addAttribute("totalAmount", 0);
        return "cart";
    }

    @PostMapping("/apply-voucher")
    public String applyVoucher(
            @RequestParam("userId") Long userId,
            @RequestParam("code") String code,
            RedirectAttributes redirectAttributes
    ) {

        if (code == null || code.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng nhập mã voucher");
            return "redirect:/cart";
        }

        try {
            voucherService.applyVoucher(userId, code.trim());

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Áp dụng voucher thành công!"
            );

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());

        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    "Hệ thống bận, vui lòng thử lại sau"
            );
        }

        return "redirect:/cart";
    }
}