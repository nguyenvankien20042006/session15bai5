package com.example.bai5.service;

import com.example.bai5.enums.Status;
import com.example.bai5.model.User;
import com.example.bai5.model.UserVoucher;
import com.example.bai5.model.Voucher;
import com.example.bai5.repository.UserRepository;
import com.example.bai5.repository.UserVoucherRepository;
import com.example.bai5.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class VoucherService {
    private final VoucherRepository voucherRepository;
    private final UserRepository userRepository;
    private final UserVoucherRepository userVoucherRepository;

    @Transactional
    public void applyVoucher(Long userId, String code) {
        // Lấy user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        // Lock voucher
        Voucher voucher = voucherRepository.findByCodeForUpdate(code)
                .orElseThrow(() -> new RuntimeException("Voucher không tồn tại"));

        // Validate
        if (voucher.getStatus() != Status.ACTIVE) {
            throw new RuntimeException("Voucher không hoạt động");
        }

        if (voucher.getEndDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Voucher đã hết hạn");
        }

        if (voucher.getQuantity() <= 0) {
            throw new RuntimeException("Voucher đã hết lượt");
        }

        // User dùng nhiều lần
        if (userVoucherRepository.existsByUserIdAndVoucherId(userId, voucher.getId())) {
            throw new RuntimeException("Bạn đã sử dụng voucher này rồi");
        }

        // Update
        voucher.setQuantity(voucher.getQuantity() - 1);
        UserVoucher uv = new UserVoucher();
        uv.setUser(user);
        uv.setVoucher(voucher);
        uv.setUsedAt(LocalDateTime.now());
        userVoucherRepository.save(uv);
    }
}
