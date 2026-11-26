package com.example.coupon;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CouponService {

    private final CouponRepository coupons;
    private final IssuedCouponRepository issued;

    public CouponService(CouponRepository coupons, IssuedCouponRepository issued) {
        this.coupons = coupons;
        this.issued = issued;
    }

    @Transactional
    public Coupon create(String name, int totalQuantity) {
        return coupons.save(new Coupon(name, totalQuantity));
    }

    // 일부러 락 없이 "읽고 → 확인하고 → 1 올리기"를 한다.
    // 동시 요청들이 같은 issuedQuantity를 읽으면 서로 덮어써서 초과 발급된다. 3단계에서 고칠 버그다.
    @Transactional
    public void issue(Long couponId, Long userId) {
        Coupon coupon = get(couponId);
        if (coupon.isSoldOut()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "쿠폰이 모두 소진됐어요");
        }
        if (issued.existsByCouponIdAndUserId(couponId, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 받은 쿠폰이에요");
        }
        coupon.increaseIssued();
        issued.save(new IssuedCoupon(couponId, userId));
    }

    @Transactional(readOnly = true)
    public Coupon get(Long couponId) {
        return coupons.findById(couponId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "쿠폰이 없어요"));
    }

    @Transactional(readOnly = true)
    public List<Coupon> list() {
        return coupons.findAll();
    }

    public long issuedRows(Long couponId) {
        return issued.countByCouponId(couponId);
    }
}
